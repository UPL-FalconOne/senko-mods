scoreboard players set #clock senko.q.clock 0
# Copy each player's path level into senko.q.lvl
execute as @a[scores={senko.path=1}] store result score @s senko.q.lvl run puffish_skills level get @s puffish_skills:miner
execute as @a[scores={senko.path=2}] store result score @s senko.q.lvl run puffish_skills level get @s puffish_skills:ronin
execute as @a[scores={senko.path=3}] store result score @s senko.q.lvl run puffish_skills level get @s puffish_skills:tidewalker
execute as @a[scores={senko.path=4}] store result score @s senko.q.lvl run puffish_skills level get @s puffish_skills:greenline
execute as @a[scores={senko.path=5}] store result score @s senko.q.lvl run puffish_skills level get @s puffish_skills:reclamation
# Re-arm the hidden checks until the matching quest has paid out,
# so Theseus still sees them if they were earned before the quest unlocked
advancement revoke @a[tag=!senko.q.a1,advancements={senko_quests:signed/any=true}] only senko_quests:signed/any
advancement revoke @a[tag=!senko.q.dc0,advancements={senko_quests:signed/deepcore=true}] only senko_quests:signed/deepcore
advancement revoke @a[tag=!senko.q.dc1,advancements={senko_quests:deepcore/apprentice=true}] only senko_quests:deepcore/apprentice
advancement revoke @a[tag=!senko.q.dc2,advancements={senko_quests:deepcore/journeyman=true}] only senko_quests:deepcore/journeyman
advancement revoke @a[tag=!senko.q.dc3,advancements={senko_quests:deepcore/expert=true}] only senko_quests:deepcore/expert
advancement revoke @a[tag=!senko.q.dc4,advancements={senko_quests:deepcore/master=true}] only senko_quests:deepcore/master
advancement revoke @a[tag=!senko.q.ro0,advancements={senko_quests:signed/ronin=true}] only senko_quests:signed/ronin
advancement revoke @a[tag=!senko.q.ro1,advancements={senko_quests:ronin/apprentice=true}] only senko_quests:ronin/apprentice
advancement revoke @a[tag=!senko.q.ro2,advancements={senko_quests:ronin/journeyman=true}] only senko_quests:ronin/journeyman
advancement revoke @a[tag=!senko.q.ro3,advancements={senko_quests:ronin/expert=true}] only senko_quests:ronin/expert
advancement revoke @a[tag=!senko.q.ro4,advancements={senko_quests:ronin/master=true}] only senko_quests:ronin/master
advancement revoke @a[tag=!senko.q.tw0,advancements={senko_quests:signed/tidewalker=true}] only senko_quests:signed/tidewalker
advancement revoke @a[tag=!senko.q.tw1,advancements={senko_quests:tidewalker/apprentice=true}] only senko_quests:tidewalker/apprentice
advancement revoke @a[tag=!senko.q.tw2,advancements={senko_quests:tidewalker/journeyman=true}] only senko_quests:tidewalker/journeyman
advancement revoke @a[tag=!senko.q.tw3,advancements={senko_quests:tidewalker/expert=true}] only senko_quests:tidewalker/expert
advancement revoke @a[tag=!senko.q.tw4,advancements={senko_quests:tidewalker/master=true}] only senko_quests:tidewalker/master
advancement revoke @a[tag=!senko.q.gl0,advancements={senko_quests:signed/greenline=true}] only senko_quests:signed/greenline
advancement revoke @a[tag=!senko.q.gl1,advancements={senko_quests:greenline/apprentice=true}] only senko_quests:greenline/apprentice
advancement revoke @a[tag=!senko.q.gl2,advancements={senko_quests:greenline/journeyman=true}] only senko_quests:greenline/journeyman
advancement revoke @a[tag=!senko.q.gl3,advancements={senko_quests:greenline/expert=true}] only senko_quests:greenline/expert
advancement revoke @a[tag=!senko.q.gl4,advancements={senko_quests:greenline/master=true}] only senko_quests:greenline/master
advancement revoke @a[tag=!senko.q.rc0,advancements={senko_quests:signed/reclamation=true}] only senko_quests:signed/reclamation
advancement revoke @a[tag=!senko.q.rc1,advancements={senko_quests:reclamation/apprentice=true}] only senko_quests:reclamation/apprentice
advancement revoke @a[tag=!senko.q.rc2,advancements={senko_quests:reclamation/journeyman=true}] only senko_quests:reclamation/journeyman
advancement revoke @a[tag=!senko.q.rc3,advancements={senko_quests:reclamation/expert=true}] only senko_quests:reclamation/expert
advancement revoke @a[tag=!senko.q.rc4,advancements={senko_quests:reclamation/master=true}] only senko_quests:reclamation/master
# Ryō payouts run as the server so non-op players get paid (largest first; big rewards pay over a few cycles)
execute if entity @a[scores={senko.q.owed=10000..}] run function senko_quests:pay/10000
execute if entity @a[scores={senko.q.owed=5000..}] run function senko_quests:pay/5000
execute if entity @a[scores={senko.q.owed=2500..}] run function senko_quests:pay/2500
execute if entity @a[scores={senko.q.owed=1000..}] run function senko_quests:pay/1000
execute if entity @a[scores={senko.q.owed=500..}] run function senko_quests:pay/500
execute if entity @a[scores={senko.q.owed=250..}] run function senko_quests:pay/250
execute if entity @a[scores={senko.q.owed=100..}] run function senko_quests:pay/100
execute if entity @a[scores={senko.q.owed=50..}] run function senko_quests:pay/50
