package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Pixel canvas for screens drawn to match an HTML mockup 1:1 (Dec 17, Market home).
 *
 * The mockup is laid out in CSS pixels. In game one mockup pixel = {@code s} real screen pixels, where s is a whole
 * number (1 at 1080p and 1440p, 2 at 4K) whenever the window is big enough, so every edge lands on a pixel.
 * Fonts come in oversample 1/2/3 (font/px/*_k.json): drawn at scale k, one font texel is one screen pixel.
 * Only windows too small for the 1x panel fall back to a fractional scale (still readable, not pixel-exact).
 *
 * Text follows Chrome's rules from the mockup: letter-spacing after every character, each glyph snapped to a whole
 * pixel, and the baseline given directly (Minecraft's TTF baseline sits 7 units below the y it is drawn at).
 */
final class Px {
    /** Panel size in mockup pixels and the free margin kept around it. */
    final int w, h;
    float s = 1f;     // screen pixels per mockup pixel
    int k = 1;        // font oversample to use (1..3)
    int ox, oy;       // panel top-left in screen pixels
    int G = 2;        // GUI scale

    Px(int w, int h) { this.w = w; this.h = h; }

    void fit() {
        Minecraft mc = Minecraft.getInstance();
        G = Math.max(1, mc.getWindow().getGuiScale());
        int W = mc.getWindow().getWidth(), H = mc.getWindow().getHeight();
        int whole = Math.min((W - 40) / w, (H - 40) / h);
        if (whole >= 1) { k = Math.min(3, whole); s = k; }
        else { k = 1; s = Math.max(0.3f, Math.min((W - 16) / (float) w, (H - 16) / (float) h)); }
        ox = (W - Math.round(w * s)) / 2;
        oy = (H - Math.round(h * s)) / 2;
    }

    /** Enter mockup-pixel space (origin = panel top-left). Pair with {@link #end}. */
    void begin(GuiGraphicsExtractor g) {
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().scale(1f / G, 1f / G);
        g.pose().translate(ox, oy);
        g.pose().scale(s, s);
    }

    void end(GuiGraphicsExtractor g) { g.pose().popMatrix(); }

    /** Mouse position (GUI units) to mockup pixels. */
    double ux(double guiX) { return (guiX * G - ox) / s; }
    double uy(double guiY) { return (guiY * G - oy) / s; }

    // ---------------------------------------------------------------- fades

    /** Global opacity for text and fills drawn through {@link #mul} (fades during the opening animation). */
    static float A = 1f;

    /** colour with its alpha scaled by {@link #A}. */
    static int mul(int argb) {
        if (A >= 1f) return argb;
        int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, A));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Cipher reveal (13): characters past this share of a line show as scrambling symbols. 1 = off. */
    static float C = 1f;
    private static final String CIPHER = "ABCDEFHKLMNPRSTUVXYZ0123456789#$%&*+=<>/";

    static float clamp01(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float easeOut(float v) { v = clamp01(v); return 1 - (1 - v) * (1 - v) * (1 - v); }

    static int lerpColor(int a, int b, float t) {
        t = clamp01(t);
        int r = 0;
        for (int sh = 0; sh <= 24; sh += 8) {
            int ca = (a >>> sh) & 0xFF, cb = (b >>> sh) & 0xFF;
            r |= (Math.round(ca + (cb - ca) * t) & 0xFF) << sh;
        }
        return r;
    }

    // ---------------------------------------------------------------- text

    /** One line of text in one font: precomputed glyph positions, so drawing is just N text calls. */
    static final class Txt {
        final String font;     // font/px id without the _k suffix, e.g. "k17"
        final float ls;        // letter spacing (CSS px)
        final float mono;      // fixed advance for monospace faces (0.6 em for Kode Mono), or 0 = measure
        final List<String> chars = new ArrayList<>();
        final List<int[]> colorRuns = new ArrayList<>();   // {fromIndex, argb}
        float[] xs = new float[0];
        float width;           // includes the trailing letter-spacing, like Chrome
        private int builtK = -1;
        private Component[] glyphs;
        private int forced;    // non-zero: draw every run in this colour

        Txt(String font, float ls, float mono) { this.font = font; this.ls = ls; this.mono = mono; }

        Txt add(String text, int argb) {
            colorRuns.add(new int[]{chars.size(), argb});
            text.codePoints().forEach(cp -> chars.add(new String(Character.toChars(cp))));
            return this;
        }

        Txt measure(Font f) {
            xs = new float[chars.size()];
            float x = 0;
            for (int i = 0; i < chars.size(); i++) {
                xs[i] = x;
                float adv = mono > 0 && chars.get(i).codePointAt(0) < 0x2E80 ? mono
                        : f.getSplitter().stringWidth(Component.literal(chars.get(i)).withStyle(st -> st.withFont(desc(font, 1))));
                x += adv + ls;
            }
            width = x;
            builtK = -1;
            return this;
        }

        private void ensure(int k) {
            if (builtK == k) return;
            FontDescription d = desc(font, k);
            glyphs = new Component[chars.size()];
            for (int i = 0; i < glyphs.length; i++) glyphs[i] = Component.literal(chars.get(i)).withStyle(st -> st.withFont(d));
            builtK = k;
        }

        void draw(GuiGraphicsExtractor g, Font f, int k, float x, int baseline) {
            ensure(k);
            int run = 0, color = colorRuns.isEmpty() ? 0xFFFFFFFF : colorRuns.get(0)[1];
            for (int i = 0; i < glyphs.length; i++) {
                while (run + 1 < colorRuns.size() && colorRuns.get(run + 1)[0] <= i) color = colorRuns.get(++run)[1];
                if (forced != 0) color = forced;
                if (chars.get(i).equals(" ")) continue;
                if (C < 1f && (i + 1f) / glyphs.length > C) {
                    if (C <= 0f && i % 2 == 1) continue;      // not started: sparse noise only
                    long tick = System.nanoTime() / 45_000_000L;
                    char r = CIPHER.charAt((int) Math.floorMod(tick * 31 + i * 17L + glyphs.length, CIPHER.length()));
                    FontDescription d = desc(font, k);
                    g.text(f, Component.literal(String.valueOf(r)).withStyle(st -> st.withFont(d)), Math.round(x + xs[i]), baseline - 7, mul(color & 0x99FFFFFF), false);
                    continue;
                }
                g.text(f, glyphs[i], Math.round(x + xs[i]), baseline - 7, mul(color), false);
            }
        }

        /**
         * CSS text-shadow 0 0 R: the glyphs [from, to) redrawn faintly on rings around their spot, under the text.
         * Draw this first, then {@link #draw}.
         */
        void glow(GuiGraphicsExtractor g, Font f, int k, float x, int baseline, int from, int to, int rgb, float a, int r) {
            if (C < 1f) return;                     // no glow while the text is still scrambled
            ensure(k);
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
            for (int rad = r; rad >= 1; rad -= Math.max(1, r / 4)) {
                float w = 1f - (rad - 1f) / r;
                int c = argb(rgb, a * 0.11f * w * w);
                for (int[] d : dirs) {
                    float dx = d[0] * rad * (d[1] != 0 ? 0.7071f : 1f), dy = d[1] * rad * (d[0] != 0 ? 0.7071f : 1f);
                    for (int i = Math.max(0, from); i < Math.min(to, glyphs.length); i++) {
                        if (chars.get(i).equals(" ")) continue;
                        g.text(f, glyphs[i], Math.round(x + xs[i] + dx), Math.round(baseline - 7 + dy), mul(c), false);
                    }
                }
            }
        }

        int length() { return chars.size(); }

        /** Same text, one colour for all runs (hover states). */
        void drawColored(GuiGraphicsExtractor g, Font f, int k, float x, int baseline, int argb) {
            forced = argb == 0 ? 0x01000000 : argb;
            try { draw(g, f, k, x, baseline); } finally { forced = 0; }
        }

        /** Visible width: without the letter-spacing Chrome adds after the last character. */
        float inkWidth() { return chars.isEmpty() ? 0 : width - ls; }
    }

    private static final java.util.Map<String, FontDescription> DESCS = new java.util.HashMap<>();

    static FontDescription desc(String font, int k) {
        return DESCS.computeIfAbsent(font + "_" + k, n -> new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouimarket", "px/" + n)));
    }

    // ---------------------------------------------------------------- shapes

    static int argb(int rgb, float a) { return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF); }

    /** 1 px outline. */
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        c = mul(c);
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y + 1, x + 1, y + h - 1, c);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
    }

    /** Horizontal dashed rule, Chrome's 1 px dashed border: 3 on, 2 off. */
    static void dashed(GuiGraphicsExtractor g, int x0, int x1, int y, int c) {
        c = mul(c);
        for (int x = x0; x < x1; x += 5) g.fill(x, y, Math.min(x + 3, x1), y + 1, c);
    }

    /** CSS box-shadow 0 0 Rpx around a rectangle, approximated with 1 px rings fading out. */
    static void glow(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float a, int r) {
        for (int d = 1; d <= r; d++) {
            float t = 1f - (d - 0.5f) / r;
            int c = mul(argb(rgb, a * t * t * 0.55f));
            g.fill(x0 - d, y0 - d, x1 + d, y0 - d + 1, c);
            g.fill(x0 - d, y1 + d - 1, x1 + d, y1 + d, c);
            g.fill(x0 - d, y0 - d + 1, x0 - d + 1, y1 + d - 1, c);
            g.fill(x1 + d - 1, y0 - d + 1, x1 + d, y1 + d - 1, c);
        }
    }

    /**
     * Glowing 2 px edge line that runs along a straight side and turns 45° into a corner cut.
     * top = true: along y from x0, turning down into the top-right cut; false: along the bottom edge from the
     * bottom-left cut to x1. The glow is shaded by distance to the line, so it bends smoothly round the corner:
     * the straight run uses 1 px rings (one fill each), only the small corner box is shaded per pixel.
     */
    static void edge(GuiGraphicsExtractor g, int x0, int x1, int y, int cut, boolean top, int rgb, float a, int r) {
        int solid = 0xFF000000 | rgb, lw = 2;
        float cy = y + 1f;                                   // centre line of the 2 px stroke
        // corner polyline, in pixel-centre coordinates
        float ax, ay, bx, by;                                // the diagonal, from where it leaves the straight run
        int boxX0, boxX1, boxY0, boxY1;                      // area shaded per pixel
        if (top) {
            ax = x1 - cut; ay = cy; bx = x1; by = cy + cut;
            boxX0 = x1 - cut - r - 2; boxX1 = x1 + r; boxY0 = y - r; boxY1 = y + cut + r + 2;
        } else {
            ax = x0 + cut; ay = cy; bx = x0; by = cy - cut;
            boxX0 = x0 - r; boxX1 = x0 + cut + r + 2; boxY0 = y - cut - r - 1; boxY1 = y + lw + r;
        }
        // straight run: rings above and below, stopping where the corner box takes over
        int sx0 = top ? x0 : boxX1, sx1 = top ? boxX0 : x1;
        for (int d = 1; d <= r; d++) {
            int c = argb(rgb, falloff(d - 0.5f, a, r));
            g.fill(sx0, y - d, sx1, y - d + 1, c);
            g.fill(sx0, y + lw - 1 + d, sx1, y + lw + d, c);
        }
        // corner box: distance to the straight piece and the diagonal, per pixel
        for (int py = boxY0; py < boxY1; py++) {
            for (int px = boxX0; px < boxX1; px++) {
                float qx = px + 0.5f, qy = py + 0.5f;
                float dStraight = top ? segDist(qx, qy, x0, cy, ax, ay) : segDist(qx, qy, ax, ay, x1, cy);
                float d = Math.min(dStraight, segDist(qx, qy, ax, ay, bx, by)) - lw / 2f;
                if (d >= r) continue;                         // inside the stroke: full glow, the solid line covers it
                d = Math.max(0f, d);
                g.fill(px, py, px + 1, py + 1, argb(rgb, falloff(d, a, r)));
            }
        }
        if (top) {
            g.fill(x0, y, x1 - cut, y + lw, solid);
            for (int i = 0; i < cut; i++) { int px = x1 - cut + i; g.fill(px - lw, y + i, px + 1, y + i + 1, solid); }   // 3 px across = 2 px thick at 45°
        } else {
            g.fill(x0 + cut, y, x1, y + lw, solid);
            for (int i = 0; i < cut; i++) { int px = x0 + cut - 1 - i, py = y + lw - 1 - i; g.fill(px, py, px + lw + 1, py + 1, solid); }
        }
    }

    private static float falloff(float d, float a, int r) {
        float t = 1f - d / r;
        return a * t * t * 0.55f;
    }

    private static float segDist(float px, float py, float ax, float ay, float bx, float by) {
        float vx = bx - ax, vy = by - ay, wx = px - ax, wy = py - ay;
        float len = vx * vx + vy * vy;
        float t = len == 0 ? 0 : Math.max(0, Math.min(1, (wx * vx + wy * vy) / len));
        float dx = px - (ax + t * vx), dy = py - (ay + t * vy);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** CSS inset box-shadow 0 0 Rpx: rings fading in from the inside of a rectangle. */
    static void innerGlow(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float a, int r) {
        for (int d = 0; d < r; d++) {
            float t = 1f - (d + 0.5f) / r;
            int c = mul(argb(rgb, a * t * t * 0.6f));
            g.fill(x0 + d, y0 + d, x1 - d, y0 + d + 1, c);
            g.fill(x0 + d, y1 - d - 1, x1 - d, y1 - d, c);
            g.fill(x0 + d, y0 + d + 1, x0 + d + 1, y1 - d - 1, c);
            g.fill(x1 - d - 1, y0 + d + 1, x1 - d, y1 - d - 1, c);
        }
    }
}
