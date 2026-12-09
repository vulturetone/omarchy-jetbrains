package dev.omarchy.jetbrains;

import com.intellij.ide.plugins.DynamicPlugins;
import com.intellij.ide.plugins.IdeaPluginDescriptor;
import com.intellij.ide.plugins.PluginDescriptorLoader;
import com.intellij.ide.plugins.PluginMainDescriptor;
import com.intellij.ide.plugins.PluginManagerCore;
import com.intellij.ide.plugins.PluginXmlPathResolver;
import com.intellij.ide.ui.LafManager;
import com.intellij.ide.ui.laf.UIThemeLookAndFeelInfo;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationType;
import com.intellij.notification.Notifications;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.PathManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorColorsScheme;
import com.intellij.openapi.util.io.NioFiles;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Follows Omarchy's generated theme files and turns them into a real IDE theme.
 *
 * Omarchy renders jetbrains-palette.json and jetbrains.icls into
 * ~/.local/state/omarchy/current/theme/ on every theme change. From those this
 * builds a small theme plugin ("Omarchy (Theme Name)": a UI theme plus its
 * bundled editor scheme), loads it without a restart, selects it, then unloads
 * the previous one. The plugin id carries a hash of its content, so the new
 * theme is loaded before the old one goes and the IDE never falls back to a
 * stock theme in between. Because it is an installed theme, the IDE remembers
 * it and starts straight into it.
 */
final class OmarchyThemeWatcher {
  private static final Logger LOG = Logger.getInstance(OmarchyThemeWatcher.class);
  private static final String ID_PREFIX = "dev.omarchy.theme.";
  private static final String DIR_PREFIX = "omarchy-theme-";
  private static final Pattern RAMP_KEY = Pattern.compile("\"(Gray|Blue|Green|Red|Orange|Yellow|Purple|Teal)(\\d+)\"\\s*:\\s*\"(#[0-9A-Fa-f]{6,8})\"");
  private static final Pattern THEME_TYPE = Pattern.compile("name=\"omarchyType\">\\s*(\\w+)\\s*<");

  private static Thread thread;

  static synchronized void start() {
    if (thread != null) return;
    cleanupLegacyScheme();
    thread = new Thread(OmarchyThemeWatcher::run, "Omarchy theme watcher");
    thread.setDaemon(true);
    thread.start();
  }

  private static Path currentDir() {
    String state = System.getenv("XDG_STATE_HOME");
    Path base = state != null && !state.isEmpty()
      ? Path.of(state) : Path.of(System.getProperty("user.home"), ".local", "state");
    return base.resolve("omarchy").resolve("current");
  }

  private static void run() {
    Path dir = currentDir();
    if (!Files.isDirectory(dir)) {
      LOG.info("Omarchy not found at " + dir + ", theme sync disabled");
      return;
    }
    try (WatchService ws = FileSystems.getDefault().newWatchService()) {
      // omarchy theme set replaces current/theme wholesale and rewrites theme.name.
      dir.register(ws, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY);
      refresh(dir);
      while (true) {
        WatchKey key = ws.take();
        do {
          key.pollEvents();
          key.reset();
          // A switch is a burst of events; act once it has settled.
        } while ((key = ws.poll(500, java.util.concurrent.TimeUnit.MILLISECONDS)) != null);
        refresh(dir);
      }
    } catch (InterruptedException ignored) {
      Thread.currentThread().interrupt();
    } catch (Exception e) {
      LOG.warn("Omarchy theme watcher stopped", e);
    }
  }

