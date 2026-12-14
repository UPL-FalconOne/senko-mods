package dev.senko.ui;

import dev.senko.ui.mixin.GameModeAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;
import java.util.Map;

import static dev.senko.ui.Draw.*;

/**
 * LOOK-AT tab (Jade replacement): a slim see-through tab hanging off the bottom of the INFO strip, one line on a shared
 * centerline: block icon, name, mod name, crop growth, and the needed tool with a check / cross for the held item.
 * A cyan line along the bottom edge fills with the break progress while mining.
 */
public final class LookAt {
	static final float H = 28, PAD = 10, ROW_CY = 14;
	static final int GREEN = rgb(120, 230, 150), RED = rgb(255, 50, 60), BG_A = 89;   // ~35%
	static final long FADE_MS = 150;

	static final String[] CHECK = {"......X", ".....X.", "X...X..", ".X.X...", "..X...."};
	static final String[] CROSS = {"X...X", ".X.X.", "..X..", ".X.X.", "X...X"};

	/** What the tab shows. tool / ok are null when no tool hint applies; extra is the crop growth text or null. */
	record View(ItemStack icon, String name, String mod, String extra, ItemStack tool, Boolean ok, float progress) {}

	private static View last;
	private static long lostAt = -1;
	private static final Map<String, String> MOD_NAMES = new HashMap<>();

	static long now() { return System.nanoTime() / 1_000_000L; }

	// ------------------------------------------------------------------ what's under the crosshair

	// current() runs a few times per frame (draw, boss bar shift). Looking at the same block, with the same held item and
	// the same break progress, gives the same tab, so that result is reused. Blocks with block entities (heads,
	// banners, signs...) are always looked up fresh, since their data can change the icon.
	private static View cView;
	private static Object cLevel, cState, cHand, cHandItem, cLang;
	private static long cPos;
	private static float cProg;

	static View current(Minecraft mc) {
		HitResult hr = mc.hitResult;
		Player p = mc.player;
		if (hr == null || p == null || mc.level == null) return null;
		if (!(hr instanceof BlockHitResult bh) || hr.getType() != HitResult.Type.BLOCK) return compute(mc);
		BlockPos pos = bh.getBlockPos();
		BlockState st = mc.level.getBlockState(pos);
		if (st.isAir() || st.hasBlockEntity()) return compute(mc);
		ItemStack hand = p.getMainHandItem();
		float prog = 0;
		if (mc.gameMode != null && mc.gameMode.isDestroying()) {
			GameModeAccessor gm = (GameModeAccessor) mc.gameMode;
			if (pos.equals(gm.senkoui$getDestroyBlockPos())) prog = Math.max(0, Math.min(1, gm.senkoui$getDestroyProgress()));
		}
		Object lang = net.minecraft.locale.Language.getInstance();
		if (cView != null && cLevel == mc.level && cPos == pos.asLong() && cState == st && cHand == hand && cHandItem == hand.getItem()
				&& cProg == prog && cLang == lang) return cView;
		View v = compute(mc);
		cView = v; cLevel = mc.level; cPos = pos.asLong(); cState = st; cHand = hand; cHandItem = hand.getItem(); cProg = prog; cLang = lang;
		return v;
	}

	private static View compute(Minecraft mc) {
		HitResult hr = mc.hitResult;
		Player p = mc.player;
		if (hr == null || p == null || mc.level == null) return null;
		if (hr instanceof BlockHitResult bh && hr.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = bh.getBlockPos();
			BlockState st = mc.level.getBlockState(pos);
			if (st.isAir()) return null;
			Block b = st.getBlock();
			ItemStack icon;
			try { icon = st.getCloneItemStack(mc.level, pos, false); } catch (Throwable t) { icon = ItemStack.EMPTY; }
			if (icon.isEmpty() && b.asItem() != Items.AIR) icon = new ItemStack(b.asItem());
			String id = st.typeHolder().getRegisteredName();
			String ns = id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft";
			ItemStack tool = null;
			Boolean ok = null;
			float speed = st.getDestroySpeed(mc.level, pos);
			if (speed > 0 && st.requiresCorrectToolForDrops()) {        // only blocks that drop nothing without the right tool
				Item t = toolFor(st);
				if (t != null) {
					tool = new ItemStack(t);
					ok = p.getMainHandItem().isCorrectToolForDrops(st);
				}
			}
			float prog = 0;
			if (mc.gameMode != null && mc.gameMode.isDestroying()) {
				GameModeAccessor gm = (GameModeAccessor) mc.gameMode;
				if (pos.equals(gm.senkoui$getDestroyBlockPos())) prog = Math.max(0, Math.min(1, gm.senkoui$getDestroyProgress()));
			}
			return new View(icon, b.getName().getString(), modName(ns), growth(st), tool, ok, prog);
		}
		if (hr instanceof EntityHitResult eh && hr.getType() == HitResult.Type.ENTITY) {
			Entity e = eh.getEntity();
			if (e instanceof ItemFrame f && !f.getItem().isEmpty())
				return new View(f.getItem(), f.getItem().getHoverName().getString(), null, null, null, null, 0);
			if (e instanceof ItemEntity ie)
				return new View(ie.getItem(), ie.getItem().getHoverName().getString(), null, null, null, null, 0);
			if (e instanceof ArmorStand as)
				return new View(new ItemStack(Items.ARMOR_STAND), as.getName().getString(), null, null, null, null, 0);
		}
		return null;   // other entities: the TARGET frame covers them
	}

