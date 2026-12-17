# Senkō UI: Market changelog

Newest first. One heading per published build, alphas and betas included. Written for players: what changed and what they'll notice. Patreon posts and the CurseForge changelog box are pasted from here.

## Unreleased
- Fixed rows and buttons lighting up on their own a few seconds after reopening a menu (the last click's flash replayed), and the balance re-counting on every open.
- Every other Market screen now matches the main menu: same size panel, Void glass, Ghost top edge and Corruption bottom edge, ZAIBATSU-OS title bar with glow, dashed rules, Tektur headings and sharp Kode Mono text on real screen pixels. Covers shop lists, categories, auction house, orders, deliveries, pay, leaderboards, transactions, sell, autosell, search box, confirm and number boxes, and every admin page.
- New palette roles on those screens: Legacy gold for headings, prices and your balance; Reclamation jade for selling, confirms and gains; Corruption for cancel, drop all and losses; Alert amber for admin and shop editor headings.
- Hover, click sounds and click flashes on every screen, plus a quick text decode when a screen opens.
- Tooltips redrawn in the same style (Void glass, Ghost frame, palette colours).
- The balance sidebar uses the new palette too.
- Main menu motion pack: opening animation (glass unrolls, edges draw in, rows slide in), text decodes from scrambled symbols, one holo scan sweep, a signal pulse that runs along the top line every few seconds, parallax light that follows your mouse, a faint 市 watermark, a sliding hover highlight with a fading trail, click flashes, a balance that counts up or down when your money changes, a live status readout (signal, node, clock; LINK UNSTABLE in storms, NO CARRIER in the Nether), Sell and the daily reward fading from corrupted magenta to jade, and a quick collapse into the top line when you close it.
- UI sounds for open, hover, click, money in, money out and close: "Harbor Terminal", a warm CRT hum, soft thump and little chirps, made for Senkō.
- New config/senkouimarket.json: reduceMotion, sounds, soundVolume.
- Edge glow now bends smoothly round the cut corners instead of stopping short.
- Fixed a crash opening /eco (light hinting measured glyphs one way and drew them another).
- Main menu: glow on MARKETS.SYS and the balance, edge lines follow the corner cuts again, and the menu fonts use light hinting so letters keep their real shapes like in the mockup.
- Main menu redrawn in the new Senkō Bay palette, pixel for pixel from the approved mockup: Void glass, Ghost cyan for menu items, Legacy gold balance and headings, Reclamation jade for daily reward and Sell, Alert amber for Admin, Corruption pink bottom edge.
- Main menu now draws on real screen pixels with Tektur and Kode Mono at native size, so text is sharp at any GUI scale (1x at 1080p/1440p, 2x at 4K).
- Renamed to Senkō UI: Market (was Market Screens).
- Author shown as [UPL] Falcon One.

## Before 0.5.0
Versions before the Alpha/Beta/Release system are listed on CurseForge.
