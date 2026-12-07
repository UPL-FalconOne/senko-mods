package dev.senko.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

/** Drawing helpers in design-pixel space. Port of the mockup renderer (uf.py / hotbar2.py / icons_hc.py). */
public final class Draw {
	public static final int CY = 0x3CEBF5, MG = 0xFF3CAA, AM = 0xFFB03C, VI = 0xB9C6DC, XPC = 0xC878FF,
			AIR = 0x78C8FF, MNT = 0x78E696, PUR = 0xA335EE, ORG = 0xFF8000, DARK = 0x060812;

	public static final FontDescription ZEN = new FontDescription.Resource(SenkoHud.id("zendots"));
	public static final FontDescription AUDIO = new FontDescription.Resource(SenkoHud.id("audiowide"));

	/** Global alpha multiplier (used for the target fade). */
	public static float alpha = 1f;
	public static GuiGraphicsExtractor g;

	public static Matrix3x2fStack pose() { return g.pose(); }

	public static int argb(int rgb, int a) {
		int aa = Math.round(Math.max(0, Math.min(255, a)) * alpha);
		return (aa << 24) | (rgb & 0xFFFFFF);
	}

	public static int rgb(int r, int gg, int b) { return (r << 16) | (gg << 8) | b; }

	public static int mix(int a, int b, float t) {
		int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
		int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
		int bb = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
		return rgb(r, gg, bb);
	}

	public static void rect(float x0, float y0, float x1, float y1, int argb) {
		rectSnap(x0, y0, x1, y1, argb, false);
	}

	/**
	 * Fill snapped to the physical pixel grid, so shared edges never leave gaps or overlaps at any GUI scale.
	 * With minOne, a thin line is never rounded away to nothing (slot borders at GUI scale 2).
	 */
	public static void rectSnap(float x0, float y0, float x1, float y1, int argb, boolean minOne) {
		if (x1 <= x0 || y1 <= y0 || (argb >>> 24) == 0) return;
		Matrix3x2fStack p = pose();
		int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		org.joml.Vector2f a = p.transformPosition(x0, y0, new org.joml.Vector2f());
		org.joml.Vector2f b = p.transformPosition(x1, y1, new org.joml.Vector2f());
		int X0 = Math.round(a.x * G), Y0 = Math.round(a.y * G), X1 = Math.round(b.x * G), Y1 = Math.round(b.y * G);
		if (minOne) { if (X1 <= X0) X1 = X0 + 1; if (Y1 <= Y0) Y1 = Y0 + 1; }
		if (X1 <= X0 || Y1 <= Y0) return;
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		g.fill(X0, Y0, X1, Y1, argb);
		p.popMatrix();
	}

	public static void outline(float x0, float y0, float x1, float y1, float w, int argb) {
		rectSnap(x0, y0, x1, y0 + w, argb, true);
		rectSnap(x0, y1 - w, x1, y1, argb, true);
		rectSnap(x0, y0 + w, x0 + w, y1 - w, argb, true);
		rectSnap(x1 - w, y0 + w, x1, y1 - w, argb, true);
	}

	/** Outline with a soft glow around it (approximates the mockup's blurred outline). */
	public static void glowOutline(float x0, float y0, float x1, float y1, float w, int rgb, int a, int glowSteps) {
		for (int k = glowSteps; k >= 1; k--) {
			int ga = (int) (a * 0.22f * (1f - (k - 1f) / glowSteps));
			outline(x0 - k, y0 - k, x1 + k, y1 + k, 1, argb(rgb, ga));
			outline(x0 + w - 1 + k, y0 + w - 1 + k, x1 - w + 1 - k, y1 - w + 1 - k, 1, argb(rgb, ga / 2));
		}
		outline(x0, y0, x1, y1, w, argb(rgb, a));
	}

	/** Horizontal gradient strip one row tall, from color cl at xl to cr at xr. */
	private static void hgrad(float xl, float xr, float y, int cl, int cr) {
		int len = Math.round(xr - xl);
		if (len <= 0) return;
		Matrix3x2fStack p = pose();
		p.pushMatrix();
		p.translate(Math.round(xl), y + 1);
		p.rotate((float) (-Math.PI / 2));
		g.fillGradient(0, 0, 1, len, cl, cr);
		p.popMatrix();
	}

	// ---- slanted bars (para() in uf.py) ----

	/** x range of row r of the slanted slice [fa,fb] of a bar spanning x0..x1. ext extends rows outside the bar for glows. */
	private static float[] paraRow(float x0, float x1, int h, float s, float fa, float fb, boolean mirror, float r) {
		float L = (x1 - x0) - s, a = L * fa, b = L * fb;
		float t = h > 1 ? r / (h - 1f) : 0f;
		float off = s * (1f - t);
		return mirror ? new float[]{x1 - off - b, x1 - off - a} : new float[]{x0 + off + a, x0 + off + b};
	}

