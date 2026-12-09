<div align="center">

# NeoCraft UI

A fork of [SIRIUS Ui](https://github.com/AlanHT520/SIRIUS-Ui-Mod) by [AlanHT520](https://github.com/AlanHT520), maintained by NyxJS: a UI overhaul for Minecraft Java Edition with extra client features.

[![Status](https://img.shields.io/badge/Status-Alpha-ff4444?style=flat-square)]()
[![License](https://img.shields.io/badge/License-HaoTianA%20v1.0-blue?style=flat-square)](LICENSE.md)

</div>

---

## What is this?

NeoCraft UI builds on SIRIUS Ui, a UI mod powered by a **JSON-driven widget system** (menus are defined in JSON files, no Java needed). On top of that it adds client features such as a movable HUD with info modules, a themed client settings menu, and an item and recipe browser for inventories and crafting blocks.

## Installation

Requires Fabric Loader, [Fabric API](https://modrinth.com/mod/fabric-api) and Java 25. Builds are available for Minecraft 26.1, 26.2, 26.3 and 26.4.

1. Download the jar for your Minecraft version from the [Releases](https://github.com/arc360alt/NeoCraft-Client/releases) page
2. Put it in your `.minecraft/mods/` folder
3. Launch the game

## Building

```
./gradlew chiseledBuild
```

The jars end up in `versions/<minecraft version>/build/libs/`.

## Credits

- **[AlanHT520](https://github.com/AlanHT520)**, the original author of [SIRIUS Ui](https://github.com/AlanHT520/SIRIUS-Ui-Mod), which this mod is based on. The UI engine, menus and artwork come from his work.
- **NyxJS**, who maintains the NeoCraft UI fork.

The credits are also shown in-game, under **Client Settings → Credits**.

## License

NeoCraft UI is a modified version of SIRIUS Ui, Copyright (c) 2026 AlanHT520, and is distributed under the [HaoTianA License 1.0](LICENSE.md) ([中文](LICENSE_CN.md)). The license allows modified versions to be shared in source or compiled form, as long as the original author's name and copyright are kept.

NeoCraft UI was forked in October 2026 from SIRIUS Ui `0.4.87-Dev.65` ([commit `e2ffc7f`](https://github.com/AlanHT520/SIRIUS-Ui-Mod/tree/e2ffc7f)), when the original project was still released under the HaoTianA License 1.0. Later versions of SIRIUS Ui (0.5.0 and up) are licensed under the GNU GPL v3.0; NeoCraft UI does not include code from those versions.