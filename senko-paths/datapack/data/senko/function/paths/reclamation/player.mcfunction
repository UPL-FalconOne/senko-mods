scoreboard players set @s sp.tmp 0
scoreboard players operation @s sp.tmp += @s sp.l.oak_log
scoreboard players operation @s sp.tmp += @s sp.l.spruce_log
scoreboard players operation @s sp.tmp += @s sp.l.birch_log
scoreboard players operation @s sp.tmp += @s sp.l.jungle_log
scoreboard players operation @s sp.tmp += @s sp.l.acacia_log
scoreboard players operation @s sp.tmp += @s sp.l.dark_oak_log
scoreboard players operation @s sp.tmp += @s sp.l.mangrove_log
scoreboard players operation @s sp.tmp += @s sp.l.cherry_log
scoreboard players operation @s sp.tmp += @s sp.l.pale_oak_log
scoreboard players operation @s sp.tmp += @s sp.l.crimson_stem
scoreboard players operation @s sp.tmp += @s sp.l.warped_stem
execute if score @s sp.tmp matches 1.. run function senko:paths/reclamation/logs
execute if entity @s[tag=senko.skyhook] if predicate senko:paths/sneak_air run function senko:paths/reclamation/skyhook
