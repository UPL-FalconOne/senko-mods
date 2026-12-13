# Blocks mined with any pickaxe since last tick
scoreboard players set @s dc.total 0
scoreboard players operation @s dc.total += @s dc.use.wooden
scoreboard players operation @s dc.total += @s dc.use.stone
scoreboard players operation @s dc.total += @s dc.use.copper
scoreboard players operation @s dc.total += @s dc.use.iron
scoreboard players operation @s dc.total += @s dc.use.golden
scoreboard players operation @s dc.total += @s dc.use.diamond
scoreboard players operation @s dc.total += @s dc.use.netherite
execute unless score @s dc.last = @s dc.last run scoreboard players operation @s dc.last = @s dc.total
scoreboard players operation @s dc.delta = @s dc.total
scoreboard players operation @s dc.delta -= @s dc.last
scoreboard players operation @s dc.last = @s dc.total
execute if score @s dc.delta matches 1.. if entity @s[tag=senko.blackout_drive] run function senko:deepcore/blackout_drive
execute if score @s dc.delta matches 1.. if entity @s[tag=senko.ghost_luck] run function senko:deepcore/find_roll
execute if entity @s[tag=senko.motherlode] run function senko:deepcore/motherlode
execute if entity @s[tag=senko.bedrock_plating] run function senko:deepcore/bedrock_plating
scoreboard players enable @s deepcore_respec
execute if score @s deepcore_respec matches 1.. run function senko:deepcore/respec
