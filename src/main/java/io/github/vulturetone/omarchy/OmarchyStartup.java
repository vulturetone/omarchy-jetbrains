package io.github.vulturetone.omarchy;

import com.intellij.ide.AppLifecycleListener;

import java.util.List;

public final class OmarchyStartup implements AppLifecycleListener {
  /** Runs once the first IDE frame (welcome screen or project) exists. */
  @Override
  public void appFrameCreated(List<String> commandLineArgs) {
    OmarchyThemeWatcher.start();
  }
}
