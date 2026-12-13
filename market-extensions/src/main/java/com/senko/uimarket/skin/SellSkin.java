package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Economy Craft's Sell menu (SellUi$SellMenu), mockup screen 8.
 * Slots 0-44 hold the items to sell, 45-53 are its buttons, then the 36 player inventory slots.
 * One scrolling list: the items to sell (cyan), then YOUR INVENTORY (dim). Click an inventory item to put it in,
 * click a sell item to take it back (the same shift-click Economy Craft already handles). Nothing sells until CONFIRM.
 */
final class SellSkin extends Skin {
    private static final Identifier BG = id("textures/gui/sell_bg.png");   // rules at 18 and 213
    private static final int PAD = 7, BODY_W = W - PAD * 2, ROW_H = 10, RIGHT = W - PAD - 10;
    private static final int LIST_Y = 62, ROW2_Y = NAV_RULE - G - 14, ROW1_Y = ROW2_Y - G - 14, TOTALS_Y = ROW1_Y - G - 7, SUM_RULE = TOTALS_Y - G, LIST_BOTTOM = SUM_RULE - G + 2;
    private static final int NAV = 45, SHULKER = 2, FILL = 3, HELP = 4, AUTOSELL = 5, MAIN = 7, CONFIRM = 8;
    private static final int LABEL_LINE = -2, EMPTY_LINE = -3;

    private record Row(int slot, Label name, Label qty) {}
    private record Btn(int slot, Label label, int color, int x, int y, int w) {}

    private final List<Row> list = new ArrayList<>();
    private final List<Btn> buttons = new ArrayList<>();
    private Label sys, path, limit, bal, yen, balWord, colItem, colQty, totals;
    private int scroll;

    @Override protected Identifier background() { return BG; }
    @Override protected void opened() { scroll = 0; }

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        list.clear();
        buttons.clear();
        sys = label(f, "SENKŌ-OS v2 // MARKET.SYS");
        path = label(f, "> SELL ITEMS // DROP ITEMS IN");
        yen = label(f, Ec.symPrefix());
        balWord = label(f, "BAL");
        colItem = label(f, "ITEM");
        colQty = label(f, "QTY");

        // Balance head: "Balance: X" and "Sell limit left: Y"
        String b = "", lim = "";
        for (Component c : Ec.lore(stack(NAV))) {
            String t = Ec.plain(c);
            if (t.startsWith("Balance")) { Ec.learn(t); b = Ec.money(t); }
            if (t.startsWith("Sell limit left")) lim = Ec.money(t);
        }
        bal = label(f, Ec.amt(b));
        yen = label(f, Ec.symPrefix());
        limit = label(f, lim.isEmpty() ? "" : "SELL LIMIT LEFT: " + Ec.cur(lim));
        if (!b.isEmpty()) hits.add(new Hit(W - PAD - 90, 5, 90, 11, NAV));

        boolean any = false;
        for (int i = 0; i < 45; i++) {
            ItemStack s = stack(i);
            if (s.isEmpty()) continue;
            any = true;
            list.add(new Row(i, label(f, fit(f, Ec.rowName(s).toUpperCase(Locale.ROOT), 230)), label(f, String.valueOf(s.getCount()))));
        }
        if (!any) list.add(new Row(EMPTY_LINE, label(f, "NOTHING YET. CLICK AN ITEM BELOW TO ADD IT."), Label.EMPTY));
        list.add(new Row(LABEL_LINE, label(f, "YOUR INVENTORY"), Label.EMPTY));
        for (int k = 0; k < 36; k++) {
            int slot = size + k;   // menu index of player inventory slot k
            ItemStack s = stack(slot);
            if (s.isEmpty()) continue;
            list.add(new Row(slot, label(f, fit(f, Ec.rowName(s).toUpperCase(Locale.ROOT), 230)), label(f, String.valueOf(s.getCount()))));
        }

