package dev.senko.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.Level;
import org.joml.Matrix3x2fStack;

import static dev.senko.ui.Draw.*;

/**
 * Senkō glass frame around Xaero's minimap: cut corners, cyan top line, pink bottom line, a faint cyan rim on the map's
 * edge, N/E/S/W on the frame ring (moving with the player's yaw when the map rotates) and a two-line label under the map
 * (world / server name, dimension).
 * <p>
 * Xaero's minimap module box is the map plus a margin on every side for Xaero's own frame; the map itself is
 * "minimap size" units wide, centred in the box. The frame is drawn after Xaero has drawn everything, so its glass
 * covers Xaero's own frame but never the map. F7 can nudge it (MINIMAP FRAME: drag = offset, scroll = inset/outset).
 * This class holds no Xaero references so it loads without Xaero installed.
 */
public final class MinimapFrame {
	/** Map rectangle in physical px (measured + the F7 nudge) and the margin Xaero keeps around it for its frame. */
	private static int mx = -1, my, mw, margin;
	private static boolean circle;
	private static long seenMs;
	/** The inputs and results last logged; the log line is only built when one of them changes. */
	private static final int[] lastLogged = new int[12];
	private static double lastLoggedF = Double.NaN;

	static final float PAD = 15;        // design px: glass ring beyond Xaero's own frame margin
	static final int STEEL = rgb(150, 165, 190), DIM_CY = mix(CY, 0x000000, 0.3f);

	public static boolean installed() { return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("xaerominimap"); }
	static boolean seen() { return mx >= 0 && System.currentTimeMillis() - seenMs < 1500; }

	/**
	 * Called by the Xaero mixin every frame: module box (x, y, w, h) and the configured map size, all in Xaero's
	 * screen units (screenW wide).
	 */
	public static void update(int x, int y, int w, int h, int screenW, int size, boolean isCircle) {
		Minecraft mc = Minecraft.getInstance();
		int G = Boot.guiScale();
		double f = mc.getWindow().getWidth() / (double) Math.max(1, screenW);
		int ms = size > 0 && size <= w ? size : w;
		double m = (w - ms) / 2.0;
		Config c = Config.get();
		int nx = (int) Math.round(c.minimap.dx / 3f * G), ny = (int) Math.round(c.minimap.dy / 3f * G);
		int inset = Math.round(c.minimapInset / 3f * G);
		mx = (int) Math.round((x + m) * f) + nx - inset;
		my = (int) Math.round((y + m) * f) + ny - inset;
		mw = (int) Math.round(ms * f) + 2 * inset;
		margin = (int) Math.round(m * f);
		circle = isCircle;
		seenMs = System.currentTimeMillis();
		int[] now = {x, y, w, h, screenW, size, isCircle ? 1 : 0, mx, my, mw, margin, 1};
		if (!java.util.Arrays.equals(now, lastLogged) || Math.abs(f - lastLoggedF) >= 0.005) {
			System.arraycopy(now, 0, lastLogged, 0, now.length);
			lastLoggedF = f;
			SenkoUi.LOG.info("Minimap frame: {}", "box " + x + "," + y + " " + w + "x" + h + " (screen " + screenW + ", x" + String.format("%.2f", f) + "), size " + size
					+ ", shape " + (isCircle ? "circle" : "square") + " -> map px " + mx + "," + my + " " + mw + ", margin " + margin);
		}
	}

	private static float d(int phys) { return phys / (float) Boot.guiScale() * 3f; }

	// ------------------------------------------------------------------ geometry (physical px)

	private static int pad(int G) { return Math.max(Math.round(PAD / 3f * G), margin + G); }
	private static int k(int G) { return InfoPanel.k(G / 3f); }
	private static int lineH(int G) { return 7 * k(G) + 1; }
	/** Compass chip half-height: the small (label-size) letter plus 1 GUI px of glass around it. */
	private static int chipHalf(int G) { return (lineH(G) + 1) / 2 + G; }
	/** Distance of the compass letters' centre from the map edge: middle of the frame band, or on the edge if the band is too thin. */
	private static int ringOff(int G) { int P = pad(G); return P >= 2 * chipHalf(G) ? P / 2 : 0; }
	/** Label strip under the map, measured from the map's bottom edge: starts 2 px below the S chip, two lines centred. */
	private static int stripTop(int G) { return ringOff(G) + chipHalf(G) + Math.max(2, G); }
	private static int textBlock(int G) { return 2 * lineH(G) + G; }
	private static int stripBottom(int G) { return stripTop(G) + textBlock(G) + 4 * G; }
	private static int lw(int G) { return Math.max(1, Math.round(2 * G / 3f)); }
	/** Frame bottom (below the map's bottom edge): the strip, 2 px, the pink line. */
	private static int below(int G) { return Math.max(pad(G), stripBottom(G) + 2 + lw(G)); }

