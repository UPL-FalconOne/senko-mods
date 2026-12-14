scoreboard players operation @s dc.burst += @s dc.delta
execute unless score @s dc.burst matches 64.. run return 0
scoreboard players set @s dc.burst 0
effect give @s minecraft:haste 10 1
playsound minecraft:block.beacon.power_select player @s ~ ~ ~ 0.6 1.8
title @s actionbar {"text":"OVERCLOCK // Haste II","color":"aqua"}
