package io.github.vulturetone.omarchy;

import com.intellij.openapi.editor.colors.EditorColorsListener;
import com.intellij.openapi.editor.colors.EditorColorsScheme;

/** Notices the IDE selecting a rebuilt Omarchy scheme, for example after it reloads schemes. */
public final class OmarchySchemeListener implements EditorColorsListener {
  @Override
  public void globalSchemeChange(EditorColorsScheme scheme) {
    OmarchyThemeWatcher.editorSchemeChanged(scheme);
  }
}