	static View preview() {
		return new View(new ItemStack(Items.STONE), "Stone", "Minecraft", null, new ItemStack(Items.WOODEN_PICKAXE), true, 0);
	}

	/** The generic vanilla tool for the block, in the tier it needs (wooden when any tier works). */
	static Item toolFor(BlockState st) {
		int tier = st.is(BlockTags.NEEDS_DIAMOND_TOOL) ? 3 : st.is(BlockTags.NEEDS_IRON_TOOL) ? 2 : st.is(BlockTags.NEEDS_STONE_TOOL) ? 1 : 0;
		if (st.is(BlockTags.MINEABLE_WITH_PICKAXE)) return new Item[]{Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE}[tier];
		if (st.is(BlockTags.MINEABLE_WITH_AXE)) return new Item[]{Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE}[tier];
		if (st.is(BlockTags.MINEABLE_WITH_SHOVEL)) return new Item[]{Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL}[tier];
		if (st.is(BlockTags.MINEABLE_WITH_HOE)) return new Item[]{Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, Items.DIAMOND_HOE}[tier];
		if (st.getBlock() == net.minecraft.world.level.block.Blocks.COBWEB) return Items.SHEARS;
		if (st.is(BlockTags.SWORD_EFFICIENT)) return Items.WOODEN_SWORD;
		return null;
	}

	/** "71%" / "Mature" for crops, cocoa, nether wart, berry bushes and stems; null otherwise. */
	static String growth(BlockState st) {
		Block b = st.getBlock();
		if (!(b instanceof CropBlock || b instanceof CocoaBlock || b instanceof NetherWartBlock || b instanceof SweetBerryBushBlock || b instanceof StemBlock)) return null;
		for (Property<?> pr : st.getProperties()) {
			if (pr instanceof IntegerProperty ip && pr.getName().equals("age")) {
				int age = st.getValue(ip), max = 0;
				for (int v : ip.getPossibleValues()) max = Math.max(max, v);
				if (max <= 0) return null;
				return age >= max ? "Mature" : Math.round(age * 100f / max) + "%";
			}
		}
		return null;
	}

	static String modName(String ns) {
		return MOD_NAMES.computeIfAbsent(ns, n -> {
			if (n.equals("minecraft")) return "Minecraft";
			return FabricLoader.getInstance().getModContainer(n).map(c -> c.getMetadata().getName())
					.orElseGet(() -> n.isEmpty() ? n : Character.toUpperCase(n.charAt(0)) + n.substring(1).replace('_', ' '));
		});
	}

	/** The view to draw this frame and its fade (0..1); null when nothing at all. */
	static Object[] state(Minecraft mc, boolean preview) {
		if (preview) return new Object[]{preview(), 1f};
		View v = current(mc);
		long t = now();
		if (v != null) { last = v; lostAt = -1; return new Object[]{v, 1f}; }
		if (last == null) return null;
		if (lostAt < 0) lostAt = t;
		float f = 1 - (t - lostAt) / (float) FADE_MS;
		if (f <= 0) { last = null; return null; }
		return new Object[]{last, f};
	}

