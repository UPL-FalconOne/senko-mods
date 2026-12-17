package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Senko UI's glowing edge lines, ported from Senko UI's Draw.edge: a solid line plus three 1 px glow bands on each
 * side (alpha 70, 40, 18), drawn on whole screen pixels. Top line runs into the cut top-right corner, bottom line
 * into the cut bottom-left corner.
 */
final class Edges {
    private Edges() {}

    static final int CYAN = 0x00D9F2, PINK = 0xD92D83;   // Senko Bay palette: Ghost top, Corruption bottom (Dec 17)
    private static final int[] GLOW = {70, 40, 18};

    private static int argb(int rgb, int a) { return (a << 24) | (rgb & 0xFFFFFF); }

    /** x0..y1 and cut in GUI units, in the current pose's translation (no scaling). */
    static void draw(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int cut, int topCol, int botCol) {
        draw(g, x0, y0, x1, y1, cut, topCol, botCol, false);
    }

    /** leftTop: the top cut sits at the top-LEFT corner (right-docked panels: both cuts on the left). */
    static void draw(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int cut, int topCol, int botCol, boolean leftTop) {
        int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        org.joml.Vector2f a = g.pose().transformPosition(x0, y0, new org.joml.Vector2f());
        org.joml.Vector2f b = g.pose().transformPosition(x1, y1, new org.joml.Vector2f());
        int X0 = Math.round(a.x * G), Y0 = Math.round(a.y * G), X1 = Math.round(b.x * G), Y1 = Math.round(b.y * G);
        int C = cut * G, lw = Math.max(1, G);
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().scale(1f / G);
        if (leftTop) topLeft(g, X0, Y0, X1, C, lw, topCol); else edge(g, X0, Y0, X1, Y1, C, lw, true, topCol);
        edge(g, X0, Y0, X1, Y1, C, lw, false, botCol);
        g.pose().popMatrix();
    }

    /** Top line with the cut at the top-left: the mirror of edge(top). */
    private static void topLeft(GuiGraphicsExtractor g, int X0, int Y0, int X1, int C, int lw, int col) {
        for (int k = 3; k >= 1; k--) {
            int c = argb(col, GLOW[k - 1]);
            g.fill(X0 + C - k, Y0 - k, X1, Y0 - k + 1, c);
            g.fill(X0 + C, Y0 + lw - 1 + k, X1, Y0 + lw + k, c);
            for (int i = 0; i <= C; i++) {
                int x = X0 + C - i, y = Y0 + i;
                g.fill(x - k, y, x - k + 1, y + 1, c);
                if (x + lw - 1 + k < X1) g.fill(x + lw - 1 + k, y, x + lw + k, y + 1, c);
            }
        }
        int c = argb(col, 255);
        g.fill(X0 + C, Y0, X1, Y0 + lw, c);
        for (int i = 0; i <= C; i++) { int x = X0 + C - i, y = Y0 + i; g.fill(x, y, Math.min(X1, x + lw), y + 1, c); }
    }

    private static void edge(GuiGraphicsExtractor g, int X0, int Y0, int X1, int Y1, int C, int lw, boolean top, int col) {
        for (int k = 3; k >= 1; k--) {
            int c = argb(col, GLOW[k - 1]);
            if (top) {
                g.fill(X0, Y0 - k, X1 - C + k, Y0 - k + 1, c);
                g.fill(X0, Y0 + lw - 1 + k, X1 - C, Y0 + lw + k, c);
                for (int i = 0; i <= C; i++) {
                    int x = X1 - C + i, y = Y0 + i;
                    g.fill(x - 1 + k, y, x + k, y + 1, c);
                    if (x - lw - k >= X0) g.fill(x - lw - k, y, x - lw - k + 1, y + 1, c);
                }
            } else {
                g.fill(X0 + C - k, Y1 - 1 + k, X1, Y1 + k, c);
                g.fill(X0 + C, Y1 - lw - k, X1, Y1 - lw - k + 1, c);
                for (int i = 0; i <= C; i++) {
                    int y = Y1 - 1 - i, x = X0 + Math.max(0, C - i);
                    g.fill(x - k, y, x - k + 1, y + 1, c);
                    if (x + lw - 1 + k < X1) g.fill(x + lw - 1 + k, y, x + lw + k, y + 1, c);
                }
            }
        }
        int c = argb(col, 255);
        if (top) {
            g.fill(X0, Y0, X1 - C, Y0 + lw, c);
            for (int i = 0; i <= C; i++) { int x = X1 - C + i, y = Y0 + i; g.fill(Math.max(X0, x - lw), y, x, y + 1, c); }
        } else {
            g.fill(X0 + C, Y1 - lw, X1, Y1, c);
            for (int i = 0; i <= C; i++) { int y = Y1 - 1 - i, x = X0 + Math.max(0, C - i); g.fill(x, y, Math.min(X1, x + lw), y + 1, c); }
        }
    }
}
