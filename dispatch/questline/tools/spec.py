# Senko questline spec. Task shorthands:
# ("hold", item, n) ("turnin", item, n) ("kill", entity, n) ("find", structure) ("adv", id)
# ("stat", stat, n) ("dim", to) ("below", y) ("talk", npc)
NPCS = {"dockmaster": (1, "the Dockmaster"), "broker": (2, "the Salt Market Broker"),
        "captain": (3, "the Last Watch Captain"), "foreman": (4, "the Survey Foreman"),
        "archivist": (5, "the Archivist"), "gardener": (6, "the Rooftop Gardener"),
        "engineer": (7, "the Grid Engineer")}

MAIN = [
 ("Act 2: Salt and Steel", "minecraft:iron_ingot", "a1_registrar", "gears", [
  ("a2_outer_wards", "Outer Wards", "minecraft:bell", ["The Dockmaster wants to know how far the old districts reach. Walk the outer wards and find where people still live."], [("talk","dockmaster"),("find","#minecraft:village")], 250, [("minecraft:bread",8)]),
  ("a2_trade_papers", "Trade Papers", "minecraft:emerald", ["The Salt Market runs on favors. Earn a few: trade with villagers ten times."], [("talk","broker"),("stat","minecraft:traded_with_villager",10)], 250, []),
  ("a2_pier_nine", "Pier Nine", "minecraft:cod", ["Pier Nine still feeds half the bay. Pull fifteen fish out of the water."], [("stat","minecraft:fish_caught",15)], 250, [("minecraft:cooked_cod",8)]),
  ("a2_night_shift", "Night Shift", "minecraft:iron_ingot", ["The lifts need steel. Hand the Zaibatsu thirty-two iron ingots."], [("turnin","minecraft:iron_ingot",32)], 400, []),
  ("a2_last_watch_kit", "Last Watch Kit", "minecraft:iron_chestplate", ["The Last Watch stood the seawall in iron. Kit yourself out the same way."], [("hold","minecraft:iron_helmet",1),("hold","minecraft:iron_chestplate",1),("hold","minecraft:iron_leggings",1),("hold","minecraft:iron_boots",1),("hold","minecraft:shield",1)], 400, []),
  ("a2_seawall_patrol", "Seawall Patrol", "minecraft:bow", ["The Captain needs the seawall cleared. Thin out what crawls up from the dark."], [("talk","captain"),("kill","minecraft:zombie",15),("kill","minecraft:skeleton",15)], 400, [("minecraft:arrow",16)]),
  ("a2_drowned_tram", "The Drowned Tram Line", "minecraft:trident", ["Something still rides the flooded tram line. Put ten of the drowned back to rest."], [("kill","minecraft:drowned",10)], 400, []),
  ("a2_deep_survey", "Deep Survey", "minecraft:diamond", ["The Foreman wants a sample from below the old survey line. Go deeper than Y -40 and bring up diamonds."], [("talk","foreman"),("below",-40),("hold","minecraft:diamond",5)], 500, []),
  ("a2_ink_and_lapis", "Ink and Lapis", "minecraft:enchanting_table", ["The grid ran on more than power. Build an enchanting table and the shelves to feed it."], [("hold","minecraft:enchanting_table",1),("hold","minecraft:bookshelf",16)], 500, [("minecraft:lapis_lazuli",16)]),
  ("a2_black_glass", "Black Glass", "minecraft:obsidian", ["The signal is coming from somewhere hot. Gather obsidian and something to light it."], [("hold","minecraft:obsidian",10),("hold","minecraft:flint_and_steel",1)], 500, []),
 ]),
 ("Act 3: Ghosts of the Old Net", "minecraft:ender_eye", "a2_black_glass", "hexagons", [
  ("a3_through_the_grid", "Through the Grid", "minecraft:netherrack", ["The Archivist traced the old net's signal past the edge of the world. Follow it into the Nether."], [("talk","archivist"),("dim","minecraft:the_nether")], 1000, []),
  ("a3_fortress_records", "Fortress Records", "minecraft:nether_bricks", ["The survey logs mention a fortress. Find one."], [("find","minecraft:fortress")], 1000, []),
  ("a3_blaze_coils", "Blaze Coils", "minecraft:blaze_rod", ["Blaze rods hold a charge like nothing else. Bring the guild eight."], [("turnin","minecraft:blaze_rod",8)], 1000, []),
  ("a3_alchemists_bench", "Alchemist's Bench", "minecraft:brewing_stand", ["Fire resistance starts at the brewing stand. Build one and bring magma cream to brew with."], [("hold","minecraft:brewing_stand",1),("hold","minecraft:magma_cream",3)], 1000, []),
  ("a3_bastion_breach", "Bastion Breach", "minecraft:gilded_blackstone", ["The piglins guard old salvage. Find a bastion."], [("find","minecraft:bastion_remnant")], 1000, []),
  ("a3_debris_assay", "Debris Assay", "minecraft:ancient_debris", ["The Foreman wants the real stuff. Bring four ancient debris."], [("talk","foreman"),("turnin","minecraft:ancient_debris",4)], 1500, []),
  ("a3_netherite_contract", "Netherite Contract", "minecraft:netherite_ingot", ["Forge a netherite ingot. The Zaibatsu pays well for proof."], [("hold","minecraft:netherite_ingot",1)], 1500, []),
  ("a3_eyes", "Eyes of the Old Net", "minecraft:ender_eye", ["The ghosts look back. Craft twelve eyes of ender."], [("hold","minecraft:ender_eye",12)], 1000, []),
  ("a3_sealed_archive", "The Sealed Archive", "minecraft:end_portal_frame", ["Follow the eyes to the sealed archive under the land."], [("find","minecraft:stronghold")], 1500, []),
  ("a3_quiet_below", "Quiet Below", "minecraft:sculk", ["The Deep Survey Crew went quiet somewhere down here. Find the ancient city."], [("find","minecraft:ancient_city")], 1500, []),
  ("a3_echoes", "Echoes", "minecraft:echo_shard", ["The city still echoes with the old signal. Collect eight echo shards."], [("hold","minecraft:echo_shard",8)], 1500, []),
  ("a3_signal_lock", "Signal Lock", "minecraft:recovery_compass", ["Bind the echoes into a recovery compass. It always finds its way back."], [("hold","minecraft:recovery_compass",1)], 2000, []),
 ]),
 ("Act 4: Lights Out", "minecraft:beacon", "a3_signal_lock", "octagons", [
  ("a4_portal_room", "The Portal Room", "minecraft:end_portal_frame", ["The Grid Engineer says the signal's source is on the other side of the archive's portal. Go through."], [("talk","engineer"),("dim","minecraft:the_end")], 2500, []),
  ("a4_kill_the_signal", "Kill the Signal", "minecraft:dragon_head", ["The dragon is the source. Bring it down."], [("adv","minecraft:end/kill_dragon")], 5000, []),
  ("a4_beyond_the_gate", "Beyond the Gate", "minecraft:ender_pearl", ["Take a gateway to the outer islands."], [("adv","minecraft:end/enter_end_gateway")], 2500, []),
  ("a4_floating_ward", "The Floating Ward", "minecraft:purpur_block", ["Find an End city."], [("find","minecraft:end_city")], 2500, []),
  ("a4_borrowed_wings", "Borrowed Wings", "minecraft:elytra", ["The dead sky has wings to spare. Take a pair."], [("hold","minecraft:elytra",1)], 2500, [("minecraft:firework_rocket",16)]),
  ("a4_shulker_cargo", "Shulker Cargo", "minecraft:shulker_shell", ["The Zaibatsu wants shulker shells for cargo boxes. Bring ten."], [("turnin","minecraft:shulker_shell",10)], 2500, []),
  ("a4_three_skulls", "Three Skulls", "minecraft:wither_skeleton_skull", ["The grid needs a heart. Collect three wither skeleton skulls."], [("hold","minecraft:wither_skeleton_skull",3)], 2500, []),
  ("a4_the_withering", "The Withering", "minecraft:nether_star", ["Summon the Wither and kill it."], [("kill","minecraft:wither",1)], 5000, []),
  ("a4_seawall_beacon", "Seawall Beacon", "minecraft:beacon", ["Build a full beacon pyramid so the bay can see it from the sea."], [("adv","minecraft:nether/create_full_beacon")], 5000, []),
  ("a4_restore_the_grid", "Restore the Grid", "minecraft:beacon", ["Bring a beacon to the Grid Engineer and turn the lights back on in Senko Bay."], [("talk","engineer"),("hold","minecraft:beacon",1)], 25000, []),
 ]),
]

