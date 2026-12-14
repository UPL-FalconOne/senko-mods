scoreboard players set @s dc.chance 0
execute if entity @s[tag=senko.lucky_strike1] run scoreboard players add @s dc.chance 5
execute if entity @s[tag=senko.lucky_strike2] run scoreboard players add @s dc.chance 5
execute store result score @s dc.roll run random value 1..100
execute if score @s dc.roll <= @s dc.chance run return run function senko:paths/deepcore/find_rare
loot give @s loot senko:paths/deepcore/find_common
playsound minecraft:entity.experience_orb.pickup player @s ~ ~ ~ 0.5 0.7
title @s actionbar {"text":"Find recovered","color":"gold"}
