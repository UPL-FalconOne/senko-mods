# Senkō UI: Overlay

Your whole HUD, rebuilt in Senkō neon.

- Unit frames for you and whatever you're looking at, with health, armor, hunger, XP and buffs
- Target frames that change color for mini-bosses and bosses
- Two-row hotbar with smooth animations
- Durability panel for your armor and held items, with break warnings
- Day counter and a one-line info bar (coords, compass, biome, FPS)
- Look-at tab that tells you what block or mob you're pointing at
- Restyled chat and a frame for Xaero's Minimap
- A retro boot-up animation when you join
- Press **F7** to drag, resize or reset anything

## Requirements
- Minecraft 26.3 (Overlay 1.11.x) or 26.4 (Overlay 2.0.x)
- Fabric Loader 0.20.1+ and Fabric API
- Optional: Xaero's Minimap, for the framed minimap
- Client-side only

## Install
Drop the jar in your `mods` folder with Fabric API. That's it.

## For developers
| Branch | Overlay version | Minecraft |
| --- | --- | --- |
| `26.3` | 1.11.2 | 26.3 |
| `26.4` | 2.0.2+26.4 | 26.4 |
| `main` | same as `26.3` for now | 26.3 |

The two versions are the same mod with about 40 lines changed for 26.4's renamed Minecraft code. Fix something in one, then copy the fix to the other.

Git history goes back to 1.0.0.

- Fabric Loader 0.20.1, Java 25. Fabric API 0.168.0+26.3 (main) or 0.169.3+26.4 (port).
- In-game title: `ZAIBATSU-OS // HUD.SYS-<version>+<mc>` on the boot screen and edit screen.
- Mod id `senkoui` (kept from before the rename), jar `senkoui-<version>.jar`. License: All Rights Reserved (fonts are OFL, see `fonts-licenses/`).
- Optional Xaero's Minimap support compiles against jars in `libs/`, which stay off GitHub. Put `xaerominimap-fabric-26.3-26.6.3.jar` there before building, plus `xaerolib-fabric-26.3-1.8.11.jar`, which sits inside the minimap jar under `META-INF/jars/`.

### Building
From this folder run `gradlew.bat build` on Windows (`./gradlew build` elsewhere). The jar lands in `build/libs/`.

`gradle.properties` points Gradle at the CurseForge launcher's bundled Java on the main dev PC. On any other machine, delete that `org.gradle.java.installations.paths` line or point it at a local JDK 25.
