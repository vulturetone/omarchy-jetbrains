package dev.omarchy.jetbrains;

import com.intellij.ide.plugins.DynamicPlugins;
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
import com.intellij.openapi.extensions.PluginId;
import com.intellij.openapi.util.io.NioFiles;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

/**
 * Follows the current Omarchy theme and turns it into a real IDE theme.
 *
 * On every theme change Omarchy replaces ~/.local/state/omarchy/current/theme/.
 * From its colors.toml this builds a small theme plugin ("Omarchy (Theme Name)":
 * a UI theme plus its bundled editor scheme), loads it without a restart,
 * selects it, then unloads the previous one. The plugin id carries a hash of its
 * content, so the new theme is loaded before the old one goes and the IDE never
 * falls back to a stock theme in between. Because it is an installed theme, the
 * IDE remembers it and starts straight into it.
 */
final class OmarchyThemeWatcher {
  private static final Logger LOG = Logger.getInstance(OmarchyThemeWatcher.class);
  private static final String ID_PREFIX = "dev.omarchy.theme.";
  private static final String DIR_PREFIX = "omarchy-theme-";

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
      Path colorsToml = dir.resolve("theme").resolve("colors.toml");
      if (!Files.isRegularFile(colorsToml)) return;

      String slug = Files.isRegularFile(dir.resolve("theme.name")) ? Files.readString(dir.resolve("theme.name")).trim() : "theme";
      String title = "Omarchy (" + titleCase(slug) + ")";
      OmarchyColors colors = OmarchyColors.load(colorsToml);
      boolean dark = colors.isDark();

      String themeJson = buildThemeJson(title, colors);
      String editorScheme = colors.render(editorSchemeTemplate())
        .replaceFirst("<scheme name=\"[^\"]*\"", "<scheme name=\"" + title + "\"")
        .replaceFirst("parent_scheme=\"[^\"]*\"", "parent_scheme=\"" + (dark ? "Darcula" : "Default") + "\"");

      String hash = hash(themeJson + "\u0000" + editorScheme);
      String id = ID_PREFIX + hash;
      if (PluginManagerCore.isLoaded(PluginId.getId(id))) return;

