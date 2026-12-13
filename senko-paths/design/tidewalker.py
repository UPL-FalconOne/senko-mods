from build_path import Tree, PA, MC
from common import *
PATH = "Tidewalker"; SPECS = {'C':'Diver','R':'Angler','L':'Dockhand'}
CATEGORY = category("Tidewalker", "Senkō Bay Harbor Authority.",
    "Half the old city is under the bay. Somebody has to work the water.", "fishing_rod", "minecraft:textures/block/dark_prismarine.png")
def aquatic(name): return var(op("get_killed_living_entity"), op("as_entity"), test({"entity_type":"minecraft:"+name}))
# Fishing and swimming XP come from the Senko Paths datapack (capped, AFK-checked). Puffish only handles sea-mob kills.
EXPERIENCE = {"level_limit":65, "experience_per_level":CURVE, "sources":[
    kill_source({"drowned":aquatic("drowned"),"guardian":aquatic("guardian"),"elder":aquatic("elder_guardian")},
                cond=" & (drowned | guardian | elder)")]}
ROOT = dict(name="Harbor Pass", icon="oak_boat", reward=(MC+'water_movement_efficiency','addition',.1),
    eff="Increases swim and wade speed by 10%.", lore="Harbor Authority tag. Lets you on the piers and in the water.")
