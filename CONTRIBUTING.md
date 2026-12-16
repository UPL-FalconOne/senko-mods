# For developers

Versions, channels and release checklists: see [RELEASING.md](RELEASING.md).

## Layout
| Folder | Mod | Mod id | Jar |
| --- | --- | --- | --- |
| `overlay/` | Senkō UI: Overlay | `senkoui` | `senkoui-<ver>.jar` |
| `market-screens/` | Senkō UI: Market Screens | `senkouimarket` | `senkoui-market-<ver>.jar` |
| `skill-trees/` | Senkō UI: Skill Trees | `senkouiskills` | `senkoui-skills-<ver>.jar` |
| `dispatch/` | Senkō UI: Dispatch (Theseus quest journal, 26.3 only) | `senkouidispatch` | `senkoui-dispatch-<ver>.jar` |
| `senko-paths/` | Senkō Paths: all five trees (Deepcore included) + one datapack | n/a | datapack zip |

Mod ids and CurseForge slugs are from before the rename. Don't change them, or players' configs and installs break.

## Branches
One branch per Minecraft version.

- `26.3`: everything for 26.3.
- `26.4`: the 26.4 versions. Only Overlay is ported so far. The rest are still their 26.3 copies.
- `main`: matches `26.3` until everything is ported, then moves to `26.4`.

Fix a bug on one version branch, then copy the fix to the other.

## Title bar
Every Senkō UI screen shows `ZAIBATSU-OS // MODULE.SYS-<mod version>+<MC version>`, read from mod metadata (never hard-coded). Module words: HUD, MARKETS, PATHS, DISPATCH. Colors: prefix gray, `//` dim, `MODULE.SYS` cyan, version light, `+26.x` dim.

## Building
Every mod needs JDK 25. From the mod's folder run `./gradlew build` (Windows: `gradlew.bat build`). The jar lands in `build/libs/`. Use the one without `-sources`. Each mod's README lists what it needs in `libs/` first.

## Rules
Only source goes in git: code, textures, configs and the scripts that build them. No jars or zips (the root `.gitignore` handles it). Every build starts from this repo and ends with its changes pushed back here.
