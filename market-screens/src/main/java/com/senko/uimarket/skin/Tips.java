package com.senko.uimarket.skin;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Shows the item's own tooltip (Economy Craft's wording, unchanged) in the Senko CRT style:
 * Unifont, upper case, cyan title, dim labels, pink highlights.
 * Each slot's tooltip is converted once, on first hover, and dropped when the menu changes.
 */
final class Tips {
    private record Tip(List<Component> lines, int width) {}
    private final Map<Integer, Tip> cache = new HashMap<>();

    void clear() { cache.clear(); }

    void render(GuiGraphicsExtractor g, Font f, Minecraft mc, ItemStack stack, int slot, int mx, int my, int sw, int sh) {
        if (Ec.isFiller(stack)) return;
        Tip t = cache.computeIfAbsent(slot, k -> build(f, mc, stack));
        if (t.lines().isEmpty()) return;
        int lineH = 8, w = t.width() + 12, h = t.lines().size() * lineH + 8;
        int x = mx + 12, y = my + 4;
        if (x + w > sw - 4) x = Math.max(4, mx - w - 12);
        if (y + h > sh - 4) y = Math.max(4, sh - h - 4);
        g.nextStratum();   // draw above the panel and its overlay
        g.fill(x, y, x + w, y + h, 0xF2070C14);
        Skin.hairBox(g, x, y, w, h, Skin.CYAN);
        for (int i = 0; i < t.lines().size(); i++) Skin.stext(g, f, t.lines().get(i), x + 6, y + 4 + i * lineH, Skin.CYAN);
    }

    private static Tip build(Font f, Minecraft mc, ItemStack stack) {
        List<Component> src = Screen.getTooltipFromItem(mc, stack);
        List<Component> out = new ArrayList<>(src.size());
        int w = 0;
        for (int i = 0; i < src.size(); i++) {
            Component c = i == 0
                    ? Component.literal(Ec.plain(src.get(0)).toUpperCase(Locale.ROOT)).withStyle(st -> st.withFont(Skin.UNIFONT).withColor(Skin.CYAN & 0xFFFFFF))
                    : restyle(src.get(i), false);
            out.add(c);
            w = Math.max(w, Skin.tw(f, c));
        }
        return new Tip(out, w);
    }

    private static Component restyle(Component line, boolean title) {
        MutableComponent out = Component.empty();
        line.visit((Style st, String txt) -> {
            // Drop icon glyphs (resource-pack fonts / private-use characters): Unifont has no art for them, they show as boxes.
            if (!st.getFont().equals(FontDescription.DEFAULT)) return Optional.empty();
            txt = Ec.clean(txt);
            if (txt.isEmpty()) return Optional.empty();
            int color = title ? Skin.CYAN : map(st.getColor());
            out.append(Component.literal(txt.toUpperCase(Locale.ROOT))
                    .withStyle(s -> s.withFont(Skin.UNIFONT).withColor(color & 0xFFFFFF).withItalic(st.isItalic())));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    /** Economy Craft colours mapped onto the Senko palette. */
    private static int map(TextColor c) {
        if (c == null) return Skin.DIM;
        if (is(c, ChatFormatting.GRAY) || is(c, ChatFormatting.DARK_GRAY)) return Skin.DIM;
        if (is(c, ChatFormatting.YELLOW) || is(c, ChatFormatting.GOLD) || is(c, ChatFormatting.LIGHT_PURPLE)
                || is(c, ChatFormatting.RED)) return Skin.PINK;
        return Skin.CYAN;
    }

    private static boolean is(TextColor c, ChatFormatting f) { return c.equals(TextColor.fromLegacyFormat(f)); }
}