        // Confirm line: "Items: N" / "Total: $X" from the confirm button's lore
        String items = "0", total = "0";
        for (Component c : Ec.lore(stack(NAV + CONFIRM))) {
            String t = Ec.plain(c);
            if (t.startsWith("Items")) items = Ec.money(t);
            if (t.startsWith("Total")) total = Ec.money(t);
        }
        totals = label(f, "ITEMS " + items + " // TOTAL " + Ec.cur(total));
        // Talon (Dec 11): the two action rows centred, CONFIRM bottom right across from MAIN MENU
        // Talon (Dec 11): row 1 = Shulker boxes, Add everything, Autosell; row 2 = Sell on close, How this works
        List<int[]> row1 = new ArrayList<>(); List<String> t1 = new ArrayList<>();
        List<int[]> row2 = new ArrayList<>(); List<String> t2 = new ArrayList<>();
        for (int n : new int[] {SHULKER, FILL}) { row1.add(new int[] {NAV + n}); t1.add("[ " + upper(stack(NAV + n).getHoverName()) + " ]"); }
        for (int n = AUTOSELL; n <= 6; n++) {
            ItemStack s = stack(NAV + n);
            if (Ec.isFiller(s) || s.isEmpty()) continue;
            String now = "";
            for (Component c : Ec.lore(s)) { String t = Ec.plain(c); if (t.startsWith("Now:")) now = t.substring(4).strip().toUpperCase(Locale.ROOT); }
            String text = "[ " + upper(s.getHoverName()) + (now.isEmpty() ? "" : ": " + now) + " ]";
            if (n == AUTOSELL) { row1.add(new int[] {NAV + n}); t1.add(text); } else { row2.add(new int[] {NAV + n}); t2.add(text); }
        }
        row2.add(new int[] {NAV + HELP}); t2.add("[ " + upper(stack(NAV + HELP).getHoverName()) + " ]");
        centredRow(f, row1, t1, ROW1_Y);
        centredRow(f, row2, t2, ROW2_Y);
        addBtn(f, NAV + MAIN, "[ " + upper(stack(NAV + MAIN).getHoverName()) + " ]", PINK, PAD, NAV_Y);
        addBtn(f, NAV + CONFIRM, "[ " + upper(stack(NAV + CONFIRM).getHoverName()) + " ]", CYAN, -1, NAV_Y);

        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private void centredRow(Font f, List<int[]> slots, List<String> texts, int y) {
        int total = 0, n = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = stack(slots.get(i)[0]);
            if (s.isEmpty() || Ec.isFiller(s)) continue;
            total += label(f, texts.get(i)).width() + 8; n++;
        }
        total += Math.max(0, n - 1) * 6;
        int x = (W - total) / 2;
        for (int i = 0; i < slots.size(); i++) {
            int nx = addBtn(f, slots.get(i)[0], texts.get(i), CYAN, x, y);
            if (nx != x) x = nx + 2;   // addBtn leaves a 4 unit gap; make it 6
        }
    }

    /** Adds a button; x = -1 means right-aligned. Returns the x after it. */
    private int addBtn(Font f, int slot, String text, int color, int x, int y) {
        ItemStack s = stack(slot);
        if (s.isEmpty() || Ec.isFiller(s)) return x;
        Label l = label(f, text);
        int w = l.width() + 8;
        if (x < 0) x = W - PAD - w;
        buttons.add(new Btn(slot, l, color, x, y, w));
        hits.add(new Hit(x, y, w, 14, slot));
        return x + w + 4;
    }

    private int maxScroll() { return Math.max(0, list.size() * ROW_H - (LIST_BOTTOM - LIST_Y)); }

    private static String fit(Font f, String s, int max) {
        if (tw(f, uni(s)) <= max) return s;
        while (s.length() > 1 && tw(f, uni(s + "…")) > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    @Override
    public void scroll(double mouseX, double mouseY, double amount) {
        scroll = Mth.clamp(scroll - (int) Math.round(amount * ROW_H * 2), 0, maxScroll());
    }

    @Override
    protected int hoveredSlotAt(double mx, double my) {
        if (mx >= PAD && mx < PAD + BODY_W - 4 && my >= LIST_Y && my < LIST_BOTTOM) {
            int i = (int) ((my - LIST_Y + scroll) / ROW_H);
            return i >= 0 && i < list.size() ? list.get(i).slot() : -1;   // label lines are negative: not clickable
        }
        return super.hoveredSlotAt(mx, my);
    }

    /** Rows move items between the sell slots and your inventory (shift-click); buttons click normally. */
    @Override
    public Click click(double mouseX, double mouseY, int button, boolean shift) {
        int slot = hoveredSlotAt(mouseX - left, mouseY - top);
        if (slot < 0 || (button != 0 && button != 1)) return null;
        boolean row = slot < 45 || slot >= size;
        return new Click(slot, 0, row || shift ? Input.QUICK_MOVE : Input.PICKUP);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) {
        text(g, f, sys, PAD, 7, DIM);
        int r = W - PAD;
        textRight(g, f, bal, r, 7, DIM);
        textRight(g, f, yen, r - bal.width() - 1, 7, PINK);
        textRight(g, f, balWord, r - bal.width() - yen.width() - 4, 7, DIM);
        text(g, f, path, PAD, 24, CYAN);
        text(g, f, limit, PAD, 36, DIM);

        text(g, f, colItem, PAD + 2, 50, DIM);
        textRight(g, f, colQty, RIGHT, 50, DIM);
        int hovered = hoveredSlotAt(mx, my);
        g.enableScissor(PAD, LIST_Y, PAD + BODY_W, LIST_BOTTOM);
        int first = scroll / ROW_H, last = Math.min(list.size() - 1, (scroll + LIST_BOTTOM - LIST_Y) / ROW_H);
        for (int i = first; i <= last; i++) {
            Row row = list.get(i);
            int y = LIST_Y + i * ROW_H - scroll;
            if (row.slot() < 0) { text(g, f, row.name(), row.slot() == LABEL_LINE ? PAD + 2 : PAD + 10, y + 1, DIM); continue; }
            boolean inv = row.slot() >= size;
            if (row.slot() == hovered) g.fill(PAD, y, PAD + BODY_W - 4, y + ROW_H, HOVER);
            text(g, f, row.name(), PAD + 10, y + 1, inv ? DIM : CYAN);
            textRight(g, f, row.qty(), RIGHT, y + 1, inv ? DIM : CYAN);
        }
        g.disableScissor();
        int max = maxScroll();
        if (max > 0) {
            int h = LIST_BOTTOM - LIST_Y;
            g.fill(310, LIST_Y, 312, LIST_BOTTOM, TRACK);
            int thumb = Math.max(8, h * h / (list.size() * ROW_H)), ty = LIST_Y + (h - thumb) * scroll / max;
            g.fill(310, ty, 312, ty + thumb, CYAN);
        }

        dashedRule(g, SUM_RULE);
        text(g, f, totals, PAD, TOTALS_Y, CYAN);
        for (Btn b : buttons) button(g, f, b.label(), b.x(), b.y(), b.color(), mx, my, b.slot(), false);
    }

    static void dashedRule(GuiGraphicsExtractor g, int y) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        for (int x = PAD * 2; x < (W - PAD) * 2; x += 7) g.fill(x, y * 2, Math.min(x + 4, (W - PAD) * 2), y * 2 + 1, 0x5A2EE6E6);
        g.pose().popMatrix();
    }
}
