# Omarchy Theme Sync for JetBrains IDEs

[![JetBrains Marketplace](https://img.shields.io/jetbrains/plugin/v/37237?label=JetBrains%20Marketplace)](https://plugins.jetbrains.com/plugin/37237)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/37237)](https://plugins.jetbrains.com/plugin/37237)

A JetBrains IDE plugin that follows your [Omarchy](https://omarchy.org/) theme. It adds two
themes, Omarchy Dark and Omarchy Light. Pick one in Settings | Appearance & Behavior |
Appearance, and from then on, whenever you run `omarchy theme set`, the IDE's UI colors and
editor color scheme follow, without a restart.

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
   change, and resolves the theme's colors with `omarchy-theme-color --all`, the same resolver
   Omarchy's own app templates use.
2. The two themes it ships are the stock new UI Dark and Light with Light Header themes with a
   base palette of color ramps (Gray, Blue, Green, Red, Orange, Yellow, Purple, Teal) in which
   every color is unique. While one of them is the IDE theme, every UI color built from a ramp
   step is replaced with the same step mixed from the Omarchy colors. This happens each time the
   IDE installs its UI colors, so it survives theme reloads and setting changes.
3. The editor colors (syntax, diff, search, console ANSI colors) come from
   `src/main/resources/omarchy/editor.icls.tpl`. The plugin writes them into a regular editor
   color scheme, "Omarchy Dark" or "Omarchy Light", and makes it the active one.
4. When the Omarchy theme switches between dark and light, the plugin switches the IDE between
   Omarchy Dark and Omarchy Light, and makes that the IDE's preferred dark or light theme, so
   "Sync with OS" agrees.

If you pick a theme that is not an Omarchy one, the plugin leaves it alone until the next Omarchy
theme change.

## Install

Install it from the [JetBrains Marketplace](https://plugins.jetbrains.com/plugin/37237): in the
IDE, open Settings | Plugins | Marketplace and search for "Omarchy Theme Sync".

### From source

Every push to `main` is built by GitHub Actions; the plugin zip is attached to the run as an
artifact. Each version tag (`0.5.1` and so on) also gets a GitHub release with the zip. To build
locally instead, you need a JDK 21 or newer:

```bash
./gradlew buildPlugin
```

This writes `build/distributions/omarchy-jetbrains-<version>.zip`. Install it with
Settings | Plugins | ⚙ | Install Plugin from Disk, or unpack it straight into an IDE's plugins
directory:

```bash
./gradlew installPlugin -PpluginsDir=~/.local/share/JetBrains/Rider2026.3
```

Restart the IDE, then pick Omarchy Dark or Omarchy Light in Settings | Appearance & Behavior |
Appearance. After that, theme changes apply live.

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

The plugin only uses public IntelliJ Platform API. The verifier reports one experimental API:
finding a theme by id uses `LafManager.getInstalledThemes()`, whose stable predecessor is
deprecated. It may change in a future IDE version and need a fix.

## Troubleshooting

Search the IDE log for `Omarchy`, for example
`~/.cache/JetBrains/Rider2026.3/log/idea.log`.

## License

MIT, see [LICENSE](LICENSE).
