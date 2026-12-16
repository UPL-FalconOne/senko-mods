# Generates the Senko Paths datapack (path picker, respec, Black Protocol abilities, capped XP).
# Usage: python3 gen_datapack.py <outdir>
import json, os, sys
OUT = sys.argv[1]; NS = os.path.join(OUT, 'data', 'senko')
def w(rel, text):
    p = os.path.join(OUT, rel); os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, 'w', encoding='utf-8').write(text.strip()+'\n')
def fn(name, text): w(f'data/senko/function/paths/{name}.mcfunction', text)
def js(rel, obj): w(rel, json.dumps(obj, indent=2, ensure_ascii=False))
PATHS = [(1,'miner','Deepcore','Mining. Speed, survival underground, or loot.','gold'),
         (2,'ronin','Ronin','Combat. Melee, ranged and stealth, or tank.','red'),
         (3,'tidewalker','Tidewalker','The sea. Diving, fishing, or harbor work.','aqua'),
         (4,'greenline','Greenline','Food. Crops, animals, or cooking.','green'),
         (5,'reclamation','Reclamation','Building. Lumber, salvage, or working at height.','yellow')]
TAGS = {1:['senko.blackout_drive','senko.motherlode','senko.bedrock_plating','senko.ghost_luck','senko.black_market1','senko.black_market2','senko.lucky_strike1','senko.lucky_strike2'], 2:['senko.kill_switch','senko.wraith','senko.iron_wall'], 3:['senko.riptide_engine','senko.black_tide','senko.crane_arm'],
        4:['senko.bloom','senko.full_course'], 5:['senko.felling','senko.skyhook']}
LOGS = ['oak_log','spruce_log','birch_log','jungle_log','acacia_log','dark_oak_log','mangrove_log','cherry_log','pale_oak_log','crimson_stem','warped_stem']
REG = '{"text":"[Zaibatsu Registrar] ","color":"aqua"}'
TRN = '{"text":"[Zaibatsu Trainer] ","color":"aqua"}'
def say(who, *parts): return 'tellraw @s ["",' + who + ',' + ','.join(parts) + ']'
def t(text, color='gray', **k):
    d = {"text":text, "color":color}; d.update(k); return json.dumps(d, ensure_ascii=False)
def btn(text, cmd, hover, color='gold'):
    return json.dumps({"text":text,"color":color,"bold":True,"click_event":{"action":"run_command","command":cmd},
                       "hover_event":{"action":"show_text","value":hover}}, ensure_ascii=False)

import shutil
HERE = os.path.dirname(os.path.abspath(__file__))
for kind in ('function', 'loot_table'):
    src = os.path.join(HERE, 'deepcore_datapack', kind)
    for root, _, files in os.walk(src):
        for f in files:
            rel = os.path.relpath(os.path.join(root, f), src)
            text = open(os.path.join(root, f), encoding='utf-8').read()
            w(f'data/senko/{kind}/paths/deepcore/{rel}', text)

VERSION = open(os.path.join(HERE, '..', 'VERSION'), encoding='utf-8').read().strip()
js('pack.mcmeta', {"pack":{"description":f"Senko Paths {VERSION}: all five paths, path picker, respec, Black Protocols, capped XP","min_format":121,"max_format":121}})
shutil.copy(os.path.join(HERE, '..', 'LICENSE.txt'), os.path.join(OUT, 'LICENSE.txt'))
js('data/minecraft/tags/function/load.json', {"values":["senko:paths/load"]})
js('data/minecraft/tags/function/tick.json', {"values":["senko:paths/tick"]})

