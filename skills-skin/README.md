# Senkō UI: Skill Trees

Client-side companion mod for Pufferfish's Skills 0.19.2 (MC 26.3, Fabric). Replaces the skills screen with
Talon's chosen design **B "Dossier"** (mockups: project files `puffish-skills/skin-mockups/`):

- spec rail on the left (three specs, points per spec, points available, XP to next level)
- one spec's talents in the middle, each talent ONE card with rank pips and an n/N counter (ranks merged)
- details of the hovered talent on the right: live rank, requirement lines only while unmet, "To unlock" checklist, Learn button
- reachable-but-unaffordable talents dimmed with a dashed border ("25 PTS" / "NO POINTS"); Black Protocols show SEALED until learnable
- click a card (or Learn) = learn the next rank (sends Pufferfish's own SkillClickOutPacket; the server still checks everything)
- Tab = next spec; the skills key or Esc closes

How it hooks in: `SkillsClientModMixin` cancels `SkillsClientMod.openScreen` and opens `SenkoSkillsScreen` when every
category follows the Senkō layout (`Tree.parse`: specs at x = -260/0/260, tier n at y = -48n, ranks 32 apart). Any
other tree falls back to Pufferfish's own screen.

Spec names aren't in Pufferfish's data, so they're listed in `SenkoSkillsScreen.SPECS` by category id. Add a line
there when a new path is added.

## Build
Copy `puffish_skills-0.19.2-26.3-fabric.jar` from the mods folder into `libs/` (jars are not in git), then
`./gradlew build` with JDK 25. Output: `build/libs/senkoui-skills-<ver>.jar`.

`tools/LayoutCheck.java` runs the tree parser and tooltip clean-up against a tree folder offline
(classpath from `./gradlew printCp` plus `build/classes/java/main`).
