package dev.senko.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Matrix3x2fStack;

import java.util.Locale;

import static dev.senko.ui.Draw.*;

/**
 * Day counter: sun/moon icon, "DAY 142" and the in-game clock on one shared centerline, with a thin
 * slanted bar under them showing progress through the current day.
 *
 * Everything on the centerline is placed on the physical pixel grid: the icon's pixel size is picked with the
 * same odd/even height as the day text's capitals, so both (and the clock) center on exactly the same row.
 */
public final class DayCounter {
	static final float PAD = 14, GAP_ICON = 10, GAP_CLOCK = 18, H = 64, CY = 29, BAR_Y = 46, BAR_H = 5;
	static final float BIG_PX = 26, SMALL_PX = 14;
	static final int SUN = Draw.AM, MOON = rgb(180, 200, 255), OUTLINE = Draw.DARK;

	static final String[] SUN_MASK = {"....X....", ".X..X..X.", "..XXXXX..", "..XXXXX..", "XXXXXXXXX", "..XXXXX..", "..XXXXX..", ".X..X..X.", "....X...."};
	static final String[] MOON_MASK = {"...XXXX..", ".XXXX....", ".XXX.....", "XXX......", "XXX......", "XXX......", ".XXX.....", ".XXXX....", "...XXXX.."};

	// The day text and the clock change at most once per in-game minute, so they are formatted only when they change.
	private static long cachedDay = Long.MIN_VALUE;
	private static String cachedDayText = "";
	private static int cachedClockKey = Integer.MIN_VALUE;
	private static String cachedClock = "";

	private static long lastDay = -1;
	private static float newDayAt = -99;

	record Time(long day, int ticks) {
		boolean night() { return ticks >= 12542 && ticks <= 23460; }
		float frac() { return ticks / 24000f; }
		String dayText() {
			if (day != cachedDay) { cachedDay = day; cachedDayText = String.format(Locale.ROOT, "DAY %,d", day); }
			return cachedDayText;
		}
		String clock() {
			int t = (ticks + 6000) % 24000;           // 0 ticks = 06:00
			int h = t / 1000, m = (t % 1000) * 60 / 1000, key = h * 60 + m;
			if (key != cachedClockKey) { cachedClockKey = key; cachedClock = String.format(Locale.ROOT, "%02d:%02d", h, m); }
			return cachedClock;
		}
	}

	static Time time() {
		ClientLevel lvl = Minecraft.getInstance().level;
		long t = lvl == null ? 0 : Math.max(0, lvl.getOverworldClockTime());
		return new Time(t / 24000L + 1, (int) (t % 24000L));
	}