# ---------- core ----------
objs = ['senko.path dummy','senko_path trigger','senko_respec trigger','sp.tmp dummy','sp.em dummy','sp.clock dummy',
        'sp.crouch minecraft.custom:minecraft.crouch_one_cm','sp.dealt minecraft.custom:minecraft.damage_dealt','sp.still dummy',
        'sp.hp dummy','sp.maxhp dummy','sp.iw_cd dummy',
        'sp.swim minecraft.custom:minecraft.swim_one_cm','sp.uwalk minecraft.custom:minecraft.walk_under_water_one_cm',
        'sp.swimacc dummy','sp.cap_swim dummy','sp.cap_fish dummy','sp.yaw dummy','sp.pitch dummy','sp.lyaw dummy','sp.lpitch dummy','sp.fall dummy',
        'sp.bonemeal minecraft.used:minecraft.bone_meal','sp.bred minecraft.custom:minecraft.animals_bred','sp.cap_bred dummy',
        'sp.logs dummy','sp.felled dummy','sp.cap_logs dummy','sp.allow dummy']
objs += [f'sp.l.{l} minecraft.mined:minecraft.{l}' for l in LOGS]
fn('load', "\n".join(f'scoreboard objectives add {o}' for o in objs) + """
scoreboard players set #10 sp.tmp 10
scoreboard players set #4 sp.tmp 4
scoreboard players set #400 sp.tmp 400
function senko:paths/deepcore/load""")
fn('tick', """
scoreboard players add #clock sp.clock 1
execute if score #clock sp.clock matches 72000.. run function senko:paths/hourly_reset
scoreboard players operation #m10 sp.tmp = #clock sp.clock
scoreboard players operation #m10 sp.tmp %= #10 sp.tmp
execute as @a at @s run function senko:paths/player""")
fn('hourly_reset', """
# XP caps are per real hour (72000 ticks)
scoreboard players set #clock sp.clock 0
scoreboard players reset * sp.cap_fish
scoreboard players reset * sp.cap_swim
scoreboard players reset * sp.cap_bred
scoreboard players reset * sp.cap_logs""")
fn('player', """
execute unless score @s senko.path = @s senko.path run function senko:paths/first_join
scoreboard players enable @s senko_path
scoreboard players enable @s senko_respec
execute if score @s senko_path matches 1.. run function senko:paths/picker/handle
execute if score @s senko_respec matches 1.. run function senko:paths/respec/handle
function senko:paths/deepcore/player
execute if score @s senko.path matches 2 run function senko:paths/ronin/player
execute if score @s senko.path matches 3 run function senko:paths/tidewalker/player
execute if score @s senko.path matches 4 run function senko:paths/greenline/player
execute if score @s senko.path matches 5 run function senko:paths/reclamation/player
execute if entity @s[tag=sp.crane_on,tag=!senko.crane_arm] run function senko:paths/tidewalker/crane_off
""" + "\n".join(f'scoreboard players set @s {o.split()[0]} 0' for o in objs if ' minecraft.' in o))
fn('first_join', """
scoreboard players set @s senko.path 0
""" + say(REG, t("Welcome to Senkō Bay. Pick your path: ",'gray'), btn("[Choose a path]","/trigger senko_path","Open the path list")))

# ---------- picker ----------
fn('picker/handle', """
execute if score @s senko_path matches 1..10 run function senko:paths/picker/menu
execute if score @s senko_path matches 11..15 run function senko:paths/picker/choose_prompt
execute if score @s senko_path matches 41..45 run function senko:paths/picker/choose
execute if score @s senko_path matches 21..25 run function senko:paths/picker/switch_prompt
execute if score @s senko_path matches 31..35 run function senko:paths/picker/switch_confirm
scoreboard players set @s senko_path 0""")
menu = ["execute if score @s senko.path matches 1.. run return run function senko:paths/picker/menu_switch",
        say(REG, t("Pick ONE path. It's yours for the whole playthrough. Switching later costs 64 emeralds and wipes the old path.",'gray'))]
for n, cid, name, desc, col in PATHS:
    menu.append('tellraw @s ["  ",' + btn(f"[{name}]", f"/trigger senko_path set {10+n}", f"Choose {name}: {desc}", col) + ',' + t("  "+desc) + ']')
