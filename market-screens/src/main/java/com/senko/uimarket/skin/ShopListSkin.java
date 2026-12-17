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

/**
 * A shop category's item list (Economy Craft's ShopUi$ItemMenu). Design: "Senko market screens" page, screen 3 (Tools).
 *
 * Economy Craft's layout (ShopUi$ItemMenu.updatePage): item slots fill every row but the last;
 * the last row (f = first footer slot) holds:
 *   f+0 balance · f+1 sort (hopper) · f+3 previous page · f+4 page number · f+5 next page · f+7 back · f+8 search / clear search
 * Clicks on an item row go to that item's real slot: left = buy 1, right = sell 1, shift = stack (the mod decides).
 */
final class ShopListSkin extends Skin {
    private static final Identifier BG = id("textures/gui/plain_bg.png");   // rules 18, 213; the hint rule (194) is drawn at run time

    // Layout in GUI units (rules at y 18, 172, 211 are baked into list_bg.png)
    private static final int PAD = 9, LIST_X = 9, LIST_Y = 47, LIST_W = 296, LIST_H = NAV_RULE - G - 7 - G - G - 7 - G - 47, ROW_H = 11;
    private static final int SCROLL_X = 309, BTN_Y = NAV_Y, HINT_RULE = NAV_RULE - G - 7 - G, COUNT_Y = HINT_RULE - G - 7;

    private record Row(int slot, Label name, Label price) {}

    private final List<Row> rows = new ArrayList<>();
    private Label path, colItem, colPrice, count, hint, sort, back, prev, next, search;
    private int footer, sortX, sortW, scroll;
    private boolean hasPrev, hasNext, hasSort, hasBack, hasSearch, hasBal;

    @Override protected Identifier background() { return BG; }

    @Override protected void opened() { super.opened(); scroll = 0; }

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        rows.clear();
        footer = size - 9;

        hasBal = present(footer);
        List<Component> balLore = Ec.lore(stack(footer));
        if (!balLore.isEmpty()) Ec.learn(Ec.plain(balLore.get(0)));
        setBalance(f, hasBal && !balLore.isEmpty() ? Ec.money(balLore.get(0).getString()) : null);
        path = head(f, "> SHOP / " + upper(title));
        colItem = small(f, "ITEM");
        colPrice = small(f, "PRICE");
        hint = small(f, "CLICK BUYS 1X. RIGHT-CLICK SELLS 1X. SHIFT FOR A STACK.");

        // Items in the mod's own order (it already applied the chosen sort).
        for (int i = 0; i < footer; i++) {
            ItemStack s = stack(i);
            if (Ec.isFiller(s)) continue;
            List<Component> lore = Ec.lore(s);
            String price = lore.isEmpty() ? "" : Ec.money(lore.get(0).getString());   // "Buy: 842, Sell: 253" -> unit buy price
            rows.add(new Row(i, label(f, fitUnits(Ec.rowName(s).toUpperCase(java.util.Locale.ROOT), 220)), label(f, Ec.cur(price))));
        }

        // Sort button shows the option Economy Craft marks as chosen (the bold "• " line in the hopper's lore).
        hasSort = present(footer + 1);
        String chosen = "";
        for (Component line : Ec.lore(stack(footer + 1))) {
            String t = line.getString().trim();
            if (t.startsWith("•") && Ec.isBold(line)) chosen = t.substring(1).trim().toUpperCase(java.util.Locale.ROOT);
        }
        sort = label(f, "[ " + upper(stack(footer + 1).getHoverName()) + (chosen.isEmpty() ? "" : ": " + chosen) + " ]");
        sortW = sort.width() + BP;
        sortX = W - PAD - sortW;
        if (hasSort) hits.add(new Hit(sortX, 21, sortW, 14, footer + 1));

        hasPrev = present(footer + 3);
        hasNext = present(footer + 5);
        String page = present(footer + 4) ? upper(stack(footer + 4).getHoverName()) : "";
        String n = rows.size() + " ITEMS";
        boolean overflow = rows.size() * ROW_H > LIST_H;
        count = small(f, (hasPrev || hasNext) && !page.isEmpty() ? page + " // " + n : overflow ? n + " // SCROLL FOR MORE" : n);

