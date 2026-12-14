execute store result score @s sp.em run clear @s minecraft:emerald 0
execute if score @s sp.em matches ..15 run return run tellraw @s ["",{"text":"[Zaibatsu Trainer] ","color":"aqua"},{"text": "You need 16 emeralds for a respec.", "color": "red"}]
clear @s minecraft:emerald 16
execute if score @s senko.path matches 1 run puffish_skills skills reset @s puffish_skills:miner
execute if score @s senko.path matches 2 run puffish_skills skills reset @s puffish_skills:ronin
execute if score @s senko.path matches 3 run puffish_skills skills reset @s puffish_skills:tidewalker
execute if score @s senko.path matches 4 run puffish_skills skills reset @s puffish_skills:greenline
execute if score @s senko.path matches 5 run puffish_skills skills reset @s puffish_skills:reclamation
tellraw @s ["",{"text":"[Zaibatsu Trainer] ","color":"aqua"},{"text": "Talents wiped. All points refunded.", "color": "green"}]
playsound minecraft:block.respawn_anchor.deplete player @s ~ ~ ~ 0.7 1.2
