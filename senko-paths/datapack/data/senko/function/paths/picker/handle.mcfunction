execute if score @s senko_path matches 1..10 run function senko:paths/picker/menu
execute if score @s senko_path matches 11..15 run function senko:paths/picker/choose_prompt
execute if score @s senko_path matches 41..45 run function senko:paths/picker/choose
execute if score @s senko_path matches 21..25 run function senko:paths/picker/switch_prompt
execute if score @s senko_path matches 31..35 run function senko:paths/picker/switch_confirm
scoreboard players set @s senko_path 0