        hasBack = present(footer + 7);
        back = label(f, "[ " + upper(stack(footer + 7).getHoverName()) + " ]");
        prev = label(f, "[ < ]");
        next = label(f, "[ > ]");
        hasSearch = present(footer + 8);
        search = label(f, "[ " + upper(stack(footer + 8).getHoverName()) + " ]");

        int x = PAD;
        if (hasBack) { hits.add(new Hit(x, BTN_Y, back.width() + BP, 14, footer + 7)); x += back.width() + BP + 6; }
        if (hasPrev) { hits.add(new Hit(x, BTN_Y, prev.width() + BP, 14, footer + 3)); x += prev.width() + BP + 6; }
        if (hasNext) { hits.add(new Hit(x, BTN_Y, next.width() + BP, 14, footer + 5)); }
        if (hasSearch) hits.add(new Hit(W - PAD - search.width() - BP, BTN_Y, search.width() + BP, 14, footer + 8));
        if (hasBal) hits.add(new Hit(W - PAD - 90, 5, 90, 11, footer));

        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private int maxScroll() { return Math.max(0, rows.size() * ROW_H - LIST_H); }

    @Override
    public void scroll(double mouseX, double mouseY, double amount) {
        scroll = Mth.clamp(scroll - (int) Math.round(amount * ROW_H * 2), 0, maxScroll());
    }

    @Override
    protected int hoveredSlotAt(double mx, double my) {
        if (mx >= LIST_X && mx < LIST_X + LIST_W && my >= LIST_Y && my < LIST_Y + LIST_H) {
            int i = (int) ((my - LIST_Y + scroll) / ROW_H);
            return i >= 0 && i < rows.size() ? rows.get(i).slot() : -1;
        }
        return super.hoveredSlotAt(mx, my);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) {
        text(g, f, path, PAD, 24, LEG);
        if (hasSort) button(g, f, sort, sortX, 21, CYAN, mx, my, footer + 1, false);

        text(g, f, colItem, LIST_X + 4, 37, FAINT);
        textRight(g, f, colPrice, LIST_X + LIST_W - 4, 37, FAINT);

        // List: only the visible rows are drawn, clipped to the list box.
        scissor(g, LIST_X - 1, LIST_Y, LIST_X + LIST_W, LIST_Y + LIST_H);
        int first = scroll / ROW_H, last = Math.min(rows.size() - 1, (scroll + LIST_H) / ROW_H);
        int hovered = hoveredSlotAt(mx, my);
        for (int i = first; i <= last; i++) {
            Row r = rows.get(i);
            int y = LIST_Y + i * ROW_H - scroll;
            rowFx(g, r.slot(), hovered, LIST_X, y, LIST_X + LIST_W, y + ROW_H, GHOST);
            text(g, f, r.name(), LIST_X + 4, y + 2, CYAN);
            textRight(g, f, r.price(), LIST_X + LIST_W - 4, y + 2, LEG);
        }
        g.disableScissor();

        // Slim scrollbar, only when the list overflows.
        int max = maxScroll();
        if (max > 0) {
            fill(g, SCROLL_X, LIST_Y, SCROLL_X + 1, LIST_Y + LIST_H, TRACK);
            int thumb = Math.max(12, LIST_H * LIST_H / (rows.size() * ROW_H));
            int ty = LIST_Y + (LIST_H - thumb) * scroll / max;
            fill(g, SCROLL_X, ty, SCROLL_X + 1, ty + thumb, CYAN);
        }

        textRight(g, f, count, W - PAD, COUNT_Y, DIM);
        rule(g, HINT_RULE);
        textCenter(g, f, hint, W / 2.0, HINT_RULE + G, DIM);

        int x = PAD;
        if (hasBack) x += button(g, f, back, x, BTN_Y, CYAN, mx, my, footer + 7, false) + 6;
        if (hasPrev) x += button(g, f, prev, x, BTN_Y, CYAN, mx, my, footer + 3, false) + 6;
        if (hasNext) button(g, f, next, x, BTN_Y, CYAN, mx, my, footer + 5, false);
        if (hasSearch) button(g, f, search, W - PAD - search.width() - BP, BTN_Y, CYAN, mx, my, footer + 8, false);
    }

}
