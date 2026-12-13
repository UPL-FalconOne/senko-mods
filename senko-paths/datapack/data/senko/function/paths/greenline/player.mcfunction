execute if score @s sp.bonemeal matches 1.. if entity @s[tag=senko.bloom] if predicate senko:paths/chance50 run give @s minecraft:bone_meal 1
# Breeding XP: 12 XP per breed, max 60 breeds an hour
execute if score @s sp.bred matches 1.. run function senko:paths/greenline/bred
