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
public final class HubSkin extends Skin {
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

    // ---- motion (Dec 17). Times in seconds since this menu opened; Config.reduceMotion skips straight to the end.
    private static final Identifier WM_1 = id("textures/gui/watermark_ichi_1.png"), WM_2 = id("textures/gui/watermark_ichi_2.png"),
            SPOT = id("textures/gui/sheen_spot.png");
    private long openNanos = System.nanoTime(), lastFrame;
    private static long lastBalance = Long.MIN_VALUE;          // survives reopening, so a sale shows as a tick next time
    private long tickFrom, tickTo;
    private float tickStart = -1;
    private String balDigits = "";
    private float hlX, hlY, hlA, ghostX, ghostY, ghostStart = -9, parX, parY;
    private Entry hoverEntry;
    private int flashSlot = -1;
    private float flashStart = -9, ringStart = -9, ringX;
    private Px.Txt status;
    private String statusText = "";
    private int statusColor;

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
        balDigits = balLore.isEmpty() ? "" : Ec.money(balLore.get(0).getString());
        long bal = parseMoney(balDigits);
        if (bal != Long.MIN_VALUE) {
            if (lastBalance != Long.MIN_VALUE && bal != lastBalance && motion()) {
                tickFrom = lastBalance;
                tickTo = bal;
                tickStart = now();
                Sfx.play(bal > lastBalance ? "coin" : "error");
            }
            lastBalance = bal;
        }
        amount = new Px.Txt("t38", 0, 0).add(balDigits + (symAfter ? " " : ""), C_LEG).measure(f);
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
    protected void opened() {
        openNanos = System.nanoTime();
        hoverEntry = null;
        hlA = 0;
        // Timers below are measured from the open, so leftovers from the last visit would replay mid-screen
        // (Dec 17 bug: the last clicked row lit up a few seconds after reopening, the balance re-counted).
        flashSlot = -1;
        flashStart = -9;
        ringStart = -9;
        ghostStart = -9;
        tickStart = -1;
        Sfx.play("open");
    }

    @Override
    protected float now() {
        return com.senko.uimarket.Config.INSTANCE.reduceMotion ? 99f : (System.nanoTime() - openNanos) / 1e9f;
    }

    @Override
    public Click click(double mouseX, double mouseY, int button, boolean shift) {
        Click c = super.click(mouseX, mouseY, button, shift);
        if (c != null) {
            flashSlot = c.slot();
            flashStart = now();
            ringStart = flashStart;
            ringX = (float) Math.max(40, Math.min(PW - 60, px.ux(mouseX)));
        }
        return c;
    }

    @Override
    public void layout(int screenW, int screenH) {
        left = 0;
        top = 0;
        px.fit();
    }

