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
 * The /eco main menu (Economy Craft's HubMenu, 5 rows). Design: "Senko market screens" page, screen 1.
 *
 * Slot map, read from Economy Craft 1.12.0 (HubUi$HubMenu.render):
 *   4 balance · 10 shop · 12 auction · 14 sell · 16 orders · 19 daily reward · 21 pay · 23 leaderboards
 *   25 item value · 28 transactions · 30 deliveries · 32 how this works · 40 close · 44 admin (admins only)
 * A button the server leaves out (disabled feature or no permission) is left out here too.
 */
final class HubSkin extends Skin {
    private static final Identifier BG = id("textures/gui/hub_bg.png");

    /** Grid order from the approved mockup. */
    private static final int[] GRID = {10, 12, 14, 16, 21, 30, 25, 28, 23, 32};
    private static final int BALANCE = 4, DAILY = 19, CLOSE = 40, ADMIN = 44;

    // Layout in GUI units (rules at y 18, 61, 213 are baked into hub_bg.png)
    private static final int PAD = 7, GRID_Y = 76, GRID_BOTTOM = NAV_RULE - G, COL_W = 149, COL_GAP = 8, BTN_Y = NAV_Y;

    private record Entry(Label num, Label name, Hit hit) {}

    private final List<Entry> entries = new ArrayList<>();
    private static final net.minecraft.network.chat.FontDescription BIG = new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("senkouimarket", "plex_big"));
    private static net.minecraft.network.chat.Component big(Label l) { return net.minecraft.network.chat.Component.literal(l.text().getString()).withStyle(st -> st.withFont(BIG)); }

    private Label menuTitle, sys, user, balTitle, balAmount, yen, daily, close, admin;
    private boolean dailyReady, hasDaily, hasClose, hasAdmin, hasBalance;
    private int closeW, adminW;

    @Override protected Identifier background() { return BG; }

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        entries.clear();
        sys = label(f, "SENKŌ-OS v2 // MARKET.SYS");
        menuTitle = label(f, "> MAIN MENU");
        user = label(f, "USER: " + (mc.player == null ? "" : upper(mc.player.getName())));

        // Balance: value from the balance item's first lore line ("Balance: 12,480").
        hasBalance = present(BALANCE);
        List<Component> balLore = Ec.lore(stack(BALANCE));
        balTitle = label(f, balLore.isEmpty() ? "BALANCE" : labelOf(balLore.get(0)));
        if (!balLore.isEmpty()) Ec.learn(Ec.plain(balLore.get(0)));
        balAmount = label(f, balLore.isEmpty() ? "" : Ec.amt(Ec.money(balLore.get(0).getString())));
        yen = label(f, Ec.symPrefix());
        if (hasBalance) hits.add(new Hit(PAD, 21, 150, 24, BALANCE));

        // Daily reward line. Economy Craft marks "Ready to claim" green and "Already claimed" red.
        hasDaily = present(DAILY);
        if (hasDaily) {
            String amount = "", name = upper(stack(DAILY).getHoverName());
            dailyReady = false;
            for (Component line : Ec.lore(stack(DAILY))) {
                if (amount.isEmpty()) amount = Ec.money(line.getString());
                if (Ec.hasColor(line, ChatFormatting.GREEN)) dailyReady = true;
            }
            daily = label(f, dailyReady ? "! " + name + " READY // CLAIM " + Ec.cur(amount) : "CLAIMED " + Ec.cur(amount) + " // " + name);
            hits.add(new Hit(PAD, 47, daily.width() + 2, 10, DAILY));
        }

        // Main grid, two columns filled top to bottom, numbered in the order shown.
        List<Integer> shown = new ArrayList<>();
        for (int s : GRID) if (present(s)) shown.add(s);
        int rows = Math.max(1, (shown.size() + 1) / 2);
        int rowH = (GRID_BOTTOM - GRID_Y) / rows;
        for (int i = 0; i < shown.size(); i++) {
            int col = i / rows, row = i % rows;
            int x = PAD + col * (COL_W + COL_GAP), y = GRID_Y + row * rowH;
            int slot = shown.get(i);
            entries.add(new Entry(label(f, String.format("%02d", i + 1)), label(f, upper(stack(slot).getHoverName())),
                    new Hit(x, y, COL_W, rowH, slot)));
        }
        for (Entry e : entries) hits.add(e.hit());

        hasClose = present(CLOSE);
        close = label(f, "[ " + (hasClose ? upper(stack(CLOSE).getHoverName()) : "CLOSE") + " ]");
        closeW = close.width() + 8;
        if (hasClose) hits.add(new Hit(PAD, BTN_Y, closeW, 14, CLOSE));
        hasAdmin = present(ADMIN);
        admin = label(f, "[ " + (hasAdmin ? upper(stack(ADMIN).getHoverName()) : "ADMIN") + " ]");
        adminW = admin.width() + 8;
        if (hasAdmin) hits.add(new Hit(W - PAD - adminW, BTN_Y, adminW, 14, ADMIN));
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) {
        text(g, f, sys, PAD, 7, DIM);
        textRight(g, f, user, W - PAD, 7, DIM);

        if (hasBalance) {
            text(g, f, balTitle, PAD, 22, DIM);
            // drawn with the big Plex font at its own size (scaling small text up blurred it)
            int bx = PAD;
            if (!yen.text().getString().isEmpty()) { stext(g, f, big(yen), bx, 36, PINK); bx += f.width(big(yen)) + 2; }
            stext(g, f, big(balAmount), bx, 36, CYAN);
        }
        if (hasDaily) text(g, f, daily, PAD, 48, dailyReady ? PINK : DIM);

        text(g, f, menuTitle, PAD, 65, CYAN);
        for (Entry e : entries) {
            Hit h = e.hit();
            if (h.in(mx, my)) g.fill(h.x(), h.y(), h.x() + h.w(), h.y() + h.h(), HOVER);
            int ty = h.y() + (h.h() - 8) / 2;
            text(g, f, e.num(), h.x() + 3, ty, CYAN);
            text(g, f, e.name(), h.x() + 21, ty, CYAN);
        }

        if (hasClose) button(g, f, close, PAD, BTN_Y, PINK, mx, my, CLOSE, false);
        if (hasAdmin) button(g, f, admin, W - PAD - adminW, BTN_Y, CYAN, mx, my, ADMIN, false);
    }


    /** "Balance: 12,480" -> "BALANCE" */
    private static String labelOf(Component line) {
        String s = line.getString();
        int c = s.indexOf(':');
        return (c > 0 ? s.substring(0, c) : s).trim().toUpperCase(java.util.Locale.ROOT);
    }
}
