package dev.senko.ui;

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

import static dev.senko.ui.Draw.*;

/** Draws the three glass strips: player frame, two-row hotbar, target frame. */
public final class HudRenderer {
	static final int PITCH = 26;

	/** HUD element entry point (registered with HudElementRegistry). */
	public static void render(GuiGraphicsExtractor g, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden() || useVanilla()) return;
		if (mc.gui.screen() instanceof EditScreen) return; // edit mode draws its own copy on top of the dim
		Prof.push("senkoui");
		try {
			drawAll(g, false);
		} finally {
			Prof.pop();
		}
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
		boolean boot = !preview && Boot.active();
		if (boot) Boot.frameBegin(g, W, H);
		if (preview) ChatHud.drawPreview(g);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(1f / 3f);
		try {
			el(boot, Layout.El.PLAYER, W, H, () -> drawPlayer(p));
			el(boot, Layout.El.HOTBAR, W, H, () -> drawHotbar(p));
			if (Durability.visible(p)) el(boot, Layout.El.DURABILITY, W, H, () -> Durability.draw(p));
			if ((preview || Locator.active()) && (!boot || Boot.visible(Layout.El.LOCATOR))) {
				Prof.push("locator"); begin(Layout.El.LOCATOR, W, H); Locator.draw(mc, preview); pose.popMatrix(); Prof.pop();
			}
			if (!boot || Boot.visible(Layout.El.ITEM_NAME)) { Prof.push("item_name"); begin(Layout.El.ITEM_NAME, W, H); ItemName.draw(); pose.popMatrix(); Prof.pop(); }
			el(boot, Layout.El.DAY, W, H, DayCounter::draw);
			el(boot, Layout.El.INFO, W, H, () -> InfoPanel.draw(mc, p));
			Prof.push("look_at"); begin(Layout.El.LOOK_AT, W, H); LookAt.draw(mc, preview); pose.popMatrix(); Prof.pop();
			LivingEntity t = TargetTracker.target();
			float a = TargetTracker.alpha();
			int tm = boot ? Boot.targetMode(t != null && a > 0.02f) : 0;
			if (tm == 1) {
				el(true, Layout.El.TARGET, W, H, () -> drawTarget(TargetView.selfTest()));
			} else if (t != null && a > 0.02f) {
				Draw.alpha = a;
				el(boot, Layout.El.TARGET, W, H, () -> drawTarget(TargetView.of(t, p)));
			} else if (preview) {
				Prof.push("target"); begin(Layout.El.TARGET, W, H); drawTarget(TargetView.preview()); pose.popMatrix(); Prof.pop();
			}
		} finally {
			Draw.alpha = 1f;
			Draw.hideContent = false;
			Draw.decode = Float.NaN;
			Draw.iconPhase = 2;
			Draw.barScale = 1f;
			pose.popMatrix();
		}
		if (boot) Boot.frameEnd(g, W, H);
		Draw.traceReveal = Float.NaN;
		Draw.swellX = Float.NaN;
		QuadBatch.flush();                                 // nothing of ours may wait past the end of our pass
	}

	/** Draws one element, wrapped in its boot-up effects while the boot sequence runs. */
	private static void el(boolean boot, Layout.El e, float W, float H, Runnable body) {
		Matrix3x2fStack pose = Draw.g.pose();
		Prof.push(e.prof);
		try {
			if (!boot) { begin(e, W, H); body.run(); pose.popMatrix(); return; }
			if (!Boot.visible(e)) return;
			try {
				if (Boot.pre(e, W, H)) { begin(e, W, H); try { body.run(); } finally { pose.popMatrix(); } }
			} finally {
				Boot.post(e, W, H);
			}
		} finally {
			Prof.pop();
		}
	}

	private static void begin(Layout.El e, float W, float H) {
		float[] a = Layout.anchor(e, W, H);
		float s = Config.get().pos(e).scale;
		Matrix3x2fStack pose = Draw.g.pose();
		pose.pushMatrix();
		pose.translate(a[0], a[1]);
		pose.scale(s);
		pose.translate(-Layout.w(e) / 2f, -Layout.h(e));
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

		strip(0, 294, 0, 157, CY, MG, pulse, 3, GLASS_A);
		if (Draw.hideContent) return;
		text(playerName(p), ZEN, 15, x, y - 16, rgb(235, 250, 255), LEFT, true);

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

	/** "m:ss" strings by whole seconds, formatted once each (every effect icon asks every frame). */
	private static final java.util.Map<Integer, String> TIMERS = new java.util.HashMap<>();

	private static String timer(MobEffectInstance e) {
		if (e.isInfiniteDuration()) return "**";
		int secs = Math.max(0, e.getDuration() / 20);
		String t = TIMERS.get(secs);
		if (t == null) {
			if (TIMERS.size() > 1024) TIMERS.clear();
			t = String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60);
			TIMERS.put(secs, t);
		}
		return t;
	}

	/** Target distance text, formatted only when the value changes. */
	private static float distFor = Float.NaN;
	private static String distText = "";

	private static String distance(float d) {
		if (Float.floatToIntBits(d) != Float.floatToIntBits(distFor)) {
			distFor = d;
			distText = d >= 10 ? Math.round(d) + "m" : String.format(Locale.ROOT, "%.1fm", d);
		}
		return distText;
	}

	/** The player's name as a plain string: flattened again only for another player/profile or a new game tick. */
	private static Object nameFor;
	private static long nameTick = Long.MIN_VALUE;
	private static String nameText = "";

	private static String playerName(Player p) {
		Object key = p.getGameProfile();
		if (key != nameFor || nameTick != SenkoUi.ticks) { nameFor = key; nameTick = SenkoUi.ticks; nameText = p.getName().getString(); }
		return nameText;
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
		outline(sx, sy, sx + SW, sy + SW, 1, argb(rgb(70, 80, 110), dim ? 150 : 220));
		// small cyan L ticks at the top-left and bottom-right corners (3 GUI px)
		int tc = argb(CY, dim ? 110 : 200);
		float t = 9;
		rectSnap(sx, sy, sx + t, sy + 1, tc, true);
		rectSnap(sx, sy, sx + 1, sy + t, tc, true);
		rectSnap(sx + SW - t, sy + SW - 1, sx + SW, sy + SW, tc, true);
		rectSnap(sx + SW - 1, sy + SW - t, sx + SW, sy + SW, tc, true);
	}

	private static void slotItem(ItemStack st, float sx, float sy) {
		if (st.isEmpty()) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(sx + 3, sy + 3);
		pose.scale(3f);
		item(st);
		pose.popMatrix();
		if (st.getCount() > 1) text(Integer.toString(st.getCount()), AUDIO, 14, sx + SW - 4, sy + SW - 2, rgb(240, 245, 255), RIGHT, true);
	}

	/** Item at a given scale around the slot center (animations); scale 1 is the normal, pixel-aligned draw. */
	private static void slotItemScaled(ItemStack st, float sx, float sy, float k, boolean count) {
		if (st.isEmpty() || k <= 0.01f) return;
		if (Math.abs(k - 1) < 0.002f) { if (count) slotItem(st, sx, sy); else slotItemNoCount(st, sx, sy); return; }
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(sx + SW / 2f, sy + SW / 2f);
		pose.scale(3f * k);
		pose.translate(-8, -8);
		item(st);
		pose.popMatrix();
		if (count && st.getCount() > 1) text(Integer.toString(st.getCount()), AUDIO, 14, sx + SW - 4, sy + SW - 2, rgb(240, 245, 255), RIGHT, true);
	}

	private static void slotItemNoCount(ItemStack st, float sx, float sy) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(sx + 3, sy + 3);
		pose.scale(3f);
		item(st);
		pose.popMatrix();
	}

	/** Cooldown: dark glass over the remaining fraction from the bottom up, with a glowing cyan line on top. */
	private static void cooldown(Player p, ItemStack st, float sx, float sy, float partial) {
		if (st.isEmpty()) return;
		float f = p.getCooldowns().getCooldownPercent(st, partial);
		if (f <= 0) return;
		float x0 = sx + 1, x1 = sx + SW - 1, bot = sy + SW - 1;
		float top = Math.round(bot - (SW - 2) * Math.min(1, f));
		rect(x0, top, x1, bot, argb(DARK, 170));
		rect(x0, top - 2, x1, top - 1, argb(CY, 45));
		rect(x0, top - 1, x1, top, argb(CY, 90));
		rect(x0, top, x1, top + 2, argb(CY, 255));
		rect(x0, top + 2, x1, top + 3, argb(CY, 70));
	}

	private static void drawHotbar(Player p) {
		Inventory inv = p.getInventory();
		Config c = Config.get();
		strip(0, 635, 0, 157, CY, MG, 0, 4, GLASS_A);
		if (Draw.hideContent) return;
		int sel = inv.getSelectedSlot();
		for (int i = 0; i < 9; i++) {
			for (int row = 0; row < 2; row++) {
				float age = Boot.slotAge(i, row), sx = HB_X0 + i * (SW + GAP), sy = row == 0 ? Y1 : Y2;
				if (age < 0) continue;
				slotBg(sx, sy, row == 1);
				if (age < 0.15f) rect(sx + 1, sy + 1, sx + SW - 1, sy + SW - 1, argb(0xFFFFFF, (int) (200 * (1 - age / 0.15f))));
			}
		}
		// pickup / removal / break flashes
		for (int i = 0; i < 9; i++) {
			float[] fl = HotbarAnim.flash(i);
			if (fl == null) continue;
			float sx = HB_X0 + i * (SW + GAP);
			int fc = (int) fl[1];
			rect(sx + 1, Y1 + 1, sx + SW - 1, Y1 + SW - 1, argb(fc, (int) (90 * fl[0])));
			glowOutline(sx, Y1, sx + SW, Y1 + SW, 1, fc, (int) (230 * fl[0]), 3);
		}
		// selector (glides between slots; fades across on 9 <-> 1 wraps)
		float[] selp = HotbarAnim.selector(sel);
		for (int pass = 0; pass < 2 && Boot.selectorOn(); pass++) {
			float pos = pass == 0 ? selp[0] : selp[2], a = pass == 0 ? selp[1] : selp[3];
			if (a <= 0.01f) continue;
			float prevA = Draw.alpha;
			Draw.alpha = prevA * a;
			float sx0 = Math.round(HB_X0 + pos * (SW + GAP));
			rect(sx0 + 1, Y1 + 1, sx0 + SW - 1, Y1 + SW - 1, argb(CY, 40));
			glowOutline(sx0 - 1, Y1 - 1, sx0 + SW + 1, Y1 + SW + 1, 2, CY, 255, 6);
			Draw.alpha = prevA;
		}
		int lit = Math.round(selp[1] >= 0.5f ? selp[0] : selp[2]);   // the slot number highlight follows the selector
		for (int i = 0; i < 9; i++) {
			float sx = HB_X0 + i * (SW + GAP);
			ItemStack st = inv.getItem(i);
			Object[] gh = HotbarAnim.ghost(i);
			if (Boot.slotAge(i, 0) < 0) continue;
			if (gh != null) slotItemScaled((ItemStack) gh[0], sx, Y1, (Float) gh[1], false);
			if (Boot.slotAge(i, 0) > 0.08f) slotItemScaled(st, sx, Y1, HotbarAnim.scale(i, sel) * Boot.itemPop(i, 0), true);
			if (Boot.slotAge(i, 1) > 0.08f) slotItemScaled(inv.getItem(9 * c.swapRow + i), sx, Y2, Boot.itemPop(i, 1), true);
			textTop(Integer.toString(i + 1), AUDIO, 11, sx + 4, Y1 + 4, i == lit ? CY : rgb(120, 140, 170), LEFT, true, 255);
		}
		// O/H slot (always shown)
		slotBg(OX, Y1, false);
		slotItem(p.getOffhandItem(), OX, Y1);
		textTop("O/H", AUDIO, 10, OX + 4, Y1 + 4, rgb(120, 140, 170), LEFT, true, 255);
		// cooldowns go on top of the items (new stratum), on every slot we show
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
		boolean any = p.getCooldowns().isOnCooldown(p.getOffhandItem());
		for (int i = 0; i < 9 && !any; i++)
			any = p.getCooldowns().isOnCooldown(inv.getItem(i)) || p.getCooldowns().isOnCooldown(inv.getItem(9 * c.swapRow + i));
		if (any) {
			g.nextStratum();
			for (int i = 0; i < 9; i++) {
				float sx = HB_X0 + i * (SW + GAP);
				cooldown(p, inv.getItem(i), sx, Y1, partial);
				cooldown(p, inv.getItem(9 * c.swapRow + i), sx, Y2, partial);
			}
			cooldown(p, p.getOffhandItem(), OX, Y1, partial);
		}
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

	record TargetView(String name, float hp, float max, int armor, TargetTracker.Rank rank, float dist, List<MobEffectInstance> debuffs, String sub) {
		static TargetView of(LivingEntity t, Player p) {
			List<MobEffectInstance> d = new ArrayList<>();
			for (MobEffectInstance e : t.getActiveEffects()) if (e.showIcon() && isDebuff(e)) d.add(e);
			return new TargetView(t.getDisplayName().getString(), Math.max(0, t.getHealth()), Math.max(1, t.getMaxHealth()),
					t.getArmorValue(), TargetTracker.rank(t), t.distanceTo(p), d, null);
		}

		static TargetView preview() {
			return new TargetView("Target", 11, 20, 2, TargetTracker.Rank.HOSTILE, 6.2f, List.of(), null);
		}

		/** Boot self-test card shown when there is no real target. */
		static TargetView selfTest() {
			return new TargetView("Self-Test", 20, 20, 10, TargetTracker.Rank.HOSTILE, 0, List.of(), "STANDBY  ·  NO TARGET");
		}
	}

	private static void drawTarget(TargetView t) {
		float x = 12, w = 270;
		int nrows = t.armor > 0 ? 1 : 0;
		float ch = 34 + 6 + PITCH * nrows + 23;
		float y = (157 - ch) / 2f + 34;
		int hcol = t.rank.color;
		strip(0, 294, 0, 157, hcol, hcol == CY ? MG : CY, 0, 5, GLASS_A);   // flipped: accent on top, cyan below
		if (Draw.hideContent) return;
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
		String dist = distance(t.dist);
		int subcol = t.rank == TargetTracker.Rank.HOSTILE ? rgb(200, 150, 180) : mix(hcol, 0xFFFFFF, 0.2f);
		textMid(t.sub != null ? t.sub : t.rank.label + "  ·  " + dist, AUDIO, 12, x + w, cy - 6, subcol, RIGHT, true);

		float ax = x + w - 26;
		for (MobEffectInstance e : t.debuffs) { aura(ax, -50, e, 26); ax -= 38; }
	}

	private HudRenderer() {}
}
