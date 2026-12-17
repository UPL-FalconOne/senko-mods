package com.senko.uimarket.skin;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The /eco main menu (Economy Craft's HubMenu, 5 rows).
 *
 * Dec 17: drawn pixel-for-pixel from Talon's approved "Senko Bay palette" mockup
 * (project files palette-mockup/m.html, panel 1000x760 CSS px). Every number below is a CSS pixel from that page;
 * {@link Px} maps one CSS pixel to 1 screen pixel (2 at 4K), so nothing is resampled. Colour roles:
 *   Void panels · Ghost outlines/active UI · Legacy balance + headings · Reclamation gains + selling
 *   · Corruption errors/unstable (bottom edge) · Alert warnings + admin.
 *
 * Slot map, read from Economy Craft 1.12.0 (HubUi$HubMenu.render):
 *   4 balance · 10 shop · 12 auction · 14 sell · 16 orders · 19 daily reward · 21 pay · 23 leaderboards
 *   25 item value · 28 transactions · 30 deliveries · 32 how this works · 40 close · 44 admin (admins only)
 * A button the server leaves out (disabled feature or no permission) is left out here too.
 */
final class HubSkin extends Skin {
    // Senko Bay palette (Dec 17). REC_TEXT: Reclamation is too dark for text on Void, so text uses a lighter tint.
    static final int VOID = 0x080D16, GHOST = 0x00D9F2, CORRUPTION = 0xD92D83, RECLAMATION = 0x397F75,
            REC_TEXT = 0x5FB3A5, LEGACY = 0xA99159, ALERT = 0xFFB000;
    private static final int C_GHOST = 0xFF000000 | GHOST, C_LEG = 0xFF000000 | LEGACY, C_REC = 0xFF000000 | REC_TEXT,
            C_ALERT = 0xFF000000 | ALERT, C_GRAY = 0xFF8AA3AE, C_DIM = 0xFF5B6B78, C_TXT = 0xFFDFE9EE;

    private static final Identifier BG = id("textures/gui/hub_bg.png");

    /** Grid order from the approved mockup: left column top to bottom, then right. */
    private static final int[] GRID = {10, 12, 14, 16, 21, 30, 25, 28, 23, 32};
    private static final int BALANCE = 4, SELL = 14, DAILY = 19, CLOSE = 40, ADMIN = 44;

    // Mockup geometry (CSS px)
    private static final int PW = 1000, PH = 760, CUT = 14, PAD = 28;
    private static final int GRID_X = 28, GRID_Y = 272, COL_W = 462, COL_STEP = 482, ROW_H = 66, ROWS = 5;
    private static final int BTN_Y = 694, BTN_H = 40;
    // Kode Mono is monospace: every glyph advances 0.6 em
    private static final float K14 = 8.4f, K15 = 9f, K17 = 10.2f;

    private record Entry(Px.Txt num, Px.Txt name, Hit hit, boolean sell) {}

    private final Px px = new Px(PW, PH);
    private final List<Entry> entries = new ArrayList<>();
    private Px.Txt bar, user, balLabel, amount, sym, daily, menu, close, admin;
    private boolean dailyReady, hasDaily, hasClose, hasAdmin, hasBalance, symAfter;
    private Hit closeHit, adminHit;
    private int barGlowFrom, barGlowTo;

    @Override protected Identifier background() { return BG; }
    @Override protected void drawContent(GuiGraphicsExtractor g, Font font, int mx, int my) {}

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        entries.clear();

        // Title bar: ZAIBATSU-OS // MARKETS.SYS-<ver>+<mc>
        String rest = SYS.startsWith("ZAIBATSU-OS // ") ? SYS.substring(15) : SYS;
        int dash = rest.indexOf('-'), plus = rest.indexOf('+');
        String module = dash > 0 ? rest.substring(0, dash) : rest;
        String ver = dash > 0 ? (plus > dash ? rest.substring(dash, plus) : rest.substring(dash)) : "";
        String mcv = plus > dash && dash > 0 ? rest.substring(plus) : "";
        bar = new Px.Txt("k14", 1, K14).add("ZAIBATSU-OS ", C_GRAY).add("//", C_DIM).add(" ", C_GRAY);
        barGlowFrom = bar.length();
        bar.add(module, C_GHOST);
        barGlowTo = bar.length();
        bar.add(ver, C_TXT).add(mcv, C_DIM).measure(f);
        user = new Px.Txt("k14", 1, K14).add("USER: ", C_GRAY).add(mc.player == null ? "" : upper(mc.player.getName()), C_TXT).measure(f);

        // Balance: value from the balance item's first lore line ("Balance: 12,480").
        hasBalance = present(BALANCE);
        List<Component> balLore = Ec.lore(stack(BALANCE));
        if (!balLore.isEmpty()) Ec.learn(Ec.plain(balLore.get(0)));
        balLabel = new Px.Txt("t13", 3, 0).add(balLore.isEmpty() ? "BALANCE" : labelOf(balLore.get(0)), C_LEG).measure(f);
        symAfter = Ec.symAfter() || Ec.sym().equals("\u4e21");
        // the mockup's "9,598 両": a Tektur space between the number and the symbol
        amount = new Px.Txt("t38", 0, 0).add(balLore.isEmpty() ? "" : Ec.money(balLore.get(0).getString()) + (symAfter ? " " : ""), C_LEG).measure(f);
        sym = new Px.Txt("r32", 0, 0).add(Ec.sym(), C_LEG).measure(f);
        if (hasBalance) hits.add(new Hit(36, 84, 320, 72, BALANCE));

        // Daily reward. Economy Craft marks "Ready to claim" green and "Already claimed" red.
        hasDaily = present(DAILY);
        if (hasDaily) {
            String amt = "", name = upper(stack(DAILY).getHoverName());
            dailyReady = false;
            for (Component line : Ec.lore(stack(DAILY))) {
                if (amt.isEmpty()) amt = Ec.money(line.getString());
                if (Ec.hasColor(line, ChatFormatting.GREEN)) dailyReady = true;
            }
            String money = amt.isEmpty() ? "" : "+" + (symAfter ? amt + " " + Ec.sym() : Ec.sym() + amt) + " // ";
            daily = new Px.Txt("k14", 1, K14).add(money + name + (dailyReady ? " READY // CLICK TO CLAIM" : " CLAIMED"),
                    dailyReady ? C_ALERT : C_REC).measure(f);
            hits.add(new Hit(36, 160, Math.round(16 + daily.width) + 4, 22, DAILY));
        }

        menu = new Px.Txt("t16", 3, 0).add("MAIN MENU", C_LEG).measure(f);

        // Main grid: two columns, filled top to bottom, numbered in the order shown.
        List<Integer> shown = new ArrayList<>();
        for (int s : GRID) if (present(s)) shown.add(s);
        int rows = Math.min(ROWS, Math.max(1, (shown.size() + 1) / 2));
        for (int i = 0; i < shown.size() && i < rows * 2; i++) {
            int col = i / rows, row = i % rows, slot = shown.get(i);
            boolean sell = slot == SELL;
            entries.add(new Entry(
                    new Px.Txt("k15", 1.5f, K15).add(String.format("%02d", i + 1), C_DIM).measure(f),
                    new Px.Txt("k17", 1.5f, K17).add(upper(stack(slot).getHoverName()), sell ? C_REC : C_GHOST).measure(f),
                    new Hit(GRID_X + col * COL_STEP, GRID_Y + row * ROW_H, COL_W, ROW_H, slot), sell));
        }
        for (Entry e : entries) hits.add(e.hit());

        hasClose = present(CLOSE);
        close = new Px.Txt("k15", 2, K15).add("[ " + (hasClose ? upper(stack(CLOSE).getHoverName()) : "CLOSE") + " ]", C_GHOST).measure(f);
        closeHit = new Hit(PAD, BTN_Y, Math.round(close.width) + 38, BTN_H, CLOSE);
        if (hasClose) hits.add(closeHit);
        hasAdmin = present(ADMIN);
        admin = new Px.Txt("k15", 2, K15).add("[ " + (hasAdmin ? upper(stack(ADMIN).getHoverName()) : "ADMIN") + " ]", C_ALERT).measure(f);
        int aw = Math.round(admin.width) + 38;
        adminHit = new Hit(PW - PAD - aw, BTN_Y, aw, BTN_H, ADMIN);
        if (hasAdmin) hits.add(adminHit);
    }

    @Override
    public void layout(int screenW, int screenH) {
        left = 0;
        top = 0;
        px.fit();
    }

    /** Hit boxes are in mockup pixels; mouse comes in GUI units. */
    @Override
    protected int hoveredSlotAt(double mx, double my) {
        double ux = px.ux(mx), uy = px.uy(my);
        for (Hit h : hits) if (h.in(ux, uy)) return h.slot();
        return -1;
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Font f = mc.font;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        double ux = px.ux(mouseX), uy = px.uy(mouseY);
        int k = px.k;

        px.begin(g);
        try {
            // Panel: Void glass, cut top-right + bottom-left corners
            Glass.draw(g, 0, 0, PW, PH, CUT, false, VOID);
            // Edge lines: Ghost on top, Corruption on the bottom
            // Edge lines follow the corner cuts: Ghost on top into the top-right cut, Corruption on the bottom from the bottom-left cut
            Px.edge(g, 0, PW, 0, CUT, true, GHOST, 1f, 10);
            Px.edge(g, 0, PW, PH - 2, CUT, false, CORRUPTION, 1f, 10);

            // Title bar
            bar.glow(g, f, k, PAD, 36, barGlowFrom, barGlowTo, GHOST, .5f, 8);   // MARKETS.SYS glows like the mockup
            bar.draw(g, f, k, PAD, 36);
            user.draw(g, f, k, PW - PAD - user.width, 36);
            Px.dashed(g, PAD, PW - PAD, 54, Px.argb(GHOST, .3f));

            // Balance
            if (hasBalance) {
                balLabel.draw(g, f, k, 36, 97);
                float x = 36;
                float sx = symAfter ? x + amount.width : x, ax = symAfter ? x : x + sym.width + 4;
                boolean hasSym = !sym.chars.isEmpty();
                // soft Legacy glow under the number and the symbol (mockup: text-shadow 0 0 14px at 35%)
                amount.glow(g, f, k, ax, 143, 0, amount.length(), LEGACY, .35f, 12);
                if (hasSym) sym.glow(g, f, k, sx, 143, 0, sym.length(), LEGACY, .35f, 12);
                amount.draw(g, f, k, ax, 143);
                if (hasSym) sym.draw(g, f, k, sx, 143);
            }
            if (hasDaily) {
                int dot = dailyReady ? ALERT : RECLAMATION;
                Px.glow(g, 36, 168, 44, 176, dailyReady ? ALERT : REC_TEXT, .9f, 6);
                g.fill(36, 168, 44, 176, 0xFF000000 | dot);
                daily.draw(g, f, k, 52, 176);
            }

            // MAIN MENU heading + fading Legacy rule
            menu.draw(g, f, k, 36, 244);
            int rx = Math.round(36 + menu.width + 16);
            for (int i = 0; i < 640; i += 4)
                g.fill(rx + i, 239, rx + Math.min(640, i + 4), 240, Px.argb(LEGACY, .5f * (1f - i / 640f)));

            // Grid
            for (Entry e : entries) {
                Hit h = e.hit();
                boolean hover = h.in(ux, uy);
                if (hover) {
                    g.fill(h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), Px.argb(GHOST, .10f));
                    Px.innerGlow(g, h.x() + 1, h.y() + 1, h.x() + h.w() - 1, h.y() + h.h() - 1, GHOST, .18f, 8);
                    Px.box(g, h.x(), h.y(), h.w(), h.h(), Px.argb(GHOST, .6f));
                    Px.glow(g, h.x() - 1, h.y() - 1, h.x() + 2, h.y() + h.h() + 1, GHOST, .8f, 6);
                    g.fill(h.x() - 1, h.y() - 1, h.x() + 2, h.y() + h.h() + 1, C_GHOST);
                } else if (e.sell()) {
                    g.fill(h.x(), h.y() + 18, h.x() + 3, h.y() + h.h() - 18, 0xFF000000 | RECLAMATION);
                }
                e.num().draw(g, f, k, h.x() + 19, h.y() + 38);
                e.name().draw(g, f, k, h.x() + 75, h.y() + 39);
            }

            // Footer
            Px.dashed(g, PAD, PW - PAD, 675, Px.argb(GHOST, .3f));
            if (hasClose) button(g, f, k, close, closeHit, GHOST, 0f, ux, uy);
            if (hasAdmin) button(g, f, k, admin, adminHit, ALERT, .25f, ux, uy);
        } finally {
            px.end(g);
        }

        int slot = hoveredSlotAt(mouseX, mouseY);
        if (slot >= 0) tips.render(g, f, mc, stack(slot), slot, mouseX, mouseY, g.guiWidth(), g.guiHeight());
    }

    private static void button(GuiGraphicsExtractor g, Font f, int k, Px.Txt t, Hit h, int rgb, float glow, double ux, double uy) {
        if (glow > 0) Px.glow(g, h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), rgb, glow, 10);
        if (h.in(ux, uy)) g.fill(h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), Px.argb(rgb, .16f));
        Px.box(g, h.x(), h.y(), h.w(), h.h(), 0xFF000000 | rgb);
        t.draw(g, f, k, h.x() + 19, h.y() + 25);
    }

    /** "Balance: 12,480" -> "BALANCE" */
    private static String labelOf(Component line) {
        String s = line.getString();
        int c = s.indexOf(':');
        return (c > 0 ? s.substring(0, c) : s).trim().toUpperCase(java.util.Locale.ROOT);
    }
}
