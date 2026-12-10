package dev.senko.ui;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static dev.senko.ui.Draw.*;

/**
 * Boot-up sequence: an old-computer style power-on of the HUD when joining a world.
 * FULL (10 s): grey overlay over the world, a centered boot log with LINK lines, sparks flying from the log to each
 * element, CRT power-on per element, decoding text, filling bars, hotbar slots lighting up, a target self-test that
 * powers back off, circuit traces lighting up, "ALL SYSTEMS ONLINE", then everything fades to normal.
 * QUICK (~2 s): power-on, sparks, decode and slots only. Input is never blocked; taking damage skips to ready.
 */
public final class Boot {
	public enum Mode { FULL, QUICK, OFF }

	// element timing (seconds, relative to the element's start)
	static final float LINE = 0.2f, OPEN = 0.3f, ON = LINE + OPEN;           // power-on: line, then glass opens
	static final float DECODE = 0.45f, DONE = 1.25f;                         // contents decode; "OK" when done
	static final float SELFTEST_HOLD = 1.0f, POWER_OFF = 0.55f;

	static final int GREEN = rgb(120, 230, 150);
	static final Layout.El[] BOOTED = {Layout.El.HOTBAR, Layout.El.PLAYER, Layout.El.DURABILITY, Layout.El.DAY, Layout.El.INFO, Layout.El.TARGET};

	private static Mode mode = Mode.OFF;
	private static long startMs = -1;
	private static final Map<Layout.El, Float> starts = new EnumMap<>(Layout.El.class);
	private static final List<Layout.El> order = new ArrayList<>();
	private static float end, fadeStart, onlineAt, tracesAt;
	private static boolean pendingJoin;
	private static Player lastPlayer;
	private static float lastHealth = -1;
	private static final java.util.Set<String> fired = new java.util.HashSet<>();

	static float t() { return startMs < 0 ? 1e9f : (System.nanoTime() / 1_000_000L - startMs) / 1000f; }
	public static boolean active() { return startMs >= 0 && mode != Mode.OFF; }
	static boolean full() { return mode == Mode.FULL; }

	// ------------------------------------------------------------------ lifecycle

	public static void start(Mode m) {
		if (m == Mode.OFF) { finish(); return; }
		mode = m;
		starts.clear();
		order.clear();
		fired.clear();
		List<Layout.El> rest = new ArrayList<>(List.of(Layout.El.DURABILITY, Layout.El.DAY, Layout.El.INFO, Layout.El.TARGET));
		if (MinimapFrame.installed()) rest.add(Layout.El.MINIMAP);
		Collections.shuffle(rest);
		order.add(Layout.El.HOTBAR);
		order.add(Layout.El.PLAYER);
		order.addAll(rest);
		if (m == Mode.FULL) {
			// hotbar, player frame, then the shuffled rest spread over 4.8 .. 7.65 s
			float step = rest.size() > 1 ? 2.85f / (rest.size() - 1) : 0;
			for (int i = 0; i < order.size(); i++) starts.put(order.get(i), i < 2 ? 2.9f + 0.95f * i : 4.8f + step * (i - 2));
			tracesAt = 8.1f; onlineAt = 8.55f; fadeStart = 9.35f; end = 10f;
		} else {
			for (int i = 0; i < order.size(); i++) starts.put(order.get(i), 0.15f * i);
			tracesAt = -1; onlineAt = -1; fadeStart = -1; end = 0.15f * (order.size() - 1) + DONE + 0.2f;
		}
		startMs = System.nanoTime() / 1_000_000L;
	}

	public static void finish() {
		startMs = -1;
		mode = Mode.OFF;
	}

	public static void tick(Minecraft mc) {
		Player p = mc.player;
		Config c = Config.get();
		if (p == null || mc.level == null) { lastPlayer = null; pendingJoin = false; finish(); return; }
		if (lastPlayer == null) pendingJoin = true;                                    // joined a world
		else if (p != lastPlayer && c.bootReplay && c.bootAnimation != Mode.OFF) start(Mode.QUICK);   // respawn / dimension change
		lastPlayer = p;
		if (pendingJoin && mc.gui.screen() == null) {                                    // wait for the loading screen to close
			pendingJoin = false;
			start(c.bootAnimation);
			lastHealth = p.getHealth();
		}
		if (!active()) return;
		float t = t();
		if (t >= end) { finish(); return; }
		// safety: any damage drops the boot at once
		if (p.hurtTime > 0 || (t > 1.5f && lastHealth >= 0 && p.getHealth() < lastHealth - 0.01f)) { finish(); return; }   // (health syncs from the server right after join)
		lastHealth = p.getHealth();
		if (c.bootSkipAnyKey && t > 0.4f) {
			for (KeyMapping k : mc.options.keyMappings) if (k.isDown()) { finish(); return; }
		}
		if (c.bootBeeps) beeps(mc, t);
	}

