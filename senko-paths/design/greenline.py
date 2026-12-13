from build_path import Tree, PA, MC
from common import *
PATH = "Greenline"; SPECS = {'C':'Grower','R':'Rancher','L':'Cook'}
CATEGORY = category("Greenline", "Senkō Food Security Cooperative.",
    "The reclaimed land grows food again. Keep it that way.", "wheat", "minecraft:textures/block/moss_block.png")
def crop(block, age): return var(op("get_mined_block_state"), test({"block":"minecraft:"+block, "state":{"age":str(age)}}))
# Only FULLY GROWN crops count (block state age). Melons, pumpkins, cane, cactus and bamboo are left out: they can be placed and re-broken.
# Breeding XP comes from the Senko Paths datapack (hourly cap). Eating XP skips chorus fruit (always edible, farmable).
EXPERIENCE = {"level_limit":65, "experience_per_level":CURVE, "sources":[
    {"type":"puffish_skills:mine_block","data":{"variables":{
        "wheat":crop("wheat",7),"carrots":crop("carrots",7),"potatoes":crop("potatoes",7),"beetroots":crop("beetroots",3),
        "wart":crop("nether_wart",3),"cocoa":crop("cocoa",2),"berries":crop("sweet_berry_bush",3)},
      "experience":[{"condition":"wheat | carrots | potatoes | beetroots | wart","expression":"1"},
                    {"condition":"cocoa | berries","expression":"2"}]}},
    {"type":"puffish_skills:eat_food","data":{"variables":{
        "nutrition":var(op("get_eaten_item_stack"), op("get_nutrition")),
        "chorus":var(op("get_eaten_item_stack"), test({"item":"minecraft:chorus_fruit"}))},
      "experience":[{"condition":"!chorus","expression":"nutrition * 2"}]}}]}
ROOT = dict(name="Co-op Card", icon="wheat_seeds", reward=(PA+'stamina','multiply_base',.05),
    eff="You get hungry 5% slower.", lore="Co-op member. First pick of the rations, last in line for the night shift.")
