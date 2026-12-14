# 4 XP per log, max 400 logs an hour
scoreboard players operation @s sp.allow = #400 sp.tmp
scoreboard players operation @s sp.allow -= @s sp.cap_logs
scoreboard players operation @s sp.allow < @s sp.tmp
execute if score @s sp.allow matches 1.. run function senko:paths/reclamation/give_xp
execute if entity @s[tag=senko.felling] run function senko:paths/reclamation/felling
