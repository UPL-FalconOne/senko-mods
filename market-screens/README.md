# Senkō UI: Market Screens

EconomyCraft's menus, redrawn as Senkō Bay terminals. Shops, the auction house, orders, selling, search and the admin tools all get the Senkō look, plus a balance sidebar from the Bank of Senkō Bay.

It only changes how things look. Every click still goes to EconomyCraft the same way it always did, so it's safe to add or remove at any time.

## Requirements
- Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API
- EconomyCraft 1.12.0 (English menus)
- Client-side only

## Install
Drop the jar in your `mods` folder next to EconomyCraft and Fabric API.

## For developers
- Version 0.3.17. Mod id `senkouimarket`, jar `senkoui-market-<version>.jar`. Formerly Market Extensions.
- Title: `ZAIBATSU-OS // MARKETS.SYS-<version>+<mc>` (`Skin.SYS`).

### The design spec
Duet's HTML mockups are the rulebook: every screen should match them exactly. They live in the project files under `economycraft-skin/mockups/` (`s/` = Senkō versions, `e/` = the original EconomyCraft screens).

### Where things are
- `src/main/java/com/senko/uimarket/` the mod code. `skin/` holds one file per screen type.
- `src/main/resources/assets/senkouimarket/` textures and fonts (IBM Plex Mono, OFL licensed, plus the 両 glyph).
- `tools/make_textures.py` redraws the background textures (Python + Pillow).

### Building it
Needs JDK 25. From this folder run `./gradlew build` (Windows: `gradlew.bat build`). The jar shows up in `build/libs/`. Use the one without `-sources` in the name.