fn('picker/menu', "\n".join(menu))
ms = []
for n, cid, name, desc, col in PATHS:
    ms.append(f'execute if score @s senko.path matches {n} run ' + say(REG, t("Your path: ",'gray'), t(name, col, bold=True), t(". Switching costs 64 emeralds and wipes all progress in it.",'gray')))
for n, cid, name, desc, col in PATHS:
    ms.append(f'execute unless score @s senko.path matches {n} run tellraw @s ["  ",' + btn(f"[Switch to {name}]", f"/trigger senko_path set {20+n}", f"{desc}", col) + ']')
fn('picker/menu_switch', "\n".join(ms))
cp = ["execute if score @s senko.path matches 1.. run return run function senko:paths/picker/menu_switch"]
for n, cid, name, desc, col in PATHS:
    cp.append(f'execute if score @s senko_path matches {10+n} run ' + say(REG, t("Register as ",'gray'), t(name, col, bold=True), t("? This is your path for the playthrough.  ",'gray'), btn(f"[Confirm {name}]", f"/trigger senko_path set {40+n}", f"Lock in {name}")))
fn('picker/choose_prompt', "\n".join(cp))
fn('picker/choose', """
execute if score @s senko.path matches 1.. run return run function senko:paths/picker/menu_switch
scoreboard players operation @s senko.path = @s senko_path
scoreboard players remove @s senko.path 40
function senko:paths/picker/apply
playsound minecraft:block.beacon.activate player @s ~ ~ ~ 0.6 1.4""")
ap = [f'puffish_skills category lock @s puffish_skills:{cid}' for n, cid, *_ in PATHS]
for n, cid, name, desc, col in PATHS:
    ap.append(f'execute if score @s senko.path matches {n} run puffish_skills category unlock @s puffish_skills:{cid}')
    ap.append(f'execute if score @s senko.path matches {n} run ' + say(REG, t("You're registered as ",'gray'), t(name, col, bold=True), t(". Open your skills screen to spend points.",'gray')))
fn('picker/apply', "\n".join(ap))
sp = ["execute if score @s senko.path matches 0 run return run function senko:paths/picker/menu"]
for n, cid, name, desc, col in PATHS:
    sp.append(f'execute if score @s senko_path matches {20+n} if score @s senko.path matches {n} run return run ' + say(REG, t(f"You're already {name}.",'gray')))
    sp.append(f'execute if score @s senko_path matches {20+n} run ' + say(REG, t(f"Switch to {name}? Your current path is wiped: level, points and talents. Fee: ",'gray'), t("64 emeralds",'green'), t(".  "), btn("[Confirm switch]", f"/trigger senko_path set {30+n}", f"Pay 64 emeralds and become {name}")))
fn('picker/switch_prompt', "\n".join(sp))
sc = ["execute if score @s senko.path matches 0 run return run function senko:paths/picker/menu",
      "scoreboard players operation @s sp.tmp = @s senko_path", "scoreboard players remove @s sp.tmp 30",
      "execute if score @s sp.tmp = @s senko.path run return 0",
      "execute store result score @s sp.em run clear @s minecraft:emerald 0",
      "execute if score @s sp.em matches ..63 run return run " + say(REG, t("You need 64 emeralds to switch paths.",'red')),
      "clear @s minecraft:emerald 64"]
for n, cid, *_ in PATHS:
    sc.append(f'execute if score @s senko.path matches {n} run puffish_skills category erase @s puffish_skills:{cid}')
for n, tags in TAGS.items():
    for tg in tags: sc.append(f'tag @s remove {tg}')
sc += ["scoreboard players operation @s senko.path = @s sp.tmp"]
for n, cid, *_ in PATHS:
    sc.append(f'execute if score @s senko.path matches {n} run puffish_skills category erase @s puffish_skills:{cid}')
sc += ["function senko:paths/picker/apply", "playsound minecraft:block.respawn_anchor.deplete player @s ~ ~ ~ 0.7 1.0"]
fn('picker/switch_confirm', "\n".join(sc))

