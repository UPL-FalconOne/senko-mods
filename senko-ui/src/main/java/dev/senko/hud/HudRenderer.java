package dev.senko.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.senko.hud.Draw.*;

/** Draws the three glass strips: player frame, two-row hotbar, target frame. */
public final class HudRenderer {
	static final int PITCH = 26;

	/** HUD element entry point (registered with HudElementRegistry). */
	public static void render(GuiGraphicsExtractor g, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden() || useVanilla()) return;
		if (mc.gui.screen() instanceof EditScreen) return; // edit mode draws its own copy on top of the dim
		drawAll(g, false);
	}

	/** Spectators (and the title screen) keep the vanilla HUD. */
	public static boolean useVanilla() {
		Player p = Minecraft.getInstance().player;
		return p == null || p.isSpectator();
	}

	public static float canvasW(GuiGraphicsExtractor g) { return g.guiWidth() * 3f; }
	public static float canvasH(GuiGraphicsExtractor g) { return g.guiHeight() * 3f; }

	public static void drawAll(GuiGraphicsExtractor g, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		Player p = mc.player;
		if (p == null) return;
		Draw.g = g;
		Draw.alpha = 1f;
		float W = canvasW(g), H = canvasH(g);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(1f / 3f);
		try {
			begin(Layout.El.PLAYER, W, H); drawPlayer(p); pose.popMatrix();
			begin(Layout.El.HOTBAR, W, H); drawHotbar(p); pose.popMatrix();
			LivingEntity t = TargetTracker.target();
			float a = TargetTracker.alpha();
			if (t != null && a > 0.02f) {
				Draw.alpha = a;
				begin(Layout.El.TARGET, W, H); drawTarget(TargetView.of(t, p)); pose.popMatrix();
			} else if (preview) {
				begin(Layout.El.TARGET, W, H); drawTarget(TargetView.preview()); pose.popMatrix();
			}
		} finally {
			Draw.alpha = 1f;
			pose.popMatrix();
		}
	}

	private static void begin(Layout.El e, float W, float H) {
		float[] a = Layout.anchor(e, W, H);
		float s = Config.get().pos(e).scale;
		Matrix3x2fStack pose = Draw.g.pose();
		pose.pushMatrix();
		pose.translate(a[0], a[1]);
		pose.scale(s);
		pose.translate(-e.w / 2f, -e.h);
	}

	// ------------------------------------------------------------------ player frame

	private static float lastHp = -1, trailHp = -1;
	private static long trailStart, lastFrame;

	private static void updateTrail(float hp, float max) {
		long now = System.currentTimeMillis();
		float dt = lastFrame == 0 ? 0 : Math.min(0.25f, (now - lastFrame) / 1000f);
		lastFrame = now;
		if (lastHp < 0) { lastHp = hp; trailHp = hp; }
		if (hp < lastHp) { if (trailHp < lastHp) trailHp = lastHp; trailStart = now; }
		lastHp = hp;
		if (trailHp <= hp) trailHp = hp;
		else if (now - trailStart > 500) trailHp = Math.max(hp, trailHp - max * 0.9f * dt);
	}

	private static String num(float v) { return Integer.toString((int) Math.ceil(v)); }

	private static void drawPlayer(Player p) {
		float x = 12, y = 48, w = 270;
		boolean creative = p.isCreative();
		float hp = p.getHealth(), max = Math.max(1f, p.getMaxHealth()), abs = p.getAbsorptionAmount();
		updateTrail(hp, max);
		float total = Math.max(max, hp + abs);        // with absorption at full health, the bar makes room for it
		float f = Math.max(0, Math.min(1, hp / total));

		int hcol = CY;
		boolean frost = false, witherLine = false;
		if (p.hasEffect(MobEffects.WITHER)) { hcol = rgb(88, 80, 98); witherLine = true; }
		else if (p.hasEffect(MobEffects.POISON)) hcol = rgb(110, 205, 60);
		else if (p.getTicksFrozen() > 0) { hcol = rgb(150, 220, 255); frost = true; }
		else if (hp / max < 0.3f) hcol = rgb(255, 50, 60);
		float pulse = 0;
		if (!creative && hp / max < 0.3f) pulse = 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * 2 * 1.2);

		strip(0, 294, 0, 157, CY, pulse);
		text(p.getName().getString(), ZEN, 15, x, y - 16, rgb(235, 250, 255), LEFT, true);

		if (!creative) {
			String hs = num(hp);
			glowText(hs, AUDIO, 26, x + w, y - 13, hcol, RIGHT);
			if (abs > 0) {
				float nw = textWidth(hs, AUDIO, 26);
				text("+" + num(abs), AUDIO, 14, x + w - nw - 6, y - 15, MG, RIGHT, true);
			}
			glyph("heart", x + 11, y + 6, hcol, hcol != CY);
			float bx0 = x + 30, bx1 = x + w;
			float s = sbar(bx0, bx1, y, 12, f, hcol, false, 6);
			if (trailHp > hp) para(bx0, bx1, y, 12, s, f, Math.min(1, trailHp / total), false, argb(0xFFFFFF, 215));
			if (abs > 0) {
				float fb = Math.min(1, (hp + abs) / total);
				paraExt(bx0, bx1, y, 12, s, f, fb, false, argb(MG, 40), 2);
				para(bx0, bx1, y, 12, s, f, fb, false, argb(MG, 235));
			}
			if (frost) {
				float L = (bx1 - bx0 - s) * f;
				for (float k = 4; k < L - 6; k += 9) {
					for (int i = 0; i < 4; i++) rect(bx0 + s + k - 2 + i, y + 2 + i, bx0 + s + k - 1 + i, y + 3 + i, argb(0xFFFFFF, 170));
					rect(bx0 + k + 5, y + 9, bx0 + k + 6, y + 10, argb(0xFFFFFF, 200));
				}
			}
			if (witherLine) paraOutline(bx0, bx1, y, 12, s, 0, f, false, argb(rgb(170, 165, 180), 255));
			for (int i = 1; i < 10; i++) divider(bx0, bx1, y, 12, s, i / 10f, false, argb(DARK, 255));
		}

		// rows 1-3 keep fixed positions so the frame never grows
		record Row(String icon, float frac, String val, int col) {}
		List<Row> rows = new ArrayList<>();
		LivingEntity mount = p.getVehicle() instanceof LivingEntity le ? le : null;
		if (!creative) {
			if (mount != null) rows.add(new Row("mount", mount.getHealth() / Math.max(1, mount.getMaxHealth()),
					num(mount.getHealth()) + "/" + num(mount.getMaxHealth()), MNT));
			else rows.add(new Row("food", p.getFoodData().getFoodLevel() / 20f, Integer.toString(p.getFoodData().getFoodLevel()), AM));
			rows.add(new Row("armor", p.getArmorValue() / 20f, Integer.toString(p.getArmorValue()), VI));
		} else { rows.add(null); rows.add(null); }
		int air = p.getAirSupply(), maxAir = Math.max(1, p.getMaxAirSupply());
		if (p.isUnderWater() || air < maxAir)
			rows.add(new Row("air", Math.max(0, air) / (float) maxAir, Integer.toString((int) Math.ceil(Math.max(0, air) / 30.0)), AIR));
		else rows.add(new Row("xp", p.experienceProgress, Integer.toString(p.experienceLevel), XPC));

		float cy = y + 6 + PITCH;
		for (Row r : rows) {
			if (r != null) {
				glyph(r.icon, x + 11, cy, r.col, false);
				sbar(x + 30, x + w - 44, cy - 3, 6, r.frac, r.col, false, 3);
				textMid(r.val, AUDIO, 14, x + w, cy, r.col, RIGHT, true);
			}
			cy += PITCH;
		}

		// buffs / debuffs above the strip: rows of 8, centered, stacking upward
		List<MobEffectInstance> auras = new ArrayList<>();
		for (MobEffectInstance e : p.getActiveEffects()) if (e.showIcon() && !isDebuff(e)) auras.add(e);
		for (MobEffectInstance e : p.getActiveEffects()) if (e.showIcon() && isDebuff(e)) auras.add(e);
		int AS = 28, AP = 36;
		for (int r = 0; r < auras.size(); r += 8) {
			List<MobEffectInstance> row = auras.subList(r, Math.min(auras.size(), r + 8));
			int rw = row.size() * AP - (AP - AS);
			float xs = 147 - rw / 2f;
			for (int j = 0; j < row.size(); j++) aura(xs + j * AP, -52 - (r / 8) * 52, row.get(j), AS);
		}
	}

	static boolean isDebuff(MobEffectInstance e) {
		return e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
	}

	private static String timer(MobEffectInstance e) {
		if (e.isInfiniteDuration()) return "**";
		int secs = Math.max(0, e.getDuration() / 20);
		return String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60);
	}

	static void aura(float x, float y, MobEffectInstance e, int s) {
		int col = isDebuff(e) ? MG : CY;
		rect(x, y, x + s, y + s, argb(0x0E101E, 200));
		Holder<MobEffect> h = e.getEffect();
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(h), Math.round(x + 1), Math.round(y + 1), s - 2, s - 2, argb(0xFFFFFF, 255));
		glowOutline(x - 2, y - 2, x + s + 2, y + s + 2, 2, col, 255, 3);
		text(timer(e), AUDIO, 12, x + s / 2f, y + s + 15, col, CENTER, true);
	}

	// ------------------------------------------------------------------ hotbar

	static final float HB_X0 = 75, SW = 54, GAP = 7, Y1 = 21, Y2 = 81, OX = 14;
	/** A/B button rectangle in hotbar-local coordinates. */
	static final float BTN_X = OX + 7, BTN_Y = Y2 + 14, BTN_W = 40, BTN_H = 26;

	private static void slotBg(float sx, float sy, boolean dim) {
		rect(sx, sy, sx + SW, sy + SW, argb(0x0E101E, dim ? 120 : 170));
		outline(sx, sy, sx + SW, sy + SW, 1, argb(rgb(60, 70, 100), dim ? 150 : 220));
	}

	private static void slotItem(ItemStack st, float sx, float sy) {
		if (st.isEmpty()) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(sx + 3, sy + 3);
		pose.scale(3f);
		g.item(st, 0, 0);
		pose.popMatrix();
		if (st.getCount() > 1) text(Integer.toString(st.getCount()), AUDIO, 14, sx + SW - 4, sy + SW - 2, rgb(240, 245, 255), RIGHT, true);
	}

	private static void drawHotbar(Player p) {
		Inventory inv = p.getInventory();
		Config c = Config.get();
		strip(0, 635, 0, 157, CY, 0);
		int sel = inv.getSelectedSlot();
		for (int i = 0; i < 9; i++) { slotBg(HB_X0 + i * (SW + GAP), Y1, false); slotBg(HB_X0 + i * (SW + GAP), Y2, true); }
		float sx0 = HB_X0 + sel * (SW + GAP);
		rect(sx0 + 1, Y1 + 1, sx0 + SW - 1, Y1 + SW - 1, argb(CY, 40));
		glowOutline(sx0 - 1, Y1 - 1, sx0 + SW + 1, Y1 + SW + 1, 2, CY, 255, 4);
		for (int i = 0; i < 9; i++) {
			float sx = HB_X0 + i * (SW + GAP);
			slotItem(inv.getItem(i), sx, Y1);
			slotItem(inv.getItem(9 * c.swapRow + i), sx, Y2);
			textTop(Integer.toString(i + 1), AUDIO, 11, sx + 4, Y1 + 4, i == sel ? CY : rgb(120, 140, 170), LEFT, true, 255);
		}
		// O/H slot (always shown)
		slotBg(OX, Y1, false);
		slotItem(p.getOffhandItem(), OX, Y1);
		textTop("O/H", AUDIO, 10, OX + 4, Y1 + 4, rgb(120, 140, 170), LEFT, true, 255);
		// A/B toggle
		boolean b = c.setBLive;
		int col = b ? MG : CY;
		rect(BTN_X, BTN_Y, BTN_X + BTN_W, BTN_Y + BTN_H, argb(col, 55));
		glowOutline(BTN_X, BTN_Y, BTN_X + BTN_W, BTN_Y + BTN_H, 2, col, 255, 3);
		float cx = BTN_X + BTN_W / 2f, cyy = BTN_Y + BTN_H / 2f;
		int off = rgb(110, 120, 150);
		float wa = textWidth("A", AUDIO, 12), ws = textWidth("/", AUDIO, 12), wb = textWidth("B", AUDIO, 12);
		float lx = cx - (wa + ws + wb) / 2f;
		textMid("A", AUDIO, 12, lx, cyy, b ? off : rgb(235, 250, 255), LEFT, !b);
		textMid("/", AUDIO, 12, lx + wa, cyy, off, LEFT, false);
		textMid("B", AUDIO, 12, lx + wa + ws, cyy, b ? rgb(255, 225, 240) : off, LEFT, b);
	}

	/** True if a design-px point is on the A/B button. */
	public static boolean abButtonHit(float W, float H, float mx, float my) {
		float[] a = Layout.toScreen(Layout.El.HOTBAR, W, H, BTN_X, BTN_Y);
		float[] b = Layout.toScreen(Layout.El.HOTBAR, W, H, BTN_X + BTN_W, BTN_Y + BTN_H);
		return mx >= a[0] && mx <= b[0] && my >= a[1] && my <= b[1];
	}

	// ------------------------------------------------------------------ target frame

	record TargetView(String name, float hp, float max, int armor, TargetTracker.Rank rank, float dist, List<MobEffectInstance> debuffs) {
		static TargetView of(LivingEntity t, Player p) {
			List<MobEffectInstance> d = new ArrayList<>();
			for (MobEffectInstance e : t.getActiveEffects()) if (e.showIcon() && isDebuff(e)) d.add(e);
			return new TargetView(t.getDisplayName().getString(), Math.max(0, t.getHealth()), Math.max(1, t.getMaxHealth()),
					t.getArmorValue(), TargetTracker.rank(t), t.distanceTo(p), d);
		}

		static TargetView preview() {
			return new TargetView("Target", 11, 20, 2, TargetTracker.Rank.HOSTILE, 6.2f, List.of());
		}
	}

	private static void drawTarget(TargetView t) {
		float x = 12, w = 270;
		int nrows = t.armor > 0 ? 1 : 0;
		float ch = 34 + 6 + PITCH * nrows + 23;
		float y = (157 - ch) / 2f + 34;
		int hcol = t.rank.color;
		strip(0, 294, 0, 157, hcol, 0);
		float f = Math.max(0, Math.min(1, t.hp / t.max));

		String hs = num(t.hp);
		glowText(hs, AUDIO, 26, x, y - 13, hcol, LEFT);
		float nw = textWidth(hs, AUDIO, 26);
		String pct = (int) (f * 100) + "%";
		text(pct, AUDIO, 14, x + nw + 8, y - 16, rgb(200, 190, 200), LEFT, true);
		String name = t.name.toUpperCase(Locale.ROOT);
		float maxName = w - (nw + 8 + textWidth(pct, AUDIO, 14)) - 14;
		float npx = textWidth(name, ZEN, 26) <= maxName ? 26 : 15; // long names drop to the small size instead of being cut
		while (name.length() > 3 && textWidth(name, ZEN, npx) > maxName) name = name.substring(0, name.length() - 1);
		if (!name.equals(t.name.toUpperCase(Locale.ROOT))) name = name.substring(0, Math.max(1, name.length() - 1)) + ".";
		int namecol = t.rank == TargetTracker.Rank.HOSTILE ? rgb(255, 225, 240) : mix(0xFFFFFF, hcol, 0.18f);
		text(name, ZEN, npx, x + w, y - 13, namecol, RIGHT, true);

		glyph("heart", x + w - 11, y + 6, hcol, true);
		float bx0 = x, bx1 = x + w - 30;
		float s = sbar(bx0, bx1, y, 12, f, hcol, true, 6);
		for (int i = 1; i < 10; i++) divider(bx0, bx1, y, 12, s, i / 10f, true, argb(DARK, 255));

		float cy = y + 6 + PITCH;
		if (nrows > 0) {
			glyph("armor", x + w - 11, cy, VI, false);
			sbar(x + 44, x + w - 30, cy - 3, 6, t.armor / 20f, VI, true, 3);
			textMid(Integer.toString(t.armor), AUDIO, 14, x, cy, VI, LEFT, true);
			cy += PITCH;
		}
		String dist = t.dist >= 10 ? Math.round(t.dist) + "m" : String.format(Locale.ROOT, "%.1fm", t.dist);
		int subcol = t.rank == TargetTracker.Rank.HOSTILE ? rgb(200, 150, 180) : mix(hcol, 0xFFFFFF, 0.2f);
		textMid(t.rank.label + "  ·  " + dist, AUDIO, 12, x + w, cy - 6, subcol, RIGHT, true);

		float ax = x + w - 26;
		for (MobEffectInstance e : t.debuffs) { aura(ax, -50, e, 26); ax -= 38; }
	}

	private HudRenderer() {}
}
