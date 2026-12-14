# Senkō UI: Skill Trees

A new skills screen for Pufferfish's Skills, built for Senkō Paths.

- Your specs down the left, with points spent and XP to the next level
- One spec's talents in the middle, each as a single card with rank pips
- Hover a talent to see its details and what you still need to unlock it
- Click a card (or Learn) to put a point in. Tab flips to the next spec.
- Black Protocols stay sealed until you can take one

Trees that don't follow the Senkō layout open in Pufferfish's normal screen, so other skill packs keep working.

## Requirements
- Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API
- Pufferfish's Skills 0.19.2
- Client-side only. The server still checks every point you spend.

## Install
Drop the jar in your `mods` folder next to Pufferfish's Skills.

## For developers
Title: `ZAIBATSU-OS // PATHS.SYS-<version>+<mc>`. Mockups: project files `puffish-skills/skin-mockups/` (design B "Dossier").

How it hooks in: `SkillsClientModMixin` cancels `SkillsClientMod.openScreen` and opens `SenkoSkillsScreen` when every
category follows the Senkō layout (`Tree.parse`: specs at x = -260/0/260, tier n at y = -48n, ranks 32 apart). Any
other tree falls back to Pufferfish's own screen.

Spec names aren't in Pufferfish's data, so they're listed in `SenkoSkillsScreen.SPECS` by category id. Add a line
there when a new path is added.

### Build
Copy `puffish_skills-0.19.2-26.3-fabric.jar` from the mods folder into `libs/` (jars are not in git), then
`./gradlew build` with JDK 25. Output: `build/libs/senkoui-skills-<ver>.jar`.

`tools/LayoutCheck.java` runs the tree parser and tooltip clean-up against a tree folder offline
(classpath from `./gradlew printCp` plus `build/classes/java/main`).
