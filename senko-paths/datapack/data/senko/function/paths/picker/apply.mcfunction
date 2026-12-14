puffish_skills category lock @s puffish_skills:miner
puffish_skills category lock @s puffish_skills:ronin
puffish_skills category lock @s puffish_skills:tidewalker
puffish_skills category lock @s puffish_skills:greenline
puffish_skills category lock @s puffish_skills:reclamation
execute if score @s senko.path matches 1 run puffish_skills category unlock @s puffish_skills:miner
execute if score @s senko.path matches 1 run tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "You're registered as ", "color": "gray"},{"text": "Deepcore", "color": "gold", "bold": true},{"text": ". Open your skills screen to spend points.", "color": "gray"}]
execute if score @s senko.path matches 2 run puffish_skills category unlock @s puffish_skills:ronin
execute if score @s senko.path matches 2 run tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "You're registered as ", "color": "gray"},{"text": "Ronin", "color": "red", "bold": true},{"text": ". Open your skills screen to spend points.", "color": "gray"}]
execute if score @s senko.path matches 3 run puffish_skills category unlock @s puffish_skills:tidewalker
execute if score @s senko.path matches 3 run tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "You're registered as ", "color": "gray"},{"text": "Tidewalker", "color": "aqua", "bold": true},{"text": ". Open your skills screen to spend points.", "color": "gray"}]
execute if score @s senko.path matches 4 run puffish_skills category unlock @s puffish_skills:greenline
execute if score @s senko.path matches 4 run tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "You're registered as ", "color": "gray"},{"text": "Greenline", "color": "green", "bold": true},{"text": ". Open your skills screen to spend points.", "color": "gray"}]
execute if score @s senko.path matches 5 run puffish_skills category unlock @s puffish_skills:reclamation
execute if score @s senko.path matches 5 run tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "You're registered as ", "color": "gray"},{"text": "Reclamation", "color": "yellow", "bold": true},{"text": ". Open your skills screen to spend points.", "color": "gray"}]
