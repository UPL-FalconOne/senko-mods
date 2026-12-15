package com.senko.uidispatch;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Vector2f;

import java.util.List;

/**
 * Drawing helpers in the Senkō look. Everything is given in canvas units (960x540 design canvas) but drawn on whole
 * screen pixels: lines and boxes are snapped so no edge disappears at 75% size, and text is drawn at its native size.
 */
final class Gfx {
    private Gfx() {}

    static final int CYAN = 0xFF2EE6E6, PINK = 0xFFFF3EA5, MUT = 0xFF5F8C96, WHITE = 0xFFE8F4F6, GRAY = 0xFF8A9AA0,
            DARKNUM = 0xFF2C3D42, VIOLET = 0xFFB04DFF, GOLD = 0xFFFFD100, EPIC = 0xFFA335EE, DIM = 0xFF33464C, LIGHT = 0xFFB9CDD2;

    static FontDescription font(String name) { return new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouidispatch", name)); }
    /** IBM Plex Mono Medium (Market Extensions' font), three sizes, rasterised at their final on-screen size. */
    static final FontDescription BODY = font("body"), HEAD = font("head"), BIG = font("big");
    private static final float S_BODY = 7f, S_HEAD = 9f, S_BIG = 16.5f;
    /** The canvas is drawn at this scale; font sizes above are the final sizes. */
    static final float SIZE = 0.75f;

    static Component t(String s, FontDescription f) { return Component.literal(s).withStyle(st -> st.withFont(f)); }
    static Component t(String s, FontDescription f, Style style) { return Component.literal(s).withStyle(style.withFont(f)); }

    // ------------------------------------------------------------------ pixels

    private static int G() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }

    private static Vector2f px(GuiGraphicsExtractor g, float x, float y) {
        Vector2f v = g.pose().transformPosition(x, y, new Vector2f());
        int G = G();
        return v.set(Math.round(v.x * G), Math.round(v.y * G));
    }

    /** Fill in screen pixels (already snapped). */
    private static void fillPx(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        if (x1 <= x0 || y1 <= y0) return;
        int G = G();
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().scale(1f / G, 1f / G);
        g.fill(x0, y0, x1, y1, color);
        g.pose().popMatrix();
    }

    /** Rectangle fill, canvas units, edges snapped to pixels. */
    static void fill(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int color) {
        Vector2f a = px(g, x0, y0), b = px(g, x1, y1);
        fillPx(g, (int) a.x, (int) a.y, (int) b.x, (int) b.y, color);
    }

    /** 1-pixel outline. */
    static void box(GuiGraphicsExtractor g, float x, float y, float w, float h, int color) {
        Vector2f a = px(g, x, y), b = px(g, x + w, y + h);
        int X0 = (int) a.x, Y0 = (int) a.y, X1 = (int) b.x, Y1 = (int) b.y;
        fillPx(g, X0, Y0, X1, Y0 + 1, color);
        fillPx(g, X0, Y1 - 1, X1, Y1, color);
        fillPx(g, X0, Y0 + 1, X0 + 1, Y1 - 1, color);
        fillPx(g, X1 - 1, Y0 + 1, X1, Y1 - 1, color);
    }

    /** 1-pixel dashed outline (4 on, 2 off). */
    static void dashBox(GuiGraphicsExtractor g, float x, float y, float w, float h, int color) {
        Vector2f a = px(g, x, y), b = px(g, x + w, y + h);
        int X0 = (int) a.x, Y0 = (int) a.y, X1 = (int) b.x, Y1 = (int) b.y;
        for (int i = X0; i < X1; i += 6) { fillPx(g, i, Y0, Math.min(i + 4, X1), Y0 + 1, color); fillPx(g, i, Y1 - 1, Math.min(i + 4, X1), Y1, color); }
        for (int i = Y0; i < Y1; i += 6) { fillPx(g, X0, i, X0 + 1, Math.min(i + 4, Y1), color); fillPx(g, X1 - 1, i, X1, Math.min(i + 4, Y1), color); }
    }