# ---------- respec (any path) ----------
fn('respec/handle', """
execute if score @s senko.path matches 0 run function senko:paths/picker/menu
execute if score @s senko.path matches 1.. if score @s senko_respec matches 1 run function senko:paths/respec/prompt
execute if score @s senko.path matches 1.. if score @s senko_respec matches 2 run function senko:paths/respec/confirm
scoreboard players set @s senko_respec 0""")
fn('respec/prompt', say(TRN, t("Wipe your talents and refund every point? Your level and path stay. Fee: ",'gray'), t("16 emeralds",'green'), t(".  "), btn("[Confirm]","/trigger senko_respec set 2","Pay 16 emeralds and reset your talents")))
rc = ["execute store result score @s sp.em run clear @s minecraft:emerald 0",
      "execute if score @s sp.em matches ..15 run return run " + say(TRN, t("You need 16 emeralds for a respec.",'red')),
      "clear @s minecraft:emerald 16"]
for n, cid, *_ in PATHS: rc.append(f'execute if score @s senko.path matches {n} run puffish_skills skills reset @s puffish_skills:{cid}')
rc += [say(TRN, t("Talents wiped. All points refunded.",'green')), "playsound minecraft:block.respawn_anchor.deplete player @s ~ ~ ~ 0.7 1.2"]
fn('respec/confirm', "\n".join(rc))

# ---------- shared predicates / tags ----------
js('data/senko/predicate/paths/sneaking.json', {"type":"minecraft:entity_properties","entity":"this","predicate":{"minecraft:flags":{"is_sneaking":True}}})
js('data/senko/predicate/paths/sneak_air.json', {"type":"minecraft:entity_properties","entity":"this","predicate":{"minecraft:flags":{"is_sneaking":True,"is_on_ground":False,"is_fall_flying":False}}})
js('data/senko/predicate/paths/in_water.json', {"type":"minecraft:entity_properties","entity":"this","predicate":{"minecraft:flags":{"is_in_water":True}}})
for c in (20, 50): js(f'data/senko/predicate/paths/chance{c}.json', {"type":"minecraft:random_chance","chance":c/100})
HOSTILE = ['zombie','husk','drowned','zombie_villager','skeleton','stray','bogged','wither_skeleton','creeper','spider','cave_spider',
           'enderman','endermite','silverfish','witch','slime','magma_cube','blaze','ghast','hoglin','zoglin','piglin_brute',
           'zombified_piglin','piglin','phantom','pillager','vindicator','evoker','ravager','vex','illusioner','guardian',
           'elder_guardian','shulker','warden','wither','ender_dragon','breeze','creaking']
js('data/senko/tags/entity_type/hostile.json', {"values":["minecraft:"+h for h in HOSTILE] + [{"id":"minecraft:parched","required":False},{"id":"minecraft:camel_husk","required":False}]})

def adv(name, trigger, cond, func):
    js(f'data/senko/advancement/paths/{name}.json', {"criteria":{"t":{"trigger":trigger,"conditions":cond}},"rewards":{"function":func}})

