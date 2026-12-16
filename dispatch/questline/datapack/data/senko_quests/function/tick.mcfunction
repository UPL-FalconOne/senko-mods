# NPC talk checks run every tick; the rest every 40 ticks (2 seconds)
execute as @a[scores={senko.talk=11}] run function senko_quests:talk/a2_outer_wards
execute as @a[scores={senko.talk=21}] run function senko_quests:talk/a2_trade_papers
execute as @a[scores={senko.talk=31}] run function senko_quests:talk/a2_seawall_patrol
execute as @a[scores={senko.talk=41}] run function senko_quests:talk/a2_deep_survey
execute as @a[scores={senko.talk=51}] run function senko_quests:talk/a3_through_the_grid
execute as @a[scores={senko.talk=42}] run function senko_quests:talk/a3_debris_assay
execute as @a[scores={senko.talk=71}] run function senko_quests:talk/a4_portal_room
execute as @a[scores={senko.talk=72}] run function senko_quests:talk/a4_restore_the_grid
execute as @a[scores={senko.talk=61}] run function senko_quests:talk/sj_garden_1
execute as @a[scores={senko.talk=22}] run function senko_quests:talk/sj_market_1
execute as @a[scores={senko.talk=12}] run function senko_quests:talk/sj_anglers_1
execute as @a[scores={senko.talk=13}] run function senko_quests:talk/sj_ferry_1
execute as @a[scores={senko.talk=73}] run function senko_quests:talk/sj_lanterns_1
execute as @a[scores={senko.talk=62}] run function senko_quests:talk/sj_strays_1
execute as @a[scores={senko.talk=32}] run function senko_quests:talk/hc_watch_1
execute as @a[scores={senko.talk=43}] run function senko_quests:talk/hc_survey_1
execute as @a[scores={senko.talk=14}] run function senko_quests:talk/hc_drowned_1
execute as @a[scores={senko.talk=52}] run function senko_quests:talk/hc_ghosts_1
execute as @a[scores={senko.talk=53}] run function senko_quests:talk/hc_vault_1
execute as @a[scores={senko.talk=33}] run function senko_quests:talk/hc_ironclad_1
scoreboard players add #clock senko.q.clock 1
execute if score #clock senko.q.clock matches 40.. run function senko_quests:slow