	/** Frame box in design px. */
	static float[] box() {
		if (mx < 0) return new float[]{-500, -500, -260, -260};
		int G = Boot.guiScale(), P = pad(G);
		return new float[]{d(mx - P), d(my - P), d(mx + mw + P), d(my + mw + below(G))};
	}
	static float w() { float[] b = box(); return b[2] - b[0]; }
	static float h() { float[] b = box(); return b[3] - b[1]; }
	static float[] anchor() { float[] b = box(); return new float[]{(b[0] + b[2]) / 2f, b[3]}; }

	/** Whether Xaero should skip drawing the map right now (the boot hasn't powered the frame on yet). */
	public static boolean hideMap() {
		return Boot.active() && Boot.age(Layout.El.MINIMAP) < Boot.ON;
	}

	/** F7 is open: keep Xaero's map visible so the frame can be nudged onto it. */
	public static boolean editing() { return Minecraft.getInstance().gui.screen() instanceof EditScreen; }

	/** Draws the frame (called by the Xaero mixin after the minimap has been drawn). */
	public static void draw(GuiGraphicsExtractor gg, boolean northLocked) {
		if (mx < 0 || mw < 8) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Draw.g = gg;
		Draw.alpha = 1f;
		float W = gg.guiWidth() * 3f, H = gg.guiHeight() * 3f;
		boolean boot = Boot.active();
		if (boot && !Boot.visible(Layout.El.MINIMAP)) return;
		Prof.push("senkoui");
		Prof.push("minimap");
		try {
			if (!boot || Boot.pre(Layout.El.MINIMAP, W, H)) frame(gg, mc, northLocked);
		} finally {
			if (boot) Boot.post(Layout.El.MINIMAP, W, H);
			QuadBatch.flush();
			Prof.pop();
			Prof.pop();
		}
	}

