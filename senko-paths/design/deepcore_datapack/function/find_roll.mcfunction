# 2 per 1000 per block, +2 per Black Market Contacts rank
scoreboard players set @s dc.chance 2
execute if entity @s[tag=senko.black_market1] run scoreboard players add @s dc.chance 2
execute if entity @s[tag=senko.black_market2] run scoreboard players add @s dc.chance 2
scoreboard players operation @s dc.chance *= @s dc.delta
execute store result score @s dc.roll run random value 1..1000
execute if score @s dc.roll <= @s dc.chance run function senko:paths/deepcore/find
