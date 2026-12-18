package dev.senko.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Market motion pack on the HUD (2.2.0): signal pulse, holo scan, balance tick, cipher reveal, restored reveal,
 * close collapse, parallax light, plus the cursor-free stand-ins (event ring, focus wash, frame flash) and the
 * Harbor Terminal sounds. Everything is keyed by a short element name ("player", "hotbar", "boss:<uuid>", ...).
 * Draw.strip() reads the effects of {@link #cur} while it draws an element's glass.
 */
public final class Fx {
	private Fx() {}

	/** Seconds on a steady clock. */
	public static float now() { return (System.nanoTime() / 1_000_000L % 1_000_000_000L) / 1000f; }

	public static boolean reduce() { return Config.get().reduceMotion; }

	/** The element whose glass is being drawn (Draw.strip applies its pulse, scan, rings, flash and wash). */
	public static String cur = null;

	static float ease(float t) { t = Math.max(0, Math.min(1, t)); float u = 1 - t; return 1 - u * u * u; }

	// ------------------------------------------------------------------ signal pulse

	/** Pulse period in seconds for the current element (low health speeds the player frame up). */
	public static float pulsePeriod = 5f;

	/** 0..1 position of the pulse spot along the top edge, or NaN while it rests. Offset per element so they never fire together. */
	public static float pulse(String key) {
		if (reduce() || key == null) return Float.NaN;
		float off = (key.hashCode() & 0xFFFF) / 65535f * 5f;
		float per = pulsePeriod;
		float ph = ((now() + off) % per) / per;
		float run = per < 2f ? 0.55f : 0.22f;
		return ph < run ? ph / run : Float.NaN;
	}

	// ------------------------------------------------------------------ holo scan, flash, wash, rings

	private record Ev(float t, int col, float x) {}
	private static final Map<String, Float> SCANS = new HashMap<>();
	private static final Map<String, Ev> FLASH = new HashMap<>(), WASH = new HashMap<>();
	private static final Map<String, List<Ev>> RINGS = new HashMap<>();

	/** One band sweeps down the element's glass. */
	public static void scan(String key) { if (!reduce()) SCANS.put(key, now()); }
	/** 0..1 scan progress, NaN when none. */
	public static float scanP(String key) {
		Float t = SCANS.get(key);
		if (t == null) return Float.NaN;
		float p = (now() - t) / 0.7f;
		if (p >= 1) { SCANS.remove(key); return Float.NaN; }
		return p;
	}

	/** Inset glow in col that fades over half a second (event flash: hit taken, level up). */
	public static void flash(String key, int col) { if (!reduce()) FLASH.put(key, new Ev(now(), col, 0)); }
	public static float flashA(String key) {
		Ev e = FLASH.get(key);
		if (e == null) return 0;
		float p = (now() - e.t) / 0.52f;
		if (p >= 1) { FLASH.remove(key); return 0; }
		return 1 - ease(p);
	}
	public static int flashCol(String key) { Ev e = FLASH.get(key); return e == null ? 0 : e.col; }

	/** Focus wash: one soft band slides across the glass (new target, level up). */
	public static void wash(String key, int col) { if (!reduce()) WASH.put(key, new Ev(now(), col, 0)); }
	public static float washP(String key) {
		Ev e = WASH.get(key);
		if (e == null) return Float.NaN;
		float p = (now() - e.t) / 0.62f;
		if (p >= 1) { WASH.remove(key); return Float.NaN; }
		return ease(p);
	}
	public static int washCol(String key) { Ev e = WASH.get(key); return e == null ? 0 : e.col; }

	/** Event ring: a bright spot bursts along the top edge at local design x (click flash stand-in). */
	public static void ring(String key, float x, int col) {
		if (reduce()) return;
		RINGS.computeIfAbsent(key, k -> new ArrayList<>()).add(new Ev(now(), col, x));
	}
	/** Rings of this element as {x, progress, color} triples; finished ones are dropped. */
	public static List<float[]> rings(String key) {
		List<Ev> l = RINGS.get(key);
		List<float[]> out = new ArrayList<>();
		if (l == null) return out;
		float n = now();
		l.removeIf(e -> n - e.t > 0.52f);
		for (Ev e : l) out.add(new float[]{e.x, (n - e.t) / 0.52f, Float.intBitsToFloat(e.col)});
		return out;
	}

	// ------------------------------------------------------------------ balance tick

	private static final class Tick { double from, to; float start = -99; boolean init; }
	private static final Map<String, Tick> TICKS = new HashMap<>();

	/** Feeds the real value; returns the value to show (counts from the old value over 0.65 s). */
	public static double tick(String key, double v) {
		Tick t = TICKS.computeIfAbsent(key, k -> new Tick());
		if (!t.init) { t.init = true; t.from = v; t.to = v; return v; }
		if (v != t.to) { t.from = shown(t); t.to = v; t.start = reduce() ? -99 : now(); }
		return shown(t);
	}
	private static double shown(Tick t) {
		float p = (now() - t.start) / 0.65f;
		if (p >= 1) return t.to;
		return t.from + (t.to - t.from) * ease(p);
	}
	/** Shown number as an int string. */
	public static String tickInt(String key, double v) { return Long.toString(Math.round(tick(key, v))); }
	/** Color while ticking: jade up / magenta down, settling back to base over 1.45 s. */
	public static int tickColor(String key, int base) {
		Tick t = TICKS.get(key);
		if (t == null) return base;
		float a = now() - t.start;
		if (a > 1.45f) return base;
		int c = t.to >= t.from ? Draw.REC : Draw.MG;
		return a < 0.8f ? c : Draw.mix(c, base, (a - 0.8f) / 0.65f);
	}
	/** Rising delta label ("+250") for this key, or null; alpha and rise (design px) through out[]. */
	public static String tickDelta(String key, float[] out) {
		Tick t = TICKS.get(key);
		if (t == null) return null;
		float a = (now() - t.start) / 1.8f;
		if (a >= 1 || t.to == t.from) return null;
		out[0] = a < .15f ? a / .15f : a < .6f ? 1 : 1 - (a - .6f) / .4f;
		out[1] = -18 * ease(a);
		long d = Math.round(t.to - t.from);
		return (d > 0 ? "+" : "-") + String.format(java.util.Locale.ROOT, "%,d", Math.abs(d));
	}
	/** True right after the value went up (for restored reveals). */
	public static float sinceRise(String key) {
		Tick t = TICKS.get(key);
		if (t == null || t.to <= t.from) return 99;
		return now() - t.start;
	}

	// ------------------------------------------------------------------ restored reveal

	/** Corrupted magenta, a white flash, then the clean final color, over 1.4 s from t0. */
	public static int restored(float age, int fin) {
		if (age < 0 || age >= 1.4f) return fin;
		float p = age / 1.4f;
		if (p < .45f) return Draw.MG;
		if (p < .55f) return Draw.mix(Draw.MG, 0xFFFFFF, (p - .45f) / .1f);
		return Draw.mix(0xFFFFFF, fin, (p - .55f) / .45f);
	}

	// ------------------------------------------------------------------ cipher reveal

	private static final Map<String, String> CIPH_TEXT = new HashMap<>();
	private static final Map<String, Float> CIPH_START = new HashMap<>();

	/** Decode progress for text shown under this key (restarts when the text changes), NaN when settled. */
	public static float cipher(String key, String text, float dur) {
		if (reduce()) return Float.NaN;
		String old = CIPH_TEXT.put(key, text);
		if (!text.equals(old)) CIPH_START.put(key, now());
		float p = (now() - CIPH_START.getOrDefault(key, -99f)) / dur;
		return p >= 1 ? Float.NaN : Math.max(0, p);
	}
	public static void cipherRestart(String key) { CIPH_START.put(key, now()); }

	// ------------------------------------------------------------------ appear / close collapse

	private static final Map<String, Boolean> SHOWN = new HashMap<>();
	private static final Map<String, Float> CHANGED = new HashMap<>();

	/**
	 * Tracks an element that comes and goes. Returns its open state: 1 = fully open, 0..1 while collapsing into its
	 * top line (the caller keeps drawing with {@link #collapseY} applied), -1 = gone.
	 */
	public static float presence(String key, boolean wanted) {
		Boolean was = SHOWN.put(key, wanted);
		if (was == null || was != wanted) CHANGED.put(key, now());
		float a = now() - CHANGED.getOrDefault(key, -99f);
		if (wanted) return 1;
		if (reduce() || a >= 0.26f) return -1;
		return 1 - a / 0.26f;
	}
	/** Seconds since the element last appeared (for its boot-in), large when unknown. */
	public static float age(String key) {
		Boolean s = SHOWN.get(key);
		if (s == null || !s) return 99;
		return now() - CHANGED.getOrDefault(key, -99f);
	}

	// ------------------------------------------------------------------ parallax (camera turn)

	public static float parX = 0, parY = 0;
	private static float lastYaw = Float.NaN, lastPitch = Float.NaN, lastT = 0;

	/** Light and watermark drift a little against fast camera turns, then settle back. */
	public static void frame() {
		var p = Minecraft.getInstance().player;
		float t = now(), dt = Math.min(0.1f, Math.max(0.001f, t - lastT));
		lastT = t;
		if (p == null || reduce()) { parX = parY = 0; lastYaw = Float.NaN; return; }
		float yaw = p.getYRot(), pitch = p.getXRot();
		float vx = Float.isNaN(lastYaw) ? 0 : (yaw - lastYaw) / dt, vy = Float.isNaN(lastPitch) ? 0 : (pitch - lastPitch) / dt;
		lastYaw = yaw; lastPitch = pitch;
		float tx = Math.max(-0.5f, Math.min(0.5f, -vx / 600f)), ty = Math.max(-0.5f, Math.min(0.5f, -vy / 600f));
		float k = 1 - (float) Math.exp(-dt * 4);
		parX += (tx - parX) * k;
		parY += (ty - parY) * k;
	}

	// ------------------------------------------------------------------ sounds (Market set B, Harbor Terminal)

	private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();
	private static final Map<String, Float> VOL = Map.of("open", .8f, "hover", .35f, "confirm", .8f, "coin", .9f, "error", .8f, "close", .7f);
	private static long lastHover;

	public static void sound(String name) {
		Config c = Config.get();
		if (!c.sounds || c.soundVolume <= 0) return;
		if (name.equals("hover")) {
			if (!c.slotSound) return;
			long n = System.currentTimeMillis();
			if (n - lastHover < 45) return;
			lastHover = n;
		}
		SoundEvent e = SOUNDS.computeIfAbsent(name, n -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("senkoui", "ui." + n)));
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, 1.0f, Math.min(1f, c.soundVolume * VOL.getOrDefault(name, .8f))));
	}
}