	public static void para(float x0, float x1, float y, int h, float s, float fa, float fb, boolean mirror, int argb) {
		paraExt(x0, x1, y, h, s, fa, fb, mirror, argb, 0);
	}

	public static void paraExt(float x0, float x1, float y, int h, float s, float fa, float fb, boolean mirror, int argb, int ext) {
		if (fb <= fa) return;
		for (int r = -ext; r < h + ext; r++) {
			float[] xr = paraRow(x0, x1, h, s, fa, fb, mirror, r);
			rect(xr[0] - ext, y + r, xr[1] + ext, y + r + 1, argb);
		}
	}

	public static void paraOutline(float x0, float x1, float y, int h, float s, float fa, float fb, boolean mirror, int argb) {
		for (int r = 0; r < h; r++) {
			float[] xr = paraRow(x0, x1, h, s, fa, fb, mirror, r);
			if (r == 0 || r == h - 1) rect(xr[0], y + r, xr[1], y + r + 1, argb);
			else { rect(xr[0], y + r, xr[0] + 1, y + r + 1, argb); rect(xr[1] - 1, y + r, xr[1], y + r + 1, argb); }
		}
	}

	/** Slanted divider line at fraction f (dark, 2px). */
	public static void divider(float x0, float x1, float y, int h, float s, float f, boolean mirror, int argb) {
		for (int r = 0; r < h; r++) {
			float x = paraRow(x0, x1, h, s, f, f, mirror, r)[0];
			rect(x - 1, y + r, x + 1, y + r + 1, argb);
		}
	}

	public static final int TRACK = 0xE10E101E; // (14,16,30,225)

	/** sbar() in uf.py: slanted bar with track, gradient fill and glow. Returns the slant. */
	public static float sbar(float x0, float x1, float y, int h, float f, int col, boolean mirror, int glow, int trackArgb) {
		float s = Math.max(3, (int) (h * 0.6f));
		para(x0, x1, y, h, s, 0, 1, mirror, (trackArgb & 0xFFFFFF) | (Math.round((trackArgb >>> 24) * alpha) << 24));
		f = Math.max(0, Math.min(1, f));
		if (f > 0) {
			// glow halo
			int steps = Math.max(1, glow / 2);
			for (int k = steps; k >= 1; k--) paraExt(x0, x1, y, h, s, 0, f, mirror, argb(col, 18 + 10 * (steps - k)), k);
			int dim = mix(col, 0, 0.5f);
			for (int r = 0; r < h; r++) {
				float[] xr = paraRow(x0, x1, h, s, 0, f, mirror, r);
				float tl = (xr[0] - x0) / (x1 - x0), tr = (xr[1] - x0) / (x1 - x0);
				int cl = mirror ? mix(col, dim, tl) : mix(dim, col, tl);
				int cr = mirror ? mix(col, dim, tr) : mix(dim, col, tr);
				hgrad(xr[0], xr[1], y + r, argb(cl, 255), argb(cr, 255));
			}
		}
		return s;
	}

	public static float sbar(float x0, float x1, float y, int h, float f, int col, boolean mirror, int glow) {
		return sbar(x0, x1, y, h, f, col, mirror, glow, TRACK);
	}

	// ---- glass strip ----

	public static void strip(float x0, float x1, float top, float bot, int line, float pulse) {
		if (pulse > 0) {
			for (int k = 10; k >= 1; k--) outline(x0 - k, top - k, x1 + k, bot + k, 1, argb(0xFF2832, (int) (200 * pulse * (1f - k / 11f) * 0.35f)));
		}
		int h = Math.round(bot - top);
		for (int i = 0; i < Math.min(20, h); i++) {
			int a = (int) (195 * Math.min(1f, (i + 10) / 30f));
			rect(x0, top + i, x1, top + i + 1, argb(DARK, a));
		}
		if (h > 20) rect(x0, top + 20, x1, bot, argb(DARK, 195));
		// glowing 2px top line
		int[] up = {70, 40, 18};
		for (int k = 0; k < up.length; k++) {
			rect(x0, top - 1 - k, x1, top - k, argb(line, up[k]));
			rect(x0, top + 2 + k, x1, top + 3 + k, argb(line, up[k]));
		}
		rect(x0, top, x1, top + 2, argb(line, 255));
		if (pulse > 0) outline(x0, top, x1, bot, 2, argb(0xFF2832, (int) (220 * pulse)));
	}