    // Hit boxes are in mockup pixels and hoveredSlotAt converts itself, so the base's unit conversion is skipped.
    @Override protected double toUX(double guiX) { return guiX; }
    @Override protected double toUY(double guiY) { return guiY; }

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
        K = k;                                   // tooltips use the same font scale
        float t = now();
        long nowN = System.nanoTime();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (nowN - lastFrame) / 1e9f);
        lastFrame = nowN;
        boolean mo = motion();

        // hovered row (for the trace and the hover sound)
        Entry hov = null;
        for (Entry e : entries) if (e.hit().in(ux, uy)) hov = e;
        if (hov != hoverEntry) {
            if (hov != null) Sfx.play("hover");
            if (hoverEntry != null && hov != null) { ghostX = hlX; ghostY = hlY; ghostStart = t; }
            if (hoverEntry == null && hov != null) { hlX = hov.hit().x(); hlY = hov.hit().y(); }
            hoverEntry = hov;
        }
        float follow = mo ? 1f - (float) Math.exp(-dt * 28f) : 1f;
        if (hov != null) { hlX += (hov.hit().x() - hlX) * follow; hlY += (hov.hit().y() - hlY) * follow; }
        hlA += ((hov != null ? 1f : 0f) - hlA) * (mo ? 1f - (float) Math.exp(-dt * 20f) : 1f);

        // parallax: mouse offset from the panel centre, smoothed
        float tx = mo ? (float) Px.clamp01((float) (ux / PW)) - 0.5f : 0, ty = mo ? (float) Px.clamp01((float) (uy / PH)) - 0.5f : 0;
        parX += (tx * 14f - parX) * (1f - (float) Math.exp(-dt * 6f));
        parY += (ty * 10f - parY) * (1f - (float) Math.exp(-dt * 6f));

        updateStatus(mc, f, t);

        px.begin(g);
        try {
            // ---- 1 boot-in: glass unrolls from the top, edges draw in, content fades up in a stagger
            float reveal = Px.easeOut(t / 0.32f);
            g.enableScissor(-40, -40, PW + 40, Math.round(-40 + reveal * (PH + 80)));
            Glass.draw(g, 0, 0, PW, PH, CUT, false, VOID);
            // 5 parallax light + 7 watermark, inside the glass
            g.enableScissor(0, 0, PW, PH);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SPOT, Math.round(-80 + parX * 3), Math.round(-140 + parY * 3), 0f, 0f, 760, 620, 512, 512, 512, 512);
            int wmx = Math.round(PW - 30 - 360 - parX * 0.6f), wmy = Math.round(PH - 70 - 360 - parY * 0.6f);
            if (k >= 2) g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, WM_2, wmx, wmy, 0f, 0f, 360, 360, 720, 720, 720, 720);
            else g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, WM_1, wmx, wmy, 0f, 0f, 360, 360, 360, 360);
            // 6 holo scan: one band sweeps down once
            float sp = (t - 0.15f) / 0.7f;
            if (sp > 0f && sp < 1f) {
                int by = Math.round(-90 + sp * 850);
                float fade = sp > 0.9f ? (1f - sp) / 0.1f : 1f;
                g.fillGradient(0, by, PW, by + 63, 0, Px.argb(GHOST, .07f * fade));
                g.fillGradient(0, by + 63, PW, by + 86, Px.argb(GHOST, .07f * fade), Px.argb(GHOST, .18f * fade));
                g.fillGradient(0, by + 86, PW, by + 90, Px.argb(GHOST, .18f * fade), 0);
            }
            g.disableScissor();
            g.disableScissor();

            float pT = Px.easeOut(t / 0.28f), pB = Px.easeOut((t - 0.12f) / 0.28f);
            if (pT > 0) {
                g.enableScissor(-40, -40, Math.round(-40 + pT * (PW + 80)), PH + 40);
                Px.edge(g, 0, PW, 0, CUT, true, GHOST, 1f, 10);
                g.disableScissor();
            }
            if (pB > 0) {
                g.enableScissor(-40, -40, Math.round(-40 + pB * (PW + 80)), PH + 40);
                Px.edge(g, 0, PW, PH - 2, CUT, false, CORRUPTION, 1f, 10);
                g.disableScissor();
            }
            // 2 signal pulse: a bright spot runs along the top line and down the cut every 5 s
            if (mo && t > 1f) pulse(g, ((t - 1f) % 5f) / 5f);
            // 9 click confirm ring on the top line
            float rp = (t - ringStart) / 0.5f;
            if (mo && rp >= 0 && rp < 1) spot(g, ringX, 1, 18 + rp * 160, 1f - rp, GHOST);

            // Title bar
            Px.A = Px.easeOut((t - 0.12f) / 0.25f);
            Px.C = cipher(t, 0.12f);
            bar.glow(g, f, k, PAD, 36, barGlowFrom, barGlowTo, GHOST, .5f, 8);
            bar.draw(g, f, k, PAD, 36);
            float ux0 = PW - PAD - user.width;
            user.draw(g, f, k, ux0, 36);
            if (status != null) {
                boolean bad = statusColor == (0xFF000000 | CORRUPTION);
                float blink = bad && mo && (System.currentTimeMillis() % 1600) / 1600f > 0.4f && (System.currentTimeMillis() % 1600) / 1600f < 0.44f ? 0.2f : 1f;
                float a0 = Px.A;
                Px.A = a0 * blink;
                status.draw(g, f, k, ux0 - 24 - status.width, 36);
                Px.A = a0;
            }
            Px.dashed(g, PAD, PW - PAD, 54, Px.argb(GHOST, .3f));

            // Balance (3 balance tick: counts to the new value, jade up / magenta down, delta rises)
            Px.A = Px.easeOut((t - 0.18f) / 0.25f);
            Px.C = cipher(t, 0.18f);
            if (hasBalance) {
                balLabel.draw(g, f, k, 36, 97);
                float x = 36;
                Px.Txt amt = amount;
                int flashCol = 0;
                float tp = tickStart < 0 ? 2f : (t - tickStart) / 0.65f;
                if (tp < 1.8f) {
                    float e = Px.easeOut(tp);
                    long v = tickFrom + Math.round((tickTo - tickFrom) * e);
                    int to = tickTo > tickFrom ? (0xFF000000 | REC_TEXT) : (0xFF000000 | CORRUPTION);
                    flashCol = Px.lerpColor(to, C_LEG, Px.clamp01((tp - 1f) / 0.8f));
                    amt = new Px.Txt("t38", 0, 0).add(group(v) + (symAfter ? " " : ""), flashCol).measure(f);
                }
                float sx = symAfter ? x + amt.width : x, ax = symAfter ? x : x + sym.width + 4;
                boolean hasSym = !sym.chars.isEmpty();
                int glowRgb = flashCol != 0 ? flashCol & 0xFFFFFF : LEGACY;
                float glowA = flashCol != 0 ? .8f : .35f;
                amt.glow(g, f, k, ax, 143, 0, amt.length(), glowRgb, glowA, 12);
                if (hasSym) sym.glow(g, f, k, sx, 143, 0, sym.length(), LEGACY, .35f, 12);
                amt.draw(g, f, k, ax, 143);
                if (hasSym) sym.draw(g, f, k, sx, 143);
                if (tp < 1.8f && tickTo != tickFrom) {
                    long d = tickTo - tickFrom;
                    Px.Txt dl = new Px.Txt("t16", 1, 0).add((d > 0 ? "+" : "-") + group(Math.abs(d)) + " " + Ec.sym(),
                            d > 0 ? (0xFF000000 | REC_TEXT) : (0xFF000000 | CORRUPTION)).measure(f);
                    float a0 = Px.A;
                    Px.A = a0 * (tp < 1f ? Px.clamp01(tp * 5f) : Px.clamp01((1.8f - tp) / 0.8f));
                    dl.draw(g, f, k, sx + sym.width + 18, Math.round(140 - 14 * Px.easeOut(tp / 1.2f)));
                    Px.A = a0;
                }
            }
            if (hasDaily) {
                // 12 restored reveal: corrupted magenta, a white flash, then clean jade
                float rv = mo ? (t - 0.5f) / 1.4f : 2f;
                int dotC = dailyReady ? (0xFF000000 | ALERT) : revealColor(rv, 0xFF000000 | RECLAMATION);
                Px.glow(g, 36, 168, 44, 176, dailyReady ? ALERT : (revealColor(rv, 0xFF000000 | REC_TEXT) & 0xFFFFFF), .9f, 6);
                g.fill(36, 168, 44, 176, Px.mul(dotC));
                if (dailyReady) daily.draw(g, f, k, 52, 176);
                else daily.drawColored(g, f, k, 52, 176, revealColor(rv, C_REC));
            }

            // MAIN MENU heading + fading Legacy rule (wipes in)
            Px.A = Px.easeOut((t - 0.22f) / 0.25f);
            Px.C = cipher(t, 0.22f);
            menu.draw(g, f, k, 36, 244);
            int rx = Math.round(36 + menu.width + 16);
            int rl = Math.round(640 * Px.easeOut((t - 0.26f) / 0.3f));
            for (int i = 0; i < rl; i += 4)
                g.fill(rx + i, 239, rx + Math.min(rl, i + 4), 240, Px.mul(Px.argb(LEGACY, .5f * (1f - i / 640f))));

            // 8 cursor trace: one highlight slides between rows, the last spot fades behind it
            Px.A = 1f;
            Px.C = 1f;
            float gp = (t - ghostStart) / 0.35f;
            if (mo && gp >= 0 && gp < 1) Px.box(g, Math.round(ghostX), Math.round(ghostY), COL_W, ROW_H, Px.argb(GHOST, .35f * (1 - gp)));
            if (hlA > 0.02f) {
                int hx = Math.round(hlX), hy = Math.round(hlY);
                Px.A = hlA;
                g.fill(hx, hy, hx + COL_W, hy + ROW_H, Px.mul(Px.argb(GHOST, .10f)));
                Px.innerGlow(g, hx + 1, hy + 1, hx + COL_W - 1, hy + ROW_H - 1, GHOST, .18f, 8);
                Px.box(g, hx, hy, COL_W, ROW_H, Px.argb(GHOST, .6f));
                Px.glow(g, hx - 1, hy - 1, hx + 2, hy + ROW_H + 1, GHOST, .8f, 6);
                g.fill(hx - 1, hy - 1, hx + 2, hy + ROW_H + 1, Px.mul(C_GHOST));
                Px.A = 1f;
            }

            // Grid rows: staggered fade + slide in
            for (int i = 0; i < entries.size(); i++) {
                Entry e = entries.get(i);
                Hit h = e.hit();
                int col = h.x() > GRID_X ? 1 : 0, row = (h.y() - GRID_Y) / ROW_H;
                float rp2 = Px.easeOut((t - 0.26f - (row + col * 2) * 0.025f) / 0.2f);
                Px.A = rp2;
                Px.C = cipher(t, 0.26f + (row + col * 2) * 0.025f);
                float slide = -8f * (1f - rp2);
                float fp = (t - flashStart) / 0.18f;
                if (h.slot() == flashSlot && fp >= 0 && fp < 1) g.fill(h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), Px.argb(GHOST, .35f * (1 - fp)));
                if (e.sell() && hoverEntry != e) {
                    g.fill(h.x(), h.y() + 18, h.x() + 3, h.y() + h.h() - 18, Px.mul(revealColor(mo ? (t - 0.5f) / 1.4f : 2f, 0xFF000000 | RECLAMATION)));
                }
                e.num().draw(g, f, k, h.x() + 19 + slide, h.y() + 38);
                if (e.sell()) e.name().drawColored(g, f, k, h.x() + 75 + slide, h.y() + 39, revealColor(mo ? (t - 0.5f) / 1.4f : 2f, C_REC));
                else e.name().draw(g, f, k, h.x() + 75 + slide, h.y() + 39);
            }

            // Footer
            Px.A = Px.easeOut((t - 0.5f) / 0.25f);
            Px.C = cipher(t, 0.5f);
            Px.dashed(g, PAD, PW - PAD, 675, Px.argb(GHOST, .3f));
            if (hasClose) button(g, f, k, close, closeHit, GHOST, 0f, ux, uy, flashSlot == CLOSE ? (t - flashStart) / 0.18f : 9f);
            if (hasAdmin) button(g, f, k, admin, adminHit, ALERT, .25f, ux, uy, flashSlot == ADMIN ? (t - flashStart) / 0.18f : 9f);
        } finally {
            Px.A = 1f;
            Px.C = 1f;
            px.end(g);
        }

        int slot = hoveredSlotAt(mouseX, mouseY);
        if (slot >= 0) tips.render(g, f, mc, stack(slot), slot, mouseX, mouseY, g.guiWidth(), g.guiHeight());
    }

    /** 13 cipher reveal: share of a line already decoded, starting just after the line fades in. */
    private static float cipher(float t, float start) {
        return motion() ? Px.clamp01((t - start - 0.05f) / 0.35f) : 1f;
    }

    // ---------------------------------------------------------------- 17 close: collapse into the top line

    private static long closeNanos = 0;
    private static HubSkin last;

    /** Called as the hub screen goes away. */
    void startClose() {
        if (!motion()) return;
        closeNanos = System.nanoTime();
        last = this;
        Sfx.play("close");
    }

    /** HUD layer: draws the collapse for 0.16 s after the menu closed to the world. */
    public static void drawClosing(GuiGraphicsExtractor g) {
        if (closeNanos == 0 || last == null) return;
        float t = (System.nanoTime() - closeNanos) / 1e9f;
        Minecraft mc = Minecraft.getInstance();
        if (t > 0.16f || mc.gui.screen() != null) { closeNanos = 0; return; }
        HubSkin h = last;
        h.px.fit();
        h.px.begin(g);
        try {
            float c = Px.easeOut(t / 0.1f);                     // glass folds up into the line
            int bottom = Math.max(2, Math.round(PH * (1f - c)));
            Px.A = 1f - c * 0.6f;
            if (bottom > 4) {
                g.enableScissor(-40, -40, PW + 40, bottom);
                Glass.draw(g, 0, 0, PW, PH, CUT, false, VOID);
                g.disableScissor();
                Px.edge(g, 0, PW, bottom - 2, 0, false, CORRUPTION, 1f - c, 8);
            }
            float s = Px.easeOut((t - 0.08f) / 0.08f);          // then the line shrinks to the centre and fades
            int half = Math.round((PW / 2f) * (1f - s));
            g.enableScissor(PW / 2 - half - 12, -40, PW / 2 + half + 12, PH + 40);
            Px.edge(g, 0, PW, 0, CUT, true, GHOST, 1f - s, 10);
            g.disableScissor();
        } finally {
            Px.A = 1f;
            h.px.end(g);
        }
    }

    /** 12: corrupted magenta -> white flash -> the restored colour, over u = 0..1. */
    private static int revealColor(float u, int restored) {
        int bad = 0x8CD92D83;
        if (u <= 0.35f) return bad;
        if (u <= 0.5f) return Px.lerpColor(bad, 0xFFFFFFFF, (u - 0.35f) / 0.15f);
        return Px.lerpColor(0xFFFFFFFF, restored, (u - 0.5f) / 0.5f);
    }

    /** 2: signal pulse, phase 0..1 of a 5 s cycle (moving for the first 34%). */
    private static void pulse(GuiGraphicsExtractor g, float ph) {
        if (ph >= 0.38f) return;
        float L = PW - CUT + CUT * 1.4142f;
        float d = Math.min(1f, ph / 0.34f) * L;
        float a = ph < 0.03f ? ph / 0.03f : ph > 0.34f ? 1f - (ph - 0.34f) / 0.04f : 1f;
        float x, y;
        if (d <= PW - CUT) { x = d; y = 1; } else { float q = (d - (PW - CUT)) / 1.4142f; x = PW - CUT + q; y = 1 + q; }
        spot(g, x, y, 35, a, GHOST);
    }

    /** A soft bright spot on an edge line: white core, Ghost halo, half-width r. */
    private static void spot(GuiGraphicsExtractor g, float cx, float cy, float r, float a, int rgb) {
        if (a <= 0) return;
        int x0 = Math.round(cx - r), x1 = Math.round(cx + r), y = Math.round(cy);
        for (int x = x0; x < x1; x += 2) {
            float u = 1f - Math.abs(x + 1 - cx) / r;
            if (u <= 0) continue;
            g.fill(x, y - 3, x + 2, y + 4, Px.argb(rgb, a * .25f * u * u));
            g.fill(x, y - 1, x + 2, y + 2, Px.argb(rgb, a * .9f * u));
            if (u > 0.7f) g.fill(x, y - 1, x + 2, y + 1, Px.argb(0xFFFFFF, a * (u - 0.7f) / 0.3f));
        }
    }

    private static void button(GuiGraphicsExtractor g, Font f, int k, Px.Txt t, Hit h, int rgb, float glow, double ux, double uy, float flash) {
        if (glow > 0) Px.glow(g, h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), rgb, glow, 10);
        if (h.in(ux, uy)) g.fill(h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), Px.mul(Px.argb(rgb, .16f)));
        if (flash >= 0 && flash < 1) g.fill(h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), Px.argb(rgb, .35f * (1 - flash)));
        Px.box(g, h.x(), h.y(), h.w(), h.h(), 0xFF000000 | rgb);
        t.draw(g, f, k, h.x() + 19, h.y() + 25);
    }

    /** "12,480" or "12,480.50" -> 12480 (whole units), or MIN_VALUE when there is no number. */
    private static long parseMoney(String s) {
        String d = s.replaceAll("[^0-9.]", "");
        int dot = d.indexOf('.');
        if (dot >= 0) d = d.substring(0, dot);
        if (d.isEmpty()) return Long.MIN_VALUE;
        try { return Long.parseLong(d); } catch (NumberFormatException e) { return Long.MIN_VALUE; }
    }

    /** Same grouping as the server's number: thousands commas. */
    private static String group(long v) { return String.format(java.util.Locale.ROOT, "%,d", v); }

    // ---------------------------------------------------------------- status line (11)

    /** Old-net readout that reacts to the world: storm, dimension, depth and the in-game clock. */
    private void updateStatus(Minecraft mc, Font f, float t) {
        String text;
        int color = C_GRAY;
        var lvl = mc.level;
        int idx = (int) ((System.currentTimeMillis() / 4000) % 4);
        if (lvl == null) text = "OFFLINE";
        else if (lvl.dimension() == net.minecraft.world.level.Level.NETHER) { text = "NO CARRIER"; color = 0xFF000000 | CORRUPTION; }
        else if (lvl.dimension() == net.minecraft.world.level.Level.END) { text = "VOID LINK"; color = 0xFF000000 | CORRUPTION; }
        else if (lvl.isThundering()) { text = "LINK UNSTABLE"; color = 0xFF000000 | CORRUPTION; }
        else if (lvl.isRaining()) { text = "SIGNAL DEGRADED"; color = C_ALERT; }
        else {
            double y = mc.player == null ? 64 : mc.player.getY();
            int sig = (int) Math.max(12, Math.min(99, 99 - Math.max(0, 62 - y) * 0.9 - (System.currentTimeMillis() / 4000) % 5));
            long ticks = Math.floorMod(lvl.getOverworldClockTime() + 6000, 24000);
            String clock = String.format(java.util.Locale.ROOT, "%02d:%02d", ticks / 1000, (ticks % 1000) * 60 / 1000);
            text = switch (idx) {
                case 0 -> "SIGNAL " + sig + "%";
                case 1 -> "NODE 07 // HARBOR";
                case 2 -> "GRID STABLE";
                default -> "SYNC " + clock;
            };
            if (sig < 40) color = C_ALERT;
        }
        if (!text.equals(statusText) || color != statusColor) {
            statusText = text;
            statusColor = color;
            status = new Px.Txt("k14", 1, K14).add(text, color).measure(f);
        }
    }

    /** "Balance: 12,480" -> "BALANCE" */
    private static String labelOf(Component line) {
        String s = line.getString();
        int c = s.indexOf(':');
        return (c > 0 ? s.substring(0, c) : s).trim().toUpperCase(java.util.Locale.ROOT);
    }
}
