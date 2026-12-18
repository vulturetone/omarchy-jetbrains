package io.github.vulturetone.omarchy;

import com.intellij.ide.ui.LafManager;
import com.intellij.ide.ui.laf.UIThemeLookAndFeelInfo;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationType;
import com.intellij.notification.Notifications;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.colors.EditorColorsScheme;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Follows the current Omarchy theme.
 *
 * The plugin ships two themes, "Omarchy Dark" and "Omarchy Light". While one of them is the IDE
 * theme, its UI colors are recolored from the current Omarchy theme ({@link UiRecolorer}) and the
 * matching editor scheme is kept in step ({@link EditorSchemeSync}). When the Omarchy theme changes,
 * the IDE switches to the Omarchy theme of the right darkness and both are redone, without a
 * restart. A theme the user picked themselves is left alone until the next Omarchy theme change.
 */
final class OmarchyThemeWatcher {
  private static final Logger LOG = Logger.getInstance(OmarchyThemeWatcher.class);
  static final String DARK_ID = "io.github.vulturetone.omarchy.dark";
  static final String LIGHT_ID = "io.github.vulturetone.omarchy.light";
  private static final String NOTIFICATION_GROUP = "Omarchy Theme Sync";

  /** An Omarchy theme, resolved into what the IDE needs. */
  private record Theme(String title, boolean dark, Map<String, String> palette, String editorScheme) {}

  /** The Omarchy theme last applied; read and written on the event dispatch thread. */
  private static Theme theme;
  private static Thread thread;

  private OmarchyThemeWatcher() {}

  /** Applies the current Omarchy theme if an Omarchy theme is the IDE theme, then follows changes. */
  static synchronized void start() {
    if (thread != null) return;
    Path dir = currentDir();
    if (!Files.isDirectory(dir)) {
      LOG.info("Omarchy not found at " + dir + ", theme sync disabled");
      return;
    }
    ApplicationManager.getApplication().invokeLater(() -> {
      Theme current = load(dir);
      if (current != null && isOmarchyTheme(currentThemeId())) apply(current, false);
    });
    thread = new Thread(() -> watch(dir), "Omarchy theme watcher");
    thread.setDaemon(true);
    thread.start();
  }

  /**
   * Called whenever the IDE (re)installs its UI defaults, which resets them to the base palette.
   * Recolors them again if an Omarchy theme of the right darkness is the IDE theme.
   */
  static void lookAndFeelChanged() {
    String id = currentThemeId();
    if (!isOmarchyTheme(id)) return;
    if (theme == null) theme = load(currentDir());
    if (theme == null || theme.dark() != DARK_ID.equals(id)) return;
    UiRecolorer.recolor(theme.palette(), theme.dark());
    try {
      EditorSchemeSync.activate(theme.editorScheme(), theme.dark());
    } catch (Exception e) {
      LOG.warn("Could not apply the Omarchy editor scheme", e);
    }
  }

  /** Puts the Omarchy colors back when the IDE selects an Omarchy scheme that lacks them. */
  static void editorSchemeChanged(EditorColorsScheme scheme) {
    String id = currentThemeId();
    if (!isOmarchyTheme(id) || theme == null || theme.dark() != DARK_ID.equals(id)) return;
    if (!EditorSchemeSync.needsColors(scheme, theme.dark())) return;
    // Deferred: the IDE is still switching schemes when it notifies listeners.
    reactivateLater();
  }

  /**
   * Called after another plugin is loaded or unloaded. The IDE then reloads all color schemes from
   * disk, which drops the scheme holding the Omarchy colors without selecting a scheme again.
   */
  static void pluginsChanged() {
    String id = currentThemeId();
    if (!isOmarchyTheme(id) || theme == null || theme.dark() != DARK_ID.equals(id)) return;
    // Deferred past the IDE's own reload, which runs in the same event as the listeners.
    reactivateLater();
  }

  private static void reactivateLater() {
    ApplicationManager.getApplication().invokeLater(() -> {
      try {
        EditorSchemeSync.activate(theme.editorScheme(), theme.dark());
      } catch (Exception e) {
        LOG.warn("Could not apply the Omarchy editor scheme", e);
      }
    });
  }

