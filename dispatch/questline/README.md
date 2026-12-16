# Senkō questline (Theseus)

The 105-quest Senkō Bay questline that Dispatch is built around. Server side: it runs on Theseus Quests, Easy NPC and EconomyCraft.

| Folder | What it is | Where it goes |
| --- | --- | --- |
| `config/theseus/` | Every quest file, plus `groups.txt` and `group_settings.json` | The instance's `config/theseus/` |
| `datapack/` | Senko_Quests bridge datapack (NPC talk tracking, Ryō payouts, Epic rewards) | Zip `pack.mcmeta` + `data/` into the world's `datapacks/` as `Senko_Quests.zip` |
| `npc-presets/` | Easy NPC presets for the seven quest givers and two Path trainers, plus the script that makes them | `config/easy_npc/preset/villager/` |
| `tools/` | `spec.py` (all quest content) and `gen.py` (rebuilds `config/` and the datapack) | Not installed |

## Rebuilding

From this folder:

```
python3 -I tools/gen.py <outdir> tools/base <Senko_Zaibatsu_Commands txt>
```

`tools/base` is the Act 1 starting point the generator builds on. The commands file is the `/give` list for the Senkō item set (not in the repo).

Talking to an NPC sets `senko.talk` to the number in `tools/talk_numbers.json`. Imported presets need `ActionPermissionLevel:2`, which the generated presets already carry.
