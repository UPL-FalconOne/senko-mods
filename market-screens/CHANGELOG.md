# Senkō UI: Market changelog

Newest first. One heading per published build, alphas and betas included. Written for players: what changed and what they'll notice. Patreon posts and the CurseForge changelog box are pasted from here.

## Unreleased

## 0.8.0-a.3+26.3 (2026-12-18, commit 0fd0b9a) - Alpha
The Senkō Bay redesign. Every /eco screen is redrawn in the new palette, pixel for pixel, with motion and sound.

**New look**
- New Senkō Bay palette everywhere: Void glass panels, Ghost cyan for menus, Legacy gold for headings, prices and your balance, Reclamation jade for selling, confirms and gains, Corruption magenta for cancel, losses and the bottom edge, Alert amber for admin.
- Every screen draws on real screen pixels with Tektur headings and Kode Mono text at native size, so text stays sharp at any GUI scale (1x at 1080p and 1440p, 2x at 4K).
- All screens share one panel: the same size, glass, glowing top and bottom edges that bend round the cut corners, the ZAIBATSU-OS title bar and dashed rules. Covers the main menu, shop lists and categories, auction house, orders, deliveries, pay, leaderboards, transactions, sell, autosell, the search box, confirm and number boxes, and every admin page.
- Tooltips and the balance sidebar use the new palette too.

**Motion**
- Main menu: glass unrolls and the edges draw in when it opens, text decodes from scrambled symbols, one holo scan sweep, a signal pulse along the top line every few seconds, light that follows your mouse, a faint 市 watermark, a hover highlight that slides between rows, and a quick collapse into the top line when you close it.
- Your balance counts up or down when your money changes, with the difference floating above it.
- A live status readout next to your name: signal, node and clock, LINK UNSTABLE in storms, NO CARRIER in the Nether.
- Sell and the daily reward fade from corrupted magenta to jade as the menu opens.
- Every other screen: a quick text decode on open, hover highlights and click flashes.

**Sound**
- "Harbor Terminal" UI sounds made for Senkō: open, hover, click, money in, money out and close.

**Settings**
- New config/senkouimarket.json: reduceMotion (turns the animations off), sounds, soundVolume (default 0.5).

**Other**
- Renamed to Senkō UI: Market (was Market Screens). Author shown as [UPL] Falcon One.

**Known issues**
- English only. EconomyCraft menus in other languages stay as plain chests.
- The Deliveries "waiting" and "failed" badges from the design aren't in yet.
- A failed purchase doesn't flash red. The client can't tell a failure from a success.
- The balance sidebar can't be moved yet.
- Windows smaller than about 1040x800 pixels draw the menus at a fractional scale, so text there is a little soft.
- Minecraft 26.3 only for now. The 26.4 build comes later.

## Before 0.5.0
Versions before the Alpha/Beta/Release system are listed on CurseForge.
