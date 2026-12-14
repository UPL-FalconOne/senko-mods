# Senkō Paths

Five talent trees for Pufferfish's Skills, plus a datapack that has every player pick ONE path. Needs Pufferfish's Skills 0.19.2 and Puffish Attributes 0.8.4 on Minecraft 26.3. All five trees, Deepcore included, are built by the same script and run from one datapack.

| Path | Category id | Specs | Black Protocols |
|---|---|---|---|
| Deepcore | `miner` | Tunnel Rat / Excavator / Prospector | Bedrock Plating / Blackout Drive / Motherlode Protocol |
| Ronin | `ronin` | Bulwark / Edge / Ghost | Iron Wall / Kill Switch / Wraith Protocol |
| Tidewalker | `tidewalker` | Dockhand / Diver / Angler | Crane Arm / Riptide Engine / Black Tide Haul |
| Greenline | `greenline` | Cook / Grower / Rancher | Full Course / Bloom Protocol / Pack Leader |
| Reclamation | `reclamation` | Rigger / Timber / Salvager | Skyhook / Felling Protocol / Scrap Engine |

Every tree uses the Deepcore format: 65 levels (1 point each), 111 ranks so nobody maxes a tree, 11 rows gated 5 points apart, full ranks of the parent required, WotLK-style tooltips, and one Black Protocol per player.

## Install
- `tree/*` goes in `config/puffish_skills/categories/`, and `tree/config.json` replaces `config/puffish_skills/config.json` (it lists all five categories).
- Zip `datapack/` (pack.mcmeta + data at the root) into the world's `datapacks/` folder as `Senko_Paths.zip`. It's the only Senkō datapack you need. Delete the old `Senko_Deepcore.zip` if a world still has it, so you don't have two copies running.

## Player commands
- `/trigger senko_path` opens the path list. Picking asks for a confirm, then locks every other tree. Switching later costs 64 emeralds and wipes the old path (level, points, talents).
- `/trigger senko_respec` wipes talents in your current path for 16 emeralds (level stays).

## XP sources
- Deepcore: mining stone and ores (Puffish), no XP with Silk Touch.
- Ronin: hostile kills only (Puffish). Passive mobs and players give nothing; max 10 kills per chunk per 5 minutes.
- Tidewalker: 10 XP per fishing catch (max 150 catches an hour, nothing if your view hasn't moved since the last catch), 5 XP per 50 blocks swum (max 600 XP an hour), drowned and guardian kills.
- Greenline: fully grown crops only (melons, pumpkins, cane, cactus and bamboo left out), eating (6 XP per food item, chorus fruit excluded), 12 XP per breed (max 60 an hour).
- Reclamation: 4 XP per log (max 400 logs an hour).
- Hourly caps reset every 72,000 ticks.

## Rebuild
```
python3 design/build_path.py design/deepcore.py tree/miner   # Deepcore's category id stays "miner"
python3 design/build_path.py design/ronin.py tree/ronin     # same for tidewalker, greenline, reclamation
python3 design/gen_datapack.py datapack
```
`docs/<path>_audit.txt` lists every stat's total if someone could take the whole tree. Use it when balancing.

Deepcore's abilities (Blackout Drive, Motherlode, Bedrock Plating, Ghost Luck finds) are hand-written functions in `design/deepcore_datapack/`. `gen_datapack.py` copies them into the datapack under `senko:paths/deepcore/`. `docs/deepcore_talents.md` and `docs/deepcore_tree.png` are the talent list and tree picture.
