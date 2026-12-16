# Senkō UI: Dispatch

A quest journal for Theseus, in the Senkō UI look.

- **Journal**: your open quests up front, grouped into Story, Guilds, Side Jobs and Hard Contracts
- **Chapters**: every chapter as a numbered chain you can open and close
- **Dossier**: the quest's story, who gave it, how to turn it in, objectives with progress bars, rewards, and what it unlocks next
- **Track** one quest (★) to keep it at the top, and **pin** up to three (◈) to Theseus's HUD tracker
- **Claim** rewards and hand in items right from the dossier
- **Recent**: what changed while you played this session
- **Classic view** opens Theseus's own screen when you need its map or the quest editor

## Requirements
- Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API
- Theseus 1.1.0
- Client-side only. The server still runs every quest the normal way.

## Install
Drop the jar in your `mods` folder next to Theseus.

## For developers
Title: `ZAIBATSU-OS // DISPATCH.SYS-<version>+<mc>`.

How it hooks in: `OpenQuestScreenMixin` catches `Gui.setScreen` whenever Theseus opens its `QuestScreen` and opens
`DispatchScreen` instead (unless Classic view was asked for). All Theseus access goes through one file,
`me.johardt.theseus.client.SenkoDispatchBridge`, which sits in Theseus's own package so it can reuse Theseus's snapshot,
icon and title code. If a Theseus update breaks the mod, that file is where to look. Actions (claim, pin, hand in, load
chapter) are sent with Theseus's own action packet, the same as its screen.

Optional quest data: add a `senko` object to a quest file. Theseus ignores it, Dispatch shows it.
```json
"senko": { "giver": "Captain Kuroda · The Last Watch", "where": "Seawall Gate", "difficulty": "fair", "section": "STORY", "turnin": "Report to the Captain" }
```
`difficulty` is trivial, easy, fair, hard or deadly. Without `section`, chapters named Act…/Arrival… go under STORY and
…Guild under GUILDS. The Senkō questline generator writes `giver` and `difficulty` (quests/full-v1/dispatch_meta.py).

Player settings (tracked quest, open sections, tab) live in `config/senkoui-dispatch.json`.

### Build
Copy `theseus-fabric-26.3-1.1.0.jar` from the mods folder into `libs/` (jars are not in git), then `./gradlew build`
with JDK 25. Output: `build/libs/senkoui-dispatch-<ver>.jar`.
