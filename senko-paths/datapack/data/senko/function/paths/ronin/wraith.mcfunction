# Still + sneaking for 2 s = invisible. Moving, attacking or standing up breaks it within a second.
execute unless predicate senko:paths/sneaking run return run scoreboard players set @s sp.still 0
execute if score @s sp.crouch matches 1.. run return run scoreboard players set @s sp.still 0
execute if score @s sp.dealt matches 1.. run return run scoreboard players set @s sp.still 0
scoreboard players add @s sp.still 1
execute if score @s sp.still matches 40 run title @s actionbar {"text":"WRAITH // cloaked","color":"dark_aqua"}
execute if score @s sp.still matches 40.. run effect give @s minecraft:invisibility 1 0 true
