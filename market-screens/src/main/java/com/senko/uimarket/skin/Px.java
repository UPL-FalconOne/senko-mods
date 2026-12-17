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

        void draw(GuiGraphicsExtractor g, Font f, int k, float x, int baseline) {
            if (builtK != k) {
                FontDescription d = desc(font, k);
                glyphs = new Component[chars.size()];
                for (int i = 0; i < glyphs.length; i++) glyphs[i] = Component.literal(chars.get(i)).withStyle(st -> st.withFont(d));
                builtK = k;
            }
            int run = 0, color = colorRuns.isEmpty() ? 0xFFFFFFFF : colorRuns.get(0)[1];
            for (int i = 0; i < glyphs.length; i++) {
                while (run + 1 < colorRuns.size() && colorRuns.get(run + 1)[0] <= i) color = colorRuns.get(++run)[1];
                if (chars.get(i).equals(" ")) continue;
                g.text(f, glyphs[i], Math.round(x + xs[i]), baseline - 7, color, false);
            }
        }

        /** Same text, one colour for all runs (hover states). */
        void drawColored(GuiGraphicsExtractor g, Font f, int k, float x, int baseline, int argb) {
            List<int[]> keep = new ArrayList<>(colorRuns);
            colorRuns.clear();
            colorRuns.add(new int[]{0, argb});
            draw(g, f, k, x, baseline);
            colorRuns.clear();
            colorRuns.addAll(keep);
        }
    }

    private static final java.util.Map<String, FontDescription> DESCS = new java.util.HashMap<>();

    static FontDescription desc(String font, int k) {
        return DESCS.computeIfAbsent(font + "_" + k, n -> new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouimarket", "px/" + n)));
    }

    // ---------------------------------------------------------------- shapes

    static int argb(int rgb, float a) { return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF); }

    /** 1 px outline. */
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y + 1, x + 1, y + h - 1, c);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
    }

    /** Horizontal dashed rule, Chrome's 1 px dashed border: 3 on, 2 off. */
    static void dashed(GuiGraphicsExtractor g, int x0, int x1, int y, int c) {
        for (int x = x0; x < x1; x += 5) g.fill(x, y, Math.min(x + 3, x1), y + 1, c);
    }

    /** CSS box-shadow 0 0 Rpx around a rectangle, approximated with 1 px rings fading out. */
    static void glow(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float a, int r) {
        for (int d = 1; d <= r; d++) {
            float t = 1f - (d - 0.5f) / r;
            int c = argb(rgb, a * t * t * 0.55f);
            g.fill(x0 - d, y0 - d, x1 + d, y0 - d + 1, c);
            g.fill(x0 - d, y1 + d - 1, x1 + d, y1 + d, c);
            g.fill(x0 - d, y0 - d + 1, x0 - d + 1, y1 + d - 1, c);
            g.fill(x1 + d - 1, y0 - d + 1, x1 + d, y1 + d - 1, c);
        }
    }

    /** CSS inset box-shadow 0 0 Rpx: rings fading in from the inside of a rectangle. */
    static void innerGlow(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rgb, float a, int r) {
        for (int d = 0; d < r; d++) {
            float t = 1f - (d + 0.5f) / r;
            int c = argb(rgb, a * t * t * 0.6f);
            g.fill(x0 + d, y0 + d, x1 - d, y0 + d + 1, c);
            g.fill(x0 + d, y1 - d - 1, x1 - d, y1 - d, c);
            g.fill(x0 + d, y0 + d + 1, x0 + d + 1, y1 - d - 1, c);
            g.fill(x1 - d - 1, y0 + d + 1, x1 - d, y1 - d - 1, c);
        }
    }
}
