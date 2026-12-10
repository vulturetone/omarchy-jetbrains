# Omarchy Theme Sync for JetBrains IDEs

A JetBrains IDE plugin that follows your [Omarchy](https://omarchy.org/) theme. Whenever you
run `omarchy theme set`, the IDE switches to a matching UI theme and editor color scheme,
without a restart.

Unofficial: this plugin is not affiliated with the Omarchy project.

## Screenshots

Rider following five Omarchy themes, three dark and two light.

| | |
|---|---|
| Archwave ![Archwave](docs/screenshots/archwave.png) | Tokyo Night ![Tokyo Night](docs/screenshots/tokyo-night.png) |
| Ethereal ![Ethereal](docs/screenshots/ethereal.png) | Catppuccin Latte ![Catppuccin Latte](docs/screenshots/catppuccin-latte.png) |
| Lupine ![Lupine](docs/screenshots/lupine.png) | |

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
3. It loads that theme plugin, selects it and shows a notification. Each version has its own id,
   so the IDE never falls back to a stock theme in between.
4. Themes that were shown during the session stay loaded until the IDE restarts, and are removed
   on the next start. The IDE holds on to a theme it has shown, so unloading one at runtime makes
   it warn that the plugin "didn't unload fully".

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

The generated theme plugins appear under Settings | Plugins as "Omarchy (...)", and the themes
under Settings | Appearance. After switching Omarchy themes, the earlier ones stay listed until
the IDE restarts. There is no need to manage them by hand.

## Publishing to the JetBrains Marketplace

The first upload is manual: sign in at <https://plugins.jetbrains.com>, choose Upload plugin, and
upload `build/distributions/omarchy-jetbrains-<version>.zip` from `./gradlew buildPlugin`.

Later versions can be published from the build, with a token from your Marketplace profile
(My Tokens):

```bash
PUBLISH_TOKEN=<token> ./gradlew publishPlugin
```

Before a release, move the `[Unreleased]` notes in `CHANGELOG.md` under the new version and set
`pluginVersion` in `gradle.properties`; that changelog section becomes the "What's New" text.

## Troubleshooting

Search the IDE log for `Omarchy`, for example
`~/.cache/JetBrains/Rider2026.3/log/idea.log`.

## License

MIT, see [LICENSE](LICENSE).
