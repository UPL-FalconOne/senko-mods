execute if score @s deepcore_respec matches 1 run function senko:deepcore/respec_prompt
execute if score @s deepcore_respec matches 2 run function senko:deepcore/respec_confirm
scoreboard players set @s deepcore_respec 0
