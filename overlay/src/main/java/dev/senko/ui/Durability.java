package dev.senko.ui;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Repairable;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

import static dev.senko.ui.Draw.*;

/** The Durability panel: armor (elytra in the chest row), main hand and off hand, one row each. */
public final class Durability {
	public enum HideMode { ALWAYS, WHEN_DAMAGED, ONLY_LOW }
	public enum ValueMode { PERCENT, EXACT }

	static final float BASE_W = 196, EXACT_EXTRA = 50, FULL_H = 157;
	/** Top padding includes the 2px top line, so the clear space above and below the rows is the same (13px). */
	static final float PAD_T = 15, PAD_B = 13, INNER = FULL_H - PAD_T - PAD_B;
	static final float X = 12;
	static final int RED = Draw.MG, DIM = Draw.DIMT, STEEL = VI;

	enum Slot {
		HEAD(EquipmentSlot.HEAD, "container/slot/helmet"), CHEST(EquipmentSlot.CHEST, "container/slot/chestplate"),
		LEGS(EquipmentSlot.LEGS, "container/slot/leggings"), FEET(EquipmentSlot.FEET, "container/slot/boots"),
		MAIN(EquipmentSlot.MAINHAND, "container/slot/sword"), OFF(EquipmentSlot.OFFHAND, "container/slot/shield");
		final EquipmentSlot eq; final Identifier empty;
		Slot(EquipmentSlot eq, String sprite) { this.eq = eq; this.empty = Identifier.withDefaultNamespace(sprite); }
	}

	enum Kind { EMPTY, NONE, UNBREAKABLE, BREAKABLE }

	record Row(Slot slot, ItemStack stack, Kind kind, int left, int max, boolean elytra) {
		float frac() { return max <= 0 ? 1f : Math.max(0, Math.min(1, left / (float) max)); }
		float redAt() { return elytra ? 0.15f : 0.25f; }
		boolean low() { return kind == Kind.BREAKABLE && frac() <= redAt(); }
		boolean damaged() { return kind == Kind.BREAKABLE && left < max; }
		String key() { return stack.isEmpty() ? "" : stack.typeHolder().getRegisteredName() + "#" + max; }
	}

	// ------------------------------------------------------------------ state

	static Row row(Player p, Slot s) {
		ItemStack st = p.getItemBySlot(s.eq);
		if (st.isEmpty()) return new Row(s, st, Kind.EMPTY, 0, 0, false);
		boolean elytra = st.getItem() == Items.ELYTRA || st.has(DataComponents.GLIDER);
		if (st.has(DataComponents.UNBREAKABLE)) {
			int max = Math.max(0, st.getMaxDamage());
			return new Row(s, st, Kind.UNBREAKABLE, max, max, elytra);
		}
		if (!st.isDamageableItem() || st.getMaxDamage() <= 0) return new Row(s, st, Kind.NONE, 0, 0, elytra);
		int max = st.getMaxDamage();
		return new Row(s, st, Kind.BREAKABLE, Math.max(0, max - st.getDamageValue()), max, elytra);
	}

	static List<Row> rows(Player p) {
		List<Row> r = new ArrayList<>(6);
		for (Slot s : Slot.values()) r.add(row(p, s));
		return r;
	}

	static boolean editing() { return Minecraft.getInstance().gui.screen() instanceof EditScreen; }

	static boolean exact() { return Config.get().durabilityValue == ValueMode.EXACT; }

	/** Rows actually shown (fixed order). In edit mode the full panel is always shown so it can be grabbed. */
	static List<Row> shown(Player p) {
		List<Row> all = rows(p);
		if (editing()) return all;
		HideMode m = Config.get().durabilityAutoHide;
		if (m == HideMode.WHEN_DAMAGED) {
			for (Row r : all) if (r.damaged()) return all;
			return List.of();
		}
		if (m == HideMode.ONLY_LOW) {
			List<Row> low = new ArrayList<>();
			for (Row r : all) if (r.kind == Kind.BREAKABLE && r.frac() < 0.5f) low.add(r);
			return low;
		}
		return all;
	}

	public static float width() { return BASE_W + (exact() ? EXACT_EXTRA : 0); }

	/** Panel height in design px: the full strip, or only as many rows as are shown in "only low" mode. */
	public static float height() {
		Player p = Minecraft.getInstance().player;
		if (p == null || editing() || Config.get().durabilityAutoHide != HideMode.ONLY_LOW) return FULL_H;
		int n = shown(p).size();
		if (n == 0) return FULL_H;
		return PAD_T + PAD_B + (rowTop(6) - rowTop(6 - n));
	}

	/** Top of row i (0..6) in the full panel, on whole design pixels. */
	static float rowTop(int i) { return PAD_T + Math.round(i * INNER / 6f); }

	// ------------------------------------------------------------------ warnings (client tick)

	private static final String[] lastKey = new String[6];
	private static final float[] lastFrac = new float[6];
	private static final int[] lastSel = new int[6];
	static final long[] flashStart = new long[6];

