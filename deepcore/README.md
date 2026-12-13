# Deepcore

The mining talent tree for Pufferfish's Skills, done WotLK-talent style: 3 specs (Tunnel Rat, Excavator, Prospector), 11 tiers, 111 ranks, and a 65 level cap so nobody can max the whole tree. The top picks are the Black Protocols, and you only get one.

Needs Pufferfish's Skills 0.19.2 and Puffish Attributes 0.8.4 on Minecraft 26.3.

## What's in here
- `design/design.py` the single source of truth. Every talent's name, stats, lore and position lives in this one file.
- `design/build.py` turns `design.py` into the tree files. Run `python3 design/build.py tree/miner` from this folder.
- `tree/` exactly what goes into the game: `config.json` goes to `config/puffish_skills/`, and the `miner/` folder goes to `config/puffish_skills/categories/miner/`.
- `datapack/` the Senko_Deepcore datapack (Black Protocol abilities, Ghost Luck finds, the respec trainer). Zip the contents of this folder (pack.mcmeta at the top) and drop it in the world's `datapacks` folder.
- `docs/` the talent list and the tree picture.

## Things to know
- `build.py` makes `skills.json`, `definitions.json` and `connections.json`. `category.json` and `experience.json` are hand-edited, so change them directly.
- `config.json` must list every tree folder under `"categories"` or nothing loads.
- The XP curve and the Silk Touch rule (no XP with Silk Touch) live in `experience.json`.
- Respec is `/trigger deepcore_respec` (16 emeralds).
