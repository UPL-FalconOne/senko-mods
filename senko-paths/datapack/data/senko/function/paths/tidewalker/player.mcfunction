# Swimming XP: 5 XP per 50 blocks swum (or walked underwater), max 600 XP an hour
scoreboard players operation @s sp.swimacc += @s sp.swim
scoreboard players operation @s sp.swimacc += @s sp.uwalk
execute if score @s sp.swimacc matches 5000.. run function senko:paths/tidewalker/swim_xp
execute if score #m10 sp.tmp matches 0 if entity @s[tag=senko.riptide_engine] if predicate senko:paths/in_water run function senko:paths/tidewalker/riptide
execute if entity @s[tag=senko.crane_arm,tag=!sp.crane_on] run function senko:paths/tidewalker/crane_on
execute if entity @s[tag=senko.crane_arm] run function senko:paths/tidewalker/crane_fall
