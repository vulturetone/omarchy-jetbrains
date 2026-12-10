package io.github.vulturetone.omarchy;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The color ramps of the stock new UI themes (Gray, Blue, Green, ...), mixed from an Omarchy theme.
 *
 * The stock themes build almost every UI color from these ramps, so replacing them recolors the
 * whole UI. Ramps run from the background outward (step 1 nearest the background); the stock dark
 * theme numbers them the same way and the light one the other way round, so light themes are
 * mirrored.
 */
final class OmarchyPalette {
  /** {@code size} steps from the background, through {@code color} at {@code base}, toward the foreground. */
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

  private OmarchyPalette() {}

  /** Ramp step name (e.g. {@code Gray2}) to {@code #rrggbb}. */
  static Map<String, String> of(OmarchyColors colors) {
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
    return palette;
  }
}