	private static void frame(GuiGraphicsExtractor gg, Minecraft mc, boolean northLocked) {
		int G = Boot.guiScale();
		int P = pad(G), M = Math.min(P, margin + G);
		int X0 = mx - P, Y0 = my - P, X1 = mx + mw + P, Y1 = my + mw + below(G);
		int C = Math.max(2, Math.min(4 * G, Math.min(X1 - X0, Y1 - Y0) / 3));
		int lw = lw(G);
		Draw.Shape sh = new Draw.Shape(X0, Y0, X1, Y1, C);
		Matrix3x2fStack p = gg.pose();
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		try {
			// glass row by row; solid over Xaero's own frame (the band right around the map); the map stays uncovered
			int glass = argb(DARK, 204), solid = argb(DARK, 255);
			int bx0 = mx - M, bx1 = mx + mw + M, by0 = my - M, by1 = my + mw + M;
			float cx = mx + mw / 2f, cy = my + mw / 2f, r = mw / 2f;
			for (int y = Y0; y < Y1; y++) {
				int L = sh.left(y), R = sh.right(y);
				if (y < by0 || y >= by1) { QuadBatch.fill(gg, L, y, R, y + 1, glass); continue; }
				if (bx0 > L) QuadBatch.fill(gg, L, y, bx0, y + 1, glass);
				if (R > bx1) QuadBatch.fill(gg, bx1, y, R, y + 1, glass);
				int a = -1, b = -1;
				if (y >= my && y < my + mw) {
					if (circle) {
						float dy = y + 0.5f - cy;
						float half = (float) Math.sqrt(Math.max(0, r * r - dy * dy));
						if (half > 0.5f) { a = Math.round(cx - half); b = Math.round(cx + half); }
					} else { a = mx; b = mx + mw; }
				}
				if (a < 0) QuadBatch.fill(gg, Math.max(L, bx0), y, Math.min(R, bx1), y + 1, solid);
				else {
					QuadBatch.fill(gg, Math.max(L, bx0), y, a, y + 1, solid);
					QuadBatch.fill(gg, b, y, Math.min(R, bx1), y + 1, solid);
					QuadBatch.fill(gg, a - 1, y, a, y + 1, argb(CY, 90));            // 1px rim touching the map
					QuadBatch.fill(gg, b, y, b + 1, y + 1, argb(CY, 90));
				}
			}
			if (!circle) { QuadBatch.fill(gg, mx - 1, my - 1, mx + mw + 1, my, argb(CY, 90)); QuadBatch.fill(gg, mx - 1, my + mw, mx + mw + 1, my + mw + 1, argb(CY, 90)); }
			// label strip: separator, scanlines, frame lines
			int stripTop = my + mw + stripTop(G), stripBot = my + mw + stripBottom(G);
			for (int y = stripTop + G; y < Y1 - lw; y += 2 * G) QuadBatch.fill(gg, sh.left(y), y, sh.right(y), y + 1, argb(0xFFFFFF, 15));
			Draw.edge(sh, true, lw, CY);
			Draw.edge(sh, false, lw, MG);
			if (Draw.hideContent) return;
			Font font = mc.font;
			int k = k(G), maxW = X1 - X0 - 4 * G;
			int t1 = stripTop + (stripBot - stripTop - textBlock(G)) / 2;
			label(font, worldName(mc), (X0 + X1) / 2, t1, k, maxW, STEEL);
			label(font, dimension(mc), (X0 + X1) / 2, t1 + lineH(G) + G, k, maxW, DIM_CY);
			// compass letters on the frame ring
			float rot = northLocked ? 0 : 180f - mc.player.getYRot();
			String[] L = {"N", "E", "S", "W"};
			float hx = mw / 2f + ringOff(G), hy = mw / 2f + ringOff(G);
			int lk = k, ch = chipHalf(G);
			for (int i = 0; i < 4; i++) {
				double th = Math.toRadians(i * 90 + rot);
				double sx = Math.sin(th), sy = -Math.cos(th);
				double t = Math.min(Math.abs(sx) < 1e-4 ? 1e9 : hx / Math.abs(sx), Math.abs(sy) < 1e-4 ? 1e9 : hy / Math.abs(sy));
				int px = (int) Math.round(cx + sx * t), py = (int) Math.round(cy + sy * t);
				int tw = font.width(L[i]) * lk;
				int bw = tw / 2 + G;
				QuadBatch.fill(gg, px - bw, py - ch, px - bw + 2 * bw, py - ch + 2 * ch, argb(DARK, 235));
				InfoPanel.text(L[i], px - tw / 2, py - ch + G, lk, i == 0 ? CY : STEEL);
			}
		} finally {
			p.popMatrix();
		}
	}

	/** One label line, centred, crisp (InfoPanel's pixel text), trimmed with "..." only if it still doesn't fit. */
	private static void label(Font font, String s, int cx, int top, int k, int maxW, int rgb) {
		if (font.width(s) * k > maxW) {
			int avail = maxW / k - font.width("...");
			s = font.plainSubstrByWidth(s, Math.max(0, avail)).stripTrailing() + "...";
		}
		int w = font.width(s) * k;
		InfoPanel.text(s, cx - w / 2, top, k, rgb);
	}

	static String worldName(Minecraft mc) {
		ServerData sd = mc.getCurrentServer();
		if (sd != null && sd.name != null && !sd.name.isBlank()) return sd.name;
		var sp = mc.getSingleplayerServer();
		if (sp != null) return sp.getWorldData().getLevelName();
		return "Unknown";
	}

	static String dimension(Minecraft mc) {
		if (mc.level == null) return "";
		var k = mc.level.dimension();
		if (k == Level.OVERWORLD) return "Overworld";
		if (k == Level.NETHER) return "Nether";
		if (k == Level.END) return "The End";
		String s = k.toString();
		int i = Math.max(s.lastIndexOf(':'), s.lastIndexOf('/'));
		s = s.substring(i + 1).replace("]", "").replace('_', ' ').trim();
		StringBuilder b = new StringBuilder();
		for (String part : s.split(" ")) if (!part.isEmpty()) b.append(b.length() > 0 ? " " : "").append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		return b.toString();
	}

	private MinimapFrame() {}
}
