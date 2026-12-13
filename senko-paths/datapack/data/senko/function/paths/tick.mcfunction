scoreboard players add #clock sp.clock 1
execute if score #clock sp.clock matches 72000.. run function senko:paths/hourly_reset
scoreboard players operation #m10 sp.tmp = #clock sp.clock
scoreboard players operation #m10 sp.tmp %= #10 sp.tmp
execute as @a at @s run function senko:paths/player
