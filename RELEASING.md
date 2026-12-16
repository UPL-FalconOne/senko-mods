# Releasing

Every Senkō project ships through three channels. The channel is a label on a build, not a branch.

| Channel | Who gets it | Where | Version example |
| --- | --- | --- | --- |
| Alpha | Paid Patreon members | Patreon post, paid tier | `2.1.0-a.1+26.4` |
| Beta | All Patreon members (free and paid) | Patreon post, "All members" | `2.1.0-b.1+26.4` |
| Release | Everyone | CurseForge, file type Release | `2.1.0+26.4` |

Everything that reaches Alpha reaches a free Release within 90 days of its first alpha, or the Patreon gets a post saying why it slipped. Nothing is paid-only for good. This keeps us inside the spirit of the Minecraft EULA, which bars selling mods: Patreon members pay for supporting the work and getting it early, not for the mod.

## Branches

- `26.3`, `26.4`: one branch per Minecraft version. `main` mirrors the newest version everything is released on.
- No `alpha` or `beta` branches.
- Alpha: built from the working branch (`claude/...`) with its pull request still open.
- Beta: the pull request is merged into the MC branch. From then on, that mod takes fixes only until it is released.
- Release: same commit as the last beta, suffix dropped.
- Never push straight to `26.3`, `26.4` or `main`. Always a pull request that Falcon One merges.

## Version numbers

`MAJOR.MINOR.PATCH[-a.N | -b.N]+MC`

- `a` = alpha, `b` = beta. Lowercase, with a dot before the number (`-a.1`, never `-a1` or `-A1`), so `a.10` sorts after `a.9` and Fabric Loader orders alpha < beta < release.
- MINOR goes up for new features, PATCH for fixes only. The `a`/`b` counter restarts with each new MINOR.
- `+MC` is the Minecraft version the jar is built for, and it is part of `mod_version` (`mod_version=2.1.0-a.1+26.3`). Both MC builds of a mod share the same number.
- Set it in one place: `mod_version` in the mod's `gradle.properties`. `fabric.mod.json` reads it. Paths keeps it in `senko-paths/VERSION`.
- Jar and zip names carry the full version: `senkoui-2.1.0-b.1+26.4.jar`, `Senko_Paths-0.1.0-a.1+26.3.zip`.

## Build records

Every published build is traceable to the exact commit it came from.

- Each `CHANGELOG.md` heading names the version, date and commit: `## 2.1.0-b.1+26.4 (2026-12-20, commit 1634a71)`.
- Tag name, if one is made: `<project>-<version without +MC>-mc<MC>`, for example `overlay-2.1.0-b.1-mc26.4`. Projects: `overlay`, `market`, `skills`, `dispatch`, `paths`, `modpack`. Cloud sessions can't push tags to this repo, so tags are optional; the changelog line is the record.
- No jars on GitHub. CurseForge is the only public download, so every download counts there.

## Changelog

Every project folder has `CHANGELOG.md`. Newest on top, one heading per published build. Write for players. Patreon posts and the CurseForge changelog box are pasted from it. Work not yet published goes under `## Unreleased`.

## Names

Public name: **[UPL] Falcon One**. Use it in `authors`, LICENSE files, listings and manifests. Never put the author's real name in code, comments, commit messages, file paths or listings.

## Tier checklists

A build enters a tier only when every box for that tier and the ones before it is ticked.

### Alpha (paid Patreon)
Unfinished features, placeholder art and config or save data that may change are all fine here.
- [ ] Source is in this repo on a branch with an open pull request
- [ ] Builds cleanly; loads in the test instance on the target MC version
- [ ] Joins a world without crashing; leave and rejoin works
- [ ] Every new screen or HUD element opened at least once in game
- [ ] Version ends in `-a.N+MC`; jar name matches; changelog heading names the commit
- [ ] CHANGELOG entry, with a Known issues list
- [ ] LICENSE.txt is All Rights Reserved, credits [UPL] Falcon One, has the Patreon line
- [ ] Patreon post lists MC version, required mods with versions, and "back up your world first"

### Beta (all Patreon members)
The line is feature complete. Only fixes from the first beta on.
- [ ] Pull request merged into the MC branch
- [ ] No known crash; no known bug that loses items, progress or world data
- [ ] No errors from this mod in `latest.log` over a 30 minute session
- [ ] Config format final, or old configs upgrade on their own
- [ ] Works with each optional mod both installed and missing
- [ ] Keybinds don't clash with the modpack's
- [ ] No visible FPS drop: F3 FPS at the same spot with and without the mod
- [ ] GUI scale 1, 2, 3, 4 and Auto
- [ ] 1920x1080, a 1280x720 window, and resizing the window while a screen is open
- [ ] Full modpack loaded, Sodium and Iris on
- [ ] Fresh world, and a world that ran the previous version
- [ ] Server-side pieces (Market, Dispatch, Paths): a dedicated server with two players
- [ ] Mod Menu shows the right name, icon, description, author and license
- [ ] Required mods and minimum versions set in `fabric.mod.json` and listed in the changelog
- [ ] Spelling pass on all player-facing text (Senkō with the macron)
- [ ] Player README and CurseForge description drafted

### Release (CurseForge)
- [ ] 7 days since the last beta with no new blocker (14 for a project's first release)
- [ ] Release jar is the last beta's code with only the version changed
- [ ] Built for every MC version the modpack runs, plus the newest MC version once its required mods support it
- [ ] Mod id unchanged, so existing installs and configs carry over
- [ ] CurseForge: description, 400x400 logo, screenshots, license All Rights Reserved, categories, Relations (required and optional mods)
- [ ] Listing never calls anything "exclusive" or "paid"; Patreon link only at the bottom, worded as support and early access
- [ ] Inside the 90-day promise, or the Patreon post about the delay is up
- [ ] Changelog heading names the release commit
- [ ] Modpack updated through the CurseForge app
- [ ] Release note posted to Patreon (All members)

### Hotfix
A crash or data-loss bug in a Release can go straight to CurseForge as a PATCH (`2.1.1+26.4`) after an in-game test, skipping Alpha and Beta.
