package dev.senko.hud;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import static dev.senko.hud.Draw.*;

/** Drag to move, scroll to resize (50-200%), right-click resets. Saved to config/senkohud.json on close. */
public class EditScreen extends Screen {
	private Layout.El dragging;

	public EditScreen() { super(Component.translatable("screen.senkohud.edit")); }

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xA0050812);
	}

	private Layout.El at(double mx, double my) {
		float W = width * 3f, H = height * 3f, x = (float) mx * 3f, y = (float) my * 3f;
		for (Layout.El e : new Layout.El[]{Layout.El.TARGET, Layout.El.PLAYER, Layout.El.HOTBAR}) {
			float[] b = Layout.bounds(e, W, H);
			if (x >= b[0] && x <= b[2] && y >= b[1] && y <= b[3]) return e;
		}
		return null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		super.extractRenderState(g, mx, my, pt);
		HudRenderer.drawAll(g, true);
		Draw.g = g;
		Draw.alpha = 1f;
		float W = width * 3f, H = height * 3f;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(1f / 3f);
		glowText("EDIT MODE", ZEN, 44, W / 2f, H * 0.22f, CY, CENTER);
		text("press your edit key again to save and exit  ·  right-click a frame to reset it", AUDIO, 15, W / 2f, H * 0.22f + 44, rgb(235, 240, 250), CENTER, true);
		Layout.El hover = dragging != null ? dragging : at(mx, my);
		for (Layout.El e : Layout.El.values()) {
			float[] b = Layout.bounds(e, W, H);
			int col = e == Layout.El.PLAYER ? CY : e == Layout.El.TARGET ? MG : rgb(225, 232, 245);
			int a = e == hover ? 255 : 190;
			dashed(b[0], b[1], b[2], b[3], argb(col, a));
			float hs = 9;
			for (float[] c : new float[][]{{b[0], b[1]}, {b[2], b[1]}, {b[0], b[3]}, {b[2], b[3]}})
				rect(c[0] - hs / 2, c[1] - hs / 2, c[0] + hs / 2, c[1] + hs / 2, argb(col, 255));
			int pct = Math.round(Config.get().pos(e).scale * 100);
			String label = e.label + "  ·  drag to move  ·  scroll to resize  ·  " + pct + "%";
			float ly = e == Layout.El.HOTBAR ? b[1] - 8 : b[1] - 8 - (e == Layout.El.PLAYER ? 0 : 0);
			if (e == Layout.El.HOTBAR) text(label, AUDIO, 12, b[0] + 6, ly, col, LEFT, true);
			else text(label, AUDIO, 12, b[0] + 6, b[1] - 110, col, LEFT, true);
		}
		pose.popMatrix();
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

	@Override
	public boolean mouseClicked(MouseButtonEvent ev, boolean doubleClick) {
		Layout.El e = at(ev.x(), ev.y());
		if (e == null) return super.mouseClicked(ev, doubleClick);
		if (ev.button() == 0) dragging = e;
		else if (ev.button() == 1) Config.reset(Config.get().pos(e));
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent ev, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(ev, dx, dy);
		Config.Pos p = Config.get().pos(dragging);
		p.dx += (float) dx * 3f;
		p.dy += (float) dy * 3f;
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
		Config.Pos p = Config.get().pos(e);
		p.scale = Math.round(Math.max(0.5f, Math.min(2f, p.scale + (sy > 0 ? 0.05f : -0.05f))) * 20f) / 20f;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent ev) {
		if (KeyMappingHelper.isActiveAndMatches(SenkoHud.editKey, ev)) { onClose(); return true; }
		return super.keyPressed(ev);
	}

	@Override
	public void onClose() {
		Config.save();
		super.onClose();
	}
}
