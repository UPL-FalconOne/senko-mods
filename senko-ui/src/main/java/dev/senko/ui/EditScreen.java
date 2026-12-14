package dev.senko.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static dev.senko.ui.Draw.*;

/**
 * Drag to move, scroll to resize (50-200%), right-click resets. Every option is listed under the title as a clickable
 * chip: grid, grid size, snap, hotbar animation, the durability settings and the boot animation settings. Saved to config/senkoui.json on close.
 */
public class EditScreen extends Screen {
	private static final int GLFW_KEY_G = 71, GLFW_KEY_S = 83;
	private static final float MARGIN = Layout.BOTTOM_MARGIN;

	private record Opt(Supplier<String> label, Runnable click) {}

	/** Option rows under the title: layout tools, then HUD settings. */
	private static final Opt[][] ROWS = {
			{
					new Opt(() -> "GRID: " + (Config.get().editGrid ? "ON" : "OFF") + "  [G]", () -> Config.get().editGrid ^= true),
					new Opt(() -> "GRID SIZE: " + Config.get().gridSize, () -> { Config c = Config.get(); c.gridSize = c.gridSize == 10 ? 20 : c.gridSize == 20 ? 40 : 10; }),
					new Opt(() -> "SNAP TO GRID: " + (Config.get().editSnap ? "ON" : "OFF") + "  [S]", () -> Config.get().editSnap ^= true),
			},
			{
					new Opt(() -> "HOTBAR ANIMATION: " + Config.get().hotbarAnimation.name(), () -> {
						Config c = Config.get();
						c.hotbarAnimation = HotbarAnim.Style.values()[(c.hotbarAnimation.ordinal() + 1) % HotbarAnim.Style.values().length];
					}),
					new Opt(() -> "DURABILITY AUTO-HIDE: " + switch (Config.get().durabilityAutoHide) {
						case ALWAYS -> "ALWAYS"; case WHEN_DAMAGED -> "WHEN DAMAGED"; case ONLY_LOW -> "ONLY LOW"; }, () -> {
						Config c = Config.get();
						c.durabilityAutoHide = Durability.HideMode.values()[(c.durabilityAutoHide.ordinal() + 1) % Durability.HideMode.values().length];
					}),
					new Opt(() -> "DURABILITY VALUE: " + (Config.get().durabilityValue == Durability.ValueMode.EXACT ? "EXACT" : "PERCENT"), () -> {
						Config c = Config.get();
						c.durabilityValue = c.durabilityValue == Durability.ValueMode.PERCENT ? Durability.ValueMode.EXACT : Durability.ValueMode.PERCENT;
					}),
			},
			{
					new Opt(() -> "BOOT ANIMATION: " + Config.get().bootAnimation.name(), () -> {
						Config c = Config.get();
						c.bootAnimation = Boot.Mode.values()[(c.bootAnimation.ordinal() + 1) % Boot.Mode.values().length];
					}),
					new Opt(() -> "BOOT REPLAY: " + (Config.get().bootReplay ? "JOIN + RESPAWN" : "ON JOIN"), () -> Config.get().bootReplay ^= true),
					new Opt(() -> "SKIP WITH ANY KEY: " + (Config.get().bootSkipAnyKey ? "ON" : "OFF"), () -> Config.get().bootSkipAnyKey ^= true),
					new Opt(() -> "RETRO BEEPS: " + (Config.get().bootBeeps ? "ON" : "OFF"), () -> Config.get().bootBeeps ^= true),
					new Opt(() -> "TEST BOOT", () -> {
						var mc = net.minecraft.client.Minecraft.getInstance();
						if (mc.gui.screen() != null) mc.gui.screen().onClose();
						Boot.start(Config.get().bootAnimation == Boot.Mode.OFF ? Boot.Mode.FULL : Config.get().bootAnimation);
					}),
			},
	};

	private Layout.El dragging;
	/** Unsnapped offset of the frame being dragged, so snapping never accumulates rounding. */
	private float rawDx, rawDy;
	/** Chip hit boxes (design px x0, y0, x1, y1) with their options, refreshed every frame. */
	private final List<Object[]> chips = new ArrayList<>();