	// ---- icons ----

	private static final java.util.Map<String, Identifier> TEX = new java.util.HashMap<>();

	private static Identifier tex(String name) {
		return TEX.computeIfAbsent(name, n -> SenkoHud.id("textures/gui/" + n + ".png"));
	}

	/** glyph() in uf.py: 22px icon centered at cx,cy with a soft glow. Uses the colored icon, or tints the white one. */
	public static void glyph(String kind, float cx, float cy, int col, boolean tinted) {
		Identifier white = tex(kind + "_white");
		int x = Math.round(cx - 11), y = Math.round(cy - 11);
		g.blit(RenderPipelines.GUI_TEXTURED, white, x - 4, y - 4, 0, 0, 30, 30, 11, 11, 11, 11, argb(col, 40));
		g.blit(RenderPipelines.GUI_TEXTURED, white, x - 2, y - 2, 0, 0, 26, 26, 11, 11, 11, 11, argb(col, 45));
		if (tinted) g.blit(RenderPipelines.GUI_TEXTURED, white, x, y, 0, 0, 22, 22, 11, 11, 11, 11, argb(col, 255));
		else g.blit(RenderPipelines.GUI_TEXTURED, tex(kind), x, y, 0, 0, 22, 22, 11, 11, 11, 11, argb(0xFFFFFF, 255));
	}

	// ---- text ----
	// Classic Minecraft font, drawn on the physical pixel grid at a whole-number size so it stays crisp at any GUI scale.
	// "px" is the size the mockups used (Zen Dots / Audiowide px at GUI scale 3); we map it to a cap height and pick
	// the nearest whole multiple of the font's 7px cap height.

	public static final int LEFT = 0, CENTER = 1, RIGHT = 2;
	private static final int CAP = 7; // vanilla glyph cap height in font pixels (baseline is 7 below the top)

	private static int guiScale() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }

	/** Physical screen pixels per font pixel for this mockup size, at the current pose. */
	private static int fontPx(float px) {
		float physPerDesign = pose().m00() * guiScale();
		return Math.max(1, Math.round(0.72f * px * physPerDesign / CAP));
	}

	/** Width in design px (current pose units). */
	public static float textWidth(String s, FontDescription f, float px) {
		int k = fontPx(px);
		return Minecraft.getInstance().font.width(s) * k / (pose().m00() * guiScale());
	}

	/** Draw text with its baseline at y. */
	public static void text(String s, FontDescription f, float px, float x, float baseline, int rgb, int align, boolean shadow) {
		core(s, px, x, baseline, 1f, rgb, align, shadow, 255, 0, 0);
	}

	/** Draw text vertically centered (on its capitals) at y. */
	public static void textMid(String s, FontDescription f, float px, float x, float y, int rgb, int align, boolean shadow) {
		core(s, px, x, y, 0.5f, rgb, align, shadow, 255, 0, 0);
	}

	/** Draw text with the top of its capitals at y. */
	public static void textTop(String s, FontDescription f, float px, float x, float top, int rgb, int align, boolean shadow, int a) {
		core(s, px, x, top, 0f, rgb, align, shadow, a, 0, 0);
	}

	/**
	 * @param yAnchor 1 = y is the baseline, 0.5 = y is the middle of the capitals, 0 = y is the top of the capitals
	 * @param ox,oy   extra offset in physical pixels (for glow copies)
	 */
	private static void core(String s, float px, float x, float y, float yAnchor, int rgb, int align, boolean shadow, int a, int ox, int oy) {
		var font = Minecraft.getInstance().font;
		int G = guiScale();
		int k = fontPx(px);
		Matrix3x2fStack p = pose();
		org.joml.Vector2f v = p.transformPosition(x, y, new org.joml.Vector2f());
		int wPhys = font.width(s) * k;
		int X = Math.round(v.x * G) - wPhys * align / 2 + ox;
		int Y = Math.round(v.y * G - CAP * k * yAnchor) + oy;
		p.pushMatrix();
		p.identity();
		p.translate(X / (float) G, Y / (float) G);
		p.scale(k / (float) G);
		g.text(font, s, 0, 0, argb(rgb, a), shadow);
		p.popMatrix();
	}

	/** Text with a soft colored glow (big HP numbers). */
	public static void glowText(String s, FontDescription f, float px, float x, float baseline, int rgb, int align) {
		int[][] offs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-2, 0}, {2, 0}};
		for (int[] o : offs) core(s, px, x, baseline, 1f, rgb, align, false, 45, o[0], o[1]);
		core(s, px, x, baseline, 1f, rgb, align, true, 255, 0, 0);
	}

	private Draw() {}
}
