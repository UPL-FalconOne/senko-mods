# Senkō UI

**Plays like an RPG. Glows like Tokyo.**

Senkō UI is a family of Fabric mods that give Minecraft a neon, cyberpunk-city interface. They were made for the Senkō Bay SMP, and every piece works on its own, so grab the ones you want.

## The mods

| Mod | What you get | Needs |
| --- | --- | --- |
| [Senkō UI: Overlay](overlay/) | A full HUD makeover: unit frames for you and your target, a two-row hotbar, durability panel, day counter, info bar, look-at tab, chat, minimap frame and a boot-up animation. Move and resize everything with F7. | Fabric API |
| [Senkō UI: Market Screens](market-screens/) | EconomyCraft's shops, auction house, orders and sell menus, redrawn as Senkō terminals | Fabric API, EconomyCraft 1.12.0 |
| [Senkō UI: Skill Trees](skill-trees/) | A new skills screen for Pufferfish's Skills: specs on the left, talents in the middle, details on the right | Fabric API, Pufferfish's Skills 0.19.2 |
| [Senkō UI: Dispatch](dispatch/) | A quest journal for Theseus: open quests grouped by type, a dossier for each one, track and pin to the HUD | Fabric API, Theseus 1.1.0 |

All three run on Minecraft 26.3 with Fabric Loader 0.20.1 or newer. Overlay also has a 26.4 version. They're client-side, so you only need them on your own game, not the server.

## Senkō Paths

[Senkō Paths](senko-paths/) is the gameplay side: five WoW-style talent trees for Pufferfish's Skills, and a datapack that has every player pick one path.

- **Deepcore**: mining
- **Ronin**: combat
- **Tidewalker**: fishing and the sea
- **Greenline**: farming and food
- **Reclamation**: logging and salvage

Paths goes on the server (or your single-player world). It needs Pufferfish's Skills 0.19.2 and Puffish Attributes 0.8.4. Pair it with Skill Trees for the Senkō-styled screen.

## Installing

1. Install Fabric Loader for your Minecraft version.
2. Drop Fabric API and the mods' requirements into your `mods` folder.
3. Drop the Senkō UI jars you want in there too.
4. Launch. Overlay's boot animation plays the first time you join a world.

You'll know you're on Senkō UI when the title bar of a screen reads something like `ZAIBATSU-OS // MARKETS.SYS-0.3.17+26.3`. That's the mod and its version, handy for bug reports.

## For developers
Branches, build steps and house rules are in [CONTRIBUTING.md](CONTRIBUTING.md).
