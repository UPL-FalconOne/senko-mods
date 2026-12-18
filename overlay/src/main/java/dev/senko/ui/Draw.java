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
	/** Senkō Bay palette (Dec 16): Ghost, Corruption, Alert, steel, Legacy, Void. Same roles as Market. */
	public static final int CY = 0x00D9F2, MG = 0xD92D83, AM = 0xFFB000, VI = 0x8AA3AE, XPC = 0xA99159,
			AIR = 0x7FE8F5, MNT = 0x5FB3A5, PUR = 0xA335EE, ORG = 0xFF8000, DARK = 0x080D16;
	/** Legacy (headings, money, levels), Reclamation text tint (gains), Reclamation, body text, gray, dim, separators. */
	public static final int LEG = 0xA99159, REC = 0x5FB3A5, RECD = 0x397F75, TXT = 0xDFE9EE, GRAY = 0x8AA3AE, DIMT = 0x5B6B78, SEPC = 0x1E3640;

	/**
	 * Senkō UI fonts (Dec 15): Tektur SemiBold for big text (names, big numbers, headers), Kode Mono (a pixel font
	 * baked at 12 px for GUI scale 2) for small text. Tektur is loaded at size 10 so its capitals are 7 units tall with
	 * the baseline at 7, like vanilla. Kode Mono's sheet has 2 pixels per font unit, capitals 9 sheet px tall starting 5
	 * sheet px below the glyph top; it is always drawn at a whole number of screen pixels per sheet pixel so it stays crisp.
	 */
	public static final FontDescription TEKTUR = new FontDescription.Resource(SenkoUi.id("tektur"));
	public static final FontDescription KODE = new FontDescription.Resource(SenkoUi.id("kode_mono"));
	/** Old names: ZEN (display) is Tektur, AUDIO (labels) is Kode Mono; AUDIO text of 20+ px switches to Tektur. */
	public static final FontDescription ZEN = TEKTUR, AUDIO = KODE;
	/** Tektur Bold (CSS weight 700 in the mockups). TEKTUR is Medium (500) for HUD text drawn through PxFont. */
	public static final FontDescription TEKB = new FontDescription.Resource(SenkoUi.id("px_tekb_marker"));

	/** Letter-spacing in design px for the next text calls (CSS letter-spacing); reset to 0 by the caller. */
	public static float ls = 0f;

	static PxFont.Face face(FontDescription f) { return f == KODE ? PxFont.Face.KODE : f == TEKB ? PxFont.Face.TEKB : PxFont.Face.TEKM; }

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

	/** Screen px per design px at GUI scale G with no extra element scale. */
	public static float physPerGui(int G) { return G / 3f; }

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
	 * Dispatch (see {@link #glass}). seed is unused since circuit traces were dropped (Dec 14).
	 */
	public static void strip(float x0, float x1, float top, float bot, int topCol, int botCol, float pulse, int seed, int fillA) {
		Matrix3x2fStack p = pose();
		int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		org.joml.Vector2f a = p.transformPosition(x0, top, new org.joml.Vector2f());
		org.joml.Vector2f b = p.transformPosition(x1, bot, new org.joml.Vector2f());
		int X0 = Math.round(a.x * G), Y0 = Math.round(a.y * G), X1 = Math.round(b.x * G), Y1 = Math.round(b.y * G);
		if (X1 - X0 < 4 || Y1 - Y0 < 4) return;
		float physPer = p.m00() * G;
		int C = Math.max(2, Math.min(Math.round(14 * physPer), Math.min(X1 - X0, Y1 - Y0) / 3));   // cut, 14 design px like Market
		int lw = Math.max(2, Math.round(3 * physPer));                                              // 3 design px = 2 px at 1080p
		Shape sh = new Shape(X0, Y0, X1, Y1, C);
		String key = Fx.cur;
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		glass(sh, fillA, physPer, lw);
		if (key != null && !hideContent) effects(sh, key, physPer, lw, fillA);
		if (topCol != -1) edge(sh, true, lw, topCol, Float.isNaN(edgeTop) ? 1f : edgeTop, key == null ? Float.NaN : Fx.pulse(key), key, physPer);
		if (botCol != -1) edge(sh, false, lw, botCol, Float.isNaN(edgeBot) ? 1f : edgeBot, Float.NaN, null, physPer);
		p.popMatrix();
	}

	/** Boot-in: how much of the top / bottom edge has drawn in (0..1, NaN = all). */
	public static float edgeTop = Float.NaN, edgeBot = Float.NaN;
	/** Strips that get the 計 watermark (big panels only). */
	public static boolean watermark = false;

	private static final Identifier SPOT = SenkoUi.id("textures/gui/fx_spot.png"), WM = SenkoUi.id("textures/gui/fx_kei.png");

	/** Parallax light, 計 watermark, holo scan, focus wash and frame flash, inside the glass shape. */
	private static void effects(Shape sh, String key, float physPer, int lw, int fillA) {
		int X0 = sh.X0(), Y0 = sh.Y0(), X1 = sh.X1(), Y1 = sh.Y1(), C = sh.C();
		int W = X1 - X0, H = Y1 - Y0;
		float k = Math.min(1f, fillA / (float) GLASS_A);
		int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		// 5 parallax light: a soft Ghost spot near the top-left that drifts against camera turns
		g.enableScissor(X0 / G, Y0 / G, (X1 + G - 1) / G, (Y1 + G - 1) / G);
		try {
			int S = Math.round(Math.max(W, H) * 1.1f);
			int sx = Math.round(X0 + W * (0.22f + Fx.parX * 0.3f) - S / 2f), sy = Math.round(Y0 + H * (0.1f + Fx.parY * 0.4f) - S / 2f);
			g.blit(RenderPipelines.GUI_TEXTURED, SPOT, sx, sy, 0f, 0f, S, S, 128, 128, 128, 128, argb(CY, Math.round(20 * k)));
			// 7 watermark: 計, faint, bottom-right, drifting a little the other way
			if (watermark) {
				int ws = Math.round(H * 1.15f);
				int wx = Math.round(X1 - 18 * physPer - ws - Fx.parX * 10 * physPer), wy = Math.round(Y1 - ws * 0.72f - Fx.parY * 6 * physPer);
				g.blit(RenderPipelines.GUI_TEXTURED, WM, wx, wy, 0f, 0f, ws, ws, 128, 128, 128, 128, argb(CY, Math.round(12 * k)));
			}
		} finally {
			g.disableScissor();
		}
		// 6 holo scan: one band sweeps down
		float sp = Fx.scanP(key);
		if (!Float.isNaN(sp)) {
			float fade = sp > 0.9f ? (1 - sp) / 0.1f : 1f;
			int band = Math.max(6, Math.round(H * 0.7f));
			int by = Math.round(Y0 - band + sp * (H + band));
			for (int y = Math.max(Y0, by); y < Math.min(Y1, by + band); y++) {
				float t = (y - by) / (float) band;
				float al = t < .7f ? 18 * t / .7f : t < .96f ? 18 + 33 * (t - .7f) / .26f : 51 * (1 - (t - .96f) / .04f);
				QuadBatch.fill(g, sh.left(y), y, sh.right(y), y + 1, argb(CY, Math.round(al * fade)));
			}
		}
		// focus wash: a soft band slides left to right
		float wp = Fx.washP(key);
		if (!Float.isNaN(wp)) {
			int col = Fx.washCol(key), bw = W / 2;
			int cx = Math.round(X0 - bw + wp * (W + bw));
			int step = Math.max(2, bw / 24);
			for (int x = Math.max(X0, cx - bw / 2); x < Math.min(X1, cx + bw / 2); x += step) {
				float t = 1 - Math.abs(x + step / 2f - cx) / (bw / 2f);
				int top = Y0 + Math.max(0, C - (X1 - x)), bot = Y1 - Math.max(0, C - (x - X0));
				QuadBatch.fill(g, x, top, Math.min(X1, x + step), bot, argb(col, Math.round(46 * t * (1 - wp * 0.5f))));
			}
		}
		// event flash: inset glow in the event colour
		float fa = Fx.flashA(key);
		if (fa > 0) {
			int col = Fx.flashCol(key), S = Math.max(3, Math.round(44 * physPer));
			for (int dd = 0; dd < S; dd++) {
				float f = 1f - dd / (float) S;
				int c = argb(col, Math.round(110 * fa * f * f));
				QuadBatch.fill(g, X0 + dd, Y0 + dd, X1 - dd - Math.max(0, C - dd), Y0 + dd + 1, c);
				QuadBatch.fill(g, X0 + dd + Math.max(0, C - dd), Y1 - dd - 1, X1 - dd, Y1 - dd, c);
				QuadBatch.fill(g, X0 + dd, Y0 + dd + 1, X0 + dd + 1, Y1 - dd - 1 - Math.max(0, C - dd), c);
				QuadBatch.fill(g, X1 - dd - 1, Y0 + dd + 1 + Math.max(0, C - dd), X1 - dd, Y1 - dd - 1, c);
			}
		}
	}

	/** Glass fill alpha: navy at 90% (Dispatch's frosted glass). Look-At uses 50%. */
	public static final int GLASS_A = 230;
	private static final int SHEEN = 0x96DCEB, BAND = 0xAAE6F0, GLASS_RGB = 0x080D16;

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

	/**
	 * Top (or bottom) edge line that follows the cut corner with a true mitre: the same thickness along the straight
	 * run and down the 45 deg cut (the band is every pixel whose distance to the outline is in [0, lw)). A soft glow
	 * sits outside and inside it. reveal draws it in from the left (boot-in); pulse (0..1) runs a bright spot along
	 * the top line and down the cut; event rings burst on the top line.
	 */
	static void edge(Shape s, boolean top, int lw, int col, float reveal, float pulse, String key, float physPer) {
		if (reveal <= 0) return;
		int len = s.X1() - s.X0();
		int lim = s.X0() + Math.round(len * Math.min(1, reveal)) + (reveal >= 1 ? s.C() + 4 * lw : 0);
		int[] ga = {70, 40, 18};
		for (int k = 3; k >= 1; k--) {
			band(s, top, -k, 1, argb(col, ga[k - 1]), lim);              // glow outside
			band(s, top, lw - 1 + k, 1, argb(col, ga[k - 1] / 2), lim);  // glow inside
		}
		band(s, top, 0, lw, argb(col, 255), lim);
		if (top && !Float.isNaN(pulse)) spot(s, lw, col, pulse, lim);
		if (top && key != null) for (float[] r : Fx.rings(key)) ring(s, lw, r, physPer);
	}

	private static final float R2 = 1.41421356f;

	/** Pixels at distance [o, o+t) from the top (or bottom) outline incl. its cut, mitred at the corner, x < lim. */
	private static void band(Shape s, boolean top, int o, int t, int c, int lim) {
		int X0 = s.X0(), X1 = s.X1(), C = s.C();
		if (top) {
			int K = X1 - C, Y0 = s.Y0();
			int rows = C + (int) Math.ceil((o + t) * R2) + 1;
			for (int dy = o; dy < rows; dy++) {
				int xl, xr = Math.round(K + dy - o * R2);
				if (dy < o + t) xl = X0;
				else xl = Math.round(K + dy - (o + t) * R2);
				xr = Math.min(xr, X1 + Math.max(0, -o)); xr = Math.min(xr, lim);
				xl = Math.max(xl, X0 - (o < 0 && dy < o + t ? 0 : 0));
				if (xr > xl) QuadBatch.fill(g, xl, Y0 + dy, xr, Y0 + dy + 1, c);
			}
		} else {
			int K = X0 + C, Y1 = s.Y1();
			int rows = C + (int) Math.ceil((o + t) * R2) + 1;
			for (int dy = o; dy < rows; dy++) {
				int xr, xl = Math.round(K - dy + o * R2);
				if (dy < o + t) xr = X1;
				else xr = Math.round(K - dy + (o + t) * R2);
				xl = Math.max(xl, X0 - Math.max(0, -o));
				xr = Math.min(xr, lim);
				if (xr > xl) QuadBatch.fill(g, xl, Y1 - 1 - dy, xr, Y1 - dy, c);
			}
		}
	}

	/** Signal pulse: a white-hot spot at fraction u of the top path (straight run, then down the cut). */
	private static void spot(Shape s, int lw, int col, float u, int lim) {
		int X0 = s.X0(), Y0 = s.Y0(), C = s.C(), K = s.X1() - C;
		float runL = K - X0, cutL = C * R2, L = runL + cutL;
		float pos = -40 + u * (L + 80);
		int R = Math.max(18, lw * 14);
		int hot = mix(col, 0xFFFFFF, 0.65f);
		// straight run: columns around pos
		for (int x = Math.round(pos - R); x <= Math.round(pos + R); x++) {
			if (x < X0 || x >= K || x >= lim) continue;
			float f = 1 - Math.abs(x - pos) / R;
			QuadBatch.fill(g, x, Y0 - 2, x + 1, Y0 + lw + 2, argb(col, Math.round(60 * f)));
			QuadBatch.fill(g, x, Y0, x + 1, Y0 + lw, argb(hot, Math.round(235 * f * f)));
		}
		// down the cut: rows by path distance
		for (int dy = 0; dy <= C; dy++) {
			float pu = runL + dy * R2;
			float f = 1 - Math.abs(pu - pos) / R;
			if (f <= 0) continue;
			int xr = Math.min(s.X1(), K + dy), xl = Math.round(K + dy - lw * R2);
			QuadBatch.fill(g, xl, Y0 + dy, xr, Y0 + dy + 1, argb(hot, Math.round(235 * f * f)));
		}
	}

	/** Event ring: a spot on the top line that widens and fades (r = {x design, progress, color bits}). */
	private static void ring(Shape s, int lw, float[] r, float physPer) {
		float p = r[1];
		int col = Float.floatToRawIntBits(r[2]);
		int cx = Math.round(s.X0() + r[0] * physPer);
		int half = Math.round((9 + 91 * Fx.ease(p)) * physPer);
		int a = Math.round(255 * (1 - p));
		int K = s.X1() - s.C();
		int x0 = Math.max(s.X0(), cx - half), x1 = Math.min(K, cx + half);
		if (x1 <= x0) return;
		QuadBatch.fill(g, x0, s.Y0() - 3, x1, s.Y0() + lw + 3, argb(col, a / 4));
		QuadBatch.fill(g, x0, s.Y0() - 1, x1, s.Y0() + lw + 1, argb(col, a / 2));
		int ih = Math.max(1, half / 3);
		QuadBatch.fill(g, Math.max(x0, cx - ih), s.Y0(), Math.min(x1, cx + ih), s.Y0() + lw, argb(0xFFFFFF, a));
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
	// "px" is the CSS font size in the mockup (design px). On screen it is px * G/3 real pixels; PxFont draws that size
	// exactly (its own TTF raster, light hinting, no scaling), glyph by glyph on whole pixels like the browser.
	// Font metrics (both faces): cap height 0.70 em.

	public static final int LEFT = 0, CENTER = 1, RIGHT = 2;
	private static final float CAP = 0.70f;

	private static int guiScale() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }

	/** Screen px per design px at the current pose. */
	private static float phys() { return pose().m00() * guiScale(); }

	/** Width in design px (current pose units), without trailing letter-spacing. */
	public static float textWidth(String s, FontDescription f, float px) {
		float ph = phys();
		return PxFont.width(face(f), px * ph, s, ls * ph) / ph;
	}

	/** Draw text with its baseline at y. */
	public static void text(String s, FontDescription f, float px, float x, float baseline, int rgb, int align, boolean shadow) {
		core(s, f, px, x, baseline, 1f, rgb, align, shadow, 255, null);
	}

	/** Draw text vertically centered (on its capitals) at y. */
	public static void textMid(String s, FontDescription f, float px, float x, float y, int rgb, int align, boolean shadow) {
		core(s, f, px, x, y, 0.5f, rgb, align, shadow, 255, null);
	}

	/** Draw text with the top of its capitals at y. */
	public static void textTop(String s, FontDescription f, float px, float x, float top, int rgb, int align, boolean shadow, int a) {
		core(s, f, px, x, top, 0f, rgb, align, shadow, a, null);
	}

	/** Drop shadow only where the mockup has one (slot counts): CSS 1px 1px 0 #000 plus a soft dark halo. */
	public static boolean dropShadow = false;

	/** Screen-px anchor {left x, baseline} for text at design (x, y). */
	private static float[] place(float w, float em, float x, float y, float yAnchor, int align) {
		int G = guiScale();
		org.joml.Vector2f v = pose().transformPosition(x, y, new org.joml.Vector2f());
		float X = v.x * G - w * align / 2f;
		float base = v.y * G + (1 - yAnchor) * CAP * em;
		return new float[]{Math.round(X), Math.round(base)};
	}

	/**
	 * @param yAnchor 1 = y is the baseline, 0.5 = y is the middle of the capitals, 0 = y is the top of the capitals
	 */
	private static void core(String s, FontDescription f, float px, float x, float y, float yAnchor, int rgb, int align, boolean shadow, int a, float[] glow) {
		if (hideContent || s.isEmpty()) return;
		s = dec(s);
		float ph = phys(), em = px * ph, lsp = ls * ph;
		PxFont.Face fc = face(f);
		float w = PxFont.width(fc, em, s, lsp);
		float[] at = place(w, em, x, y, yAnchor, align);
		if (glow != null) glowRings(fc, em, s, at[0], (int) at[1], lsp, rgb, glow[0], glow[1] * ph);
		if (dropShadow) {
			PxFont.draw(g, fc, em, s, at[0] + 1, (int) at[1] + 1, argb(0x000000, a * 200 / 255), lsp, null);
		}
		PxFont.draw(g, fc, em, s, at[0], (int) at[1], argb(rgb, a), lsp, null);
	}

	/** CSS text-shadow 0 0 R: faint copies on rings around the text, drawn under it. */
	private static void glowRings(PxFont.Face fc, float em, String s, float x, int base, float lsp, int rgb, float a, float R) {
		int r = Math.max(1, Math.round(R));
		int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
		for (int rad = r; rad >= 1; rad -= Math.max(1, r / 4)) {
			float wgt = 1f - (rad - 1f) / r;
			int c = argb(rgb, Math.round(255 * a * 0.11f * wgt * wgt));
			for (int[] d : dirs) {
				float dx = d[0] * rad * (d[1] != 0 ? 0.7071f : 1f), dy = d[1] * rad * (d[0] != 0 ? 0.7071f : 1f);
				PxFont.draw(g, fc, em, s, Math.round(x + dx), Math.round(base + dy), c, lsp, null);
			}
		}
	}

	/** Text with a soft glow in its own color (CSS text-shadow 0 0 12px color at 45%). */
	public static void glowText(String s, FontDescription f, float px, float x, float baseline, int rgb, int align) {
		core(s, f, px, x, baseline, 1f, rgb, align, false, 255, new float[]{0.45f, 12f});
	}

	/** Text with a glow of strength a (0..1) and radius r design px, anchored like textTop / text by yAnchor. */
	public static void glowTextAt(String s, FontDescription f, float px, float x, float y, float yAnchor, int rgb, int align, float a, float r) {
		core(s, f, px, x, y, yAnchor, rgb, align, false, 255, new float[]{a, r});
	}

	/** Plain characters and per-character colors of a styled component (white parts become fallback). */
	private static final java.util.Map<net.minecraft.network.chat.Component, Object[]> FLAT = new java.util.WeakHashMap<>();

	static Object[] flat(net.minecraft.network.chat.Component c, int fallback) {
		Object[] r = FLAT.get(c);
		if (r != null && (int) r[2] == fallback) return r;
		StringBuilder sb = new StringBuilder();
		java.util.List<Integer> cols = new java.util.ArrayList<>();
		c.visit((net.minecraft.network.chat.FormattedText.StyledContentConsumer<Void>) (style, text) -> {
			int col = style.getColor() == null ? fallback : style.getColor().getValue() & 0xFFFFFF;
			for (int i = 0; i < text.length(); ) {
				int cp = text.codePointAt(i);
				i += Character.charCount(cp);
				if (cp == '\u00A7') { if (i < text.length()) i++; continue; }   // stray section codes
				sb.appendCodePoint(cp);
				cols.add(col);
			}
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
		int[] arr = new int[cols.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = cols.get(i);
		r = new Object[]{sb.toString(), arr, fallback};
		FLAT.put(c, r);
		return r;
	}

	/** Width of a styled component in current pose units, Kode Mono at this mockup size. */
	public static float textWidth(net.minecraft.network.chat.Component c, float px) {
		return textWidth((String) flat(c, TXT)[0], compFont, px);
	}

	/** Face used by textComp / textWidth(Component) (Kode Mono unless a caller switches it for one call). */
	public static FontDescription compFont = KODE;

	/** Styled component (keeps its own colors; uncolored parts in Text), left at x, centered on its capitals at y. */
	public static void textComp(net.minecraft.network.chat.Component c, float px, float x, float y, int a, boolean shadow) {
		if (hideContent) return;
		Object[] fl = flat(c, TXT);
		String s = dec((String) fl[0]);
		int[] cols = (int[]) fl[1];
		float ph = phys(), em = px * ph, lsp = ls * ph;
		PxFont.Face fc = face(compFont);
		float w = PxFont.width(fc, em, s, lsp);
		float[] at = place(w, em, x, y, 0.5f, LEFT);
		PxFont.draw(g, fc, em, s, at[0], (int) at[1], argb(0xFFFFFF, a), lsp, i -> i < cols.length ? cols[i] : TXT);
	}

	/**
	 * A tiny pixel glyph ('X' = lit) drawn on the same physical pixel grid and size as text of this mockup size,
	 * right edge at x, vertically centered at y, with the vanilla-style drop shadow.
	 */
	public static void pixelGlyph(String[] rows, float px, float xRight, float yMid, int rgb) {
		if (hideContent) return;
		int G = guiScale();
		int k = Math.max(1, Math.round(px * phys() / 10f));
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