# ---------- Ronin ----------
fn('ronin/player', """
execute if entity @s[tag=senko.wraith] run function senko:paths/ronin/wraith
execute if entity @s[tag=senko.iron_wall] run function senko:paths/ronin/iron_wall""")
adv('ronin_kill', 'minecraft:player_killed_entity', {"entity":{"type":"minecraft:entity_properties","entity":"this","predicate":{"minecraft:entity_type":"#senko:hostile"}}}, 'senko:paths/ronin/on_kill')
fn('ronin/on_kill', """
advancement revoke @s only senko:paths/ronin_kill
execute unless entity @s[tag=senko.kill_switch] run return 0
effect give @s minecraft:speed 4 0
effect give @s minecraft:regeneration 4 0""")
fn('ronin/wraith', """
# Still + sneaking for 2 s = invisible. Moving, attacking or standing up breaks it within a second.
execute unless predicate senko:paths/sneaking run return run scoreboard players set @s sp.still 0
execute if score @s sp.crouch matches 1.. run return run scoreboard players set @s sp.still 0
execute if score @s sp.dealt matches 1.. run return run scoreboard players set @s sp.still 0
scoreboard players add @s sp.still 1
execute if score @s sp.still matches 40 run title @s actionbar {"text":"WRAITH // cloaked","color":"dark_aqua"}
execute if score @s sp.still matches 40.. run effect give @s minecraft:invisibility 1 0 true""")
fn('ronin/iron_wall', """
execute if score @s sp.iw_cd matches 1.. run return run scoreboard players remove @s sp.iw_cd 1
execute store result score @s sp.hp run data get entity @s Health 10
execute store result score @s sp.maxhp run attribute @s minecraft:max_health get 3
execute unless score @s sp.hp matches 1.. run return 0
execute if score @s sp.hp < @s sp.maxhp run function senko:paths/ronin/iron_wall_fire""")
fn('ronin/iron_wall_fire', """
effect give @s minecraft:absorption 10 1
scoreboard players set @s sp.iw_cd 1200
title @s actionbar {"text":"IRON WALL // plates deployed","color":"gold"}
playsound minecraft:item.armor.equip_netherite player @s ~ ~ ~ 1 0.8""")

# ---------- Tidewalker ----------
fn('tidewalker/player', """
# Swimming XP: 5 XP per 50 blocks swum (or walked underwater), max 600 XP an hour
scoreboard players operation @s sp.swimacc += @s sp.swim
scoreboard players operation @s sp.swimacc += @s sp.uwalk
execute if score @s sp.swimacc matches 5000.. run function senko:paths/tidewalker/swim_xp
execute if score #m10 sp.tmp matches 0 if entity @s[tag=senko.riptide_engine] if predicate senko:paths/in_water run function senko:paths/tidewalker/riptide
execute if entity @s[tag=senko.crane_arm,tag=!sp.crane_on] run function senko:paths/tidewalker/crane_on
execute if entity @s[tag=senko.crane_arm] run function senko:paths/tidewalker/crane_fall""")
fn('tidewalker/swim_xp', """
scoreboard players remove @s sp.swimacc 5000
execute if score @s sp.cap_swim matches 120.. run return 0
scoreboard players add @s sp.cap_swim 1
puffish_skills experience add @s puffish_skills:tidewalker 5""")
fn('tidewalker/riptide', """
effect give @s minecraft:dolphins_grace 2 0
effect give @s minecraft:conduit_power 2 0""")
fn('tidewalker/crane_on', """
attribute @s minecraft:block_interaction_range modifier add senko:crane_arm 1 add_value
tag @s add sp.crane_on""")
fn('tidewalker/crane_off', """
attribute @s minecraft:block_interaction_range modifier remove senko:crane_arm
tag @s remove sp.crane_on""")
fn('tidewalker/crane_fall', """
execute store result score @s sp.fall run data get entity @s fall_distance
execute if score @s sp.fall matches 4.. run effect give @s minecraft:slow_falling 2 0""")
adv('tidewalker_catch', 'minecraft:fishing_rod_hooked', {"item":{"count":{"min":1}}}, 'senko:paths/tidewalker/on_catch')
fn('tidewalker/on_catch', """
advancement revoke @s only senko:paths/tidewalker_catch
execute unless score @s senko.path matches 3 run return 0
# AFK check: no XP (and no Black Tide) if your view hasn't moved since the last catch
execute store result score @s sp.yaw run data get entity @s Rotation[0] 10
execute store result score @s sp.pitch run data get entity @s Rotation[1] 10
scoreboard players set @s sp.allow 1
execute if score @s sp.yaw = @s sp.lyaw if score @s sp.pitch = @s sp.lpitch run scoreboard players set @s sp.allow 0
scoreboard players operation @s sp.lyaw = @s sp.yaw
scoreboard players operation @s sp.lpitch = @s sp.pitch
execute if score @s sp.allow matches 0 run return run title @s actionbar {"text":"Tidewalker: no XP while AFK","color":"gray"}
execute if entity @s[tag=senko.black_tide] if predicate senko:paths/chance20 run function senko:paths/tidewalker/black_tide
# 10 XP per catch, max 150 catches an hour
execute if score @s sp.cap_fish matches 150.. run return 0
scoreboard players add @s sp.cap_fish 1
puffish_skills experience add @s puffish_skills:tidewalker 10""")
fn('tidewalker/black_tide', """
loot give @s loot senko:paths/black_tide
title @s actionbar {"text":"BLACK TIDE // double haul","color":"dark_aqua"}""")
js('data/senko/loot_table/paths/black_tide.json', {"type":"minecraft:generic","pools":[{"rolls":1,"entries":[
    {"type":"minecraft:item","name":"minecraft:cod","weight":60},{"type":"minecraft:item","name":"minecraft:salmon","weight":25},
    {"type":"minecraft:item","name":"minecraft:tropical_fish","weight":2},{"type":"minecraft:item","name":"minecraft:pufferfish","weight":13}]}]})

