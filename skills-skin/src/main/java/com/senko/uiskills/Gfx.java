package com.senko.uiskills;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Drawing helpers in the Senkō look (same colours and glass as Market Extensions). */
final class Gfx {
    private Gfx() {}

    static final int CYAN = 0xFF2EE6E6, PINK = 0xFFFF3EA5, MUT = 0xFF5F8C96, WHITE = 0xFFE8F4F6, GRAY = 0xFF8A9AA0,
            DARKNUM = 0xFF2C3D42, RED = 0xFFFF4040, GOLD = 0xFFFFD100;

    static FontDescription font(String name) { return new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouiskills", name)); }
    /** One typeface (IBM Plex Mono SemiBold), three sizes, rasterised at their final on-screen size (Talon, Dec 13). */
    static final FontDescription BODY = font("body"), HEAD = font("head"), BIG = font("big");
    /** The canvas is drawn at this scale; fonts are authored at canvas size x SIZE so text lands on whole pixels. */
    static float SIZE = 0.75f;

    static Component t(String s, FontDescription f) { return Component.literal(s).withStyle(st -> st.withFont(f)); }
    static Component t(String s, FontDescription f, Style style) { return Component.literal(s).withStyle(style.withFont(f)); }

    /** Draws text undoing the canvas scale, so glyphs are not resampled. Returns the width in canvas units. */
    static int text(GuiGraphicsExtractor g, Font font, Component c, float x, float y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / SIZE, 1f / SIZE);
        g.text(font, c, 0, 0, color, false);
        g.pose().popMatrix();
        return Math.round(font.width(c) / SIZE);
    }

    static void seq(GuiGraphicsExtractor g, Font font, net.minecraft.util.FormattedCharSequence c, float x, float y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / SIZE, 1f / SIZE);
        g.text(font, c, 0, 0, color, false);
        g.pose().popMatrix();
    }

    static int text(GuiGraphicsExtractor g, Font font, String s, FontDescription f, int x, int y, int color) {
        return text(g, font, t(s, f), x, y, color);
    }

    static void textRight(GuiGraphicsExtractor g, Font font, String s, FontDescription f, int right, int y, int color) {
        Component c = t(s, f);
        text(g, font, c, right - font.width(c) / SIZE, y, color);
    }

    static int width(Font font, String s, FontDescription f) { return Math.round(font.width(t(s, f)) / SIZE); }

    /** Word-wraps to a width in canvas units. */
    static java.util.List<net.minecraft.util.FormattedCharSequence> split(Font font, net.minecraft.network.chat.FormattedText c, int width) {
        return font.split(c, Math.round(width * SIZE));
    }

    /** Senkō glass: navy at 86%, cut top-right and bottom-left corners, faint scanlines. */
    static void glass(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int c = 0xDB060812, cut = 8;
        g.fill(x, y + cut, x + w, y + h - cut, c);
        for (int i = 0; i < cut; i++) {
            g.fill(x, y + i, x + w - (cut - i), y + i + 1, c);
            g.fill(x + (cut - i), y + h - 1 - i, x + w, y + h - i, c);
        }
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        for (int yy = (y + 2) * 2 + 1; yy < (y + h - 2) * 2; yy += 2) g.fill(x * 2 + 2, yy, (x + w) * 2 - 2, yy + 1, 0x09FFFFFF);
        g.pose().popMatrix();
    }

    /** Hairline (half a GUI unit) rectangle outline. */
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        int x2 = x * 2, y2 = y * 2, w2 = w * 2, h2 = h * 2;
        g.fill(x2, y2, x2 + w2, y2 + 1, color);
        g.fill(x2, y2 + h2 - 1, x2 + w2, y2 + h2, color);
        g.fill(x2, y2, x2 + 1, y2 + h2, color);
        g.fill(x2 + w2 - 1, y2, x2 + w2, y2 + h2, color);
        g.pose().popMatrix();
    }

    /** Dashed hairline outline (3 on, 2 off). */
    static void dashBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        int x2 = x * 2, y2 = y * 2, w2 = w * 2, h2 = h * 2;
        for (int i = 0; i < w2; i += 6) {
            int e = Math.min(i + 4, w2);
            g.fill(x2 + i, y2, x2 + e, y2 + 1, color);
            g.fill(x2 + i, y2 + h2 - 1, x2 + e, y2 + h2, color);
        }
        for (int i = 0; i < h2; i += 6) {
            int e = Math.min(i + 4, h2);
            g.fill(x2, y2 + i, x2 + 1, y2 + e, color);
            g.fill(x2 + w2 - 1, y2 + i, x2 + w2, y2 + e, color);
        }
        g.pose().popMatrix();
    }

    /** Horizontal dashed hairline rule. */
    static void rule(GuiGraphicsExtractor g, int x, int y, int w, int color) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        for (int i = 0; i < w * 2; i += 6) g.fill(x * 2 + i, y * 2, x * 2 + Math.min(i + 4, w * 2), y * 2 + 1, color);
        g.pose().popMatrix();
    }

    /** Thin line (1 GUI unit) between two points, horizontal or vertical. */
    static void hline(GuiGraphicsExtractor g, int x0, int x1, int y, int color) { g.fill(Math.min(x0, x1), y, Math.max(x0, x1) + 1, y + 1, color); }
    static void vline(GuiGraphicsExtractor g, int x, int y0, int y1, int color) { g.fill(x, Math.min(y0, y1), x + 1, Math.max(y0, y1) + 1, color); }
}
