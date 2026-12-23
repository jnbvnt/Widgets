# Widgets

This repository contains Android widget apps. It has three functions:

1. It keeps the source code of each widget app.
2. It builds each app and releases it.
3. It gives the updates to the installed apps.

## Apps

| App | Folder | Widgets |
|---|---|---|
| Mes actions | `apps/stocks` | Portfolio, Stock news |

## Contents

| Path | Function |
|---|---|
| `apps/` | One folder for each app |
| `updater/` | The shared library that finds and installs updates |
| `gradle/widget-app.gradle` | The shared build settings |
| `scripts/release.sh` | The script that releases the new versions |
| `.github/workflows/` | The automatic checks and releases |
| `docs/` | The procedures |

## Procedures

- [Install and update an app](docs/install.md)
- [Make a new app](docs/new-app.md)
- [Release a version](docs/release.md)
- [Obey the data rules](docs/data-rules.md)

## Language of the documentation

Write all the documentation in English. Use ASD-STE100 Simplified Technical English.