    /** Pulsing glow bands outside a box (k pixels out, fading). */
    static void glowBox(GuiGraphicsExtractor g, float x, float y, float w, float h, int rgb, double strength) {
        Vector2f a = px(g, x, y), b = px(g, x + w, y + h);
        int X0 = (int) a.x, Y0 = (int) a.y, X1 = (int) b.x, Y1 = (int) b.y;
        int[] alpha = {120, 70, 34, 14};
        for (int k = 1; k <= alpha.length; k++) {
            int c = ((int) (alpha[k - 1] * strength) << 24) | (rgb & 0xFFFFFF);
            fillPx(g, X0 - k, Y0 - k, X1 + k, Y0 - k + 1, c);
            fillPx(g, X0 - k, Y1 + k - 1, X1 + k, Y1 + k, c);
            fillPx(g, X0 - k, Y0 - k + 1, X0 - k + 1, Y1 + k - 1, c);
            fillPx(g, X1 + k - 1, Y0 - k + 1, X1 + k, Y1 + k - 1, c);
        }
    }

    /** Horizontal dashed 1-pixel rule. */
    static void rule(GuiGraphicsExtractor g, float x, float y, float w, int color) {
        Vector2f a = px(g, x, y), b = px(g, x + w, y);
        for (int i = (int) a.x; i < b.x; i += 6) fillPx(g, i, (int) a.y, Math.min(i + 4, (int) b.x), (int) a.y + 1, color);
    }

    /** Connection lines: 2 pixels wide (1 at GUI scale 1). */
    private static int lw() { return G() >= 2 ? 2 : 1; }
    static void hline(GuiGraphicsExtractor g, float x0, float x1, float y, int color) {
        Vector2f a = px(g, Math.min(x0, x1), y), b = px(g, Math.max(x0, x1), y);
        fillPx(g, (int) a.x, (int) a.y, (int) b.x + lw(), (int) a.y + lw(), color);
    }
    static void vline(GuiGraphicsExtractor g, float x, float y0, float y1, int color) {
        Vector2f a = px(g, x, Math.min(y0, y1)), b = px(g, x, Math.max(y0, y1));
        fillPx(g, (int) a.x, (int) a.y, (int) a.x + lw(), (int) b.y, color);   // stops at the card's top edge
    }

    /**
     * Frosted glass (Talon, Dec 15: no scanlines, darker, "a true glass pane"): navy at 90% over the blurred world,
     * cut top-right and bottom-left corners, a soft sheen fading down from the top and a faint inner top highlight.
     */
    static void glass(GuiGraphicsExtractor g, float x, float y, float w, float h) {
        Vector2f a = px(g, x, y), b = px(g, x + w, y + h);
        int X0 = (int) a.x, Y0 = (int) a.y, X1 = (int) b.x, Y1 = (int) b.y;
        int c = 0xE6070913, cut = Math.round(8 * (b.x - a.x) / w);
        int sheen = Math.max(1, (Y1 - Y0) * 2 / 5);
        for (int yy = Y0; yy < Y1; yy++) {
            int l = X0 + Math.max(0, cut - (Y1 - 1 - yy)), r = X1 - Math.max(0, cut - (yy - Y0));
            fillPx(g, l, yy, r, yy + 1, c);
            int k = yy - Y0;
            if (k < sheen) {
                // sheen: brighter toward the top and the left edge
                int al = Math.round(16f * (1f - k / (float) sheen));
                if (al > 0) {
                    int mid = l + (r - l) * 2 / 5;
                    fillPx(g, l, yy, mid, yy + 1, (al << 24) | 0x96DCEB);
                    fillPx(g, mid, yy, r, yy + 1, ((al / 2) << 24) | 0x96DCEB);
                }
            }
            if (k == 1) fillPx(g, l + 1, yy, r - 1, yy + 1, 0x14FFFFFF);
        }
    }