	private static int G() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }

	/** Font pixel multipliers for the day text / clock and the icon cell size, for physical px per local px. */
	private static int[] sizes(float physPer) {
		int kB = Math.max(1, Math.round(0.72f * BIG_PX * physPer / 7f));
		int kS = Math.max(1, Math.round(0.72f * SMALL_PX * physPer / 7f));
		// icon about 0.88x the capitals' height, with a cell size whose icon height (9m + 2, outline included) has
		// the same odd/even as the drawn big text (capitals + its 1px shadow): both then center on the same row.
		int textH = 7 * kB + 1;
		float target = (7 * kB * 0.88f - 2) / 9f;
		int m = -1;
		for (int cand = 1; cand <= 16; cand++)
			if ((9 * cand + 2) % 2 == textH % 2 && (m < 0 || Math.abs(cand - target) < Math.abs(m - target))) m = cand;
		return new int[]{kB, kS, m};
	}

	/** Content width in local px for the element's current scale (the strip hugs its content). */
	// width() runs several times per frame (the layout asks for it); it only changes with the scale or the day text.
	// (also re-measured once per game tick, so a resource-pack font change shows up right away)
	private static float widthPhysPer = Float.NaN, widthValue;
	private static String widthDayText;
	private static long widthTick = Long.MIN_VALUE;

	public static float width() {
		float s = Config.get().day.scale;
		float physPer = s / 3f * G();
		String dayText = time().dayText();
		if (physPer == widthPhysPer && dayText == widthDayText && widthTick == SenkoUi.ticks) return widthValue;
		int[] z = sizes(physPer);
		var font = Minecraft.getInstance().font;
		float icon = (9 * z[2] + 2) / physPer;
		float day = Draw.bw(dayText) * z[0] / physPer;                 // Tektur (big)
		float clock = Draw.kw("00:00", z[1]) / physPer;               // Kode Mono (small)
		widthPhysPer = physPer;
		widthDayText = dayText;
		widthTick = SenkoUi.ticks;
		widthValue = Math.round(PAD + icon + GAP_ICON + day + GAP_CLOCK + clock + PAD);
		return widthValue;
	}

	static void draw() {
		if (Minecraft.getInstance().level == null) return;
		Time t = time();
		int col = t.night() ? MOON : SUN;
		float w = width();
		strip(0, w, 0, H, Draw.CY, 0);
		if (Draw.hideContent) return;

		int G = G();
		Matrix3x2fStack p = pose();
		float physPer = p.m00() * G;
		int[] z = sizes(physPer);
		int kB = z[0], kS = z[1], m = z[2];
		var font = Minecraft.getInstance().font;

		// physical anchors
		org.joml.Vector2f c = p.transformPosition(PAD, CY, new org.joml.Vector2f());
		org.joml.Vector2f r = p.transformPosition(w - PAD, CY, new org.joml.Vector2f());
		int textH = 7 * kB + 1;                           // capitals + the 1px shadow, as drawn
		int topB = Math.round(c.y * G - textH / 2f);
		int center2 = 2 * topB + textH;                  // the shared centerline, in half pixels
		int iconH = 9 * m + 2;
		int iconTop = (center2 - iconH) / 2;             // exact: same parity as textH
		int iconX = Math.round(c.x * G);
		int dayX = iconX + iconH + Math.round(GAP_ICON * physPer);
		// clock: with its shadow if that keeps it exactly centered, otherwise without (same parity rule)
		boolean clockShadow = (7 * kS + 1) % 2 == textH % 2;
		int clockH = 7 * kS + (clockShadow ? 1 : 0);
		int clockTop = Math.floorDiv(center2 - clockH, 2);
		int clockRight = Math.round(r.x * G);

		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		if (Draw.iconPhase == 1) QuadBatch.fill(g, iconX, iconTop, iconX + iconH, iconTop + iconH, argb(col, 200));
		else if (Draw.iconPhase == 2) icon(t.night() ? MOON_MASK : SUN_MASK, iconX, iconTop, m, col);
		p.popMatrix();

		// "DAY" in Text, the number in Legacy; a new day plays the restored reveal on the number and a scan
		String dt = t.dayText();
		if (lastDay >= 0 && t.day() != lastDay) { newDayAt = Fx.now(); Fx.scan("day"); Fx.sound("confirm"); }
		lastDay = t.day();
		physText("DAY ", kB, dayX, topB, Draw.TXT, false, true, true);
		physText(dt.substring(Math.min(4, dt.length())), kB, dayX + Draw.bw("DAY ") * kB, topB, Fx.restored(Fx.now() - newDayAt, Draw.LEG), false, true, true);
		physText(t.clock(), kS, clockRight, clockTop, Draw.CY, true, clockShadow, false);

		// full-width day bar with a visible track, so it reads across the whole strip (under the clock too)
		sbar(PAD, w - PAD, BAR_Y, (int) BAR_H, t.frac(), Draw.CY, false, 3, 0x12FFFFFF);
	}

	/**
	 * Text with the top of its capitals at physical row y; right-aligned at x when right is set. The shadow is a
	 * crisp 1-screen-pixel dark copy (not vanilla's shadow, which scales with the text and makes big text look bold).
	 */
	private static void physText(String s, int k, int x, int y, int rgb, boolean right, boolean shadow, boolean big) {
		if (Draw.hideContent) return;
		s = Draw.dec(s);
		var font = Minecraft.getInstance().font;
		int G = G();
		if (right) x -= big ? Draw.bw(s) * k : Draw.kw(s, k);
		if (!big) y += Draw.kodeY(k);
		float sc = big ? k / (float) G : Draw.kodeScale(k, G);
		var comp = big ? Draw.big(s) : Draw.kode(s);
		Matrix3x2fStack p = pose();
		if (shadow) {
			p.pushMatrix();
			p.identity();
			p.translate((x + 1) / (float) G, (y + 1) / (float) G);
			p.scale(sc);
			g.text(font, comp, 0, 0, argb(0x000000, 153), false);
			p.popMatrix();
		}
		p.pushMatrix();
		p.identity();
		p.translate(x / (float) G, y / (float) G);
		p.scale(sc);
		g.text(font, comp, 0, 0, argb(rgb, 255), false);
		p.popMatrix();
	}

	/**
	 * 9x9 hardcore-style pixel icon in physical px: soft glow, 1px dark outline, then the mask with automatic
	 * shading (lighter on lit top/left edges, darker on bottom/right edges). Total size 9m + 2.
	 */
	private static final boolean[][] SUN_ON = cells(SUN_MASK), MOON_ON = cells(MOON_MASK);

	private static boolean[][] cells(String[] mask) {
		boolean[][] on = new boolean[9][9];
		for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) on[y][x] = mask[y].charAt(x) == 'X';
		return on;
	}

	private static void icon(String[] mask, int x0, int y0, int m, int col) {
		int ox = x0 + 1, oy = y0 + 1;                    // mask origin inside the 1px outline
		boolean[][] on = mask == SUN_MASK ? SUN_ON : MOON_ON;
		// glow: the mask inflated by 1-2 cells at low alpha
		for (int gr = 2; gr >= 1; gr--) {
			int a = gr == 2 ? 22 : 38;
			for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) if (on[y][x]) {
				int e = gr * Math.max(1, m / 2 + 1);
				QuadBatch.fill(g, ox + x * m - e, oy + y * m - e, ox + (x + 1) * m + e, oy + (y + 1) * m + e, argb(col, a));
			}
		}
		// outline: every lit cell's square grown by 1 physical px, in dark
		for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) if (on[y][x])
			QuadBatch.fill(g, ox + x * m - 1, oy + y * m - 1, ox + (x + 1) * m + 1, oy + (y + 1) * m + 1, argb(OUTLINE, 235));
		int hi = mix(col, 0xFFFFFF, 0.35f), lo = mix(col, 0, 0.28f);
		for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) if (on[y][x]) {
			boolean top = y == 0 || !on[y - 1][x], left = x == 0 || !on[y][x - 1];
			boolean bot = y == 8 || !on[y + 1][x], rgt = x == 8 || !on[y][x + 1];
			int cc = (top || left) && !(bot || rgt) ? hi : (bot || rgt) && !(top || left) ? lo : col;
			QuadBatch.fill(g, ox + x * m, oy + y * m, ox + (x + 1) * m, oy + (y + 1) * m, argb(cc, 255));
		}
	}

	private DayCounter() {}
}
