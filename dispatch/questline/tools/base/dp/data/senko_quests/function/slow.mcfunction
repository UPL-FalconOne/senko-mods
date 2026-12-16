scoreboard players set #clock senko.q.clock 0
# Copy each Deepcore player's level into senko.q.dc
execute as @a[scores={senko.path=1}] store result score @s senko.q.dc run puffish_skills level get @s puffish_skills:miner
# Re-arm the hidden checks until the matching quest has paid out,
# so Theseus still sees them if they were earned before the quest unlocked
advancement revoke @a[tag=!senko.q.a1,advancements={senko_quests:signed/any=true}] only senko_quests:signed/any
advancement revoke @a[tag=!senko.q.dc0,advancements={senko_quests:signed/deepcore=true}] only senko_quests:signed/deepcore
advancement revoke @a[tag=!senko.q.dc1,advancements={senko_quests:deepcore/apprentice=true}] only senko_quests:deepcore/apprentice
advancement revoke @a[tag=!senko.q.dc2,advancements={senko_quests:deepcore/journeyman=true}] only senko_quests:deepcore/journeyman
advancement revoke @a[tag=!senko.q.dc3,advancements={senko_quests:deepcore/expert=true}] only senko_quests:deepcore/expert
advancement revoke @a[tag=!senko.q.dc4,advancements={senko_quests:deepcore/master=true}] only senko_quests:deepcore/master
# Ryō payouts (run as the server, so non-op players get paid)
execute if entity @a[tag=senko.pay.100] run function senko_quests:pay/100
execute if entity @a[tag=senko.pay.500] run function senko_quests:pay/500
execute if entity @a[tag=senko.pay.2500] run function senko_quests:pay/2500
execute if entity @a[tag=senko.pay.10000] run function senko_quests:pay/10000
