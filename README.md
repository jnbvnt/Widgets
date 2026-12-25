# Widgets

This repository contains one Android app. The app contains many widgets. The repository has three functions:

1. It keeps the source code of the app and of each widget.
2. It builds the app and releases it.
3. It gives the updates to the installed app.

## Widgets in the app

| Widget | Module | Function |
|---|---|---|
| Mes actions | `widgets/stocks` | Shows the gains and losses of the shares |
| Clock | `widgets/clock` | Shows the time and the weather of the day |
| Actus actions | `widgets/stocks` | Shows the news about all the shares, or about the share that you select |

## Contents

| Path | Function |
|---|---|
| `app/` | The app: the list of widgets and the version number |
| `widgets/` | One module for each widget or group of widgets |
| `ui/` | The shared colors, the color picker, the text styles and the icons |
| `updater/` | The library that finds and installs updates |
| `scripts/release.sh` | The script that releases a new version |
| `.github/workflows/` | The automatic checks and releases |
| `docs/` | The procedures |

## Procedures

- [Install and update the app](docs/install.md)
- [Make a new widget](docs/new-widget.md)
- [Release a version](docs/release.md)
- [Obey the data rules](docs/data-rules.md)

## Language of the documentation

Write all the documentation in English. Use ASD-STE100 Simplified Technical English.
