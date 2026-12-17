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
 * Shows the item's own tooltip (Economy Craft's wording, unchanged) in the Senko Bay style, on the same real-pixel
 * canvas as the screens: Kode Mono 14 px, upper case, Ghost title, colours mapped onto the palette.
 * Each slot's tooltip is converted once, on first hover, and dropped when the menu changes.
 */
final class Tips {
    private record Tip(List<Px.Txt> lines, float width) {}
    private final Map<Integer, Tip> cache = new HashMap<>();
    private static final int LINE = 20, PADX = 14, PADY = 10;

    void clear() { cache.clear(); }

    void render(GuiGraphicsExtractor g, Font f, Minecraft mc, ItemStack stack, int slot, int mx, int my, int sw, int sh) {
        if (Ec.isFiller(stack)) return;
        Tip t = cache.computeIfAbsent(slot, k -> build(f, mc, stack));
        if (t.lines().isEmpty()) return;
        int G = Math.max(1, mc.getWindow().getGuiScale()), k = Skin.K;
        // mockup pixels: one = k screen pixels
        float mxp = mx * G / (float) k, myp = my * G / (float) k;
        int swp = mc.getWindow().getWidth() / k, shp = mc.getWindow().getHeight() / k;
        int w = Math.round(t.width()) + PADX * 2, h = t.lines().size() * LINE + PADY * 2 - 4;
        int x = Math.round(mxp) + 24, y = Math.round(myp) + 8;
        if (x + w > swp - 8) x = Math.max(8, Math.round(mxp) - w - 24);
        if (y + h > shp - 8) y = Math.max(8, shp - h - 8);
        g.nextStratum();   // draw above the panel and its overlay
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().scale(k / (float) G, k / (float) G);
        try {
            Glass.draw(g, x, y, x + w, y + h, 0, false, Skin.VOID);
            Px.box(g, x, y, w, h, Px.argb(Skin.GHOST, .55f));
            g.fill(x, y, x + w, y + 2, Skin.CYAN);
            for (int i = 0; i < t.lines().size(); i++) t.lines().get(i).draw(g, f, k, x + PADX, y + PADY + 14 + i * LINE);
        } finally {
            g.pose().popMatrix();
        }
    }

    private static Px.Txt line() { return new Px.Txt("k14", 1, 8.4f); }

    private static Tip build(Font f, Minecraft mc, ItemStack stack) {
        List<Component> src = Screen.getTooltipFromItem(mc, stack);
        List<Px.Txt> out = new ArrayList<>(src.size());
        float w = 0;
        for (int i = 0; i < src.size(); i++) {
            Px.Txt t = i == 0 ? line().add(Ec.plain(src.get(0)).toUpperCase(Locale.ROOT), Skin.CYAN) : restyle(src.get(i));
            t.measure(f);
            out.add(t);
            w = Math.max(w, t.inkWidth());
        }
        return new Tip(out, w);
    }

    private static Px.Txt restyle(Component line) {
        Px.Txt out = line();
        line.visit((Style st, String txt) -> {
            // Drop icon glyphs (resource-pack fonts / private-use characters): there is no art for them, they show as boxes.
            if (!st.getFont().equals(FontDescription.DEFAULT)) return Optional.empty();
            txt = Ec.clean(txt);
            if (txt.isEmpty()) return Optional.empty();
            out.add(txt.toUpperCase(Locale.ROOT), map(st.getColor()));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    /** Economy Craft colours mapped onto the Senko Bay palette. */
    private static int map(TextColor c) {
        if (c == null) return Skin.DIM;
        if (is(c, ChatFormatting.GRAY) || is(c, ChatFormatting.DARK_GRAY)) return Skin.DIM;
        if (is(c, ChatFormatting.YELLOW) || is(c, ChatFormatting.GOLD)) return Skin.LEG;
        if (is(c, ChatFormatting.GREEN) || is(c, ChatFormatting.DARK_GREEN)) return Skin.REC;
        if (is(c, ChatFormatting.RED) || is(c, ChatFormatting.DARK_RED) || is(c, ChatFormatting.LIGHT_PURPLE)) return Skin.PINK;
        if (is(c, ChatFormatting.WHITE)) return Skin.TXT;
        return Skin.CYAN;
    }

    private static boolean is(TextColor c, ChatFormatting f) { return c.equals(TextColor.fromLegacyFormat(f)); }
}
