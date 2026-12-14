# Senkō mods

Home base for everything we build for the Senkō Bay SMP and the Senkō modpack. Think of this repo as the master blueprint drawer: the jars you install are copies printed from these blueprints, so the blueprints live here and the prints can always be made again.

| Folder | What it is |
| --- | --- |
| `senko-ui/` | Senkō UI: Overlay, the HUD mod (unit frames, hot bars, durability, day counter, info panel and the rest). |
| `market-extensions/` | Senkō UI: Market Screens (formerly Market Extensions), the Senkō skin for EconomyCraft menus |
| `deepcore/` | Deepcore, the Pufferfish's Skills mining talent tree plus its datapack |
| `senko-paths/` | Ronin, Tidewalker, Greenline and Reclamation trees, plus the one-path picker datapack |

Only source goes in here: code, textures, configs and the scripts that build them. Finished jars and zips stay out on purpose (CurseForge is where the finished files go).

## Branches
Think of branches as shelves in the drawer, one per Minecraft version.

- `26.3` holds everything built for Minecraft 26.3 (what Casa Sagrada runs).
- `26.4` holds the 26.4 versions. Right now only Senkō UI is ported. Market Extensions and Deepcore on this shelf are still their 26.3 copies until they get ported.
- `main` is the shelf people see first. It matches `26.3` today and moves to `26.4` once everything is ported and the server switches over.

Every build from now on starts from this repo and ends with its changes saved back here.