T = TREE = Tree(); a = T.add
# ---------- DIVER (center): underwater ----------
a(('C',1,0),'fin_boots','Fin Boots','leather_boots',MC+'water_movement_efficiency','addition',.1,'pct',"Increases swim and wade speed by {}.","Fold-out fins. Ugly on land, fast in the water.")
a(('C',2,0),'rebreather','Rebreather','nautilus_shell',MC+'oxygen_bonus','addition',.5,'num',"Adds {} to your oxygen bonus, so you lose air more slowly underwater.","Salvaged scrubber. Recycles every breath twice.")
a(('C',2,1),'hydro_drill','Hydro Drill','prismarine_shard',MC+'submerged_mining_speed','addition',.1,'pct',"Increases underwater mining speed by {} of normal.","Sealed motor. Works at depth, if you keep it greased.")
a(('C',3,0),'sonar_cloak','Sonar Cloak','sculk_sensor',PA+'stealth','multiply_base',.05,'pct',"Mobs notice you from {} shorter range.","Bounces their sonar right past you.")
a(('C',3,1),'cold_water','Cold Water Conditioning','ice',PA+'natural_regeneration','multiply_base',.05,'pct',"Increases natural health regeneration by {}.","Morning swims in the black water. Toughens you up.")
a(('C',4,0),'bubble_jet','Bubble Jet','fire_coral_fan',MC+'water_movement_efficiency','addition',.1,'pct',"Increases swim and wade speed by an additional {}.","Wrist thrusters, salvaged from a harbor drone.")
a(('C',4,1),'deep_lungs','Deep Lungs','glass_bottle',MC+'oxygen_bonus','addition',1,'num',"Adds {} more to your oxygen bonus.","Free-diver training. Slow your heart, save your air.")
a(('C',5,0),'hydro_suit','Hydrodynamic Suit','turtle_helmet',MC+'water_movement_efficiency','addition',.05,'pct',"Increases swim and wade speed by an additional {}.","Smooth shell, no drag.")
a(('C',6,1),'sonar_ping','Sonar Ghost','echo_shard',PA+'stealth','multiply_base',.05,'pct',"Mobs notice you from an additional {} shorter range.","The drowned listen for heartbeats. Yours is very quiet.")
a(('C',7,0),'trident_rig','Trident Rig','trident',PA+'trident_damage','multiply_base',.05,'pct',"Increases trident damage by {}.","Weighted head, balanced shaft. Harbor police surplus.")
a(('C',8,0),'trench_drill','Trench Drill','heart_of_the_sea',MC+'submerged_mining_speed','addition',.1,'pct',"Increases underwater mining speed by an additional {} of normal.","Twin-motor drill. Built for the sunken subway.")
a(('C',8,1),'barbed_head','Barbed Head','trident',PA+'trident_damage','multiply_base',.02,'pct',"Increases trident damage by an additional {}.","Barbs that don't let go.")
a(('C',9,0),'guardian_shielding','Guardian Shielding','prismarine_crystals',PA+'magic_resistance','multiply_base',.05,'pct',"Reduces magic damage taken by {}, including guardian beams.","Mirror coating. Eats some of the beam.")
a(('C',10,0),'abyss_adapt','Abyss Adaptation','sea_pickle',PA+'healing','multiply_base',.1,'pct',"Increases all healing you receive by {}.","Your body learned to fix itself in the cold.")
a(('C',10,1),'kelp_rations','Kelp Rations','dried_kelp',PA+'stamina','multiply_base',.1,'pct',"You get hungry {} slower.","Salty, chewy, endless.")
a(('C',11,0),'riptide_engine','Riptide Engine','conduit','TAG',None,['senko.riptide_engine'],None,"While you are in water you have {}.","A pre-Blackout propulsion core, strapped to your back.",disp=["Dolphin's Grace and Conduit Power"])
# ---------- ANGLER (right): fishing ----------
a(('R',1,0),'lucky_lure','Lucky Lure','fishing_rod',MC+'luck','addition',.5,'num',"Increases Luck by {}. Luck improves fishing and loot quality.","Hand-tied lure, blessed at the shrine on Pier 9.")
a(('R',2,0),'bait_chemist','Bait Chemist','spider_eye',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by {}.","Your own mix. The fish can't resist it.")
a(('R',2,1),'dock_snacks','Dockside Snacks','cooked_cod',PA+'stamina','multiply_base',.1,'pct',"You get hungry {} slower.","Grilled fish off the boat. Better than Zaibatsu paste.")
a(('R',3,0),'treasure_sense','Treasure Sense','prismarine_crystals',MC+'luck','addition',.25,'num',"Increases Luck by an additional {}.","You know where the old ships went down.")
a(('R',3,1),'salt_skin','Salt Skin','sugar',PA+'natural_regeneration','multiply_base',.05,'pct',"Increases natural health regeneration by {}.","Sea air and sunburn. You heal like a deckhand.")
a(('R',4,0),'weigh_in','Market Weigh-In','gold_nugget',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by an additional {}.","The fish market teaches you every species by heart.")
a(('R',4,1),'patience','Fisher\'s Patience','clock',PA+'healing','multiply_base',.05,'pct',"Increases all healing you receive by {}.","Sit still long enough and everything mends.")
a(('R',5,0),'deep_water_luck','Deep Water Luck','nautilus_shell',MC+'luck','addition',.25,'num',"Increases Luck by an additional {}.","The deep spots pay out. Everybody knows. Nobody goes.")
a(('R',5,1),'gaff_hook','Gaff Hook','tripwire_hook',MC+'entity_interaction_range','addition',.25,'blk',"Increases attack reach by {}.","Long handle, sharp hook. For fish, mostly.")
a(('R',6,0),'catch_release','Catch and Release','bucket',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by an additional {}.","Throw the small ones back. Learn from all of them.")
a(('R',7,1),'seasoned','Seasoned','salmon',MC+'max_health','addition',1,'hp',"Increases maximum health by {}.","Years on a cold deck. Hard to kill.")
a(('R',8,0),'market_rep','Fish Market Rep','emerald',PA+'repair_cost','multiply_base',-.05,'pct',"Reduces anvil repair costs by {}.","The net menders owe you favors.")
a(('R',8,1),'tide_reader','Tide Reader','compass',MC+'water_movement_efficiency','addition',.1,'pct',"Increases swim and wade speed by {}.","You swim with the current, never against it.")
a(('R',9,1),'old_net_sonar','Old Net Sonar','recovery_compass',PA+'experience','multiply_base',.05,'pct',"Increases experience from orbs by an additional {}.","Dead fiber lines still carry echoes. You learn to listen.")
a(('R',10,0),'oilskin','Oilskin Coat','leather_chestplate',MC+'armor','addition',1,'num',"Increases armor by {}.","Waxed canvas over chain. Keeps out rain and hooks.")
a(('R',10,1),'sea_salt_cure','Sea Salt Cure','glow_ink_sac',PA+'natural_regeneration','multiply_base',.05,'pct',"Increases natural health regeneration by an additional {}.","Old harbor remedy. Stings like hell, works.")
a(('R',11,0),'black_tide','Black Tide Haul','cod_bucket','TAG',None,['senko.black_tide'],None,"Every catch has a {} chance to land a second fish.","Night nets off the old seawall. The black tide always brings more.",disp=['20%'])
# ---------- DOCKHAND (left): harbor work ----------
a(('L',1,0),'cargo_grip','Cargo Grip','iron_chain',MC+'knockback_resistance','addition',.1,'pct',"Increases knockback resistance by {}.","Hook boots and a low stance. The waves don't move you.")
a(('L',2,0),'dock_frame','Dock Frame','apple',MC+'max_health','addition',2,'hp',"Increases maximum health by {}.","Built hauling crates since you could walk.")
a(('L',2,1),'sea_legs','Sea Legs','kelp',MC+'movement_efficiency','addition',.25,'pct',"Reduces slowdown from soul sand, mud and other rough ground by {}.","Wet planks, mud flats, rocking decks. You walk them all.")
a(('L',3,0),'loader_rations','Loader Rations','bread',PA+'stamina','multiply_base',.1,'pct',"You get hungry {} slower.","Double shift, single meal.")
a(('L',3,1),'pier_runner','Pier Runner','sugar',PA+'sprinting_speed','multiply_base',.03,'pct',"Increases sprint speed by {}.","Bell rings, you run. Every time.")
a(('L',4,0),'rope_work','Rope Work','lead',MC+'safe_fall_distance','addition',1,'blk',"You can fall {} farther before taking damage.","Every dockhand knows how to drop off a crane safely.")
a(('L',5,0),'hull_plating','Hull Plating','iron_chestplate',MC+'armor','addition',1,'num',"Increases armor by {}.","Cut from a scrapped ferry. Still has the paint.")
a(('L',5,1),'saddle_hand','Saddle Hand','saddle',PA+'mount_speed','multiply_base',.04,'pct',"Increases mount speed by {}.","Harbor patrol rides. You keep the horses fit.")
a(('L',6,0),'dock_brawler','Dock Brawler','iron_shovel',PA+'melee_damage','multiply_base',.03,'pct',"Increases melee damage by {}.","Every argument on the pier ends the same way.")
a(('L',6,1),'deck_balance','Deck Balance','feather',PA+'fall_reduction','multiply_base',.1,'pct',"Reduces fall damage taken by {}.","Roll with the landing like a rolling deck.")
a(('L',7,1),'dock_frame_2','Dock Frame Mk II','golden_apple',MC+'max_health','addition',2,'hp',"Increases maximum health by an additional {}.","Twenty years of cargo. You're a crate yourself now.")
a(('L',8,0),'heavy_lifter','Heavy Lifter','anvil',MC+'knockback_resistance','addition',.05,'pct',"Increases knockback resistance by an additional {}.","You carry the anchor so nobody else has to.")
a(('L',8,1),'crane_operator','Crane Operator','scaffolding',MC+'block_interaction_range','addition',.5,'blk',"Increases block reach by {}.","Crane controls taught you to reach farther than you can.")
a(('L',9,0),'wharf_toughness','Wharf Toughness','iron_block',PA+'resistance','multiply_base',.03,'pct',"Reduces all damage taken by {}.","Rust, salt, cold. Nothing gets in anymore.")
a(('L',9,1),'cargo_hook','Cargo Hook','saddle',PA+'mount_speed','multiply_base',.04,'pct',"Increases mount speed by an additional {}.","Lighter tack, better shoes.")
a(('L',10,0),'night_shift','Night Shift','lantern',PA+'natural_regeneration','multiply_base',.1,'pct',"Increases natural health regeneration by {}.","You sleep standing up between loads.")
a(('L',10,1),'harbor_steel','Harbor Steel','iron_ingot',MC+'armor_toughness','addition',1,'num',"Increases armor toughness by {}.","Marine-grade alloy. Doesn't rust, doesn't dent.")
a(('L',11,0),'crane_arm','Crane Arm','piston','TAG',None,['senko.crane_arm'],None,"Increases block reach by {} and gives you Slow Falling when you fall more than 4 blocks.","Hydraulic arm off a dock crane. It catches you, too.",disp=['1 block'])