  private static void watch(Path dir) {
    try (WatchService ws = FileSystems.getDefault().newWatchService()) {
      // omarchy theme set replaces current/theme wholesale and rewrites theme.name.
      dir.register(ws, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY);
      while (true) {
        WatchKey key = ws.take();
        do {
          key.pollEvents();
          key.reset();
          // A switch is a burst of events; act once it has settled.
        } while ((key = ws.poll(500, TimeUnit.MILLISECONDS)) != null);
        Theme next = load(dir);
        if (next != null) ApplicationManager.getApplication().invokeLater(() -> {
          if (!next.equals(theme)) apply(next, true);
        });
      }
    } catch (InterruptedException ignored) {
      Thread.currentThread().interrupt();
    } catch (Exception e) {
      LOG.warn("Omarchy theme watcher stopped", e);
    }
  }

  /** Switches to the Omarchy theme of the right darkness and recolors it and the editor scheme. */
  private static void apply(Theme next, boolean announce) {
    try {
      LafManager laf = LafManager.getInstance();
      UIThemeLookAndFeelInfo target = findTheme(laf, next.dark() ? DARK_ID : LIGHT_ID);
      if (target == null) {
        LOG.warn("Omarchy themes are not registered");
        return;
      }
      theme = next;
      // omarchy theme set also switches the desktop between dark and light. With "Sync with OS" on,
      // the IDE answers that by moving to its preferred dark or light theme, which must be this one.
      if (next.dark()) laf.setPreferredDarkLaf(target);
      else laf.setPreferredLightLaf(target);
      if (!target.getId().equals(currentThemeId())) laf.setCurrentLookAndFeel(target, false);
      // Reapplies the UI defaults and fires lookAndFeelChanged, which recolors them, then repaints.
      laf.updateUI();
      EditorSchemeSync.apply(next.editorScheme(), next.dark());
      if (announce) notify("Now following " + next.title() + ".", NotificationType.INFORMATION);
    } catch (Exception e) {
      LOG.warn("Could not apply the Omarchy theme", e);
      notify("Could not apply the Omarchy theme: " + e.getMessage(), NotificationType.WARNING);
    }
  }

  private static Theme load(Path dir) {
    try {
      Path colorsToml = dir.resolve("theme").resolve("colors.toml");
      if (!Files.isRegularFile(colorsToml)) return null;
      Path nameFile = dir.resolve("theme.name");
      String slug = Files.isRegularFile(nameFile) ? Files.readString(nameFile).trim() : "theme";
      OmarchyColors colors = OmarchyColors.load(colorsToml);
      return new Theme("Omarchy " + titleCase(slug), colors.isDark(), OmarchyPalette.of(colors), colors.render(editorSchemeTemplate()));
    } catch (Exception e) {
      LOG.warn("Could not read the Omarchy theme", e);
      return null;
    }
  }

  private static String currentThemeId() {
    UIThemeLookAndFeelInfo current = LafManager.getInstance().getCurrentUIThemeLookAndFeel();
    return current == null ? null : current.getId();
  }

  private static boolean isOmarchyTheme(String id) {
    return DARK_ID.equals(id) || LIGHT_ID.equals(id);
  }

  private static UIThemeLookAndFeelInfo findTheme(LafManager laf, String id) {
    for (var it = laf.getInstalledThemes().iterator(); it.hasNext(); ) {
      UIThemeLookAndFeelInfo info = it.next();
      if (id.equals(info.getId())) return info;
    }
    return null;
  }

  private static Path currentDir() {
    String state = System.getenv("XDG_STATE_HOME");
    Path base = state != null && !state.isEmpty()
      ? Path.of(state) : Path.of(System.getProperty("user.home"), ".local", "state");
    return base.resolve("omarchy").resolve("current");
  }

  private static String editorSchemeTemplate() throws IOException {
    try (InputStream in = OmarchyThemeWatcher.class.getResourceAsStream("/omarchy/editor.icls.tpl")) {
      if (in == null) throw new IOException("editor.icls.tpl missing from the plugin");
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static String titleCase(String slug) {
    StringBuilder sb = new StringBuilder();
    for (String word : slug.split("[-_\\s]+")) {
      if (word.isEmpty()) continue;
      if (sb.length() > 0) sb.append(' ');
      sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
    }
    return sb.length() == 0 ? slug : sb.toString();
  }

  private static void notify(String message, NotificationType type) {
    Notifications.Bus.notify(new Notification(NOTIFICATION_GROUP, "Omarchy theme", message, type));
  }
}
