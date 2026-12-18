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

	// mock .day: sun icon left 16 top 16 (9 cells of 3 px), .dn left 58 top 12 Tektur 700 30px letter-spacing 1
	// ("DAY" Legacy, number Text), .clk right 18 top 20 Kode Mono 18px Ghost, .dbar left 16 right 18 top 46 h 5.
	static final float ICON_X = 16, ICON_Y = 16, CELL = 3, DAY_X = 58, DAY_PX = 30, DAY_LS = 1, CLK_PX = 18, CLK_R = 18;

	public static float width() {
		float s = Config.get().day.scale;
		float pp = s / 3f * G();
		String dayText = time().dayText();
		if (pp == widthPhysPer && dayText == widthDayText && widthTick == SenkoUi.ticks) return widthValue;
		float day = PxFont.width(PxFont.Face.TEKB, DAY_PX * pp, dayText, DAY_LS * pp) / pp + DAY_LS;
		float clock = PxFont.width(PxFont.Face.KODE, CLK_PX * pp, "00:00", 0) / pp;
		widthPhysPer = pp;
		widthDayText = dayText;
		widthTick = SenkoUi.ticks;
		widthValue = Math.round(DAY_X + day + GAP_CLOCK + clock + CLK_R);
		return widthValue;
	}

	private static long lastDay = -1;
	private static float newDayAt = -99;

	static void draw() {
		if (Minecraft.getInstance().level == null) return;
		Time t = time();
		int col = t.night() ? MOON : SUN;
		float w = width();
		strip(0, w, 0, H, Draw.CY, 0);
		if (Draw.hideContent) return;
		int G = G();
		Matrix3x2fStack p = pose();
		float pp = p.m00() * G;
		org.joml.Vector2f o = p.transformPosition(0, 0, new org.joml.Vector2f());
		float ox = o.x * G, oy = o.y * G;
		int m = Math.max(1, Math.round(CELL * pp));
		int iconX = Math.round(ox + ICON_X * pp), iconY = Math.round(oy + ICON_Y * pp);
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		if (Draw.iconPhase == 1) QuadBatch.fill(g, iconX, iconY, iconX + 9 * m + 2, iconY + 9 * m + 2, argb(col, 200));
		else if (Draw.iconPhase == 2) icon(t.night() ? MOON_MASK : SUN_MASK, iconX - 1, iconY - 1, m, col);
		p.popMatrix();

		String dt = t.dayText();
		if (lastDay >= 0 && t.day() != lastDay) { newDayAt = Fx.now(); Fx.scan("day"); Fx.sound("confirm"); }
		lastDay = t.day();
		float em = DAY_PX * pp, ls = DAY_LS * pp;
		int base = Math.round(oy + (12 + DAY_PX) * pp);
		float dx = Math.round(ox + DAY_X * pp);
		String word = "DAY", num = dt.substring(Math.min(4, dt.length()));
		if (!Draw.hideContent) {
			PxFont.draw(g, PxFont.Face.TEKB, em, Draw.dec(word), dx, base, argb(Draw.LEG, 255), ls, null);
			float nx = dx + PxFont.width(PxFont.Face.TEKB, em, word + " ", ls) + ls;
			PxFont.draw(g, PxFont.Face.TEKB, em, Draw.dec(num), nx, base, argb(Fx.restored(Fx.now() - newDayAt, Draw.TXT), 255), ls, null);
			float cem = CLK_PX * pp;
			String clk = Draw.dec(t.clock());
			float cw = PxFont.width(PxFont.Face.KODE, cem, clk, 0);
			PxFont.draw(g, PxFont.Face.KODE, cem, clk, Math.round(ox + (w - CLK_R) * pp - cw), Math.round(oy + (20 + 0.98f * CLK_PX) * pp), argb(Draw.CY, 255), 0, null);
		}
		// full-width day bar (.dbar left 16 right 18 top 46 h 5)
		sbar(16, w - 18, BAR_Y, (int) BAR_H, t.frac(), Draw.CY, false, 3, 0x12FFFFFF);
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
