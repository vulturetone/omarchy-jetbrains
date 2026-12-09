# Omarchy Theme Sync for JetBrains IDEs

A JetBrains IDE plugin that follows your [Omarchy](https://omarchy.org/) theme. Whenever you
run `omarchy theme set`, the IDE switches to a matching UI theme and editor color scheme,
without a restart.

## How it works

1. Two Omarchy templates (`templates/`) render on every theme change into
   `~/.local/state/omarchy/current/theme/`:
   - `jetbrains-palette.json`: the color ramps of the new UI (Gray, Blue, Green, Red, Orange,
     Yellow, Purple, Teal), mixed from the theme's `colors.toml`.
   - `jetbrains.icls`: the editor color scheme (syntax, diff, search, console ANSI colors).
2. The plugin watches that directory. On a change it builds a small theme plugin named
   "Omarchy (Theme Name)" in the IDE's plugins directory. The theme plugin holds the UI theme
   (the stock Dark or Light new UI theme with the Omarchy ramps) and its bundled editor scheme.
3. It loads that theme plugin, selects it, shows a notification, and then unloads the previous
   one. Each version has its own id, so the IDE never falls back to a stock theme in between.

Because the result is a regular installed theme, the IDE remembers it and starts straight
into it.

If you pick another theme in Settings, the plugin leaves it alone until the next Omarchy
theme change.

## Install

Copy the templates where Omarchy looks for user templates, then re-apply the current theme so
they render:

```bash
cp templates/*.tpl ~/.config/omarchy/themed/
omarchy theme set "$(omarchy theme current)"
```

Build against an installed IDE and install into that IDE's plugins directory:

```bash
./build.sh <ide-install-dir> <ide-plugins-dir>

# Rider installed by Toolbox
./build.sh ~/.local/share/JetBrains/Toolbox/apps/rider ~/.local/share/JetBrains/Rider2026.3
```

Requires a JDK (21 or newer). Restart the IDE once; after that, theme changes apply live.

## Compatibility

Built and tested against Rider 2026.3 (build 263). The plugin uses internal IntelliJ Platform
APIs (dynamic plugin loading, `LafManager`), so a future IDE version may need a rebuild or a fix.

The generated theme plugins appear under Settings | Plugins as "Omarchy (...)". They are
replaced on every theme change; there is no need to manage them by hand.

## Troubleshooting

Search the IDE log for `Omarchy`, for example
`~/.cache/JetBrains/Rider2026.3/log/idea.log`.

## License

MIT, see [LICENSE](LICENSE).
