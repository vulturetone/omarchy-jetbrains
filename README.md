# Omarchy Theme Sync for JetBrains IDEs

A JetBrains IDE plugin that follows your [Omarchy](https://omarchy.org/) theme. Whenever you
run `omarchy theme set`, the IDE switches to a matching UI theme and editor color scheme,
without a restart.

Unofficial: this plugin is not affiliated with the Omarchy project.

## How it works

1. The plugin watches `~/.local/state/omarchy/current/`, which Omarchy replaces on every theme
   change.
2. It resolves the theme's colors with `omarchy-theme-color --all`, the same resolver Omarchy's
   own app templates use, and builds a small theme plugin named "Omarchy (Theme Name)" in the
   IDE's plugins directory. That theme plugin holds:
   - a UI theme: the stock Dark or Light new UI theme with its color ramps (Gray, Blue, Green,
     Red, Orange, Yellow, Purple, Teal) mixed from the Omarchy colors,
   - an editor color scheme (syntax, diff, search, console ANSI colors) rendered from
     `src/main/resources/omarchy/editor.icls.tpl`.
3. It loads that theme plugin, selects it, shows a notification, and then unloads the previous
   one. Each version has its own id, so the IDE never falls back to a stock theme in between.

Because the result is a regular installed theme, the IDE remembers it and starts straight
into it.

If you pick another theme in Settings, the plugin leaves it alone until the next Omarchy
theme change.

## Install

Requires a JDK 21 or newer. Build the plugin:

```bash
./gradlew buildPlugin
```

This writes `build/distributions/omarchy-jetbrains-<version>.zip`. Install it with
Settings | Plugins | ⚙ | Install Plugin from Disk, or unpack it straight into an IDE's plugins
directory:

```bash
./gradlew installPlugin -PpluginsDir=~/.local/share/JetBrains/Rider2026.3
```

Restart the IDE once; after that, theme changes apply live.

By default the build downloads IntelliJ IDEA to compile against. To use an IDE you already have
instead, pass its install directory:

```bash
./gradlew buildPlugin -PplatformPath=~/.local/share/JetBrains/Toolbox/apps/rider
```

## Verify

```bash
./gradlew verifyPlugin
```

runs the IntelliJ Plugin Verifier against the IDEs listed in `verifyIdes` in `gradle.properties`
(downloading them). To verify against installed IDEs instead:

```bash
./gradlew verifyPlugin -PverifyIdePaths=<ide dir>,<ide dir>
```

## Compatibility

Verified against Rider and CLion 2026.3 (build 263) and CLion 2026.2 (build 262), and limited
to builds 262 to 263.* until other IDE versions are verified.

The verifier reports internal and experimental API usage, which the build allows:

- Loading the generated theme plugin without a restart, and unloading the previous one, uses
  `DynamicPlugins`, `PluginDescriptorLoader` and `PluginManagerCore.getPlugin`. The platform has
  no public API to load a plugin at runtime.
- Finding the generated theme by id uses `LafManager.getInstalledThemes()`, which is
  experimental. Its stable predecessor is deprecated.

These may change in a future IDE version and need a fix.

The generated theme plugins appear under Settings | Plugins as "Omarchy (...)". They are
replaced on every theme change; there is no need to manage them by hand.

## Troubleshooting

Search the IDE log for `Omarchy`, for example
`~/.cache/JetBrains/Rider2026.3/log/idea.log`.

## License

MIT, see [LICENSE](LICENSE).
