scoreboard players operation @s sp.cap_logs += @s sp.allow
scoreboard players operation @s sp.allow *= #4 sp.tmp
execute store result storage senko:paths xp int 1 run scoreboard players get @s sp.allow
function senko:paths/reclamation/add_xp with storage senko:paths
