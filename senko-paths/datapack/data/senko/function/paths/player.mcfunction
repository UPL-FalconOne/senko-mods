execute unless score @s senko.path = @s senko.path run function senko:paths/first_join
scoreboard players enable @s senko_path
scoreboard players enable @s senko_respec
execute if score @s senko_path matches 1.. run function senko:paths/picker/handle
execute if score @s senko_respec matches 1.. run function senko:paths/respec/handle
function senko:paths/deepcore/player
execute if score @s senko.path matches 2 run function senko:paths/ronin/player
execute if score @s senko.path matches 3 run function senko:paths/tidewalker/player
execute if score @s senko.path matches 4 run function senko:paths/greenline/player
execute if score @s senko.path matches 5 run function senko:paths/reclamation/player
execute if entity @s[tag=sp.crane_on,tag=!senko.crane_arm] run function senko:paths/tidewalker/crane_off
scoreboard players set @s sp.crouch 0
scoreboard players set @s sp.dealt 0
scoreboard players set @s sp.swim 0
scoreboard players set @s sp.uwalk 0
scoreboard players set @s sp.bonemeal 0
scoreboard players set @s sp.bred 0
scoreboard players set @s sp.l.oak_log 0
scoreboard players set @s sp.l.spruce_log 0
scoreboard players set @s sp.l.birch_log 0
scoreboard players set @s sp.l.jungle_log 0
scoreboard players set @s sp.l.acacia_log 0
scoreboard players set @s sp.l.dark_oak_log 0
scoreboard players set @s sp.l.mangrove_log 0
scoreboard players set @s sp.l.cherry_log 0
scoreboard players set @s sp.l.pale_oak_log 0
scoreboard players set @s sp.l.crimson_stem 0
scoreboard players set @s sp.l.warped_stem 0
