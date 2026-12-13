execute if score @s senko.path matches 0 run return run function senko:paths/picker/menu
scoreboard players operation @s sp.tmp = @s senko_path
scoreboard players remove @s sp.tmp 30
execute if score @s sp.tmp = @s senko.path run return 0
execute store result score @s sp.em run clear @s minecraft:emerald 0
execute if score @s sp.em matches ..63 run return run tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "You need 64 emeralds to switch paths.", "color": "red"}]
clear @s minecraft:emerald 64
execute if score @s senko.path matches 1 run puffish_skills category erase @s puffish_skills:miner
execute if score @s senko.path matches 2 run puffish_skills category erase @s puffish_skills:ronin
execute if score @s senko.path matches 3 run puffish_skills category erase @s puffish_skills:tidewalker
execute if score @s senko.path matches 4 run puffish_skills category erase @s puffish_skills:greenline
execute if score @s senko.path matches 5 run puffish_skills category erase @s puffish_skills:reclamation
tag @s remove senko.blackout_drive
tag @s remove senko.motherlode
tag @s remove senko.bedrock_plating
tag @s remove senko.ghost_luck
tag @s remove senko.black_market1
tag @s remove senko.black_market2
tag @s remove senko.lucky_strike1
tag @s remove senko.lucky_strike2
tag @s remove senko.kill_switch
tag @s remove senko.wraith
tag @s remove senko.iron_wall
tag @s remove senko.riptide_engine
tag @s remove senko.black_tide
tag @s remove senko.crane_arm
tag @s remove senko.bloom
tag @s remove senko.full_course
tag @s remove senko.felling
tag @s remove senko.skyhook
scoreboard players operation @s senko.path = @s sp.tmp
execute if score @s senko.path matches 1 run puffish_skills category erase @s puffish_skills:miner
execute if score @s senko.path matches 2 run puffish_skills category erase @s puffish_skills:ronin
execute if score @s senko.path matches 3 run puffish_skills category erase @s puffish_skills:tidewalker
execute if score @s senko.path matches 4 run puffish_skills category erase @s puffish_skills:greenline
execute if score @s senko.path matches 5 run puffish_skills category erase @s puffish_skills:reclamation
function senko:paths/picker/apply
playsound minecraft:block.respawn_anchor.deplete player @s ~ ~ ~ 0.7 1.0
