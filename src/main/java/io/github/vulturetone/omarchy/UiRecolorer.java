package io.github.vulturetone.omarchy;

import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.UIResource;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Recolors the installed UI defaults of the "Omarchy Dark" / "Omarchy Light" themes.
 *
 * Those themes ship a fixed base palette in which every ramp step has a unique color. Once the IDE
 * has installed one, every default whose color is a base ramp step is remembered as "built from
 * that step", and set to the current Omarchy theme's color for it, keeping its alpha. Only plain
 * Swing API is involved; the IDE reads colors from these defaults whenever it paints.
 *
 * Confined to the event dispatch thread.
 */
final class UiRecolorer {
  private static final Pattern RAMP = Pattern.compile("\"([A-Z][a-z]+\\d+)\"\\s*:\\s*\"#([0-9a-fA-F]{6})\"");

  /** Base RGB to ramp step, per base theme. */
  private static final Map<Boolean, Map<Integer, String>> BASE = new HashMap<>();
  /** UI default key to the ramp step it was built from, for the installed base theme. */
  private static final Map<Object, String> builtFrom = new HashMap<>();
  private static Boolean builtFromDark;

  private UiRecolorer() {}

  /** Sets every default built from a ramp step to {@code palette}'s color for that step. */
  static void recolor(Map<String, String> palette, boolean dark) {
    if (!Boolean.valueOf(dark).equals(builtFromDark)) {
      builtFrom.clear();
      builtFromDark = dark;
    }
    Map<Integer, String> base = base(dark);
    UIDefaults defaults = UIManager.getLookAndFeelDefaults();
    // Defaults still holding a base color were (re)installed since the last pass; remember them.
    for (Object key : new ArrayList<>(defaults.keySet())) {
      if (builtFrom.containsKey(key)) continue;
      if (defaults.get(key) instanceof Color color) {
        String step = base.get(color.getRGB() & 0xffffff);
        if (step != null) builtFrom.put(key, step);
      }
    }
    for (Map.Entry<Object, String> e : builtFrom.entrySet()) {
      String hex = palette.get(e.getValue());
      if (hex == null || !(defaults.get(e.getKey()) instanceof Color old)) continue;
      int rgb = (old.getAlpha() << 24) | Integer.parseInt(hex.substring(1), 16);
      Color color = new Color(rgb, old.getAlpha() != 255);
      // Swing only replaces a component's color on a UI update if it came from the defaults (UIResource).
      defaults.put(e.getKey(), old instanceof UIResource ? new ColorUIResource(color) : color);
    }
  }

  private static Map<Integer, String> base(boolean dark) {
    return BASE.computeIfAbsent(dark, d -> {
      String path = d ? "/themes/omarchy-dark.theme.json" : "/themes/omarchy-light.theme.json";
      Map<Integer, String> byRgb = new HashMap<>();
      try (InputStream in = UiRecolorer.class.getResourceAsStream(path)) {
        if (in == null) throw new IOException(path + " missing from the plugin");
        Matcher m = RAMP.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        while (m.find()) byRgb.put(Integer.parseInt(m.group(2), 16), m.group(1));
      } catch (IOException e) {
        throw new IllegalStateException(e);
      }
      return byRgb;
    });
  }
}
