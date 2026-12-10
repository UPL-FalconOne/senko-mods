package dev.senko.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Hotbar animations (Senkō take on Immersive Hotbar): selector glide, landing pop, pickup flash/bounce, new item
 * grow-in, use squash, removal shrink / break flash. Live (top) row only; real time, so frame-rate independent.
 */
public final class HotbarAnim {
	public enum Style { SMOOTH, BOUNCY, OFF }

	enum Fx { NONE, NEW, PICKUP, USE, REMOVED, BROKEN }

	static final long GLIDE_MS = 250, WRAP_MS = 120, POP_MS = 350, PICKUP_MS = 450, NEW_MS = 350, USE_MS = 300, REMOVE_MS = 200;
	static final int RED = Draw.rgb(255, 50, 60);

	private static final ItemStack[] prev = new ItemStack[9];
	private static final Fx[] fx = new Fx[9];
	private static final long[] fxStart = new long[9];
	/** The stack that was removed, so it can shrink away. */
	private static final ItemStack[] gone = new ItemStack[9];

	private static float selFrom = -1;
	private static int selTo = -1;
	private static long selStart, popStart;
	private static long suppressUntil;
	private static boolean primed;

	static { java.util.Arrays.fill(fx, Fx.NONE); }

	static Style style() { return Config.get().hotbarAnimation; }
	static boolean on() { return style() != Style.OFF; }
	static long now() { return System.nanoTime() / 1_000_000L; }

	/** Called when the A/B sets are swapped: the swap's slot changes are not pickups/uses. */
	public static void onSwap() { suppressUntil = now() + 700; }

	public static void tick(Minecraft mc) {
		Player p = mc.player;
		if (p == null) { primed = false; return; }
		Inventory inv = p.getInventory();
		long t = now();
		boolean quiet = !primed || t < suppressUntil || !on();
		for (int i = 0; i < 9; i++) {
			ItemStack cur = inv.getItem(i);
			ItemStack old = prev[i];
			if (!quiet && old != null) detect(i, old, cur, t);
			prev[i] = cur.copy();
		}
		if (!primed) { selTo = inv.getSelectedSlot(); selFrom = selTo; }
		primed = true;
	}

	private static void detect(int i, ItemStack old, ItemStack cur, long t) {
		if (old.isEmpty() && cur.isEmpty()) return;
		if (old.isEmpty()) { start(i, Fx.NEW, t); return; }
		if (cur.isEmpty()) {
			boolean broke = old.isDamageableItem() && old.getMaxDamage() - old.getDamageValue() <= Math.max(1, old.getMaxDamage() / 50);
			gone[i] = old;
			start(i, broke ? Fx.BROKEN : Fx.REMOVED, t);
			return;
		}
		if (!ItemStack.isSameItem(old, cur)) { start(i, Fx.NEW, t); return; }
		if (cur.getCount() > old.getCount()) start(i, Fx.PICKUP, t);
		else if (cur.getCount() < old.getCount()) start(i, Fx.USE, t);
	}

	private static void start(int i, Fx f, long t) { fx[i] = f; fxStart[i] = t; }

	// ------------------------------------------------------------------ easing

	static float clamp01(float v) { return Math.max(0, Math.min(1, v)); }
	static float outCubic(float t) { float u = 1 - t; return 1 - u * u * u; }
	static float outBack(float t) { float c1 = 1.9f, c3 = c1 + 1; float u = t - 1; return 1 + c3 * u * u * u + c1 * u * u; }
	static float ease(float t) { return style() == Style.BOUNCY ? outBack(t) : outCubic(t); }
	static boolean bouncy() { return style() == Style.BOUNCY; }

	// ------------------------------------------------------------------ queries used by the renderer

	/**
	 * Selector position as a (fractional) slot index, plus an alpha pair for wraps: {pos, alphaAtPos, otherPos, otherAlpha}.
	 * Without a wrap otherAlpha is 0.
	 */
	static float[] selector(int sel) {
		if (sel != selTo) {                                   // checked every frame, so the glide starts at once
			long t = now();
			selFrom = (selTo < 0 || !on()) ? sel : currentSelector();
			selTo = sel;
			selStart = t;
			popStart = t;
		}
		if (!on() || selFrom < 0) return new float[]{sel, 1, sel, 0};
		long dt = now() - selStart;
		if (Math.abs(selTo - selFrom) >= 7.5f) {               // 9 -> 1 or 1 -> 9: fade across instead of sliding
			float k = clamp01(dt / (float) WRAP_MS);
			return new float[]{selTo, k, selFrom, 1 - k};
		}
		float k = clamp01(dt / (float) GLIDE_MS);
		return new float[]{selFrom + (selTo - selFrom) * ease(k), 1, selTo, 0};
	}

	private static float currentSelector() {
		float[] s = selector(selTo);
		return s[1] >= 0.5f ? s[0] : s[2];
	}

	/** Scale for the item in slot i (1 = normal). */
	static float scale(int i, int sel) {
		if (!on()) return 1;
		long t = now();
		float s = 1;
		if (i == sel) {
			float k = (t - popStart) / (float) POP_MS;
			if (k < 1) s *= 1 + (bouncy() ? 0.25f : 0.12f) * (float) Math.sin(Math.PI * k);
		}
		long dt = t - fxStart[i];
		switch (fx[i]) {
			case NEW -> { float k = dt / (float) NEW_MS; if (k < 1) s *= Math.max(0, ease(clamp01(k))); }
			case PICKUP -> { float k = dt / (float) PICKUP_MS; if (k < 1) s *= 1 + (bouncy() ? 0.30f : 0.15f) * (float) Math.sin(Math.PI * k); }
			case USE -> { float k = dt / (float) USE_MS; if (k < 1) s *= 1 - (bouncy() ? 0.22f : 0.15f) * (float) Math.sin(Math.PI * k); }
			default -> {}
		}
		return s;
	}

	/** Flash strength 0..1 and color for slot i, or null. */
	static float[] flash(int i) {
		if (!on()) return null;
		long dt = now() - fxStart[i];
		return switch (fx[i]) {
			case PICKUP -> dt < PICKUP_MS ? new float[]{1 - dt / (float) PICKUP_MS, Draw.CY} : null;
			case REMOVED -> dt < 300 ? new float[]{(1 - dt / 300f) * 0.6f, Draw.CY} : null;
			case BROKEN -> dt < 450 ? new float[]{1 - dt / 450f, RED} : null;
			default -> null;
		};
	}

	/** The removed stack still shrinking away in slot i, with its scale; null when done. */
	static Object[] ghost(int i) {
		if (!on() || (fx[i] != Fx.REMOVED && fx[i] != Fx.BROKEN) || gone[i] == null) return null;
		float k = (now() - fxStart[i]) / (float) REMOVE_MS;
		if (k >= 1) return null;
		return new Object[]{gone[i], 1 - outCubic(clamp01(k))};
	}

	private HotbarAnim() {}
}