      Path pluginDir = PathManager.getPluginsDir().resolve(DIR_PREFIX + hash);
      writeThemePlugin(pluginDir, id, title, themeJson, editorScheme);
      ApplicationManager.getApplication().invokeLater(() -> install(pluginDir, id, title));
    } catch (Exception e) {
      LOG.warn("Could not build Omarchy theme", e);
      notify("Could not build the Omarchy theme: " + e.getMessage(), NotificationType.WARNING);
    }
  }

  private static String editorSchemeTemplate() throws IOException {
    try (var in = OmarchyThemeWatcher.class.getResourceAsStream("/omarchy/editor.icls.tpl")) {
      if (in == null) throw new IOException("editor.icls.tpl missing from the plugin");
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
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
    UIThemeLookAndFeelInfo info = findTheme(laf, id);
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

  private static UIThemeLookAndFeelInfo findTheme(LafManager laf, String id) {
    for (var it = laf.getInstalledThemes().iterator(); it.hasNext(); ) {
      UIThemeLookAndFeelInfo theme = it.next();
      if (id.equals(theme.getId())) return theme;
    }
    return null;
  }

  /** Unloads and deletes every generated theme plugin but {@code keepId}. Their directory names carry their ids. */
  private static void removeOtherThemes(String keepId) {
    String keepDir = DIR_PREFIX + keepId.substring(ID_PREFIX.length());
    try (DirectoryStream<Path> dirs = Files.newDirectoryStream(PathManager.getPluginsDir(), DIR_PREFIX + "*")) {
      for (Path dir : dirs) {
        String name = dir.getFileName().toString();
        if (name.equals(keepDir)) continue;
        PluginId id = PluginId.getId(ID_PREFIX + name.substring(DIR_PREFIX.length()));
        if (PluginManagerCore.isLoaded(id)
            && PluginManagerCore.getPlugin(id) instanceof PluginMainDescriptor main
            && !DynamicPlugins.INSTANCE.unloadPlugin(main)) {
          LOG.info("Could not unload " + id + "; it is gone after a restart");
        }
        NioFiles.deleteRecursively(dir);
      }
    } catch (IOException e) {
      LOG.warn("Could not remove old Omarchy themes", e);
    }
  }

  private static void writeThemePlugin(Path pluginDir, String id, String title, String themeJson, String editorScheme) throws IOException {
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

    Path lib = pluginDir.resolve("lib");
    Files.createDirectories(lib);
    Path tmp = Files.createTempFile(lib, ".omarchy", ".tmp");
    try (OutputStream out = Files.newOutputStream(tmp); JarOutputStream jar = new JarOutputStream(out)) {
      put(jar, "META-INF/plugin.xml", pluginXml);
      put(jar, "themes/omarchy.theme.json", themeJson);
      put(jar, "themes/omarchy.xml", editorScheme);
    }
    Files.move(tmp, lib.resolve("omarchy-theme.jar"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
  }

  private static void put(JarOutputStream jar, String name, String content) throws IOException {
    jar.putNextEntry(new JarEntry(name));
    jar.write(content.getBytes(StandardCharsets.UTF_8));
    jar.closeEntry();
  }

  /** A color ramp of the new UI theme: {@code size} steps from the background, through {@code color} at {@code base}, toward the foreground. */
  private record Ramp(String name, String color, int size, int base) {}

  private static final int[] GRAY_STEPS = {0, 6, 14, 20, 27, 34, 44, 54, 64, 74, 84, 92, 97, 100};
  private static final Ramp[] RAMPS = {
    new Ramp("Blue", "accent", 13, 6),
    new Ramp("Green", "green", 12, 6),
    new Ramp("Red", "red", 12, 7),
    new Ramp("Orange", "orange", 11, 6),
    new Ramp("Yellow", "yellow", 11, 7),
    new Ramp("Purple", "magenta", 12, 6),
    new Ramp("Teal", "cyan", 12, 7),
  };

  /**
   * Overrides the color ramps of the stock new UI theme so the whole UI follows.
   * Ramps are built from the background outward (step 1 nearest the background).
   * The stock dark theme numbers its ramps the same way; the light one numbers
   * them the other way round, so light themes are mirrored.
   */
  static String buildThemeJson(String title, OmarchyColors colors) {
    boolean dark = colors.isDark();
    Map<String, String> palette = new LinkedHashMap<>();
    for (int i = 0; i < GRAY_STEPS.length; i++) {
      palette.put("Gray" + (dark ? i + 1 : GRAY_STEPS.length - i), colors.mix("background", "foreground", GRAY_STEPS[i]));
    }
    for (Ramp ramp : RAMPS) {
      for (int i = 1; i <= ramp.size; i++) {
        String color;
        if (i < ramp.base) color = colors.mix("background", ramp.color, Math.round(12 + (i - 1) * 88.0 / (ramp.base - 1)));
        else if (i == ramp.base) color = colors.get(ramp.color);
        else color = colors.mix(ramp.color, "foreground", Math.round((i - ramp.base) * 75.0 / (ramp.size - ramp.base)));
        palette.put(ramp.name + (dark ? i : ramp.size + 1 - i), color);
      }
    }

    StringBuilder json = new StringBuilder();
    for (Map.Entry<String, String> e : palette.entrySet()) {
      if (json.length() > 0) json.append(",\n");
      json.append("    \"").append(e.getKey()).append("\": \"").append(e.getValue()).append('"');
    }
    return "{\n"
      + "  \"name\": \"" + title + "\",\n"
      + "  \"dark\": " + dark + ",\n"
      + "  \"author\": \"Omarchy\",\n"
      + "  \"parentTheme\": \"" + (dark ? "ExperimentalDark" : "ExperimentalLight") + "\",\n"
      + "  \"editorScheme\": \"/themes/omarchy.xml\",\n"
      + "  \"colors\": {\n" + json + "\n  }\n}\n";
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
