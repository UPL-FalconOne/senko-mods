package dev.senko.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.senko.ui.Draw.*;

/**
 * INFO panel: coordinates; compass + facing + biome; FPS + ping (ping hidden in singleplayer).
 * Each row is laid out on the physical pixel grid around one centerline; text is drawn with a 1px shadow and every
 * icon gets a height with the same odd/even as the text, so they center on exactly the same pixel row.
 */
public final class InfoPanel {
	static final float PAD = 14, H = 40, PX = 14, ROW_CY = 21;
	static final int SEP = rgb(60, 70, 100);
	static final int DIMC = rgb(120, 140, 170), WHITE = rgb(235, 242, 252), GREY = rgb(150, 160, 180), RING = rgb(60, 70, 100);
	static final int RED = rgb(255, 50, 60);

	/**
	 * A run of text (or a gap/icon) in one row: kind 0 = text, 1 = gap (px at k=1), 2 = compass icon, 3 = swatch,
	 * 4 = separator. fw is the text's font width, measured once when the segment is made.
	 */
	record Seg(int kind, String s, int rgb, int gap, int fw) {
		static Seg t(String s, int rgb) { return new Seg(0, s, rgb, 0, Draw.pw(s)); }
		static Seg gap(int g) { return new Seg(1, null, 0, g, 0); }
		static Seg icon(int kind, int rgb) { return new Seg(kind, null, rgb, 0, 0); }
		static Seg sep() { return new Seg(4, null, SEP, 0, 0); }
	}


	static String num(int v) { return String.format(Locale.ROOT, "%,d", v); }

	static float heading(Player p) { return ((p.getYRot() + 180f) % 360f + 360f) % 360f; }   // 0 = north, clockwise

	static final String[] DIRS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	static boolean showPing(Minecraft mc) {
		if (mc.hasSingleplayerServer()) {
			var srv = mc.getSingleplayerServer();
			if (srv == null || !srv.isPublished()) return false;
		}
		return ping(mc) >= 0;
	}

	static int ping(Minecraft mc) {
		if (mc.getConnection() == null || mc.player == null) return -1;
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}

	static String biomeId(Minecraft mc, BlockPos pos) {
		if (mc.level == null) return "minecraft:plains";
		return mc.level.getBiome(pos).getRegisteredName();
	}

	// The biome is looked up again only when the player's block or the level changes, or once per game tick (a biome
	// can change under a standing player, e.g. /fillbiome); names and colours are kept per biome id.
	private static Object biomeLevel;
	private static long biomePos = Long.MIN_VALUE, biomeTick = Long.MIN_VALUE;
	private static String biomeIdCached = "minecraft:plains";
	private static final java.util.Map<String, String> BIOME_NAMES = new java.util.HashMap<>();
	private static final java.util.Map<String, Integer> BIOME_COLORS = new java.util.HashMap<>();
	private static Object biomeLang;

	static String biomeIdCached(Minecraft mc, BlockPos pos) {
		long tick = SenkoUi.ticks;
		if (mc.level != biomeLevel || pos.asLong() != biomePos || tick != biomeTick) {
			biomeLevel = mc.level;
			biomePos = pos.asLong();
			biomeTick = tick;
			biomeIdCached = biomeId(mc, pos);
		}
		return biomeIdCached;
	}

	static String biomeNameCached(String id) {
		Object lang = net.minecraft.locale.Language.getInstance();
		if (lang != biomeLang) { biomeLang = lang; BIOME_NAMES.clear(); }  // language changed: names re-translate
		return BIOME_NAMES.computeIfAbsent(id, InfoPanel::biomeName);
	}

	static int biomeColorCached(String id) { return BIOME_COLORS.computeIfAbsent(id, InfoPanel::biomeColor); }

	static String biomeName(String id) {
		int c = id.indexOf(':');
		String ns = c < 0 ? "minecraft" : id.substring(0, c), path = id.substring(c + 1);
		String key = "biome." + ns + "." + path.replace('/', '.');
		if (net.minecraft.locale.Language.getInstance().has(key)) return I18n.get(key);
		StringBuilder sb = new StringBuilder();
		for (String w : path.substring(path.lastIndexOf('/') + 1).split("_"))
			if (!w.isEmpty()) sb.append(sb.length() > 0 ? " " : "").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		return sb.toString();
	}

	static int biomeColor(String id) {
		String n = id.substring(id.indexOf(':') + 1);
		if (n.contains("cherry")) return rgb(255, 150, 200);
		if (n.contains("mushroom")) return rgb(220, 90, 220);
		if (n.contains("deep_dark")) return rgb(80, 110, 140);
		if (n.contains("nether") || n.contains("crimson") || n.contains("warped") || n.contains("soul_sand") || n.contains("basalt")) return rgb(225, 70, 60);
		if (n.equals("the_end") || n.startsWith("end_") || n.contains("_end") || n.equals("small_end_islands") || n.equals("the_void")) return rgb(235, 230, 160);
		if (n.contains("frozen") || n.contains("snow") || n.contains("ice") || n.contains("grove") || n.contains("jagged") || n.contains("cold")) return rgb(170, 220, 255);
		if (n.contains("ocean") || n.contains("river")) return rgb(80, 140, 230);
		if (n.contains("badlands") || n.contains("mesa")) return rgb(225, 130, 60);
		if (n.contains("desert") || n.contains("beach")) return rgb(230, 210, 140);
		if (n.contains("swamp") || n.contains("mangrove")) return rgb(140, 150, 70);
		if (n.contains("jungle") || n.contains("bamboo")) return rgb(60, 190, 80);
		if (n.contains("taiga")) return rgb(80, 150, 110);
		if (n.contains("forest") || n.contains("birch") || n.contains("woods")) return rgb(80, 180, 90);
		if (n.contains("plains") || n.contains("meadow") || n.contains("savanna") || n.contains("field")) return rgb(140, 205, 90);
		return VI;
	}