	public EditScreen() { super(Component.translatable("screen.senkoui.edit")); }

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
		QuadBatch.fill(g, 0, 0, g.guiWidth(), g.guiHeight(), 0xA0050812);
		QuadBatch.flush();
	}

	private Layout.El at(double mx, double my) {
		float W = width * 3f, H = height * 3f, x = (float) mx * 3f, y = (float) my * 3f;
		for (Layout.El e : new Layout.El[]{Layout.El.LOOK_AT, Layout.El.INFO, Layout.El.DAY, Layout.El.ITEM_NAME, Layout.El.LOCATOR, Layout.El.TARGET, Layout.El.PLAYER, Layout.El.DURABILITY, Layout.El.HOTBAR, Layout.El.MINIMAP, Layout.El.CHAT}) {
			if (e == Layout.El.MINIMAP && !MinimapFrame.seen()) continue;
			float[] b = Layout.bounds(e, W, H);
			if (x >= b[0] && x <= b[2] && y >= b[1] && y <= b[3]) return e;
		}
		return null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		super.extractRenderState(g, mx, my, pt);
		try {
			drawEdit(g, mx, my);
		} finally {
			QuadBatch.flush();
		}
	}

	private void drawEdit(GuiGraphicsExtractor g, int mx, int my) {
		float W = width * 3f, H = height * 3f;
		Matrix3x2fStack pose = g.pose();
		if (Config.get().editGrid) {
			Draw.g = g;
			Draw.alpha = 1f;
			pose.pushMatrix();
			pose.scale(1f / 3f);
			grid(W, H);
			pose.popMatrix();
		}
		HudRenderer.drawAll(g, true);
		Draw.g = g;
		Draw.alpha = 1f;
		pose.pushMatrix();
		pose.scale(1f / 3f);

		// title, how-to line, then the option list
		float ty = H * 0.22f;
		text(SenkoUi.SYS, AUDIO, 13, W / 2f, ty - 40, rgb(138, 163, 174), CENTER, true);
		glowText("EDIT MODE", ZEN, 44, W / 2f, ty, CY, CENTER);
		text("drag to move  ·  scroll to resize  ·  right-click to reset  ·  hold shift to skip snapping  ·  press your edit key to save and exit",
				AUDIO, 13, W / 2f, ty + 40, rgb(235, 240, 250), CENTER, true);
		chips.clear();
		float rowY = ty + 58;
		for (Opt[] row : ROWS) {
			float gap = 10, total = -gap;
			for (Opt o : row) total += chipW(o.label().get()) + gap;
			float x = W / 2f - total / 2f;
			for (Opt o : row) {
				String s = o.label().get();
				chips.add(new Object[]{chip(s, x, rowY, mx, my), o});
				x += chipW(s) + gap;
			}
			rowY += 26;
		}

		Layout.El hover = dragging != null ? dragging : at(mx, my);
		for (Layout.El e : Layout.El.values()) {
			if (e == Layout.El.MINIMAP && !MinimapFrame.seen()) continue;    // only with Xaero's minimap on screen
			float[] b = Layout.bounds(e, W, H);
			int col = e == Layout.El.PLAYER ? CY : e == Layout.El.TARGET ? MG : e == Layout.El.DURABILITY ? AM
					: e == Layout.El.LOCATOR ? AIR : e == Layout.El.ITEM_NAME ? rgb(230, 204, 128)
					: e == Layout.El.DAY ? DayCounter.SUN : e == Layout.El.INFO ? AIR : e == Layout.El.LOOK_AT ? LookAt.GREEN : e == Layout.El.CHAT ? MG : e == Layout.El.MINIMAP ? CY : rgb(225, 232, 245);
			int a = e == hover ? 255 : 190;
			dashed(b[0], b[1], b[2], b[3], argb(col, a));
			float hs = 9;
			for (float[] c : new float[][]{{b[0], b[1]}, {b[2], b[1]}, {b[0], b[3]}, {b[2], b[3]}})
				rect(c[0] - hs / 2, c[1] - hs / 2, c[0] + hs / 2, c[1] + hs / 2, argb(col, 255));
			String label = e == Layout.El.CHAT ? "CHAT  ·  " + ChatHud.width() + " x " + ChatHud.heightFocused() + "  ·  scroll: width, ctrl+scroll: height"
					: e == Layout.El.MINIMAP ? "MINIMAP FRAME  ·  drag: nudge  ·  scroll: inset " + fmt(Config.get().minimapInset)
					: e.label + "  ·  " + Math.round(Config.get().pos(e).scale * 100) + "%";
			if (e == Layout.El.INFO)                                        // top-center: label off to its right (LOOK-AT hangs under it)
				text(label, AUDIO, 12, b[2] + 14, (b[1] + b[3]) / 2f + 4, col, LEFT, true);
			else if (e == Layout.El.LOOK_AT)
				text(label, AUDIO, 12, (b[0] + b[2]) / 2f, b[3] + 18, col, CENTER, true);
			else if (e == Layout.El.LOCATOR || e == Layout.El.ITEM_NAME)        // stacked above the hotbar: label off to the right
				text(label, AUDIO, 12, b[2] + 14, (b[1] + b[3]) / 2f + 4, col, LEFT, true);
			else if (e == Layout.El.HOTBAR) text(label, AUDIO, 12, b[0] + 6, b[1] + 16, col, LEFT, true); // inside, the locator sits just above
			else if (e == Layout.El.DURABILITY || e == Layout.El.DAY || e == Layout.El.CHAT || e == Layout.El.MINIMAP) text(label, AUDIO, 12, b[0] + 6, b[1] - 8, col, LEFT, true);
			else text(label, AUDIO, 12, b[0] + 6, b[1] - 110, col, LEFT, true);
		}
		pose.popMatrix();
	}

	// ------------------------------------------------------------------ grid & snapping

	/** Grid lines run out from the screen center, so centered frames sit on a line; the screen-margin lines are added too. */
	private static float[] lines(float size, float extent) {
		int n = (int) Math.ceil(extent / 2f / size);
		float[] out = new float[2 * n + 3];
		int i = 0;
		for (int k = -n; k <= n; k++) out[i++] = extent / 2f + k * size;
		out[i++] = MARGIN;
		out[i] = extent - MARGIN;
		return out;
	}

	/**
	 * Grid lines, each exactly one screen pixel wide on whole pixels (drawn straight in physical px: a zero-width
	 * design-px rect would be dropped). Faint white every step, every 4th brighter, cyan center lines, amber margins.
	 */
	private static void grid(float W, float H) {
		float s = Config.get().gridSize;
		int minor = argb(0xFFFFFF, 36), major = argb(0xFFFFFF, 77), center = argb(CY, 115), margin = argb(AM, 140);
		int G = Math.max(1, net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
		int PW = Math.round(W / 3f * G), PH = Math.round(H / 3f * G);
		Matrix3x2fStack p = pose();
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		for (int pass = 0; pass < 2; pass++) {
			float ext = pass == 0 ? W : H;
			int n = (int) Math.ceil(ext / 2f / s);
			for (int k = -n; k <= n; k++) {
				float v = ext / 2f + k * s;
				if (v < 0 || v > ext) continue;
				int px = Math.round(v / 3f * G), col = k == 0 ? center : Math.floorMod(k, 4) == 0 ? major : minor;
				if (pass == 0) QuadBatch.fill(g, px, 0, px + 1, PH, col); else QuadBatch.fill(g, 0, px, PW, px + 1, col);
			}
		}
		// the hotbar's screen margin, as dashed guides on all four sides
		int mx0 = Math.round(MARGIN / 3f * G), mx1 = Math.round((W - MARGIN) / 3f * G), my1 = Math.round((H - MARGIN) / 3f * G);
		int dash = Math.max(2, 2 * G), step = 2 * dash;
		for (int y = 0; y < PH; y += step) { QuadBatch.fill(g, mx0, y, mx0 + 1, y + dash, margin); QuadBatch.fill(g, mx1, y, mx1 + 1, y + dash, margin); }
		for (int x = 0; x < PW; x += step) { QuadBatch.fill(g, x, mx0, x + dash, mx0 + 1, margin); QuadBatch.fill(g, x, my1, x + dash, my1 + 1, margin); }
		p.popMatrix();
	}

	/** Offset that moves the closest of (start, middle, end) onto the closest line. */
	private static float snapShift(float a, float b, float[] lines) {
		float best = Float.MAX_VALUE;
		for (float edge : new float[]{a, (a + b) / 2f, b})
			for (float l : lines) if (Math.abs(l - edge) < Math.abs(best)) best = l - edge;
		return best == Float.MAX_VALUE ? 0 : best;
	}

	// ------------------------------------------------------------------ chips

	private static float chipW(String s) { return textWidth(s, AUDIO, 12) + 14; }

	private static float[] chip(String s, float x, float y, int mx, int my) {
		float w = chipW(s), h = 18;
		boolean hov = mx * 3f >= x && mx * 3f <= x + w && my * 3f >= y && my * 3f <= y + h;
		rect(x, y, x + w, y + h, argb(AM, hov ? 80 : 45));
		outline(x, y, x + w, y + h, 1, argb(AM, hov ? 255 : 190));
		textMid(s, AUDIO, 12, x + 7, y + h / 2f, rgb(255, 235, 205), LEFT, true);
		return new float[]{x, y, x + w, y + h};
	}

	private static void dashed(float x0, float y0, float x1, float y1, int argb) {
		float dash = 9, gap = 6, t = 2;
		for (float x = x0; x < x1; x += dash + gap) {
			rect(x, y0, Math.min(x + dash, x1), y0 + t, argb);
			rect(x, y1 - t, Math.min(x + dash, x1), y1, argb);
		}
		for (float y = y0; y < y1; y += dash + gap) {
			rect(x0, y, x0 + t, Math.min(y + dash, y1), argb);
			rect(x1 - t, y, x1, Math.min(y + dash, y1), argb);
		}
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent ev, boolean doubleClick) {
		if (ev.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			float x = (float) ev.x() * 3f, y = (float) ev.y() * 3f;
			for (Object[] c : chips) {
				float[] r = (float[]) c[0];
				if (x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3]) { ((Opt) c[1]).click().run(); return true; }
			}
		}
		Layout.El e = at(ev.x(), ev.y());
		if (e == null) return super.mouseClicked(ev, doubleClick);
		if (ev.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			dragging = e;
			Config.Pos p = Config.get().pos(e);
			if (e == Layout.El.LOOK_AT && !Config.get().lookAtFree) {     // undock: keep it where it is, now relative to the screen
				float W = width * 3f, H = height * 3f;
				float[] a = Layout.anchor(e, W, H);
				Config.get().lookAtFree = true;
				p.dx = a[0] - W / 2f;
				p.dy = a[1];
			}
			rawDx = p.dx;
			rawDy = p.dy;
		} else if (ev.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			Config.reset(Config.get().pos(e));
			if (e == Layout.El.LOOK_AT) Config.get().lookAtFree = false;   // back under the INFO strip
			if (e == Layout.El.CHAT) { Config.get().chatW = 0; Config.get().chatH = 0; rescaleChat(); }
			if (e == Layout.El.MINIMAP) Config.get().minimapInset = 0;
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(ev, dx, dy);
		Config.Pos p = Config.get().pos(dragging);
		rawDx += (float) dx * 3f;
		rawDy += (float) dy * 3f;
		p.dx = rawDx;
		p.dy = rawDy;
		if (Config.get().editSnap && !ev.hasShiftDown() && dragging != Layout.El.MINIMAP) {
			float W = width * 3f, H = height * 3f, s = Config.get().gridSize;
			float[] b = Layout.bounds(dragging, W, H);
			p.dx += snapShift(b[0], b[2], lines(s, W));
			p.dy += snapShift(b[1], b[3], lines(s, H));
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent ev) {
		dragging = null;
		return super.mouseReleased(ev);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		Layout.El e = at(mx, my);
		if (e == null || sy == 0) return false;
		if (e == Layout.El.MINIMAP) {                                    // the minimap frame insets / outsets by 1 design px
			Config c = Config.get();
			c.minimapInset = Math.max(-30, Math.min(30, c.minimapInset + (sy > 0 ? 1 : -1)));
			return true;
		}
		if (e == Layout.El.CHAT) {                                       // the chat resizes instead of scaling
			Config c = Config.get();
			if (net.minecraft.client.Minecraft.getInstance().hasControlDown()) c.chatH = Math.max(36, Math.min(360, ChatHud.heightFocused() + (sy > 0 ? 9 : -9)));
			else c.chatW = Math.max(80, Math.min(480, ChatHud.width() + (sy > 0 ? 10 : -10)));
			rescaleChat();
			return true;
		}
		Config.Pos p = Config.get().pos(e);
		p.scale = Math.round(Math.max(0.5f, Math.min(2f, p.scale + (sy > 0 ? 0.05f : -0.05f))) * 20f) / 20f;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent ev) {
		if (KeyMappingHelper.isActiveAndMatches(SenkoUi.editKey, ev)) { onClose(); return true; }
		if (ev.key() == GLFW_KEY_G) { Config.get().editGrid ^= true; return true; }
		if (ev.key() == GLFW_KEY_S) { Config.get().editSnap ^= true; return true; }
		return super.keyPressed(ev);
	}

	private static String fmt(float v) { return (v > 0 ? "+" : "") + Math.round(v); }

	private static void rescaleChat() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.gui != null && mc.gui.hud != null) mc.gui.hud.getChat().rescaleChat();
	}

	@Override
	public void onClose() {
		Config.save();
		super.onClose();
	}
}