# side chains: (chapter, prefix, name, unlock, giver, epic or None, [quests])
SIDE = [
 ("Side Jobs", "sj_garden", "Rooftop Gardens", "a1_registrar", "gardener", None, [
   ("Seed Bank", "minecraft:wheat", [("hold","minecraft:wheat",64)], 250),
   ("Compost Heap", "minecraft:composter", [("hold","minecraft:composter",1),("hold","minecraft:bone_meal",16)], 250),
   ("Rooftop Hives", "minecraft:honey_bottle", [("turnin","minecraft:honey_bottle",4)], 500),
   ("Canteen Supply", "minecraft:carrot", [("turnin","minecraft:carrot",64)], 500)]),
 ("Side Jobs", "sj_market", "Salt Market Regular", "a2_trade_papers", "broker", None, [
   ("Familiar Face", "minecraft:emerald", [("stat","minecraft:traded_with_villager",50)], 500),
   ("Emerald Tithe", "minecraft:emerald_block", [("turnin","minecraft:emerald",32)], 750),
   ("Market Fixture", "minecraft:bell", [("stat","minecraft:traded_with_villager",150)], 1000)]),
 ("Side Jobs", "sj_anglers", "Pier Nine Anglers", "a2_pier_nine", "dockmaster", None, [
   ("Regular Catch", "minecraft:fishing_rod", [("stat","minecraft:fish_caught",50)], 500),
   ("Lucky Pull", "minecraft:nautilus_shell", [("hold","minecraft:nautilus_shell",1)], 750),
   ("Full Net", "minecraft:pufferfish", [("hold","minecraft:pufferfish",1),("hold","minecraft:tropical_fish",1),("hold","minecraft:salmon",1)], 1000)]),
 ("Side Jobs", "sj_ferry", "Ferry Lines", "a2_outer_wards", "dockmaster", None, [
   ("Harbor Run", "minecraft:oak_boat", [("stat","minecraft:boat_one_cm",500000)], 500),
   ("Overland Route", "minecraft:saddle", [("stat","minecraft:horse_one_cm",100000)], 750),
   ("Stable Hand", "minecraft:lead", [("hold","minecraft:saddle",1),("hold","minecraft:lead",1)], 750)]),
 ("Side Jobs", "sj_lanterns", "Lantern Makers", "a2_outer_wards", "engineer", None, [
   ("Street Lights", "minecraft:lantern", [("turnin","minecraft:lantern",32)], 500),
   ("Harbor Lights", "minecraft:sea_lantern", [("turnin","minecraft:sea_lantern",16)], 750),
   ("Neon Supply", "minecraft:glowstone", [("turnin","minecraft:glowstone",64)], 1000)]),
 ("Side Jobs", "sj_strays", "Harbor Strays", "a1_registrar", "gardener", None, [
   ("Found a Friend", "minecraft:bone", [("adv","minecraft:husbandry/tame_an_animal")], 250),
   ("Litters", "minecraft:wheat", [("stat","minecraft:animals_bred",10)], 500),
   ("Tags and Leads", "minecraft:name_tag", [("hold","minecraft:lead",1),("hold","minecraft:name_tag",1)], 500),
   ("Harbor Menagerie", "minecraft:hay_block", [("stat","minecraft:animals_bred",50)], 1000)]),
 ("Hard Contracts", "hc_watch", "The Last Watch", "a2_outer_wards", "captain", "totsugeki", [
   ("Hold the Line", "minecraft:zombie_head", [("kill","minecraft:zombie",100)], 2000),
   ("Powder Keg", "minecraft:creeper_head", [("kill","minecraft:creeper",50)], 2500),
   ("Hero of the Wards", "minecraft:white_banner", [("adv","minecraft:adventure/hero_of_the_village")], 4000),
   ("Second Chances", "minecraft:totem_of_undying", [("hold","minecraft:totem_of_undying",3)], 5000)]),
 ("Hard Contracts", "hc_survey", "Deep Survey Crew", "a3_quiet_below", "foreman", "rock_drill", [
   ("Last Shaft", "minecraft:deepslate", [("below",-58)], 2000),
   ("Survey Quota", "minecraft:diamond_block", [("turnin","minecraft:diamond",32)], 4000),
   ("Catalyst", "minecraft:sculk_catalyst", [("hold","minecraft:sculk_catalyst",1)], 3000),
   ("What Kept Time", "minecraft:echo_shard", [("kill","minecraft:warden",1)], 5000)]),
 ("Hard Contracts", "hc_drowned", "The Drowned Line", "a2_outer_wards", "dockmaster", "chugi", [
   ("Sunken Monument", "minecraft:prismarine", [("find","minecraft:monument")], 2000),
   ("Elder Watch", "minecraft:prismarine_shard", [("kill","minecraft:elder_guardian",3)], 4000),
   ("Diver's Oath", "minecraft:trident", [("hold","minecraft:trident",1)], 3000),
   ("Heart of the Bay", "minecraft:conduit", [("hold","minecraft:conduit",1)], 5000)]),
 ("Hard Contracts", "hc_ghosts", "Ghosts of the Old Net", "a3_through_the_grid", "archivist", "grave_spade", [
   ("Night Static", "minecraft:phantom_membrane", [("kill","minecraft:phantom",20)], 2000),
   ("Lost Signals", "minecraft:ender_pearl", [("kill","minecraft:enderman",100)], 4000),
   ("Burnout", "minecraft:blaze_powder", [("kill","minecraft:blaze",25)], 3000),
   ("Crying Static", "minecraft:ghast_tear", [("kill","minecraft:ghast",10)], 5000)]),
 ("Hard Contracts", "hc_vault", "The Sealed Vault", "a2_outer_wards", "archivist", "hatchet", [
   ("Trial Doors", "minecraft:trial_key", [("find","minecraft:trial_chambers")], 2000),
   ("Key Ring", "minecraft:trial_key", [("turnin","minecraft:trial_key",10)], 3000),
   ("Heavy Core", "minecraft:heavy_core", [("hold","minecraft:heavy_core",1)], 4000),
   ("Vault Breaker", "minecraft:mace", [("hold","minecraft:mace",1)], 5000)]),
 ("Hard Contracts", "hc_ironclad", "Watchhouse Ironclad", "a3_netherite_contract", "captain", "pruner", [
   ("Black Iron", "minecraft:netherite_chestplate", [("hold","minecraft:netherite_helmet",1),("hold","minecraft:netherite_chestplate",1),("hold","minecraft:netherite_leggings",1),("hold","minecraft:netherite_boots",1)], 3000),
   ("Golden Hour", "minecraft:enchanted_golden_apple", [("hold","minecraft:enchanted_golden_apple",2)], 4000),
   ("Forge Tithe", "minecraft:netherite_block", [("turnin","minecraft:netherite_ingot",4)], 5000)]),
]
FINALE_EPIC = "doto"
EPIC_LINES = {"hatchet":"Blackout District Hatchet","totsugeki":"Totsugeki, Comet Over the Bay","chugi":"Chūgi, Oath Sworn to the Tide",
 "doto":"Dotō, Tide Without a Shore","rock_drill":"Zaibatsu-Issue Rock Drill","grave_spade":"Night-Shift Grave Spade","pruner":"Rooftop Bonsai Pruner"}

# guilds: (path id, key, group, category, icon, [(rank,level,turn-in item,n, pay)])
GUILDS = [
 (2,"ro","Ronin Guild","ronin","minecraft:iron_sword",[("rotten_flesh",64),("gunpowder",32),("ender_pearl",16),("blaze_rod",16)]),
 (3,"tw","Tidewalker Guild","tidewalker","minecraft:fishing_rod",[("cod",32),("prismarine_shard",32),("nautilus_shell",8),("heart_of_the_sea",1)]),
 (4,"gl","Greenline Guild","greenline","minecraft:wheat",[("wheat",64),("baked_potato",32),("golden_carrot",16),("pumpkin_pie",32)]),
 (5,"rc","Reclamation Guild","reclamation","minecraft:iron_axe",[("#minecraft:logs",64),("stone_bricks",64),("glass",64),("iron_block",16)]),
]