# ---------- Greenline ----------
fn('greenline/player', """
execute if score @s sp.bonemeal matches 1.. if entity @s[tag=senko.bloom] if predicate senko:paths/chance50 run give @s minecraft:bone_meal 1
# Breeding XP: 12 XP per breed, max 60 breeds an hour
execute if score @s sp.bred matches 1.. run function senko:paths/greenline/bred""")
fn('greenline/bred', """
execute if score @s sp.cap_bred matches 60.. run return 0
scoreboard players add @s sp.cap_bred 1
puffish_skills experience add @s puffish_skills:greenline 12""")
adv('greenline_eat', 'minecraft:consume_item', {}, 'senko:paths/greenline/on_eat')
fn('greenline/on_eat', """
advancement revoke @s only senko:paths/greenline_eat
execute if entity @s[tag=senko.full_course] run effect give @s minecraft:regeneration 5 0""")

# ---------- Reclamation ----------
fn('reclamation/player', "scoreboard players set @s sp.tmp 0\n" + "\n".join(f'scoreboard players operation @s sp.tmp += @s sp.l.{l}' for l in LOGS) + """
execute if score @s sp.tmp matches 1.. run function senko:paths/reclamation/logs
execute if entity @s[tag=senko.skyhook] if predicate senko:paths/sneak_air run function senko:paths/reclamation/skyhook""")
fn('reclamation/logs', """
# 4 XP per log, max 400 logs an hour
scoreboard players operation @s sp.allow = #400 sp.tmp
scoreboard players operation @s sp.allow -= @s sp.cap_logs
scoreboard players operation @s sp.allow < @s sp.tmp
execute if score @s sp.allow matches 1.. run function senko:paths/reclamation/give_xp
execute if entity @s[tag=senko.felling] run function senko:paths/reclamation/felling""")
fn('reclamation/give_xp', """
scoreboard players operation @s sp.cap_logs += @s sp.allow
scoreboard players operation @s sp.allow *= #4 sp.tmp
execute store result storage senko:paths xp int 1 run scoreboard players get @s sp.allow
function senko:paths/reclamation/add_xp with storage senko:paths""")
w('data/senko/function/paths/reclamation/add_xp.mcfunction', "$puffish_skills experience add @s puffish_skills:reclamation $(xp)")
fn('reclamation/felling', """
scoreboard players operation @s sp.felled += @s sp.tmp
execute if score @s sp.felled matches 32.. run function senko:paths/reclamation/felling_fire""")
fn('reclamation/felling_fire', """
scoreboard players remove @s sp.felled 32
effect give @s minecraft:haste 10 1
effect give @s minecraft:speed 10 0
title @s actionbar {"text":"OVERCLOCK // Haste II + Speed I","color":"gold"}""")
fn('reclamation/skyhook', "effect give @s minecraft:slow_falling 1 0")
