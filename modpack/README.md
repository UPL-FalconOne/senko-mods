# Senkō Modpack

The CurseForge export of the Senkō Modpack, minus anything that is rebuilt or downloaded.

- `manifest.json`: every mod by CurseForge project and file id, Minecraft and Fabric Loader versions.
- `modlist.html`: the readable mod list CurseForge shows.
- `overrides/`: config, `options.txt`, shaderpack settings. Zips (the recolor resource pack) are not kept in git.

## Rules
- Only Release builds of Senkō mods go in the CurseForge pack, installed through the CurseForge app so they show up in `manifest.json`, never dropped into `mods/` by hand.
- Never commit anything with a server address, a local file path or an account name in it. `config/buildprint/` is left out for that reason.
- Patreon packs (Alpha, Beta) are built from this one with the newer Senkō jars added to `overrides/mods/`, and are posted on Patreon only.