	private static void beeps(Minecraft mc, float t) {
		for (int i = 0; i < order.size(); i++) {
			Layout.El e = order.get(i);
			float s = starts.get(e);
			if (t >= s && fired.add("on" + e)) play(mc, 0.9f + 0.12f * i);
			if (t >= s + DONE && fired.add("ok" + e)) play(mc, 1.6f);
		}
		if (full() && t >= onlineAt && fired.add("online")) { play(mc, 1.0f); play(mc, 1.26f); play(mc, 1.5f); }
	}

	private static void play(Minecraft mc, float pitch) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), pitch, 0.35f));
	}

	// ------------------------------------------------------------------ per element

	/** Seconds since element e started booting; large when not booting; negative when it hasn't started yet. */
	public static float age(Layout.El e) {
		if (!active()) return 1e9f;
		Layout.El key = e == Layout.El.LOCATOR || e == Layout.El.ITEM_NAME ? Layout.El.HOTBAR : e;
		Float s = starts.get(key);
		if (s == null) return 1e9f;                                     // look-at etc.: not part of the boot
		float a = t() - s;
		if (e == Layout.El.LOCATOR || e == Layout.El.ITEM_NAME) return a >= DONE ? 1e9f : -1;
		return a;
	}

	/** Whether the element should be drawn at all this frame (false before it starts). */
	public static boolean visible(Layout.El e) { return age(e) >= 0; }

	/** Target frame during the boot: 0 = normal, 1 = self-test card, 2 = done (hidden unless a real target). */
	static int targetMode(boolean realTarget) {
		float a = age(Layout.El.TARGET);
		if (a >= 1e8f || realTarget) return 0;
		if (a < ON + DONE - ON + SELFTEST_HOLD + POWER_OFF && mode == Mode.FULL) return 1;
		return 2;
	}

	private static boolean scissor;

	/** Sets the draw hooks for element e. Returns false when nothing but the power-on line should show. */
	static boolean pre(Layout.El e, float W, float H) {
		float a = age(e);
		scissor = false;
		if (a >= 1e8f) return true;
		if (a < LINE) return false;
		Draw.hideContent = a < ON;
		if (a >= ON && a < ON + DECODE) { Draw.decode = (a - ON) / DECODE; Draw.decodeSeed = e.ordinal() * 7; }
		Draw.iconPhase = a < ON ? 0 : a < ON + 0.08f ? 1 : 2;
		float bt = (a - ON - 0.05f) / 0.4f;
		Draw.barScale = bt <= 0 ? 0 : bt >= 1 ? 1 : outBack(bt);
		float[] b = Layout.bounds(e, W, H);
		float open = openFrac(a);
		if (e == Layout.El.TARGET && targetMode(TargetTracker.target() != null) == 1) {
			float off = a - (DONE + SELFTEST_HOLD);
			if (off > 0) open = Math.max(0, 1 - off / 0.3f);              // power-off: squash to a line
		}
		if (open < 1) {
			float cy = (b[1] + b[3]) / 2f, half = (b[3] - b[1]) / 2f * open;
			Matrix3x2fStack p = g.pose();
			p.pushMatrix();
			p.identity();
			g.enableScissor((int) Math.floor(b[0] / 3f) - 2, (int) Math.floor((cy - half) / 3f), (int) Math.ceil(b[2] / 3f) + 2, (int) Math.ceil((cy + half) / 3f) + 1);
			p.popMatrix();
			scissor = true;
			if (half < 1.5f) return false;
		}
		return true;
	}

	/** Glass opening (0..1) in 12 Hz steps with a slight overshoot. */
	private static float openFrac(float a) {
		if (a < LINE) return 0;
		if (a >= ON) return 1;
		float k = (float) Math.floor((a - LINE) * 12f) / 12f / OPEN;
		return Math.min(1.06f, outBack(Math.min(1, k)));
	}

	/** Resets the hooks and draws the power-on effects (line, wash, flicker, fringe) over element e. */
	static void post(Layout.El e, float W, float H) {
		if (scissor) { g.disableScissor(); scissor = false; }
		Draw.hideContent = false;
		Draw.decode = Float.NaN;
		Draw.iconPhase = 2;
		Draw.barScale = 1f;
		float a = age(e);
		if (a >= 1e8f || a < 0) return;
		float[] b = Layout.bounds(e, W, H);
		int G = guiScale();
		int X0 = Math.round(b[0] / 3f * G), X1 = Math.round(b[2] / 3f * G), Y0 = Math.round(b[1] / 3f * G), Y1 = Math.round(b[3] / 3f * G);
		int cx = (X0 + X1) / 2, cy = (Y0 + Y1) / 2;
		Matrix3x2fStack p = g.pose();
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		boolean target = e == Layout.El.TARGET && targetMode(TargetTracker.target() != null) == 1;
		float off = target ? a - (DONE + SELFTEST_HOLD) : -1;
		if (a < LINE) {
			int hw = Math.round((X1 - X0) / 2f * outBack(a / LINE));       // bright line grows out from the center
			QuadBatch.fill(g, cx - hw, cy - 2, cx + hw, cy + 3, argb(CY, 70));
			QuadBatch.fill(g, cx - hw, cy, cx + hw, cy + 1, argb(0xFFFFFF, 255));
		} else if (target && off > 0) {
			// CRT power-off: squash to a bright line, the line shrinks to a dot, the dot fades
			if (off < 0.3f) QuadBatch.fill(g, X0, cy, X1, cy + 1, argb(0xFFFFFF, 255));
			else if (off < 0.45f) { int hw = Math.round((X1 - X0) / 2f * (1 - (off - 0.3f) / 0.15f)); QuadBatch.fill(g, cx - hw - 1, cy - 1, cx + hw + 2, cy + 2, argb(0xFFFFFF, 255)); }
			else if (off < POWER_OFF) QuadBatch.fill(g, cx - 1, cy - 1, cx + 2, cy + 2, argb(0xFFFFFF, (int) (255 * (1 - (off - 0.45f) / 0.1f))));
		} else {
			// pale white wash fading out, a few bright/dim flickers, colour fringe on the outline
			if (a >= ON && a < ON + 0.3f) QuadBatch.fill(g, X0, Y0, X1, Y1, argb(0xFFFFFF, (int) (55 * (1 - (a - ON) / 0.3f))));
			float ph = e.ordinal() * 0.037f;
			for (float ft : new float[]{0.06f + ph, 0.16f + ph, 0.27f + ph * 2}) {
				float d = a - ON - ft;
				if (d >= 0 && d < 0.035f) QuadBatch.fill(g, X0, Y0, X1, Y1, argb(0x000000, 95));
				else if (d >= 0.035f && d < 0.06f) QuadBatch.fill(g, X0, Y0, X1, Y1, argb(0xFFFFFF, 25));
			}
			if (a >= LINE && a < LINE + 0.6f) {
				int fa = (int) (150 * (1 - (a - LINE) / 0.6f));
				QuadBatch.fill(g, X0 - 1, Y0, X0, Y1, argb(rgb(255, 40, 60), fa));
				QuadBatch.fill(g, X1, Y0, X1 + 1, Y1, argb(rgb(60, 120, 255), fa));
			}
		}
		p.popMatrix();
	}

	// hotbar
	static float slotAge(int i, int row) {
		float a = age(Layout.El.HOTBAR);
		if (a >= 1e8f) return 1e9f;
		return a - ON - 0.05f * i - 0.12f * row;
	}
	static float itemPop(int i, int row) {
		float s = slotAge(i, row) - 0.08f;
		if (s >= 1e8f || s >= 0.25f) return 1f;
		return Math.max(0.01f, outBack(Math.max(0, s) / 0.25f));
	}
	static boolean selectorOn() { return age(Layout.El.HOTBAR) >= ON + 0.75f; }

	// ------------------------------------------------------------------ whole screen

	/** Before the elements: overlay over the world, trace reveal and ready swell for this frame. */
	public static void frameBegin(GuiGraphicsExtractor gg, float W, float H) {
		Draw.traceReveal = Float.NaN;
		Draw.swellX = Float.NaN;
		if (!active()) return;
		float t = t();
		int G = guiScale();
		float physW = W / 3f * G;
		if (full()) {
			if (t < tracesAt) Draw.traceReveal = -1;
			else if (t < tracesAt + 0.5f) Draw.traceReveal = physW * outCubic((t - tracesAt) / 0.5f);
			if (t >= fadeStart) Draw.swellX = -60 + (physW + 120) * outCubic((t - fadeStart) / (end - fadeStart));
			float fade = fade(t);
			int gw = gg.guiWidth(), gh = gg.guiHeight();
			QuadBatch.fill(gg, 0, 0, gw, gh, argb(rgb(38, 40, 46), (int) (184 * fade)));
			for (int y = 0; y < gh; y += 2) QuadBatch.fill(gg, 0, y, gw, y + 1, argb(0x000000, (int) (33 * fade)));
		} else {
			// quick: traces come on with each element's contents
		}
	}

	/** Chat opacity during the boot: hidden until ALL SYSTEMS ONLINE, then fades in. */
	public static float chatAlpha() {
		if (!active() || !full()) return 1f;
		float t = t();
		return t < onlineAt ? 0f : Math.min(1f, (t - onlineAt) / 0.4f);
	}

	static float fade(float t) { return t < fadeStart ? 1 : Math.max(0, 1 - (t - fadeStart) / (end - fadeStart)); }

	/** After the elements: boot log, progress bar, sparks, ALL SYSTEMS ONLINE. */
	public static void frameEnd(GuiGraphicsExtractor gg, float W, float H) {
		Draw.traceReveal = Float.NaN;
		Draw.swellX = Float.NaN;
		if (!active()) return;
		float t = t();
		int G = guiScale();
		var font = Minecraft.getInstance().font;
		Matrix3x2fStack p = gg.pose();
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		try {
			if (full()) log(t, W, H, G, font);
			else for (Layout.El e : order) spark(e, t, W, H, G, Math.round(W / 3f * G / 2f), Math.round(H / 3f * G * 0.42f));
		} finally {
			p.popMatrix();
		}
	}

	static final String BIOS = "SENKO UI BIOS v1.11  (C) 2077 SENKO ZAIBATSU";

	private static String linkName(Layout.El e) {
		return switch (e) {
			case HOTBAR -> "HOTBAR"; case PLAYER -> "PLAYER FRAME"; case DURABILITY -> "DURABILITY";
			case DAY -> "CHRONOMETER"; case INFO -> "NAV / INFO"; case TARGET -> "TARGETING"; case MINIMAP -> "NAVIGATION MAP"; default -> e.label;
		};
	}

	private static void log(float t, float W, float H, int G, net.minecraft.client.gui.Font font) {
		float fade = fade(t);
		if (fade <= 0) return;
		int k = Math.max(1, G);
		int lh = 11 * k;
		int blockW = font.width(BIOS) * k;
		int physW = Math.round(W / 3f * G), physH = Math.round(H / 3f * G);
		int lines = 2 + order.size();
		int x0 = (physW - blockW) / 2;
		int y0 = Math.round(physH * 0.42f) - (lines * lh + 8 * k + 16 * k) / 2;
		int alpha = (int) (255 * fade);
		int curX = -1, curY = 0;
		// 1) BIOS line
		if (t >= 0.6f) { String s = typed(BIOS, t - 0.6f); int ex = logText(s, x0, y0, k, CY, alpha); if (s.length() < BIOS.length()) { curX = ex; curY = y0; } }
		// 2) memory test
		if (t >= 1.7f) {
			String head = "MEMORY TEST " + ".".repeat(12) + " ";
			String s = typed(head, t - 1.7f);
			int x = logText(s, x0, y0 + lh, k, CY, alpha);
			if (s.length() == head.length() && t >= 1.9f) {
				int kb = Math.round(640 * Math.min(1, (t - 1.9f) / 0.7f) / 16f) * 16;
				x = logText(kb + "K", x, y0 + lh, k, CY, alpha);
			}
			if (t >= 2.6f) ok(x0 + blockW, y0 + lh, k, alpha, font); else { curX = x; curY = y0 + lh; }
		}
		// 3) LINK lines, one per element in boot order
		int done = t >= 2.6f ? 1 : 0;
		for (int i = 0; i < order.size(); i++) {
			Layout.El e = order.get(i);
			float s0 = starts.get(e) - 0.35f;
			if (t < s0) break;
			int y = y0 + (2 + i) * lh;
			String head = "LINK " + linkName(e) + " ";
			head = head + ".".repeat(Math.max(3, 26 - head.length()));
			String s = typed(head, t - s0);
			int x = logText(s, x0, y, k, CY, alpha);
			float okAt = starts.get(e) + DONE;
			if (t >= okAt) { ok(x0 + blockW, y, k, alpha, font); done++; }
			else { curX = x; curY = y; }
			// spark from the end of this line to the element
			spark(e, t, W, H, G, x, y + 4 * k);
		}
		// blinking cursor on the active line
		if (curX >= 0 && (System.currentTimeMillis() / 250) % 2 == 0) gfill(curX + k, curY + 6 * k, curX + 6 * k, curY + 8 * k, CY, alpha);
		// block progress bar
		int by = y0 + lines * lh + 4 * k, bh = 6 * k, segs = 1 + order.size();
		gfill(x0, by, x0 + blockW, by + 1, CY, alpha);
		gfill(x0, by + bh - 1, x0 + blockW, by + bh, CY, alpha);
		gfill(x0, by, x0 + 1, by + bh, CY, alpha);
		gfill(x0 + blockW - 1, by, x0 + blockW, by + bh, CY, alpha);
		int inner = blockW - 4, segW = inner / segs;
		for (int i = 0; i < done; i++) gfill(x0 + 2 + i * segW + 1, by + 2, x0 + 2 + (i + 1) * segW - 1, by + bh - 2, CY, alpha);
		// ALL SYSTEMS ONLINE: large green, blinks twice, then holds
		if (t >= onlineAt) {
			float d = t - onlineAt;
			boolean on = d > 0.45f || ((int) (d / 0.11f)) % 2 == 0;
			if (on) {
				int k2 = 2 * k;
				String s = "ALL SYSTEMS ONLINE";
				int w = font.width(s) * k2;
				int ty = by + bh + 8 * k;
				int tx = (physW - w) / 2;
				for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) physText(s, tx + o[0] * k, ty + o[1] * k, k2, GREEN, alpha * 50 / 255, false);
				physText(s, tx, ty, k2, GREEN, alpha, true);
			}
		}
	}

	private static String typed(String s, float dt) {
		int n = (int) (Math.floor(dt * 24f) / 24f * 28f);                         // ~28 chars/s, 24 Hz steps
		return s.substring(0, Math.max(0, Math.min(s.length(), n)));
	}

	private static void ok(int right, int y, int k, int alpha, net.minecraft.client.gui.Font font) {
		physText("OK", right - font.width("OK") * k, y, k, GREEN, alpha, true);
	}

	private static int logText(String s, int x, int y, int k, int col, int alpha) {
		var font = Minecraft.getInstance().font;
		for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) physText(s, x + o[0], y + o[1], k, col, alpha * 40 / 255, false);
		physText(s, x, y, k, col, alpha, true);
		return x + font.width(s) * k;
	}

	private static void gfill(int x0, int y0, int x1, int y1, int col, int alpha) { QuadBatch.fill(g, x0, y0, x1, y1, argb(col, alpha)); }

	/** Text at physical (x, y) with a crisp 1px shadow. Pose must be identity / G. */
	private static void physText(String s, int x, int y, int k, int rgb, int a, boolean shadow) {
		var font = Minecraft.getInstance().font;
		int G = guiScale();
		Matrix3x2fStack p = g.pose();
		for (int pass = shadow ? 0 : 1; pass < 2; pass++) {
			p.pushMatrix();
			p.scale(G);
			p.translate((x + (pass == 0 ? 1 : 0)) / (float) G, (y + (pass == 0 ? 1 : 0)) / (float) G);
			p.scale(k / (float) G);
			g.text(font, s, 0, 0, pass == 0 ? argb(0x000000, a * 153 / 255) : argb(rgb, a), false);
			p.popMatrix();
		}
	}

	/** A bright white-cyan dot with a short tail flying from (fx, fy) to the element's center in the 0.3 s before it starts. */
	private static void spark(Layout.El e, float t, float W, float H, int G, int fx, int fy) {
		float s = starts.get(e);
		float d = t - (s - 0.3f);
		if (d < 0 || d > 0.3f) return;
		float[] b = Layout.bounds(e, W, H);
		float tx = (b[0] + b[2]) / 2f / 3f * G, ty = (b[1] + b[3]) / 2f / 3f * G;
		for (int i = 5; i >= 0; i--) {
			float k = outCubic(Math.max(0, (d - i * 0.015f)) / 0.3f);
			int x = Math.round(fx + (tx - fx) * k), y = Math.round(fy + (ty - fy) * k);
			if (i == 0) {
				QuadBatch.fill(g, x - 3, y - 3, x + 4, y + 4, argb(CY, 90));
				QuadBatch.fill(g, x - 1, y - 1, x + 2, y + 2, argb(mix(0xFFFFFF, CY, 0.2f), 255));
			} else QuadBatch.fill(g, x - 1, y - 1, x + 1, y + 1, argb(CY, 200 - i * 32));
		}
	}

	// ------------------------------------------------------------------ helpers

	static int guiScale() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }
	static float outCubic(float t) { t = Math.max(0, Math.min(1, t)); float u = 1 - t; return 1 - u * u * u; }
	static float outBack(float t) { float c1 = 1.4f, c3 = c1 + 1; float u = Math.max(0, Math.min(1, t)) - 1; return 1 + c3 * u * u * u + c1 * u * u; }

	private Boot() {}
}
