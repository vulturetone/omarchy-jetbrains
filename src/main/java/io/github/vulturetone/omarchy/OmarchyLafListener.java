package io.github.vulturetone.omarchy;

import com.intellij.ide.ui.LafManager;
import com.intellij.ide.ui.LafManagerListener;

/** Recolors the Omarchy themes each time the IDE (re)installs its UI defaults. */
public final class OmarchyLafListener implements LafManagerListener {
  @Override
  public void lookAndFeelChanged(LafManager source) {
    OmarchyThemeWatcher.lookAndFeelChanged();
  }
}