T = TREE = Tree(); a = T.add
# ---------- GROWER (center): crops ----------
a(('C',1,0),'soil_sense','Soil Sense','wheat_seeds',PA+'fortune','addition',.05,'num',"Grants {} bonus Fortune on everything you harvest and mine.","You can smell good dirt. The harvest shows it.")
a(('C',2,0),'field_boots','Field Boots','leather_boots',MC+'movement_efficiency','addition',.25,'pct',"Reduces slowdown from soul sand, mud and other rough ground by {}.","Mud flats don't slow you down anymore.")
a(('C',2,1),'quick_hands','Quick Hands','wooden_hoe',PA+'breaking_speed','multiply_base',.03,'pct',"Increases block breaking speed by {} with any tool.","Pick, cut, bag. Pick, cut, bag.")
a(('C',3,0),'irrigation','Irrigation Work','water_bucket',MC+'water_movement_efficiency','addition',.1,'pct',"Increases swim and wade speed by {}.","Knee-deep in the canals every morning.")
a(('C',3,1),'harvester','Harvester','iron_hoe',PA+'breaking_speed','multiply_base',.03,'pct',"Increases block breaking speed by an additional {} with any tool.","Two hands, one blade, whole rows.")
a(('C',4,0),'raised_beds','Raised Beds','oak_stairs',MC+'step_height','addition',.5,'blk',"Lets you walk up a full block without jumping.","Terraced plots. Your legs just know the step.",disp=['a full block'])
a(('C',4,1),'sun_hat','Sun Hat','leather_helmet',PA+'natural_regeneration','multiply_base',.1,'pct',"Increases natural health regeneration by {}.","Straw hat, wet towel. You last the whole day.")
a(('C',5,0),'rich_soil','Rich Soil','bone_meal',PA+'fortune','addition',.05,'num',"Grants an additional {} bonus Fortune on everything you harvest and mine.","Old city compost. Very old. Very rich.")
a(('C',6,1),'compost_chem','Compost Chemistry','composter',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by {}.","Rot, heat, time. You learn the recipe.")
a(('C',7,0),'long_rows','Long Rows','sugar',PA+'sprinting_speed','multiply_base',.02,'pct',"Increases sprint speed by {}.","The fields go on forever. So do you.")
a(('C',8,0),'field_hardened','Field Hardened','apple',MC+'max_health','addition',1,'hp',"Increases maximum health by {}.","Sun, rain and hard work. Built tough.")
a(('C',8,1),'scarecrow_tech','Scarecrow Tech','carved_pumpkin',PA+'stealth','multiply_base',.05,'pct',"Mobs notice you from {} shorter range.","You stand still in the fields so long the creepers forget you.")
a(('C',9,0),'seed_vault','Seed Vault','chest',MC+'luck','addition',.25,'num',"Increases Luck by {}. Luck improves fishing and loot quality.","Pre-Blackout seed bank. Somebody kept the good stuff.")
a(('C',10,0),'bulk_hauling','Bulk Hauling','hay_block',PA+'stamina','multiply_base',.05,'pct',"You get hungry {} slower.","You eat what you grow. You grow a lot.")
a(('C',10,1),'pollinator','Pollinator','honeycomb',PA+'healing','multiply_base',.05,'pct',"Increases all healing you receive by {}.","Bee stings by the hundred. You heal fast now.")
a(('C',11,0),'bloom_protocol','Bloom Protocol','flowering_azalea','TAG',None,['senko.bloom'],None,"Every time you use bone meal there is a {} chance to get it back.","Engineered growth hormone. A little goes a long way.",disp=['50%'])
# ---------- RANCHER (right): animals ----------
a(('R',1,0),'pack_bond','Pack Bond','bone',PA+'tamed_damage','multiply_base',.1,'pct',"Your tamed animals deal {} more damage.","The dogs in the yard follow you, not the Zaibatsu.")
a(('R',2,0),'vet_kit','Vet Kit','leather',PA+'tamed_resistance','multiply_base',.1,'pct',"Your tamed animals take {} less damage.","Bandages, stitches and a steady hand.")
a(('R',2,1),'saddle_up','Saddle Up','saddle',PA+'mount_speed','multiply_base',.1,'pct',"Increases mount speed by {}.","You keep the horses fit. They keep you fast.")
a(('R',3,0),'alpha_training','Alpha Training','cooked_mutton',PA+'tamed_damage','multiply_base',.05,'pct',"Your tamed animals deal an additional {} more damage.","Night drills behind the slaughterhouse.")
a(('R',3,1),'horse_whisperer','Horse Whisperer','golden_carrot',PA+'mount_speed','multiply_base',.05,'pct',"Increases mount speed by an additional {}.","They trust you. They run harder for you.")
a(('R',4,0),'pack_medic','Pack Medic','golden_apple',PA+'tamed_resistance','multiply_base',.05,'pct',"Your tamed animals take an additional {} less damage.","Field surgery for four legs.")
a(('R',4,1),'trail_rider','Trail Rider','leather_boots',PA+'fall_reduction','multiply_base',.1,'pct',"Reduces fall damage taken by {}.","You've been thrown a hundred times. You know how to land.")
a(('R',5,0),'feed_formula','Feed Formula','wheat',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by {}.","Breeding charts and growth tables. The animals teach you.")
a(('R',5,1),'rodeo_grip','Rodeo Grip','lead',MC+'knockback_resistance','addition',.1,'pct',"Increases knockback resistance by {}.","Nothing bucks you off.")
a(('R',6,0),'shepherd','Shepherd','white_wool',PA+'natural_regeneration','multiply_base',.1,'pct',"Increases natural health regeneration by {}.","Long nights with the flock. Long, quiet nights.")
a(('R',7,1),'handler_frame','Handler\'s Frame','apple',MC+'max_health','addition',1,'hp',"Increases maximum health by {}.","Hauling feed, wrestling calves.")
a(('R',8,0),'lead_hand','Lead Hand','iron_shovel',PA+'melee_damage','multiply_base',.03,'pct',"Increases melee damage by {}.","You protect the herd. Personally.")
a(('R',8,1),'ranch_boots','Ranch Boots','leather_boots',MC+'movement_efficiency','addition',.25,'pct',"Reduces slowdown from soul sand, mud and other rough ground by {}.","Steel shank, deep tread, always muddy.")
a(('R',9,1),'long_trails','Long Trails','map',PA+'sprinting_speed','multiply_base',.03,'pct',"Increases sprint speed by {}.","Driving cattle across the reclaimed flats.")
a(('R',10,0),'breeder_eye','Breeder\'s Eye','egg',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by an additional {}.","You can read a bloodline at a glance.")
a(('R',10,1),'ranch_hardened','Ranch Hardened','leather_chestplate',MC+'armor','addition',1,'num',"Increases armor by {}.","Thick leather. Thicker skin.")
a(('R',11,0),'pack_leader','Pack Leader','wolf_spawn_egg','MULTI',None,[(PA+'tamed_damage','multiply_base',.2),(PA+'tamed_resistance','multiply_base',.2)],None,"Your tamed animals deal {}.","Alpha signal implant. The pack moves when you move.",disp=['20% more damage and take 20% less damage'])
# ---------- COOK (left): food ----------
a(('L',1,0),'quick_bites','Quick Bites','cookie',PA+'consuming_speed','multiply_base',.1,'pct',"Increases eating and drinking speed by {}.","Street vendors eat fast. You learned from the best.")
a(('L',2,0),'slow_burn','Slow Burn','baked_potato',PA+'stamina','multiply_base',.1,'pct',"You get hungry {} slower.","Good food lasts longer.")
a(('L',2,1),'taste_test','Taste Test','sweet_berries',PA+'healing','multiply_base',.1,'pct',"Increases all healing you receive by {}.","You know what's good for you.")
a(('L',3,0),'broth_base','Broth Base','bowl',PA+'natural_regeneration','multiply_base',.1,'pct',"Increases natural health regeneration by {}.","Bones, water, salt, twelve hours.")
a(('L',3,1),'spice_rack','Spice Rack','glowstone_dust',PA+'healing','multiply_base',.05,'pct',"Increases all healing you receive by an additional {}.","Ginger, chili, a pinch of something from the night market.")
a(('L',4,0),'iron_stomach','Iron Stomach','rotten_flesh',PA+'magic_resistance','multiply_base',.05,'pct',"Reduces magic damage taken by {}, including poison.","You've eaten worse than poison.")
a(('L',5,0),'full_belly','Full Belly','bread',PA+'stamina','multiply_base',.05,'pct',"You get hungry an additional {} slower.","Three meals a day, every day. Like the old world.")
a(('L',5,1),'street_food','Street Food','cooked_chicken',PA+'consuming_speed','multiply_base',.1,'pct',"Increases eating and drinking speed by an additional {}.","Eat it walking. Eat it running.")
a(('L',6,0),'bone_broth','Bone Broth','suspicious_stew',PA+'natural_regeneration','multiply_base',.1,'pct',"Increases natural health regeneration by an additional {}.","Grandma's recipe. The real one.")
a(('L',6,1),'hot_kitchen','Hot Kitchen','campfire',MC+'burning_time','addition',-.15,'pct',"You burn {} shorter when set on fire.","Grease fires every night. You barely notice anymore.")
a(('L',7,1),'hearty','Hearty','cake',MC+'max_health','addition',2,'hp',"Increases maximum health by {}.","Well fed and well built.")
a(('L',8,0),'line_cook','Line Cook Reflex','iron_sword',MC+'attack_speed','multiply_base',.03,'pct',"Increases attack speed by {}.","Chop, chop, chop. Speed is everything on the line.")
a(('L',8,1),'comfort_food','Comfort Food','pumpkin_pie',PA+'healing','multiply_base',.05,'pct',"Increases all healing you receive by an additional {}.","Some food heals more than hunger.")
a(('L',9,0),'night_market','Night Market','lantern',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by {}.","Every stall teaches you something.")
a(('L',9,1),'heat_tolerance','Heat Tolerance','blaze_powder',MC+'burning_time','addition',-.1,'pct',"You burn an additional {} shorter when set on fire.","Wok burns up to the elbow. Scars like armor.")
a(('L',10,0),'caravan_cook','Caravan Cook','sugar',PA+'sprinting_speed','multiply_base',.03,'pct',"Increases sprint speed by {}.","Hot food, delivered running.")
a(('L',10,1),'gut_armor','Gut Armor','iron_chestplate',PA+'resistance','multiply_base',.02,'pct',"Reduces all damage taken by {}.","Well-fed means hard to knock down.")
a(('L',11,0),'full_course','Full Course','golden_carrot','TAG',None,['senko.full_course'],None,"Eating or drinking anything gives you {} for 5 seconds.","Every meal is medicine if you cook it right.",disp=['Regeneration I'])
