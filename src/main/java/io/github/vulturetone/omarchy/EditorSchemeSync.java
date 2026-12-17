package io.github.vulturetone.omarchy;

import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.colors.ColorKey;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorColorsScheme;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.openapi.options.Scheme;
import com.intellij.openapi.util.JDOMUtil;
import org.jdom.Element;

import java.awt.Color;

/**
 * Keeps the "Omarchy Dark" / "Omarchy Light" editor color schemes in step with the Omarchy theme.
 *
 * Each theme bundles an empty scheme of that name (parent Darcula or the default light scheme), so
 * the IDE treats it as the theme's own scheme everywhere, including the font preview. The colors go
 * into its editable copy, the scheme the IDE shows and saves in place of a bundled one once edited.
 * On every change the colors and text attributes listed in the rendered editor.icls.tpl are written
 * into it, it is made the active scheme, and open editors are repainted.
 *
 * Confined to the event dispatch thread.
 */
final class EditorSchemeSync {
  // The IDE rebuilds editable copies from the bundled (empty) scheme when it reloads schemes, for
  // example after a plugin install, so only this exact object is known to hold the Omarchy colors.
  private static EditorColorsScheme filled;

  private EditorSchemeSync() {}

  /** Applies {@code icls} (a rendered editor scheme) and makes the scheme active. */
  static void apply(String icls, boolean dark) throws Exception {
    EditorColorsScheme scheme = scheme(dark);
    Element root = JDOMUtil.load(icls);

    Element colors = root.getChild("colors");
    if (colors != null) {
      for (Element option : colors.getChildren("option")) {
        ColorKey key = ColorKey.find(option.getAttributeValue("name"));
        String value = option.getAttributeValue("value");
        if (value != null && !value.isEmpty()) scheme.setColor(key, new Color(Integer.parseInt(value, 16)));
      }
    }
    Element attributes = root.getChild("attributes");
    if (attributes != null) {
      for (Element option : attributes.getChildren("option")) {
        Element value = option.getChild("value");
        if (value == null) continue;
        TextAttributes text = new TextAttributes();
        text.readExternal(value);
        scheme.setAttributes(TextAttributesKey.find(option.getAttributeValue("name")), text);
      }
    }

    filled = scheme;
    EditorColorsManager manager = EditorColorsManager.getInstance();
    manager.setGlobalScheme(scheme);
    EditorFactory.getInstance().refreshAllEditors();
  }

  /**
   * Makes the scheme active again after the IDE switched to the theme's default scheme, writing
   * {@code icls} into it if it is missing or was rebuilt without the Omarchy colors.
   */
  static void activate(String icls, boolean dark) throws Exception {
    EditorColorsManager manager = EditorColorsManager.getInstance();
    EditorColorsScheme scheme = manager.getScheme(Scheme.EDITABLE_COPY_PREFIX + name(dark));
    if (scheme == null || scheme != filled) apply(icls, dark);
    else if (manager.getGlobalScheme() != scheme) manager.setGlobalScheme(scheme);
  }

  /** True if {@code scheme} is the Omarchy scheme or its copy, but not the one holding our colors. */
  static boolean needsColors(EditorColorsScheme scheme, boolean dark) {
    if (scheme == null || scheme == filled) return false;
    String name = scheme.getName();
    return name(dark).equals(name) || (Scheme.EDITABLE_COPY_PREFIX + name(dark)).equals(name);
  }

  private static EditorColorsScheme scheme(boolean dark) {
    EditorColorsManager manager = EditorColorsManager.getInstance();
    String copyName = Scheme.EDITABLE_COPY_PREFIX + name(dark);
    EditorColorsScheme scheme = manager.getScheme(copyName);
    if (scheme == null) {
      EditorColorsScheme base = manager.getScheme(name(dark));
      if (base == null) base = manager.getGlobalScheme();
      scheme = (EditorColorsScheme) base.clone();
      scheme.setName(copyName);
      manager.addColorScheme(scheme);
    }
    return scheme;
  }

  static String name(boolean dark) {
    return dark ? "Omarchy Dark" : "Omarchy Light";
  }
}