	// The last line built and everything it was built from: it is rebuilt only when one of these changes.
	private static List<Seg> lineCache;
	private static int lcX, lcY, lcZ, lcDir, lcFps, lcMs;
	private static String lcBiome, lcBiomeName;
	private static Object lcFont;

	/**
	 * Option B: one line. coords | facing | biome | FPS | ping (ping and its separator dropped in singleplayer).
	 * The values are read every call (cheap); the strings, colours and text widths are only rebuilt when one of them
	 * changes, so the line is identical to building it fresh.
	 */
	static List<Seg> line(Minecraft mc, Player p) {
		BlockPos pos = p.blockPosition();
		int x = pos.getX(), y = pos.getY(), z = pos.getZ();
		int dir = Math.round(heading(p) / 45f) % 8;
		String bid = biomeIdCached(mc, pos);
		String bname = biomeNameCached(bid);
		int fps = mc.getFps();
		int ms = showPing(mc) ? ping(mc) : Integer.MIN_VALUE;
		Object font = mc.font;
		if (lineCache != null && x == lcX && y == lcY && z == lcZ && dir == lcDir && fps == lcFps && ms == lcMs
				&& bid.equals(lcBiome) && bname.equals(lcBiomeName) && font == lcFont) return lineCache;
		List<Seg> out = new ArrayList<>();
		out.add(Seg.t(num(x) + " " + num(y) + " " + num(z), WHITE));
		out.add(Seg.gap(10)); out.add(Seg.sep()); out.add(Seg.gap(10));
		out.add(Seg.t(DIRS[dir], CY));
		out.add(Seg.gap(10)); out.add(Seg.sep()); out.add(Seg.gap(10));
		out.add(Seg.t(bname, biomeColorCached(bid)));
		out.add(Seg.gap(10)); out.add(Seg.sep()); out.add(Seg.gap(10));
		out.add(Seg.t("FPS", DIMC)); out.add(Seg.gap(4));
		out.add(Seg.t(Integer.toString(fps), fps >= 60 ? CY : fps >= 30 ? AM : RED));
		if (ms != Integer.MIN_VALUE) {
			out.add(Seg.gap(10)); out.add(Seg.sep()); out.add(Seg.gap(10));
			out.add(Seg.t(ms + " ms", ms <= 80 ? CY : ms <= 150 ? AM : RED));
		}
		lineCache = java.util.List.copyOf(out);
		lcX = x; lcY = y; lcZ = z; lcDir = dir; lcFps = fps; lcMs = ms; lcBiome = bid; lcBiomeName = bname; lcFont = font;
		return lineCache;
	}

	// ------------------------------------------------------------------ sizing (physical px)