    /** Small inset glass block (cards, boxes): flat dark fill, no sheen. */
    static void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, int color) { fill(g, x, y, x + w, y + h, color); }

    // ------------------------------------------------------------------ pixel icons
    // Drawn from small bitmaps on whole screen pixels, so every copy is the same size and sits on the text's centre
    // line (Plex Mono has none of these glyphs; Minecraft's fallback font drew them chunky and uneven).

    static final String[] STAR = {
            "....#....",
            "...###...",
            "...###...",
            "#########",
            ".#######.",
            "..#####..",
            "..#####..",
            ".###.###.",
            ".##...##."};
    static final String[] PIN = {
            "...#...",
            "..#.#..",
            ".#...#.",
            "#..#..#",
            ".#...#.",
            "..#.#..",
            "...#..."};
    static final String[] GEM = {
            "..#..",
            ".###.",
            "#####",
            ".###.",
            "..#.."};
    static final String[] SQUARE = {"#####", "#####", "#####", "#####", "#####"};
    static final String[] BOX = {"#####", "#...#", "#...#", "#...#", "#####"};
    static final String[] OPEN = {"#####", ".###.", "..#.."};
    static final String[] SHUT = {"#..", "##.", "###", "##.", "#.."};
    static final String[] NEXT = {"#..", "##.", "###", "##.", "#.."};

    /** Screen pixels per bitmap cell: 1 at 1080p, 2 at 4K. */
    private static int cell(GuiGraphicsExtractor g) { return Math.max(1, Math.round(g.pose().m00() * G() * 0.67f)); }

    /** Draws a bitmap with its left edge at x and its middle on the BODY text line at y. Returns its width in canvas units. */
    static float mark(GuiGraphicsExtractor g, String[] mask, float x, float y, int color) {
        int c = cell(g);
        float mid = y + capOffset(BODY) + 0.35f * S_BODY / SIZE;
        Vector2f p = px(g, x, mid);
        int h = mask.length * c, w = mask[0].length() * c;
        int X0 = (int) p.x, Y0 = (int) p.y - h / 2;
        for (int r = 0; r < mask.length; r++) {
            String row = mask[r];
            int start = -1;
            for (int k = 0; k <= row.length(); k++) {
                boolean on = k < row.length() && row.charAt(k) == '#';
                if (on && start < 0) start = k;
                if (!on && start >= 0) { fillPx(g, X0 + start * c, Y0 + r * c, X0 + k * c, Y0 + (r + 1) * c, color); start = -1; }
            }
        }
        return w / (g.pose().m00() * G());
    }

    // ------------------------------------------------------------------ text

    private static float size(FontDescription f) { return f == BIG ? S_BIG : f == HEAD ? S_HEAD : S_BODY; }

    /**
     * Where the capitals start below the text origin, in final GUI units (TTF baseline sits 7 units down; Plex capitals
     * are 0.7 em tall).
     */
    private static float capFromOrigin(float size) { return 7f - 0.7f * size; }

    /** Cap tops land this far below the y passed to text(), in canvas units (keeps the layout's spacing). */
    private static float capOffset(FontDescription f) { return f == BIG ? -6f : f == HEAD ? 1f : 3.5f; }

    /** Draws at native size with the origin snapped to a whole pixel. y is the layout line; returns canvas width. */
    static int text(GuiGraphicsExtractor g, Font font, Component c, FontDescription f, float x, float y, int color) {
        float oy = y + capOffset(f) - capFromOrigin(size(f)) / SIZE;
        drawNative(g, font, x, oy, sink -> sink.text(font, c, 0, 0, color, false));
        return Math.round(font.width(c) / SIZE);
    }

    static void seq(GuiGraphicsExtractor g, Font font, FormattedCharSequence c, FontDescription f, float x, float y, int color) {
        float oy = y + capOffset(f) - capFromOrigin(size(f)) / SIZE;
        drawNative(g, font, x, oy, sink -> sink.text(font, c, 0, 0, color, false));
    }

    private static void drawNative(GuiGraphicsExtractor g, Font font, float x, float y, java.util.function.Consumer<GuiGraphicsExtractor> draw) {
        float sc = g.pose().m00();                  // current canvas scale
        Vector2f p = px(g, x, y);
        int G = G();
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().translate(p.x / G, p.y / G);
        float k = sc / SIZE;                        // 1.0 on a 1080p screen at GUI scale 2
        if (Math.abs(k - 1f) > 0.01f) g.pose().scale(k, k);
        draw.accept(g);
        g.pose().popMatrix();
    }

    static int text(GuiGraphicsExtractor g, Font font, String s, FontDescription f, float x, float y, int color) {
        return text(g, font, t(s, f), f, x, y, color);
    }

    static void textRight(GuiGraphicsExtractor g, Font font, String s, FontDescription f, float right, float y, int color) {
        Component c = t(s, f);
        text(g, font, c, f, right - font.width(c) / SIZE, y, color);
    }

    static void textCenter(GuiGraphicsExtractor g, Font font, String s, FontDescription f, float cx, float y, int color) {
        Component c = t(s, f);
        text(g, font, c, f, cx - font.width(c) / SIZE / 2f, y, color);
    }

    /** y for text() that centres capitals vertically in a box of height h starting at top. */
    static float midY(FontDescription f, float top, float h) {
        float capH = 0.7f * size(f) / SIZE;
        return top + (h - capH) / 2f - capOffset(f);
    }

    static int width(Font font, String s, FontDescription f) { return Math.round(font.width(t(s, f)) / SIZE); }

    static List<FormattedCharSequence> split(Font font, FormattedText c, int width) {
        return font.split(c, Math.round(width * SIZE));
    }
}
