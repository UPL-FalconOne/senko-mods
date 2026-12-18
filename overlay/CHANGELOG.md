# Senkō UI: Overlay changelog

Newest first. One heading per published build, alphas and betas included. Written for players: what changed and what they'll notice. Patreon posts and the CurseForge changelog box are pasted from here.

## 2.2.0-a.2+26.3 (Alpha, build dd7d766)
HUD text now matches the Market screens.

- Every HUD label uses the Market's sharp text: Tektur for names, levels and big numbers, Kode Mono for small text, drawn pixel for pixel at your GUI scale instead of a scaled bitmap.
- Sizes, weights and letter spacing match the mockup on the player frame, hotbar, target, durability, day counter, info bar, Look-At, item name, boss bars, titles, scoreboard, tab list and minimap labels.
- Target frame shows its HP number beside the bar again, and the big HP number no longer crowds the percent.
- Title and subtitle get the Ghost glow from the mockup.

## 2.2.0-a.1+26.3 (Alpha, build dff5b53)
The whole HUD now matches the Market screens.

- New palette everywhere: Void glass, Ghost cyan, Corruption magenta, Reclamation jade, Legacy gold.
- Cut corners on every strip, with the neon edge lines mitred so they follow the cut cleanly.
- Player frame: level in Legacy at the top right, HP number beside the bar, absorption in gold. Numbers count up and down instead of jumping.
- Low health: the top line turns Corruption, the pulse speeds up and a warning chirp plays once.
- Hit, heal, level up and eating each get a small burst on the frame's top line.
- Hotbar: the held slot breathes softly, the slot you left keeps a fading trace, and slot changes tick.
- Target frame: names decode in when you look at something new, hits flash the frame, and it collapses into its top line when you look away.
- Durability: green, amber and magenta by condition. Repairs play a reveal on the number.
- Day counter: the number turns over with a reveal on each new day.
- Boot-up: the strips unroll from their top line, edges draw in, text decodes, then one scan line sweeps down.
- Sounds: the Market's Harbor Terminal set for joining, chat, the tab list, slot changes, toasts, titles, XP and warnings.
- Parallax light and a faint 計 watermark that drift when you turn the camera.
- Restyled vanilla pieces: boss bars, action bar, titles, scoreboard sidebar, tab list, sound subtitles, crosshair, horse jump bar and toasts.
- Each restyled vanilla piece can go back to vanilla in config/senkoui.json (styleBossBars, styleActionBar, styleTitles, styleTabList, styleSidebar, styleSubtitles, styleCrosshair, styleToasts, styleJumpBar). Also sounds, soundVolume, slotSound and reduceMotion.
- Author shown as [UPL] Falcon One.

Known issues
- The new pieces can't be moved in F7 edit mode yet.
- The crosshair stays with Dynamic Crosshair when that mod is installed.
- Toast text keeps vanilla fonts and colors (only the background is restyled).
- Tab lists that show a score (hearts or numbers) still use vanilla.
- Not tested in game yet.

## Before 2.1.0
Versions before the Alpha/Beta/Release system are listed on CurseForge.
