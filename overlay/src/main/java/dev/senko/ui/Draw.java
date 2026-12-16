package dev.senko.ui;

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

	/**
	 * Senkō UI fonts (Talon, Dec 15): Tektur SemiBold for big text (names, big numbers, headers), Kode Mono (a pixel font
	 * baked at 12 px for GUI scale 2) for small text. Tektur is loaded at size 10 so its capitals are 7 units tall with
	 * the baseline at 7, like vanilla. Kode Mono's sheet has 2 pixels per font unit, capitals 9 sheet px tall starting 5
	 * sheet px below the glyph top; it is always drawn at a whole number of screen pixels per sheet pixel so it stays crisp.
	 */
	public static final FontDescription TEKTUR = new FontDescription.Resource(SenkoUi.id("tektur"));
	public static final FontDescription KODE = new FontDescription.Resource(SenkoUi.id("kode_mono"));
	/** Old names: ZEN (display) is Tektur, AUDIO (labels) is Kode Mono; AUDIO text of 20+ px switches to Tektur. */
	public static final FontDescription ZEN = TEKTUR, AUDIO = KODE;

	public static net.minecraft.network.chat.Component kode(String s) {
		return net.minecraft.network.chat.Component.literal(s).withStyle(st -> st.withFont(KODE));
	}

	public static net.minecraft.network.chat.Component big(String s) {
		return net.minecraft.network.chat.Component.literal(s).withStyle(st -> st.withFont(TEKTUR));
	}

	/** The component with Kode Mono as its base font (parts that set their own font keep it). */
	public static net.minecraft.network.chat.Component kode(net.minecraft.network.chat.Component c) {
		return c.copy().withStyle(st -> st.withFont(KODE));
	}

	/** Width of a string in Kode Mono, in font units. */
	public static int pw(String s) { return Minecraft.getInstance().font.width(kode(s)); }

	/** Width of a string in Tektur, in font units. */
	public static int bw(String s) { return Minecraft.getInstance().font.width(big(s)); }

	/** Kode Mono screen pixels per sheet pixel for text that vanilla drew at k screen px per font unit. */
	public static int kn(int k) { return Math.max(1, Math.round(k * 7f / 9f)); }

	/** Width in screen pixels of Kode Mono text drawn for vanilla size k. */
	public static int kw(String s, int k) { return pw(s) * 2 * kn(k); }

	/** Pose scale (GUI units per font unit) for Kode Mono at vanilla size k. */
	public static float kodeScale(int k, int G) { return 2f * kn(k) / G; }

	/**
	 * Where Kode Mono's origin goes, in screen px, relative to the top of the 7k-tall capital box vanilla text used:
	 * its (smaller) capitals end up centred in that box.
	 */
	public static int kodeY(int k) { int n = kn(k); return Math.round((7 * k - 9 * n) / 2f) - 5 * n; }

	/** Longest prefix of s that is at most w font units wide in Kode Mono. */
	public static String fit(String s, int w) {
		int n = s.length();
		while (n > 0 && pw(s.substring(0, n)) > w) n--;
		return s.substring(0, n);
	}

	/** Global alpha multiplier (used for the target fade). */
	public static float alpha = 1f;
	public static GuiGraphicsExtractor g;
	/** When set (local design px), circuit traces must end left of this x. */
	public static float traceMaxX = Float.NaN;
	/** Strips drawn while set get no circuit traces (the chat panel). */
	public static boolean noTraces = false;

	// ---- boot animation hooks (set by Boot around each element; all off by default) ----
	/** Contents not drawn yet (glass only). */
	public static boolean hideContent = false;
	/** Text decode progress 0..1 (NaN = off): locked chars left of it, a block cursor, random glyphs after. */
	public static float decode = Float.NaN;
	public static int decodeSeed = 0;
	/** Bar fill multiplier (fills grow from 0 with a slight overshoot). */
	public static float barScale = 1f;
	/** 0 = icons hidden, 1 = solid color block, 2 = real icon. */
	public static int iconPhase = 2;
	/** Circuit traces: NaN = normal, otherwise drawn only left of this physical x (negative = none) with a bright head. */
	public static float traceReveal = Float.NaN;
	/** Ready swell: physical x of a bright band sweeping along the top lines (NaN = none). */
	public static float swellX = Float.NaN;

	private static final String GLITCH = "#%&@$*+=?<>/0123456789ABCDEFHKMNXZ";

	/** The string as the decode effect shows it right now. */
	public static String dec(String s) {
		if (Float.isNaN(decode) || s.isEmpty()) return s;
		int n = s.length(), lock = (int) Math.floor(decode * (n + 1));
		if (lock >= n + 1) return s;
		long step = System.currentTimeMillis() / 50;                 // random glyphs change at 20 Hz
		StringBuilder b = new StringBuilder(n);
		for (int i = 0; i < n; i++) {
			char c = s.charAt(i);
			if (i < lock || c == ' ') b.append(c);
			else if (i == lock) b.append('\u2588');
			else {
				long h = (step * 31 + i) * 0x9E3779B97F4A7C15L + decodeSeed * 1013L;
				h ^= h >>> 29;
				b.append(GLITCH.charAt((int) Math.floorMod(h, (long) GLITCH.length())));
			}
		}
		return b.toString();
	}

	/** Item icon at 0,0 (16x16) in the current pose, honoring the boot icon phase. */
	public static void item(net.minecraft.world.item.ItemStack st) {
		if (hideContent || iconPhase == 0) return;
		if (iconPhase == 1) { QuadBatch.fill(g, 1, 1, 15, 15, argb(CY, 200)); return; }
		g.item(st, 0, 0);
	}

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
		QuadBatch.fill(g, X0, Y0, X1, Y1, argb);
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
		QuadBatch.fillGradient(g, 0, 0, 1, len, cl, cr);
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
		if (hideContent) return s;
		f *= barScale;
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
		strip(x0, x1, top, bot, line, MG, pulse, 0, GLASS_A);
	}

	/**
	 * Senko glass strip, drawn on whole screen pixels: navy glass with the top-right and bottom-left corners cut at
	 * 45 deg, a glowing top line in topCol (-1 = none) and a glowing bottom line in botCol. The fill is the frosted glass shared with
	 * Dispatch (see {@link #glass}). seed is unused since circuit traces were dropped (Talon, Dec 14).
	 */
	public static void strip(float x0, float x1, float top, float bot, int topCol, int botCol, float pulse, int seed, int fillA) {
		if (pulse > 0) {
			for (int k = 10; k >= 1; k--) outline(x0 - k, top - k, x1 + k, bot + k, 1, argb(0xFF2832, (int) (200 * pulse * (1f - k / 11f) * 0.35f)));
		}
		Matrix3x2fStack p = pose();
		int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		org.joml.Vector2f a = p.transformPosition(x0, top, new org.joml.Vector2f());
		org.joml.Vector2f b = p.transformPosition(x1, bot, new org.joml.Vector2f());
		int X0 = Math.round(a.x * G), Y0 = Math.round(a.y * G), X1 = Math.round(b.x * G), Y1 = Math.round(b.y * G);
		if (X1 - X0 < 4 || Y1 - Y0 < 4) return;
		float physPer = p.m00() * G;
		int C = Math.max(2, Math.min(Math.round(12 * physPer), Math.min(X1 - X0, Y1 - Y0) / 3));   // 4 GUI px cut
		int lw = Math.max(1, Math.round(2 * physPer));
		Shape sh = new Shape(X0, Y0, X1, Y1, C);
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		glass(sh, fillA, physPer, lw);
		// edge lines with glow
		if (topCol != -1) edge(sh, true, lw, topCol);
		if (botCol != -1) edge(sh, false, lw, botCol);
		p.popMatrix();
		if (pulse > 0) outline(x0, top, x1, bot, 2, argb(0xFF2832, (int) (220 * pulse)));
	}

	/** Glass fill alpha: navy at 90% (Dispatch's frosted glass). Look-At uses 50%. */
	public static final int GLASS_A = 230;
	private static final int SHEEN = 0x96DCEB, BAND = 0xAAE6F0, GLASS_RGB = 0x070913;

	/** Dispatch's sheen: 160deg gradient, alpha .10 -> .03 at 22% -> 0 at 42%. */
	private static float sheenA(float t) {
		if (t <= 0f) return 25.5f;
		if (t < .22f) return 25.5f + (7.6f - 25.5f) * (t / .22f);
		if (t < .42f) return 7.6f * (1f - (t - .22f) / .20f);
		return 0f;
	}

	/** Dispatch's reflection band: 115deg, 0 at 58%, .035 at 62%, 0 at 70%. */
	private static float bandA(float t) {
		if (t <= .58f || t >= .70f) return 0f;
		return t < .62f ? 9f * (t - .58f) / .04f : 9f * (1f - (t - .62f) / .08f);
	}

	/**
	 * Frosted glass, the same recipe as Senko UI: Dispatch (Gfx.glass): dark navy fill, a soft diagonal sheen from the
	 * top-left, a faint reflection band, an inner shadow fading in from every edge and a 1px highlight under the top line.
	 * Drawn in physical pixels inside the strip's cut-corner shape. Lighter fills (Look-At) get proportionally lighter
	 * shading. The HUD does not blur the world behind it (that would need a shader pass every frame).
	 */
	static void glass(Shape sh, int fillA, float physPer, int lw) {
		int X0 = sh.X0(), Y0 = sh.Y0(), X1 = sh.X1(), Y1 = sh.Y1(), cut = sh.C();
		int W = X1 - X0, H = Y1 - Y0;
		float k = Math.min(1f, fillA / (float) GLASS_A);
		int c = argb(GLASS_RGB, fillA);
		QuadBatch.fill(g, X0, Y0 + cut, X1, Y1 - cut, c);
		for (int y = Y0; y < Y0 + cut; y++) QuadBatch.fill(g, sh.left(y), y, sh.right(y), y + 1, c);
		for (int y = Y1 - cut; y < Y1; y++) QuadBatch.fill(g, sh.left(y), y, sh.right(y), y + 1, c);

		// sheen + reflection band as vertical gradient strips (at most ~160 columns per strip)
		float L1 = 0.342f * W + 0.940f * H, L2 = 0.906f * W + 0.423f * H;
		int step = Math.max(3, W / 160);
		float[] ts = {0f, .22f, .42f}, tb = {.58f, .62f, .70f};
		for (int sx = 0; sx < W; sx += step) {
			int ex = Math.min(W, sx + step);
			float cx = (sx + ex) * 0.5f;
			int topY = Math.max(0, cut - (W - ex));
			int botY = Math.min(H, H - cut + sx);
			if (botY <= topY) continue;
			float prevY = topY;
			for (int i = 1; i < ts.length && prevY < botY; i++) {
				float yb = (ts[i] * L1 - 0.342f * cx) / 0.940f;
				if (yb <= prevY) continue;
				float y1 = Math.min(yb, botY);
				float t0 = (0.342f * cx + 0.940f * prevY) / L1, t1 = (0.342f * cx + 0.940f * y1) / L1;
				int ya = Y0 + Math.round(prevY), yz = Y0 + Math.round(y1);
				if (yz > ya) QuadBatch.fillGradient(g, X0 + sx, ya, X0 + ex, yz, argb(SHEEN, Math.round(sheenA(t0) * k)), argb(SHEEN, Math.round(sheenA(t1) * k)));
				prevY = y1;
			}
			for (int i = 0; i < 2; i++) {
				float ya = (tb[i] * L2 - 0.906f * cx) / 0.423f, yb = (tb[i + 1] * L2 - 0.906f * cx) / 0.423f;
				float y0 = Math.max(ya, topY), y1 = Math.min(yb, botY);
				if (y1 <= y0) continue;
				float t0 = (0.906f * cx + 0.423f * y0) / L2, t1 = (0.906f * cx + 0.423f * y1) / L2;
				int a0 = Y0 + Math.round(y0), a1 = Y0 + Math.round(y1);
				if (a1 > a0) QuadBatch.fillGradient(g, X0 + sx, a0, X0 + ex, a1, argb(BAND, Math.round(bandA(t0) * k)), argb(BAND, Math.round(bandA(t1) * k)));
			}
		}

		// inner shadow, fading in from every straight edge
		int S = Math.max(2, Math.min(Math.round(40 * physPer), Math.min(W, H) / 4));
		for (int d = 0; d < S; d++) {
			float f = 1f - d / (float) S;
			int col = argb(0x000000, Math.round(80f * f * f * k));
			int yt = Y0 + d, yb = Y1 - 1 - d;
			QuadBatch.fill(g, X0, yt, X1 - Math.max(0, cut - d), yt + 1, col);
			QuadBatch.fill(g, X0 + Math.max(0, cut - d), yb, X1, yb + 1, col);
			QuadBatch.fill(g, X0 + d, Y0, X0 + d + 1, Y1 - Math.max(0, cut - d), col);
			QuadBatch.fill(g, X1 - 1 - d, Y0 + Math.max(0, cut - d), X1 - d, Y1, col);
		}

		// 1px highlight just under the top line
		QuadBatch.fill(g, X0 + 1, Y0 + lw + 1, X1 - cut - 1, Y0 + lw + 2, argb(0xFFFFFF, Math.round(28 * k)));
	}

	/** The strip outline in physical px: a rectangle with the top-right and bottom-left corners cut by C. */
	record Shape(int X0, int Y0, int X1, int Y1, int C) {
		int right(int y) { return X1 - Math.max(0, C - (y - Y0)); }
		int left(int y) { return X0 + Math.max(0, C - (Y1 - 1 - y)); }
		boolean inside(int x, int y, int in) {
			// inset rectangle, and at least `in` px (measured along x) inside both cut diagonals
			// a whole (2in+1) square around the point fits: right() grows and left() grows with y, so test the
			// rows `in` above / below
			return y >= Y0 + in && y < Y1 - in && x >= left(y + in) + in && x < right(y - in) - in;
		}
	}

	/** Top (or bottom) line following the cut corner, with a soft glow outside and inside. */
	static void edge(Shape s, boolean top, int lw, int col) {
		int[] ga = {70, 40, 18};
		int X0 = s.X0, X1 = s.X1, Y0 = s.Y0, Y1 = s.Y1, C = s.C;
		for (int k = 3; k >= 1; k--) {
			int c = argb(col, ga[k - 1]);
			if (top) {
				QuadBatch.fill(g, X0, Y0 - k, X1 - C + k, Y0 - k + 1, c);                     // outside
				QuadBatch.fill(g, X0, Y0 + lw - 1 + k, X1 - C, Y0 + lw + k, c);               // inside
				for (int i = 0; i <= C; i++) {
					int x = X1 - C + i, y = Y0 + i;
					QuadBatch.fill(g, x - 1 + k, y, x + k, y + 1, c);
					if (x - lw - k >= X0) QuadBatch.fill(g, x - lw - k, y, x - lw - k + 1, y + 1, c);
				}
			} else {
				QuadBatch.fill(g, X0 + C - k, Y1 - 1 + k, X1, Y1 + k, c);
				QuadBatch.fill(g, X0 + C, Y1 - lw - k, X1, Y1 - lw - k + 1, c);
				for (int i = 0; i <= C; i++) {
					int y = Y1 - 1 - i, x = X0 + Math.max(0, C - i);
					QuadBatch.fill(g, x - k, y, x - k + 1, y + 1, c);
					if (x + lw - 1 + k < X1) QuadBatch.fill(g, x + lw - 1 + k, y, x + lw + k, y + 1, c);
				}
			}
		}
		int c = argb(col, 255);
		if (top && !Float.isNaN(swellX) && swellX > X0 - 40 && swellX < X1 + 40) {
			int sxx = Math.round(swellX);
			for (int dx = -36; dx <= 36; dx++) {
				int x = sxx + dx;
				if (x < X0 || x >= X1 - C) continue;
				int a = Math.round(190 * (1 - Math.abs(dx) / 37f));
				QuadBatch.fill(g, x, Y0 - 2, x + 1, Y0 + lw + 2, argb(mix(col, 0xFFFFFF, 0.6f), a));
			}
		}
		if (top) {
			QuadBatch.fill(g, X0, Y0, X1 - C, Y0 + lw, c);
			for (int i = 0; i <= C; i++) { int x = X1 - C + i, y = Y0 + i; QuadBatch.fill(g, Math.max(X0, x - lw), y, x, y + 1, c); }
		} else {
			QuadBatch.fill(g, X0 + C, Y1 - lw, X1, Y1, c);
			for (int i = 0; i <= C; i++) { int y = Y1 - 1 - i, x = X0 + Math.max(0, C - i); QuadBatch.fill(g, x, y, Math.min(X1, x + lw), y + 1, c); }
		}
	}

	/**
	 * Faint circuit traces: horizontal run, one 45 deg jog, horizontal run, 2x2 vias at both ends. Laid out from the
	 * seed and the strip size only (no jitter); a trace is kept only if every point is inside the glass with the inset
	 * (the shape is convex, so checking the corner points of each segment is enough).
	 */
	/** Trace layout key: everything the layout depends on (it never depends on time or colour). */
	private record TraceKey(int X0, int Y0, int X1, int Y1, int C, int seed, int in, int G, float physPer, int limitX) {}
	private static final java.util.Map<TraceKey, int[][]> TRACE_CACHE = new java.util.HashMap<>();

	/** The accepted traces {sx, sy, ax, bx, by, ex, D, across} for this strip; worked out once per strip size/position. */
	private static int[][] traceLayout(Shape s, int seed, int in, int G, float physPer, int limitX) {
		TraceKey key = new TraceKey(s.X0, s.Y0, s.X1, s.Y1, s.C, seed, in, G, physPer, limitX);
		int[][] cached = TRACE_CACHE.get(key);
		if (cached != null) return cached;
		java.util.Random r = new java.util.Random(seed * 7919L + 17);
		int w = s.X1 - s.X0, h = s.Y1 - s.Y0, v = Math.max(2, G);
		int want = Math.max(2, Math.min(5, w * h / 9000)), made = 0;
		java.util.List<int[]> out = new java.util.ArrayList<>();
		for (int tries = 0; tries < 80 && made < want; tries++) {
			int D = Math.round((18 + r.nextFloat() * 6) * physPer);                    // drop: 6-8 GUI px, always down
			int across = Math.max(1, Math.round(D * 4f / 7f));                         // ~60 deg from horizontal
			int sx = s.X0 + in + v + (int) (r.nextFloat() * w * 0.55f);
			int sy = s.Y0 + in + v + (int) (r.nextFloat() * Math.max(1, h - 2 * in - 2 * v - D));
			int l1 = Math.round((10 + r.nextFloat() * 50) * physPer * 1.5f);
			int l2 = Math.round((6 + r.nextFloat() * 24) * physPer * 1.5f);           // short run after the drop
			int ax = sx + l1, bx = ax + across, by = sy + D, ex = bx + l2;
			int m = in + v;
			if (!s.inside(sx - v, sy - v, m - v) || !s.inside(sx - v, sy + v, m - v) || !s.inside(ax + 1, sy - 1, m - v)
					|| !s.inside(bx + 1, by + 1, m - v) || !s.inside(ex + v, by - v, m - v) || !s.inside(ex + v, by + v, m - v)
					|| ex + v > limitX) continue;
			out.add(new int[]{sx, sy, ax, bx, by, ex, D, across});
			made++;
		}
		int[][] layout = out.toArray(new int[0][]);
		if (TRACE_CACHE.size() > 256) TRACE_CACHE.clear();    // moving / resizing strips in F7 makes new keys
		TRACE_CACHE.put(key, layout);
		return layout;
	}

	private static void traces(Shape s, int seed, int in, int G, float physPer, int col, int limitX) {
		int v = Math.max(2, G);
		double t = System.currentTimeMillis() / 4000.0 * Math.PI * 2;
		int a = (int) Math.round(255 * (0.32 + 0.16 * (0.5 + 0.5 * Math.sin(t))));   // 32% -> 48%
		int gl = argb(col, 31), via = argb(col, 153);                                  // glow ~12%, vias ~60%
		for (int[] tr : traceLayout(s, seed, in, G, physPer, limitX)) {
			int sx = tr[0], sy = tr[1], ax = tr[2], bx = tr[3], by = tr[4], ex = tr[5], D = tr[6], across = tr[7];
			int c = argb(col, a);
			int R = Float.isNaN(traceReveal) ? Integer.MAX_VALUE : Math.round(traceReveal);
			if (R < sx) continue;
			// glow 1px either side, then the line (clipped at the boot reveal edge)
			hfill(sx, ax, sy - 1, gl, R); hfill(sx, ax, sy + 1, gl, R);
			hfill(bx, ex, by - 1, gl, R); hfill(bx, ex, by + 1, gl, R);
			for (int y = 0; y <= D; y++) {
				int x = ax + Math.round(y * across / (float) D);
				if (x + 2 <= R) { QuadBatch.fill(g, x - 1, sy + y, x, sy + y + 1, gl); QuadBatch.fill(g, x + 1, sy + y, x + 2, sy + y + 1, gl); }
			}
			hfill(sx, ax, sy, c, R);
			for (int y = 0; y <= D; y++) { int x = ax + Math.round(y * across / (float) D); if (x < R) QuadBatch.fill(g, x, sy + y, x + 1, sy + y + 1, c); }
			hfill(bx, ex, by, c, R);
			QuadBatch.fill(g, sx - v / 2, sy - v / 2, sx - v / 2 + v, sy - v / 2 + v, via);
			if (ex <= R) QuadBatch.fill(g, ex - v / 2, by - v / 2, ex - v / 2 + v, by - v / 2 + v, via);
			// bright leading edge while the reveal sweeps through this trace
			if (R != Integer.MAX_VALUE && R < ex + v) {
				int hy = R <= ax ? sy : R >= bx ? by : sy + Math.round((R - ax) * D / (float) across);
				QuadBatch.fill(g, R - 1, hy - 1, R + 2, hy + 2, argb(0xFFFFFF, 230));
				QuadBatch.fill(g, R - 2, hy - 2, R + 3, hy + 3, argb(col, 90));
			}
		}
	}

	private static void hfill(int x0, int x1, int y, int c, int R) {
		int e = Math.min(x1, R);
		if (e > x0) QuadBatch.fill(g, x0, y, e, y + 1, c);
	}

	// ---- icons ----

	private static final java.util.Map<String, Identifier> TEX = new java.util.HashMap<>();

	private static Identifier tex(String name) {
		return TEX.computeIfAbsent(name, n -> SenkoUi.id("textures/gui/" + n + ".png"));
	}

	/** glyph() in uf.py: 22px icon centered at cx,cy with a soft glow. Uses the colored icon, or tints the white one. */
	public static void glyph(String kind, float cx, float cy, int col, boolean tinted) {
		if (hideContent || iconPhase == 0) return;
		int x = Math.round(cx - 11), y = Math.round(cy - 11);
		if (iconPhase == 1) { rect(x + 2, y + 2, x + 20, y + 20, argb(col, 200)); return; }
		Identifier white = tex(kind + "_white");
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

	private static boolean isBig(FontDescription f, float px) { return f == TEKTUR || px >= 20; }

	/** Width in screen px of s drawn by core() at vanilla size k. */
	private static int physW(String s, boolean big, int k) { return big ? bw(s) * k : kw(s, k); }

	/** Width in design px (current pose units). */
	public static float textWidth(String s, FontDescription f, float px) {
		int k = fontPx(px);
		return physW(s, isBig(f, px), k) / (pose().m00() * guiScale());
	}

	/** Draw text with its baseline at y. */
	public static void text(String s, FontDescription f, float px, float x, float baseline, int rgb, int align, boolean shadow) {
		core(s, f, px, x, baseline, 1f, rgb, align, shadow, 255, 0, 0);
	}

	/** Draw text vertically centered (on its capitals) at y. */
	public static void textMid(String s, FontDescription f, float px, float x, float y, int rgb, int align, boolean shadow) {
		core(s, f, px, x, y, 0.5f, rgb, align, shadow, 255, 0, 0);
	}

	/** Draw text with the top of its capitals at y. */
	public static void textTop(String s, FontDescription f, float px, float x, float top, int rgb, int align, boolean shadow, int a) {
		core(s, f, px, x, top, 0f, rgb, align, shadow, a, 0, 0);
	}

	/**
	 * @param yAnchor 1 = y is the baseline, 0.5 = y is the middle of the capitals, 0 = y is the top of the capitals
	 * @param ox,oy   extra offset in physical pixels (for glow copies)
	 */
	private static void core(String s, FontDescription f, float px, float x, float y, float yAnchor, int rgb, int align, boolean shadow, int a, int ox, int oy) {
		if (hideContent) return;
		s = dec(s);
		var font = Minecraft.getInstance().font;
		int G = guiScale();
		int k = fontPx(px);
		Matrix3x2fStack p = pose();
		org.joml.Vector2f v = p.transformPosition(x, y, new org.joml.Vector2f());
		boolean big = isBig(f, px);
		int wPhys = physW(s, big, k);
		int X = Math.round(v.x * G) - wPhys * align / 2 + ox;
		int Y;
		if (big) Y = Math.round(v.y * G - CAP * k * yAnchor) + oy;
		else { int n = kn(k); Y = Math.round(v.y * G - (5 * n + 9 * n * yAnchor)) + oy; }
		p.pushMatrix();
		p.identity();
		p.translate(X / (float) G, Y / (float) G);
		p.scale(big ? k / (float) G : kodeScale(k, G));
		g.text(font, big ? big(s) : kode(s), 0, 0, argb(rgb, a), shadow);
		p.popMatrix();
	}

	/** Text with a soft colored glow (big HP numbers). */
	public static void glowText(String s, FontDescription f, float px, float x, float baseline, int rgb, int align) {
		int[][] offs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-2, 0}, {2, 0}};
		for (int[] o : offs) core(s, f, px, x, baseline, 1f, rgb, align, false, 45, o[0], o[1]);
		core(s, f, px, x, baseline, 1f, rgb, align, true, 255, 0, 0);
	}

	/** Width of a styled component in current pose units, at this mockup size. */
	public static float textWidth(net.minecraft.network.chat.Component c, float px) {
		int k = fontPx(px);
		return Minecraft.getInstance().font.width(kode(c)) * 2 * kn(k) / (pose().m00() * guiScale());
	}

	/** Styled component (keeps its own colors / fonts), left-aligned at x, vertically centered on its capitals at y. */
	public static void textComp(net.minecraft.network.chat.Component c, float px, float x, float y, int a, boolean shadow) {
		if (hideContent) return;
		if (!Float.isNaN(decode)) c = net.minecraft.network.chat.Component.literal(dec(c.getString()));
		var font = Minecraft.getInstance().font;
		int G = guiScale();
		int k = fontPx(px);
		Matrix3x2fStack p = pose();
		org.joml.Vector2f v = p.transformPosition(x, y, new org.joml.Vector2f());
		int X = Math.round(v.x * G);
		int n = kn(k);
		int Y = Math.round(v.y * G - (5 * n + 4.5f * n));
		p.pushMatrix();
		p.identity();
		p.translate(X / (float) G, Y / (float) G);
		p.scale(kodeScale(k, G));
		g.text(font, kode(c), 0, 0, argb(0xFFFFFF, a), shadow);
		p.popMatrix();
	}

	/**
	 * A tiny pixel glyph ('X' = lit) drawn on the same physical pixel grid and size as text of this mockup size,
	 * right edge at x, vertically centered at y, with the vanilla-style drop shadow.
	 */
	public static void pixelGlyph(String[] rows, float px, float xRight, float yMid, int rgb) {
		if (hideContent) return;
		int G = guiScale();
		int k = fontPx(px);
		Matrix3x2fStack p = pose();
		org.joml.Vector2f v = p.transformPosition(xRight, yMid, new org.joml.Vector2f());
		int cols = rows[0].length();
		int X = Math.round(v.x * G) - cols * k;
		int Y = Math.round(v.y * G - rows.length * k / 2f);
		int shadow = (rgb & 0xFCFCFC) >> 2;
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		for (int pass = 0; pass < 2; pass++) {
			int o = pass == 0 ? k : 0, col = argb(pass == 0 ? shadow : rgb, 255);
			for (int r = 0; r < rows.length; r++)
				for (int c = 0; c < cols; c++)
					if (rows[r].charAt(c) == 'X') QuadBatch.fill(g, X + c * k + o, Y + r * k + o, X + (c + 1) * k + o, Y + (r + 1) * k + o, col);
		}
		p.popMatrix();
	}

	private Draw() {}
}
