# Senkō UI

The Senkō HUD mod: unit frames (player + target, with the locator bar and item name popup), hot bars with animations, durability counter, day counter, the one-line info panel with the look-at tab, the Senkō chat, the Xaero minimap frame and the edit screen (F7) for moving everything around.

| Line | Version | Minecraft | Where it lives |
| --- | --- | --- | --- |
| Main | 1.11.1 | 26.3 | this folder on `main` |
| Port | 2.0.1+26.4 | 26.4 | the `senko-ui-26.4` branch |

The two lines are the same mod with about 40 lines changed for 26.4's renamed Minecraft code. Think of them as the same blueprint in two editions: fix something on one, then copy the fix to the other.

The full history from your PC's Documents\SenkoHUD folder came along, so every version from 1.0.0 onward is in the log.

- Fabric Loader 0.20.1, Java 25. Fabric API 0.168.0+26.3 (main) or 0.169.3+26.4 (port).
- Mod id `senkoui`, jar `senkoui-<version>.jar`. License: All Rights Reserved (fonts are OFL, see `fonts-licenses/`).
- Optional Xaero's Minimap support compiles against jars in `libs/`, which stay off GitHub. Put `xaerolib-fabric-26.3-1.8.11.jar` and `xaerominimap-fabric-26.3-26.6.3.jar` there before building.

## Building it
From this folder run `gradlew.bat build` on Windows (`./gradlew build` elsewhere). The jar lands in `build/libs/`.

`gradle.properties` points Gradle at the Java that ships with the CurseForge launcher on Talon's PC. On any other machine, delete that `org.gradle.java.installations.paths` line or point it at a local JDK 25.
