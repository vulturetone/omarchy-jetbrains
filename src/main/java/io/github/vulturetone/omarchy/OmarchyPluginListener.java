package io.github.vulturetone.omarchy;

import com.intellij.ide.plugins.DynamicPluginListener;
import com.intellij.ide.plugins.IdeaPluginDescriptor;

/** Restores the Omarchy editor colors after another plugin is installed, updated or removed. */
public final class OmarchyPluginListener implements DynamicPluginListener {
  private static final String OWN_ID = "io.github.vulturetone.omarchy";

  @Override
  public void pluginLoaded(IdeaPluginDescriptor plugin) {
    if (!isOwn(plugin)) OmarchyThemeWatcher.pluginsChanged();
  }

  @Override
  public void pluginUnloaded(IdeaPluginDescriptor plugin, boolean isUpdate) {
    // This plugin's own unload must not schedule work from a class loader that is going away.
    if (!isOwn(plugin)) OmarchyThemeWatcher.pluginsChanged();
  }

  private static boolean isOwn(IdeaPluginDescriptor plugin) {
    return OWN_ID.equals(plugin.getPluginId().getIdString());
  }
}
