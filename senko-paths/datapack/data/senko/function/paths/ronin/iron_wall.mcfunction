execute if score @s sp.iw_cd matches 1.. run return run scoreboard players remove @s sp.iw_cd 1
execute store result score @s sp.hp run data get entity @s Health 10
execute store result score @s sp.maxhp run attribute @s minecraft:max_health get 3
execute unless score @s sp.hp matches 1.. run return 0
execute if score @s sp.hp < @s sp.maxhp run function senko:paths/ronin/iron_wall_fire