	public static void tick(Minecraft mc) {
		Player p = mc.player;
		if (p == null) { java.util.Arrays.fill(lastKey, null); return; }
		int sel = p.getInventory().getSelectedSlot();
		boolean sound = false;
		for (Row r : rows(p)) {
			int i = r.slot.ordinal();
			String key = r.kind == Kind.BREAKABLE ? r.key() : null;
			int s = r.slot == Slot.MAIN ? sel : -1;
			float f = r.frac();
			if (key != null && key.equals(lastKey[i]) && lastSel[i] == s) {
				float[] marks = r.elytra ? new float[]{0.15f, 0.05f} : new float[]{0.10f, 0.05f};
				for (float t : marks) {
					if (lastFrac[i] > t && f <= t) { flashStart[i] = System.currentTimeMillis(); sound = true; }
				}
			}
			lastKey[i] = key; lastFrac[i] = f; lastSel[i] = s;
		}
		if (sound) Fx.sound("error");
	}

	// ------------------------------------------------------------------ colors

	static int material(ItemStack st, boolean elytra) {
		String id = st.typeHolder().getRegisteredName();
		String path = id.substring(id.indexOf(':') + 1);
		int c = byName(path);
		if (c >= 0) return c;
		if (elytra) return rgb(160, 150, 196);
		Repairable rep = st.get(DataComponents.REPAIRABLE);
		if (rep != null) {
			var tag = rep.items().unwrapKey();
			if (tag.isPresent()) {
				c = byName(tag.get().location().getPath().replace("repairs_", ""));
				if (c >= 0) return c;
			}
		}
		return STEEL;
	}

	private static int byName(String n) {
		if (n.contains("netherite")) return rgb(146, 130, 142);
		if (n.contains("diamond")) return rgb(80, 228, 215);
		if (n.contains("golden") || n.contains("gold")) return rgb(250, 205, 60);
		if (n.contains("chainmail") || n.contains("chain")) return Draw.GRAY;
		if (n.contains("iron") || n.equals("shears") || n.equals("flint_and_steel")) return rgb(200, 208, 222);
		if (n.contains("leather")) return rgb(184, 118, 72);
		if (n.contains("copper")) return rgb(226, 124, 82);
		if (n.contains("turtle")) return rgb(90, 196, 96);
		if (n.contains("trident")) return rgb(96, 182, 168);
		if (n.contains("elytra")) return rgb(160, 150, 196);
		if (n.contains("stone")) return rgb(140, 142, 148);
		if (n.contains("wooden") || n.contains("wood") || n.equals("shield") || n.equals("bow") || n.equals("crossbow")
				|| n.equals("fishing_rod") || n.endsWith("_on_a_stick")) return rgb(170, 124, 76);
		return -1;
	}

	/** Market roles: Reclamation while healthy, Alert under half, Corruption when low. */
	static int valueColor(Row r) {
		float f = r.frac();
		if (f <= r.redAt()) return RED;
		if (f <= 0.5f) return AM;
		return Draw.REC;
	}

	static int barColor(Row r) {
		float f = r.frac();
		if (f <= r.redAt()) return RED;
		if (f <= 0.5f) return AM;
		return Draw.RECD;
	}

	/** Repair moments per slot: restored reveal on the value (corrupted, white flash, clean). */
	private static final float[] repairedAt = {-99, -99, -99, -99, -99, -99};
	private static final String[] repKey = new String[6];
	private static final float[] repFrac = new float[6];

	// ------------------------------------------------------------------ drawing