  private static void refresh(Path dir) {
    try {
      Path theme = dir.resolve("theme");
      Path paletteFile = theme.resolve("jetbrains-palette.json");
      Path schemeFile = theme.resolve("jetbrains.icls");
      if (!Files.isRegularFile(paletteFile) || !Files.isRegularFile(schemeFile)) return;

      String slug = Files.isRegularFile(dir.resolve("theme.name")) ? Files.readString(dir.resolve("theme.name")).trim() : "theme";
      String palette = Files.readString(paletteFile);
      String scheme = Files.readString(schemeFile);
      String hash = hash(slug + "\u0000" + palette + "\u0000" + scheme);
      String id = ID_PREFIX + hash;
      if (PluginManagerCore.isLoaded(com.intellij.openapi.extensions.PluginId.getId(id))) return;

      Matcher type = THEME_TYPE.matcher(scheme);
      boolean dark = !type.find() || !type.group(1).equalsIgnoreCase("light");
      String title = "Omarchy (" + titleCase(slug) + ")";

      Path pluginDir = PathManager.getPluginsDir().resolve(DIR_PREFIX + hash);
      writeThemePlugin(pluginDir, id, title, palette, scheme, dark);
      ApplicationManager.getApplication().invokeLater(() -> install(pluginDir, id, title));
    } catch (Exception e) {
      LOG.warn("Could not build Omarchy theme", e);
    }
  }

  private static void install(Path pluginDir, String id, String title) {
    try {
      PluginMainDescriptor descriptor = PluginDescriptorLoader.loadDescriptor(pluginDir, false, PluginXmlPathResolver.DEFAULT_PATH_RESOLVER);
      if (descriptor == null || !DynamicPlugins.INSTANCE.loadPlugin(descriptor)) {
        notify("Could not load " + title + " without a restart. Restart the IDE to use it.", NotificationType.WARNING);
        return;
      }
      // Loading reloads the color schemes and registers the theme; select it once that has run.
      ApplicationManager.getApplication().invokeLater(() -> select(id, title));
    } catch (Exception e) {
      LOG.warn("Could not load Omarchy theme", e);
    }
  }

  private static void select(String id, String title) {
    LafManager laf = LafManager.getInstance();
    UIThemeLookAndFeelInfo info = laf.findLaf(id);
    if (info == null) {
      notify(title + " was installed but did not register. Pick it in Settings | Appearance.", NotificationType.WARNING);
      return;
    }
    laf.setCurrentLookAndFeel(info, false);
    // The theme names its editor scheme, but a scheme remembered for an earlier theme can win; set it outright.
    EditorColorsManager colors = EditorColorsManager.getInstance();
    EditorColorsScheme scheme = colors.getScheme(title);
    if (scheme != null) colors.setGlobalScheme(scheme);
    laf.updateUI();
    removeOtherThemes(id);
    notify("Switched to " + title + ".", NotificationType.INFORMATION);
  }

  private static void removeOtherThemes(String keepId) {
    for (IdeaPluginDescriptor plugin : PluginManagerCore.getLoadedPlugins()) {
      String pid = plugin.getPluginId().getIdString();
      if (!pid.startsWith(ID_PREFIX) || pid.equals(keepId)) continue;
      if (plugin instanceof PluginMainDescriptor main && !DynamicPlugins.INSTANCE.unloadPlugin(main)) {
        LOG.info("Could not unload " + pid + "; it will be removed on restart");
      }
    }
    String keepDir = DIR_PREFIX + keepId.substring(ID_PREFIX.length());
    try (DirectoryStream<Path> dirs = Files.newDirectoryStream(PathManager.getPluginsDir(), DIR_PREFIX + "*")) {
      for (Path d : dirs) if (!d.getFileName().toString().equals(keepDir)) NioFiles.deleteRecursively(d);
    } catch (IOException e) {
      LOG.warn("Could not remove old Omarchy themes", e);
    }
  }