	private static int G() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }
	static int k(float physPer) { return Math.max(1, Math.round(0.72f * PX * physPer / 7f)); }
	static int textH(int k) { return 7 * k + 1; }                 // capitals + 1px shadow
	static int compassSize(int k) { return textH(k) + 4; }         // same parity as the text
	static int swatchSize(int k) { return textH(k) - 2; }

	static int segW(Seg s, int k) {
		return switch (s.kind) {
			case 0 -> s.fw * 2 * Draw.kn(k);
			case 1 -> s.gap * k;
			case 2 -> compassSize(k);
			case 4 -> 1;
			default -> swatchSize(k);
		};
	}

	static int runW(List<Seg> segs, int k) { int w = 0; for (Seg s : segs) w += segW(s, k); return w; }

	/** Local width for the current scale; rounded up to 8 px steps so it doesn't twitch with every digit. */
	public static float width() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return 300;
		float physPer = Config.get().info.scale / 3f * G();
		float w = PAD * 2 + runW(line(mc, mc.player), k(physPer)) / physPer;
		return (float) Math.ceil(w / 8f) * 8f;
	}

	static void draw(Minecraft mc, Player p) {
		float w = width();
		strip(0, w, 0, H, CY, 0);
		if (Draw.hideContent) return;
		Matrix3x2fStack ps = pose();
		int G = G();
		float physPer = ps.m00() * G;
		int k = k(physPer);
		List<Seg> segs = line(mc, p);
		org.joml.Vector2f l = ps.transformPosition(0, ROW_CY, new org.joml.Vector2f());
		org.joml.Vector2f r = ps.transformPosition(w, ROW_CY, new org.joml.Vector2f());
		int x0 = Math.round(l.x * G), x1 = Math.round(r.x * G);
		int x = x0 + (x1 - x0 - runW(segs, k)) / 2;      // centered in the strip (the width is rounded up)
		int top = Math.round(l.y * G - textH(k) / 2f);
		int center2 = 2 * top + textH(k);                 // the line's centerline in half pixels
		ps.pushMatrix();
		ps.identity();
		ps.scale(1f / G);
		run(segs, x, top, center2, k, heading(p));
		ps.popMatrix();
	}

	/** Draws a run of segments starting at physical x (pose is identity / G). */
	private static void run(List<Seg> segs, int x, int top, int center2, int k, float hd) {
		for (Seg s : segs) {
			int w = segW(s, k);
			switch (s.kind) {
				case 0 -> text(s.s, x, top, k, s.rgb);
				case 2 -> compass(x, (center2 - compassSize(k)) / 2, compassSize(k), hd);
				case 3 -> {
					int sz = swatchSize(k), y = (center2 - sz) / 2;
					QuadBatch.fill(g, x, y, x + sz, y + sz, argb(DARK, 230));
					QuadBatch.fill(g, x + 1, y + 1, x + sz - 1, y + sz - 1, argb(s.rgb, 255));
				}
				case 4 -> {
					int sh = textH(k) + 6, y = (center2 - sh) / 2;   // same parity as the text: exactly centered
					QuadBatch.fill(g, x, y, x + 1, y + sh, argb(SEP, 255));
				}
				default -> {}
			}
			x += w;
		}
	}

	/** Text at physical (x, top of capitals), crisp 1px shadow. Pose must be identity scaled 1/G. */
	static void text(String s, int x, int top, int k, int rgb) {
		if (Draw.hideContent) return;
		s = Draw.dec(s);
		var font = Minecraft.getInstance().font;
		int G = G();
		Matrix3x2fStack p = pose();
		for (int pass = 0; pass < 2; pass++) {
			p.pushMatrix();
			p.scale(G);                                    // back to GUI units
			p.translate((x + (pass == 0 ? 1 : 0)) / (float) G, (top + Draw.kodeY(k) + (pass == 0 ? 1 : 0)) / (float) G);
			p.scale(Draw.kodeScale(k, G));
			g.text(font, Draw.kode(s), 0, 0, pass == 0 ? argb(0x000000, 153) : argb(rgb, 255), false);
			p.popMatrix();
		}
	}

	/** Compass: ring, cyan needle tip (with glow) toward the facing direction on a north-up dial, grey tail. */
	private static void compass(int x0, int y0, int S, float hd) {
		float c = (S - 1) / 2f, R = S / 2f - 0.5f;
		double a = Math.toRadians(hd);
		float dx = (float) Math.sin(a), dy = (float) -Math.cos(a);
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
			float d = (float) Math.hypot(x - c, y - c);
			if (Math.abs(d - R) < 0.6f) QuadBatch.fill(g, x0 + x, y0 + y, x0 + x + 1, y0 + y + 1, argb(RING, 255));
		}
		float tip = R - 1.5f, tail = R * 0.45f;
		// glow around the tip half
		for (float t = tip * 0.35f; t <= tip; t += 0.5f) {
			int px = Math.round(c + dx * t), py = Math.round(c + dy * t);
			QuadBatch.fill(g, x0 + px - 1, y0 + py - 1, x0 + px + 2, y0 + py + 2, argb(CY, 28));
		}
		for (float t = 0; t <= tail; t += 0.4f) {
			int px = Math.round(c - dx * t), py = Math.round(c - dy * t);
			QuadBatch.fill(g, x0 + px, y0 + py, x0 + px + 1, y0 + py + 1, argb(GREY, 255));
		}
		for (float t = 0; t <= tip; t += 0.4f) {
			int px = Math.round(c + dx * t), py = Math.round(c + dy * t);
			QuadBatch.fill(g, x0 + px, y0 + py, x0 + px + 1, y0 + py + 1, argb(CY, 255));
		}
	}

	/**
	 * GUI px to move vanilla boss bars down so the first one (its name at y 3, bar at y 12, 182 wide, centered)
	 * starts below the INFO strip plus the usual gap; 0 when INFO isn't over that area.
	 */
	public static float bossBarShift(int guiW, int guiH) {
		float bx0 = (guiW / 2f - 91) * 3f, bx1 = (guiW / 2f + 91) * 3f, byTop = 3 * 3f, byBot = 17 * 3f;
		float bottom = -1;
		for (Layout.El e : new Layout.El[]{Layout.El.INFO, Layout.El.LOOK_AT}) {
			if (e == Layout.El.LOOK_AT && !LookAt.visible()) continue;
			float[] b = Layout.bounds(e, guiW * 3f, guiH * 3f);
			if (b[0] < bx1 && b[2] > bx0 && b[1] < byBot + 60 && b[3] > byTop) bottom = Math.max(bottom, b[3]);
		}
		if (bottom < 0) return 0;
		return Math.max(0, (bottom + Layout.BOTTOM_MARGIN) / 3f - 3);
	}

	private InfoPanel() {}
}
