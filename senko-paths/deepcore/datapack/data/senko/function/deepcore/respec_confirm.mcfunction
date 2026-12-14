execute store result score @s dc.emeralds run clear @s minecraft:emerald 0
execute if score @s dc.emeralds matches ..15 run return run tellraw @s ["",{"text":"[Zaibatsu Trainer] ","color":"aqua"},{"text":"You need 16 emeralds for a respec.","color":"red"}]
clear @s minecraft:emerald 16
puffish_skills skills reset @s puffish_skills:miner
tellraw @s ["",{"text":"[Zaibatsu Trainer] ","color":"aqua"},{"text":"Deepcore talents wiped. All points refunded.","color":"green"}]
playsound minecraft:block.respawn_anchor.deplete player @s ~ ~ ~ 0.7 1.2
