# Senkō UI: Market Extensions

A client-side Fabric mod that gives EconomyCraft's `/eco` menus (shops, auction house, orders, sell, search, admin tools) and the balance sidebar the Senkō UI look. It only changes how things look. Every click still goes to EconomyCraft exactly like the normal chest menu would.

- Version: 0.3.16
- Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Java 25
- Tested with EconomyCraft 1.12.0. English menus only.
- Mod id `senkouimarket`, jar name `senkoui-market-<version>.jar`

## The design spec
Duet's HTML mockups are the rulebook: every screen should match them exactly. They live in the project files under `economycraft-skin/mockups/` (`s/` = Senkō versions, `e/` = the original EconomyCraft screens).

## Where things are
- `src/main/java/com/senko/uimarket/` the mod code. `skin/` holds one file per screen type.
- `src/main/resources/assets/senkouimarket/` textures and fonts (IBM Plex Mono, OFL licensed, plus the 両 glyph).
- `tools/make_textures.py` redraws the background textures (Python + Pillow).

## Building it
Needs JDK 25. From this folder run `./gradlew build` (Windows: `gradlew.bat build`). The jar shows up in `build/libs/`. Use the one without `-sources` in the name.
