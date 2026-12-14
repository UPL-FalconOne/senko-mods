execute if score @s senko.path matches 1.. run return run function senko:paths/picker/menu_switch
scoreboard players operation @s senko.path = @s senko_path
scoreboard players remove @s senko.path 40
function senko:paths/picker/apply
playsound minecraft:block.beacon.activate player @s ~ ~ ~ 0.6 1.4
