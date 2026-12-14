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
puffish_skills experience add @s puffish_skills:tidewalker 10