  private static void writeThemePlugin(Path pluginDir, String id, String title, String palette, String scheme, boolean dark) throws IOException {
    String pluginXml = "<idea-plugin>\n"
      + "  <id>" + id + "</id>\n"
      + "  <name>" + title + "</name>\n"
      + "  <version>1.0</version>\n"
      + "  <vendor>Omarchy</vendor>\n"
      + "  <description>Generated by Omarchy Theme Sync from the current Omarchy theme. Replaced on every theme change.</description>\n"
      + "  <idea-version since-build=\"253\"/>\n"
      + "  <depends>com.intellij.modules.platform</depends>\n"
      + "  <extensions defaultExtensionNs=\"com.intellij\">\n"
      + "    <themeProvider id=\"" + id + "\" path=\"/themes/omarchy.theme.json\"/>\n"
      + "  </extensions>\n"
      + "</idea-plugin>\n";
    String editorScheme = scheme
      .replaceFirst("<scheme name=\"[^\"]*\"", "<scheme name=\"" + title + "\"")
      .replaceFirst("parent_scheme=\"[^\"]*\"", "parent_scheme=\"" + (dark ? "Darcula" : "Default") + "\"");

    Path lib = pluginDir.resolve("lib");
    Files.createDirectories(lib);
    Path tmp = Files.createTempFile(lib, ".omarchy", ".tmp");
    try (OutputStream out = Files.newOutputStream(tmp); JarOutputStream jar = new JarOutputStream(out)) {
      put(jar, "META-INF/plugin.xml", pluginXml);
      put(jar, "themes/omarchy.theme.json", buildThemeJson(title, palette, dark));
      put(jar, "themes/omarchy.xml", editorScheme);
    }
    Files.move(tmp, lib.resolve("omarchy-theme.jar"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
  }

  private static void put(JarOutputStream jar, String name, String content) throws IOException {
    jar.putNextEntry(new JarEntry(name));
    jar.write(content.getBytes(StandardCharsets.UTF_8));
    jar.closeEntry();
  }

  /**
   * Overrides the colour ramps of the stock new UI theme so the whole UI follows.
   * The palette is written dark-first (index 1 nearest the background); the stock
   * light theme orders its ramps the other way, so light themes are mirrored.
   */
  static String buildThemeJson(String title, String palette, boolean dark) {
    List<String[]> entries = new ArrayList<>();
    Map<String, Integer> counts = new HashMap<>();
    Matcher m = RAMP_KEY.matcher(palette);
    while (m.find()) {
      entries.add(new String[]{m.group(1), m.group(2), m.group(3)});
      counts.merge(m.group(1), Integer.parseInt(m.group(2)), Math::max);
    }
    StringBuilder colors = new StringBuilder();
    for (String[] e : entries) {
      int n = Integer.parseInt(e[1]);
      int index = dark ? n : counts.get(e[0]) + 1 - n;
      if (colors.length() > 0) colors.append(",\n");
      colors.append("    \"").append(e[0]).append(index).append("\": \"").append(e[2]).append('"');
    }
    return "{\n"
      + "  \"name\": \"" + title + "\",\n"
      + "  \"dark\": " + dark + ",\n"
      + "  \"author\": \"Omarchy\",\n"
      + "  \"parentTheme\": \"" + (dark ? "ExperimentalDark" : "ExperimentalLight") + "\",\n"
      + "  \"editorScheme\": \"/themes/omarchy.xml\",\n"
      + "  \"colors\": {\n" + colors + "\n  }\n}\n";
  }

  /** Removes the colors/Omarchy.icls written by the first version of this plugin. */
  private static void cleanupLegacyScheme() {
    try {
      Files.deleteIfExists(PathManager.getConfigDir().resolve("colors").resolve("Omarchy.icls"));
    } catch (IOException e) {
      LOG.warn("Could not remove legacy Omarchy scheme", e);
    }
  }

  private static String titleCase(String slug) {
    StringBuilder sb = new StringBuilder();
    for (String word : slug.split("[-_\\s]+")) {
      if (word.isEmpty()) continue;
      if (sb.length() > 0) sb.append(' ');
      sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
    }
    return sb.length() == 0 ? slug : sb.toString().replaceAll("[<>&\"]", "");
  }

  private static String hash(String s) throws Exception {
    byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
    return HexFormat.of().formatHex(d, 0, 5);
  }

  private static void notify(String message, NotificationType type) {
    Notifications.Bus.notify(new Notification("Omarchy", "Omarchy theme", message, type));
  }
}
