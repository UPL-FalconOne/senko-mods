execute if score @s senko.path matches 0 run function senko:paths/picker/menu
execute if score @s senko.path matches 1.. if score @s senko_respec matches 1 run function senko:paths/respec/prompt
execute if score @s senko.path matches 1.. if score @s senko_respec matches 2 run function senko:paths/respec/confirm
scoreboard players set @s senko_respec 0
