package dev.omarchy.jetbrains;

import com.intellij.ide.AppLifecycleListener;

public final class OmarchyStartup implements AppLifecycleListener {
  @Override
  public void appStarted() {
    OmarchyThemeWatcher.start();
  }
}
