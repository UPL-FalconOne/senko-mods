# Runs every tick but only counts; the real work runs every 40 ticks (2 seconds)
scoreboard players add #clock senko.q.clock 1
execute if score #clock senko.q.clock matches 40.. run function senko_quests:slow
