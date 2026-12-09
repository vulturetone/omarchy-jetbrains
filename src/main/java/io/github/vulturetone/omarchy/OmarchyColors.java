package io.github.vulturetone.omarchy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The colors of an Omarchy theme, resolved by Omarchy itself.
 *
 * {@code omarchy-theme-color --all} is what Omarchy's own templates are rendered
 * from: it fills in the named colors (red, orange, muted, cursor, ...) and the
 * light/dark mode from whatever subset a theme's colors.toml defines, so the
 * IDE gets the same colors as every other themed app.
 */
final class OmarchyColors {
  private static final Pattern TOKEN = Pattern.compile("\\{\\{\\s*([^}]*?)\\s*}}");

  private final Map<String, String> colors;

  private OmarchyColors(Map<String, String> colors) {
    this.colors = colors;
  }

  static OmarchyColors load(Path colorsToml) throws IOException, InterruptedException {
    Process process = new ProcessBuilder("omarchy-theme-color", "--file", colorsToml.toString(), "--all")
      .redirectError(ProcessBuilder.Redirect.DISCARD)
      .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    if (!process.waitFor(10, TimeUnit.SECONDS)) {
      process.destroyForcibly();
      throw new IOException("omarchy-theme-color timed out");
    }
    if (process.exitValue() != 0) throw new IOException("omarchy-theme-color exited with " + process.exitValue());

    Map<String, String> colors = new HashMap<>();
    for (String line : output.split("\n")) {
      int tab = line.indexOf('\t');
      if (tab > 0) colors.put(line.substring(0, tab), line.substring(tab + 1).trim());
    }
    return new OmarchyColors(colors);
  }

  boolean isDark() {
    return !"light".equalsIgnoreCase(colors.get("theme_type"));
  }

  /** A color as {@code #rrggbb}. */
  String get(String key) {
    String value = colors.get(key);
    if (value == null || !value.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
      throw new IllegalArgumentException("Omarchy theme has no color '" + key + "'");
    }
    return value.substring(0, 7).toLowerCase();
  }

  /** {@code from} blended toward {@code to} by {@code percent}, as Omarchy's {@code mix} does. */
  String mix(String from, String to, double percent) {
    String a = get(from), b = get(to);
    double t = Math.max(0, Math.min(1, percent / 100));
    StringBuilder out = new StringBuilder("#");
    for (int i = 1; i < 7; i += 2) {
      int x = Integer.parseInt(a.substring(i, i + 2), 16);
      int y = Integer.parseInt(b.substring(i, i + 2), 16);
      out.append(String.format("%02x", (int) (x * (1 - t) + y * t + 0.5)));
    }
    return out.toString();
  }

  /**
   * Renders the subset of Omarchy's template syntax the bundled templates use:
   * {@code {{ key }}}, {@code {{ key_strip }}} and {@code {{ mix[_strip] a b N% }}}.
   */
  String render(String template) {
    Matcher m = TOKEN.matcher(template);
    StringBuilder out = new StringBuilder();
    while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(resolve(m.group(1))));
    m.appendTail(out);
    return out.toString();
  }

  private String resolve(String token) {
    String[] parts = token.split("\\s+");
    if (parts[0].equals("mix") || parts[0].equals("mix_strip")) {
      if (parts.length != 4) throw new IllegalArgumentException("Bad mix: " + token);
      String color = mix(parts[1], parts[2], Double.parseDouble(parts[3].replace("%", "")));
      return parts[0].equals("mix") ? color : color.substring(1);
    }
    if (parts.length != 1) throw new IllegalArgumentException("Unknown template token: " + token);
    if (colors.containsKey(token) && !colors.get(token).startsWith("#")) return colors.get(token);
    if (token.endsWith("_strip")) return get(token.substring(0, token.length() - "_strip".length())).substring(1);
    return get(token);
  }
}
