package io.github.vulturetone.omarchy;

import com.intellij.openapi.diagnostic.Logger;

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
 * that step", and set to the current Omarchy theme's color for it, keeping its alpha.
 *
 * Some defaults are not built from the ramps at all: the stock themes inherit hard-coded neutral
 * grays from Darcula or IntelliJ Light for them. Those are placed on the stock theme's Gray ramp by
 * brightness and set to the same point on the Omarchy Gray ramp.
 *
 * Only plain Swing API is involved; the IDE reads colors from these defaults whenever it paints.
 * Confined to the event dispatch thread.
 */
final class UiRecolorer {
  private static final Logger LOG = Logger.getInstance(UiRecolorer.class);
  private static final Pattern RAMP = Pattern.compile("\"([A-Z][a-z]+\\d+)\"\\s*:\\s*\"#([0-9a-fA-F]{6})\"");

  /** Gray1..Gray14 of the stock new UI Dark and Light themes (the same in 2026.2 and 2026.3). */
  private static final int[] STOCK_DARK_GRAYS = {
    0x1E1F22, 0x2B2D30, 0x393B40, 0x43454A, 0x4E5157, 0x5A5D63, 0x6F737A,
    0x868A91, 0x9DA0A8, 0xB4B8BF, 0xCED0D6, 0xDFE1E5, 0xF0F1F2, 0xFFFFFF,
  };
  private static final int[] STOCK_LIGHT_GRAYS = {
    0x000000, 0x27282E, 0x383A42, 0x494B57, 0x5A5D6B, 0x6C707E, 0x818594,
    0xA8ADBD, 0xC9CCD6, 0xD3D5DB, 0xDFE1E5, 0xEBECF0, 0xF7F8FA, 0xFFFFFF,
  };
  /** Largest spread between the channels of a color still treated as a neutral gray. */
  private static final int GRAY_TOLERANCE = 12;

  /** Base RGB to ramp step, per base theme. */
  private static final Map<Boolean, Map<Integer, String>> BASE = new HashMap<>();
  /**
   * UI default key to where its color came from, for the installed base theme: a ramp step name
   * (String) or the original RGB of a hard-coded neutral gray (Integer).
   */
  private static final Map<Object, Object> builtFrom = new HashMap<>();
  /** The same for the theme's wildcard ("*") colors, by pattern. */
  private static final Map<Object, Object> wildcardBuiltFrom = new HashMap<>();
  private static Boolean builtFromDark;

  private UiRecolorer() {}

  /** Sets every default built from a ramp step, or a stock gray, to {@code palette}'s color for it. */
  static void recolor(Map<String, String> palette, boolean dark) {
    if (!Boolean.valueOf(dark).equals(builtFromDark)) {
      builtFrom.clear();
      wildcardBuiltFrom.clear();
      builtFromDark = dark;
    }
    Map<Integer, String> base = base(dark);
    UIDefaults defaults = UIManager.getLookAndFeelDefaults();
    int recolored = recolor(defaults, builtFrom, base, palette, dark);

    // Keys a theme only covers through its "*" block (generic backgrounds, borders, ...) are not
    // defaults of their own: JBColor looks them up in this pattern map and caches the result.
    int wildcardRecolored = 0;
    if (defaults.get("*") instanceof Map<?, ?> wildcards) {
      Map<Object, Object> copy = new HashMap<>(wildcards);
      wildcardRecolored = recolor(copy, wildcardBuiltFrom, base, palette, dark);
      defaults.put("*", copy);
      if (defaults.get("*cache") instanceof Map<?, ?>) defaults.put("*cache", new HashMap<>());
    }
    LOG.info("Recolored " + recolored + " UI defaults and " + wildcardRecolored + " wildcard colors");
  }

  /** Recolors {@code colors} in place and returns how many colors were set. */
  private static int recolor(Map<Object, Object> colors, Map<Object, Object> builtFrom, Map<Integer, String> base,
                             Map<String, String> palette, boolean dark) {
    int[] stock = dark ? STOCK_DARK_GRAYS : STOCK_LIGHT_GRAYS;
    int count = 0;
    // Colors still holding their original value were (re)installed since the last pass; remember them.
    for (Object key : new ArrayList<>(colors.keySet())) {
      if (builtFrom.containsKey(key)) continue;
      if (colors.get(key) instanceof Color color) {
        int rgb = color.getRGB() & 0xffffff;
        String step = base.get(rgb);
        if (step != null) builtFrom.put(key, step);
        else if (isNeutral(rgb) && brightness(rgb) >= brightness(stock[0])) builtFrom.put(key, rgb);
      }
    }
    for (Map.Entry<Object, Object> e : builtFrom.entrySet()) {
      if (!(colors.get(e.getKey()) instanceof Color old)) continue;
      Integer target = e.getValue() instanceof String step ? hex(palette.get(step)) : onGrayRamp((Integer) e.getValue(), stock, palette);
      if (target == null) continue;
      Color color = new Color((old.getAlpha() << 24) | target, old.getAlpha() != 255);
      // Swing only replaces a component's color on a UI update if it came from the defaults (UIResource).
      colors.put(e.getKey(), old instanceof UIResource ? new ColorUIResource(color) : color);
      count++;
    }
    return count;
  }

  /** The point on the Omarchy Gray ramp matching where {@code rgb} sits on the {@code stock} one. */
  private static Integer onGrayRamp(int rgb, int[] stock, Map<String, String> palette) {
    int value = brightness(rgb);
    int i = 0;
    while (i < stock.length - 2 && value > brightness(stock[i + 1])) i++;
    int low = brightness(stock[i]), high = brightness(stock[i + 1]);
    double t = Math.max(0, Math.min(1, (value - low) / (double) Math.max(1, high - low)));
    Integer from = hex(palette.get("Gray" + (i + 1))), to = hex(palette.get("Gray" + (i + 2)));
    if (from == null || to == null) return null;
    int out = 0;
    for (int shift = 16; shift >= 0; shift -= 8) {
      int a = (from >> shift) & 0xff, b = (to >> shift) & 0xff;
      out |= ((int) Math.round(a + (b - a) * t)) << shift;
    }
    return out;
  }

  private static boolean isNeutral(int rgb) {
    int r = (rgb >> 16) & 0xff, g = (rgb >> 8) & 0xff, b = rgb & 0xff;
    return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= GRAY_TOLERANCE;
  }

  private static int brightness(int rgb) {
    return (((rgb >> 16) & 0xff) + ((rgb >> 8) & 0xff) + (rgb & 0xff)) / 3;
  }

  private static Integer hex(String hex) {
    return hex == null ? null : Integer.parseInt(hex.substring(1), 16);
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