	/** True while the tab is on screen (for pushing boss bars down). */
	public static boolean visible() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && (current(mc) != null || (last != null && lostAt >= 0 && now() - lostAt < FADE_MS));
	}

	// ------------------------------------------------------------------ layout (physical px)

	private static int G() { return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale()); }
	static int k(float physPer) { return InfoPanel.k(physPer); }
	static int textH(int k) { return 7 * k + 1; }
	static int iconS(int k) { return textH(k) + 4; }          // a bit taller than the text, same odd/even

	/** Physical widths of each part, in order: icon, name, mod, extra, tool; gaps in between. */
	private static View cwView;
	private static int cwK, cwW;
	private static long cwTick = Long.MIN_VALUE;

	/** contentW, remembered for the same tab and size (re-measured at least once per game tick). */
	static int contentW(View v, int k) {
		if (v == cwView && k == cwK && cwTick == SenkoUi.ticks) return cwW;
		cwW = measure(v, k); cwView = v; cwK = k; cwTick = SenkoUi.ticks;
		return cwW;
	}

	private static int measure(View v, int k) {
		var font = Minecraft.getInstance().font;
		int w = 0;
		if (!v.icon.isEmpty()) w += iconS(k) + 6 * k;
		w += font.width(v.name) * k;
		if (v.mod != null) w += 8 * k + font.width(v.mod) * k;
		if (v.extra != null) w += 8 * k + font.width(v.extra) * k;
		if (v.tool != null) w += 10 * k + iconS(k) + 3 * k + 7 * k;
		return w;
	}

	static View sizing() {
		if (Minecraft.getInstance().gui.screen() instanceof EditScreen) return preview();
		return last != null ? last : preview();
	}

	public static float width() {
		float physPer = Config.get().lookAt.scale / 3f * G();
		float w = PAD * 2 + contentW(sizing(), k(physPer)) / physPer;
		return (float) Math.ceil(w / 8f) * 8f;
	}

	static void draw(Minecraft mc, boolean preview) {
		Object[] s = state(mc, preview);
		if (s == null) return;
		View v = (View) s[0];
		float fade = (Float) s[1];
		float prevA = Draw.alpha;
		Draw.alpha = prevA * fade;
		try {
			float w = width();
			strip(0, w, 0, H, -1, MG, 0, 0, BG_A);                    // very light glass, no top line (shared with INFO), pink bottom
			Matrix3x2fStack ps = pose();
			int G = G();
			float physPer = ps.m00() * G;
			int k = k(physPer);
			org.joml.Vector2f l = ps.transformPosition(0, ROW_CY, new org.joml.Vector2f());
			org.joml.Vector2f r = ps.transformPosition(w, ROW_CY, new org.joml.Vector2f());
			org.joml.Vector2f bl = ps.transformPosition(0, H, new org.joml.Vector2f());
			int x0 = Math.round(l.x * G), x1 = Math.round(r.x * G), bottom = Math.round(bl.y * G);
			int x = x0 + (x1 - x0 - contentW(v, k)) / 2;
			int top = Math.round(l.y * G - textH(k) / 2f);
			int c2 = 2 * top + textH(k);
			int S = iconS(k), iy = (c2 - S) / 2;
			var font = mc.font;
			ps.pushMatrix();
			ps.identity();
			ps.scale(1f / G);
			if (!v.icon.isEmpty()) {
				if (fade > 0.35f) item(v.icon, x, iy, S);           // g.item can't fade
				x += S + 6 * k;
			}
			InfoPanel.text(v.name, x, top, k, rgb(235, 242, 252));
			x += font.width(v.name) * k;
			if (v.mod != null) { x += 8 * k; InfoPanel.text(v.mod, x, top, k, InfoPanel.DIMC); x += font.width(v.mod) * k; }
			if (v.extra != null) { x += 8 * k; InfoPanel.text(v.extra, x, top, k, GREEN); x += font.width(v.extra) * k; }
			if (v.tool != null) {
				x += 10 * k;
				if (fade > 0.35f) item(v.tool, x, iy, S);
				x += S + 3 * k;
				boolean ok = Boolean.TRUE.equals(v.ok);
				String[] m = ok ? CHECK : CROSS;
				int gh = 5 * k + 1, gy = (c2 - gh) / 2;          // same parity as the text: exactly centered
				int gx = x + (7 * k - m[0].length() * k) / 2;
				glyph(m, gx + 1, gy + 1, k, argb(0x000000, 153));
				glyph(m, gx, gy, k, argb(ok ? GREEN : RED, 255));
			}
			// break progress: 2px glowing cyan line along the bottom edge
			if (v.progress > 0) {
				int px = x0 + Math.round((x1 - x0) * v.progress);
				QuadBatch.fill(g, x0, bottom - 4, px, bottom - 2, argb(CY, 50));
				QuadBatch.fill(g, x0, bottom - 2, px, bottom, argb(CY, 255));
			}
			ps.popMatrix();
		} finally {
			Draw.alpha = prevA;
		}
	}

	private static void item(ItemStack st, int x, int y, int S) {
		int G = G();
		Matrix3x2fStack ps = pose();
		ps.pushMatrix();
		ps.translate(x, y);
		ps.scale(S / 16f);
		g.item(st, 0, 0);
		ps.popMatrix();
	}

	private static void glyph(String[] m, int x, int y, int k, int argb) {
		for (int row = 0; row < m.length; row++)
			for (int col = 0; col < m[row].length(); col++)
				if (m[row].charAt(col) == 'X') QuadBatch.fill(g, x + col * k, y + row * k, x + (col + 1) * k, y + (row + 1) * k, argb);
	}

	private LookAt() {}
}
