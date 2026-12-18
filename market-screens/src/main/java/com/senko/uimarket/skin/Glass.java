package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Vector2f;

/**
 * Frosted glass, the same recipe as Senko UI: Dispatch (Dec 14: one glass for the whole family): dark navy at 90%,
 * a soft diagonal sheen from the top-left, a faint reflection band, an inner shadow fading in from every edge and a 1px
 * highlight under the top edge. No scanlines. Drawn on whole screen pixels in the current pose.
 * Screens blur the world behind them (see the background mixins); the HUD sidebar cannot.
 */
public final class Glass {
    private Glass() {}

    public static final int ALPHA = 230;
    private static final int RGB = 0x070913, SHEEN = 0x96DCEB, BAND = 0xAAE6F0;

    private static int G() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }

    private static void fillPx(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        if (x1 <= x0 || y1 <= y0) return;
        g.fill(x0, y0, x1, y1, color);
    }

    private static void gradPx(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int top, int bot) {
        if (x1 <= x0 || y1 <= y0) return;
        g.fillGradient(x0, y0, x1, y1, top, bot);
    }

    private static int argb(float a, int rgb) { return (Math.max(0, Math.min(255, Math.round(a))) << 24) | rgb; }

    private static float sheenA(float t) {
        if (t <= 0f) return 25.5f;
        if (t < .22f) return 25.5f + (7.6f - 25.5f) * (t / .22f);
        if (t < .42f) return 7.6f * (1f - (t - .22f) / .20f);
        return 0f;
    }

    private static float bandA(float t) {
        if (t <= .58f || t >= .70f) return 0f;
        return t < .62f ? 9f * (t - .58f) / .04f : 9f * (1f - (t - .62f) / .08f);
    }

    /** Panel with the top-right and bottom-left corners cut (cut in GUI units). */
    public static void draw(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float cut) {
        draw(g, x0, y0, x1, y1, cut, false);
    }

    /**
     * @param leftCuts true = top-left and bottom-left corners cut (the HUD sidebar), false = top-right and bottom-left.
     */
    public static void draw(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float cut, boolean leftCuts) {
        draw(g, x0, y0, x1, y1, cut, leftCuts, RGB);
    }

    /** @param rgb base tint (the Senko Bay palette's Void #080D16 on the Market home). */
    public static void draw(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float cut, boolean leftCuts, int rgb) {
        int G = G();
        Vector2f a = g.pose().transformPosition(x0, y0, new Vector2f()), b = g.pose().transformPosition(x1, y1, new Vector2f());
        float per = (b.x - a.x) / Math.max(1e-3f, x1 - x0);           // GUI units per local unit
        int X0 = Math.round(a.x * G), Y0 = Math.round(a.y * G), X1 = Math.round(b.x * G), Y1 = Math.round(b.y * G);
        int W = X1 - X0, H = Y1 - Y0;
        if (W <= 2 || H <= 2) return;
        int C = Math.min(Math.round(cut * per * G), Math.min(W, H) / 2);
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().scale(1f / G, 1f / G);
        try {
            int c = argb(ALPHA, rgb);
            // base
            for (int k = 0; k < C; k++) {
                if (leftCuts) fillPx(g, X0 + (C - k), Y0 + k, X1, Y0 + k + 1, c);
                else fillPx(g, X0, Y0 + k, X1 - (C - k), Y0 + k + 1, c);
            }
            fillPx(g, X0, Y0 + C, X1, Y1 - C, c);
            for (int k = 0; k < C; k++) fillPx(g, X0 + (k + 1), Y1 - C + k, X1, Y1 - C + k + 1, c);

            // sheen + reflection band (vertical gradient strips)
            float L1 = 0.342f * W + 0.940f * H, L2 = 0.906f * W + 0.423f * H;
            int step = Math.max(3, W / 160);
            float[] ts = {0f, .22f, .42f}, tb = {.58f, .62f, .70f};
            for (int sx = 0; sx < W; sx += step) {
                int ex = Math.min(W, sx + step);
                float cx = (sx + ex) * 0.5f;
                int top = leftCuts ? Math.max(0, C - sx) : Math.max(0, C - (W - ex));
                int bot = Math.min(H, H - C + sx);
                if (bot <= top) continue;
                float prevY = top;
                for (int i = 1; i < ts.length && prevY < bot; i++) {
                    float yb = (ts[i] * L1 - 0.342f * cx) / 0.940f;
                    if (yb <= prevY) continue;
                    float y1b = Math.min(yb, bot);
                    float t0 = (0.342f * cx + 0.940f * prevY) / L1, t1 = (0.342f * cx + 0.940f * y1b) / L1;
                    gradPx(g, X0 + sx, Y0 + Math.round(prevY), X0 + ex, Y0 + Math.round(y1b), argb(sheenA(t0), SHEEN), argb(sheenA(t1), SHEEN));
                    prevY = y1b;
                }
                for (int i = 0; i < 2; i++) {
                    float ya = (tb[i] * L2 - 0.906f * cx) / 0.423f, yb = (tb[i + 1] * L2 - 0.906f * cx) / 0.423f;
                    float ys = Math.max(ya, top), ye = Math.min(yb, bot);
                    if (ye <= ys) continue;
                    float t0 = (0.906f * cx + 0.423f * ys) / L2, t1 = (0.906f * cx + 0.423f * ye) / L2;
                    gradPx(g, X0 + sx, Y0 + Math.round(ys), X0 + ex, Y0 + Math.round(ye), argb(bandA(t0), BAND), argb(bandA(t1), BAND));
                }
            }

            // inner shadow, fading in from every straight edge
            int S = Math.max(2, Math.min(Math.round(13.5f * per * G), Math.min(W, H) / 4));
            for (int d = 0; d < S; d++) {
                float f = 1f - d / (float) S;
                int col = argb(80f * f * f, 0x000000);
                int yt = Y0 + d, yb = Y1 - 1 - d, inset = Math.max(0, C - d);
                if (leftCuts) fillPx(g, X0 + inset, yt, X1, yt + 1, col);
                else fillPx(g, X0, yt, X1 - inset, yt + 1, col);
                fillPx(g, X0 + inset, yb, X1, yb + 1, col);
                fillPx(g, X0 + d, Y0 + (leftCuts ? inset : 0), X0 + d + 1, Y1 - inset, col);
                fillPx(g, X1 - 1 - d, Y0 + (leftCuts ? 0 : inset), X1 - d, Y1, col);
            }

            // 1px highlight just inside the top edge
            if (leftCuts) fillPx(g, X0 + C + 1, Y0 + 1, X1 - 1, Y0 + 2, 0x1CFFFFFF);
            else fillPx(g, X0 + 1, Y0 + 1, X1 - C, Y0 + 2, 0x1CFFFFFF);
        } finally {
            g.pose().popMatrix();
        }
    }
}
