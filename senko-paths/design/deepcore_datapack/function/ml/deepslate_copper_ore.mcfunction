scoreboard players set @s dc.m.deepslate_copper_ore 0
execute if items entity @s weapon.mainhand *[minecraft:enchantments~[{enchantments:"minecraft:silk_touch"}]] run return 0
execute store result score @s dc.roll run random value 1..100
execute unless score @s dc.roll matches ..15 run return 0
give @s minecraft:raw_copper 2
title @s actionbar {"text":"Motherlode // +2 raw copper","color":"gold"}