	private static final RenderPipeline MULTIPLY = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
			.withLocation(SenkoUi.id("pipeline/gui_multiply"))
			.withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ZERO)))
			.build();

	private static final String[] INF = {".XX...XX.", "X..X.X..X", "X...X...X", "X..X.X..X", ".XX...XX."};

	private static int G() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }

	/** Physical-pixel box {X, Y, size} for an icon centered at (cx, cy) design px with a row of height rowH. */
	private static float[] iconBox(float cx, float cy, float rowH) {
		int G = G();
		float physPer = pose().m00() * G;
		float target = rowH * 0.84f * physPer;
		float size = target >= 16 ? (float) Math.floor(target / 16f) * 16f : Math.max(4, Math.round(target));
		org.joml.Vector2f v = pose().transformPosition(cx, cy, new org.joml.Vector2f());
		return new float[]{Math.round(v.x * G - size / 2f), Math.round(v.y * G - size / 2f), size};
	}

	private static void inPhys(float[] box, Runnable r) {
		Matrix3x2fStack p = pose();
		int G = G();
		p.pushMatrix();
		p.identity();
		p.translate(box[0] / G, box[1] / G);
		p.scale(box[2] / 16f / G);
		r.run();
		p.popMatrix();
	}

	public static boolean visible(Player p) {
		return !shown(p).isEmpty();
	}

	/** Draws the panel in its local design-px box (0,0)-(width, height). */
	static void draw(Player p) {
		List<Row> rows = shown(p);
		if (rows.isEmpty()) return;
		float w = width(), h = height();
		// circuit traces stop short of the value column so the numbers stay readable
		Draw.traceMaxX = w - X - 44 - (exact() ? EXACT_EXTRA : 0) - 8;
		try { strip(0, w, 0, h, CY, MG, 0, 2, GLASS_A); } finally { Draw.traceMaxX = Float.NaN; }
		if (Draw.hideContent) return;
		int n = rows.size();
		int first = 6 - n;                       // shrunken panels keep the bottom rows' spacing, bottom-aligned
		float shift = rowTop(first) - PAD_T;
		boolean ex = exact();
		float barX0 = X + 30, barX1 = w - X - 44 - (ex ? EXACT_EXTRA : 0), valX = w - X;
		long now = System.currentTimeMillis();

		List<float[]> tints = new ArrayList<>();
		List<float[]> counts = new ArrayList<>();
		for (int j = 0; j < n; j++) {
			Row r = rows.get(j);
			float top = rowTop(first + j) - shift, bot = rowTop(first + j + 1) - shift;
			float rowH = bot - top, cy = top + rowH / 2f;

			long age = now - flashStart[r.slot.ordinal()];
			if (flashStart[r.slot.ordinal()] != 0 && age < 1000) {
				float t = (float) (0.5 + 0.5 * Math.sin(age / 1000.0 * Math.PI * 2 * 3));
				rect(4, top, w - 4, bot, argb(RED, (int) (40 + 90 * t)));
			}

			float[] box = iconBox(X + 11, cy, rowH);
			switch (r.kind) {
				case EMPTY -> {
					inPhys(box, () -> g.blitSprite(RenderPipelines.GUI_TEXTURED, r.slot.empty, 0, 0, 16, 16, argb(Draw.GRAY, 90)));
					sbar(barX0, barX1, cy - 3, 6, 0, STEEL, false, 3, 0x700E101E);
					textMid("-", KODE, 16, valX, cy, DIM, RIGHT, false);
				}
				case NONE -> {
					inPhys(box, () -> Draw.item(r.stack));
					sbar(barX0, barX1, cy - 3, 6, 0, STEEL, false, 3);
					textMid("-", KODE, 16, valX, cy, DIM, RIGHT, false);
				}
				case UNBREAKABLE -> {
					inPhys(box, () -> Draw.item(r.stack));
					sbar(barX0, barX1, cy - 3, 6, 1, LEG, false, 3);
					textMid("\u221E", KODE, 20, valX, cy, LEG, RIGHT, false);
				}
				case BREAKABLE -> {
					inPhys(box, () -> Draw.item(r.stack));
					boolean low = r.low();
					int i = r.slot.ordinal();
					float fr = r.frac();
					if (r.key().equals(repKey[i]) && fr > repFrac[i] + 0.02f) { repairedAt[i] = Fx.now(); Fx.scan("durability"); Fx.sound("confirm"); }
					repKey[i] = r.key(); repFrac[i] = fr;
					String tk = "dur." + i;
					float shown = (float) Fx.tick(tk, fr);
					sbar(barX0, barX1, cy - 3, 6, Math.max(0, Math.min(1, shown)), barColor(r), false, 3);
					String v = ex ? r.left + "/" + r.max : pct(r) + "%";
					textMid(v, KODE, 16, valX, cy, Fx.restored(Fx.now() - repairedAt[i], valueColor(r)), RIGHT, false);
					if (low) tints.add(box);
				}
			}
			if ((r.slot == Slot.MAIN || r.slot == Slot.OFF) && (r.stack.getItem() == Items.BOW || r.stack.getItem() == Items.CROSSBOW))
			{
				float half = box[2] / (pose().m00() * G()) / 2f;      // icon half-size back in design px
				counts.add(new float[]{X + 11 + half + 2, cy + half + 2, arrows(p, r.stack.getItem() == Items.CROSSBOW)});
			}
		}

		// red tint for low items: multiply over the icon, in a new stratum so it lands on top of the item render
		if (!tints.isEmpty()) {
			g.nextStratum();
			Matrix3x2fStack ps = pose();
			int G = G();
			for (float[] b : tints) {
				ps.pushMatrix();
				ps.identity();
				ps.scale(1f / G);
				g.fill(MULTIPLY, Math.round(b[0]), Math.round(b[1]), Math.round(b[0] + b[2]), Math.round(b[1] + b[2]), 0xFFFF4650);
				ps.popMatrix();
			}
		}
		// arrows left, bottom-right over the bow icon like a stack count
		for (float[] c : counts) {
			int left = (int) c[2];
			Draw.dropShadow = true;
			text(Integer.toString(left), TEKB, 13, c[0], c[1], left == 0 ? RED : Draw.TXT, RIGHT, false);
			Draw.dropShadow = false;
		}
	}

	static int pct(Row r) {
		if (r.left >= r.max) return 100;
		int v = (int) Math.floor(r.frac() * 100);
		return r.left > 0 ? Math.max(1, v) : 0;
	}

	/** Arrows (incl. spectral and tipped) in the inventory; crossbows also count firework rockets. */
	static int arrows(Player p, boolean crossbow) {
		Inventory inv = p.getInventory();
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) continue;
			if (s.typeHolder().is(ItemTags.ARROWS) || (crossbow && s.getItem() == Items.FIREWORK_ROCKET)) n += s.getCount();
		}
		return n;
	}

	private Durability() {}
}
