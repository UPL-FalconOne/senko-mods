package dev.senko.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.WaypointStyle;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;

import java.util.ArrayList;
import java.util.List;

import static dev.senko.hud.Draw.*;

/** Reskin of the vanilla locator bar: same waypoint data, angles and pitch arrows, drawn as a glass strip. */
public final class Locator {
	static final float W = 635, H = 26, PAD = 12, SPAN = W - 2 * PAD;   // as wide as the hotbar strip
	static final float MID = 15;                                          // pip center line (below the 2px top line)
	static final int TICK = rgb(44, 52, 76), TICK_MAJOR = rgb(70, 82, 112);

	/** One pip: yaw in degrees (vanilla: visible within +-60), 0..1 distance (0 = near), color, pitch (-1 down, 0, 1 up). */
	record Pip(double yaw, float far, int rgb, int pitch) {}

	/** Vanilla shows the locator only when its contextual bar is the locator. */
	public static boolean active() {
		return "LOCATOR".equals(SenkoHud.infoBarState());
	}

	static List<Pip> pips(Minecraft mc) {
		List<Pip> out = new ArrayList<>();
		Entity cam = mc.getCameraEntity();
		if (cam == null || mc.player == null) return out;
		Level level = cam.level();
		DeltaTracker d = mc.getDeltaTracker();
		var trm = level.tickRateManager();
		PartialTickSupplier pts = e -> d.getGameTimeDeltaPartialTick(!trm.isEntityFrozen(e));
		mc.player.connection.getWaypointManager().forEachWaypoint(cam, wp -> {
			if (wp.id().left().map(u -> u.equals(cam.getUUID())).orElse(false)) return;
			double yaw = wp.yawAngleToCamera(level, mc.gameRenderer.mainCamera(), pts);
			Waypoint.Icon icon = wp.icon();
			WaypointStyle style = mc.gui.hud.getWaypointStyles().get(icon.style);
			float dist = Mth.sqrt((float) wp.distanceSquared(cam));
			float far = Mth.clamp((dist - style.nearDistance()) / (float) Math.max(1, style.farDistance() - style.nearDistance()), 0f, 1f);
			int col = icon.color.orElseGet(() -> wp.id().map(
					u -> ARGB.setBrightness(ARGB.color(255, u.hashCode()), 0.9f),
					s -> ARGB.setBrightness(ARGB.color(255, s.hashCode()), 0.9f)));
			TrackedWaypoint.PitchDirection pd = wp.pitchDirectionToCamera(level, mc.gameRenderer, pts);
			int pitch = pd == TrackedWaypoint.PitchDirection.UP ? 1 : pd == TrackedWaypoint.PitchDirection.DOWN ? -1 : 0;
			out.add(new Pip(yaw, far, col & 0xFFFFFF, pitch));
		});
		return out;
	}

	static List<Pip> samples() {
		return List.of(new Pip(-24, 0.1f, rgb(255, 128, 0), 0), new Pip(14, 0.6f, rgb(110, 205, 60), 1), new Pip(80, 0.3f, rgb(163, 53, 238), 0));
	}

	static void draw(Minecraft mc, boolean preview) {
		strip(0, W, 0, H, CY, 0);
		float cx = W / 2f;
		// ticks: every 1/16 of the span, every 4th taller and lighter
		for (int i = 0; i <= 16; i++) {
			float x = PAD + SPAN * i / 16f;
			boolean major = i % 4 == 0;
			float th = major ? 8 : 4;
			rect(x - 1, MID - th / 2f, x + 1, MID + th / 2f, argb(major ? TICK_MAJOR : TICK, 255));
		}
		// facing notch: small downward triangle under the top line, with a soft glow
		tri(cx, 3, 7, 1, argb(CY, 45));
		tri(cx, 2, 6, 1, argb(CY, 70));
		tri(cx, 2, 5, 1, argb(CY, 255));

		List<Pip> pips = pips(mc);
		if (preview && pips.isEmpty()) pips = samples();
		// far ones first so near ones sit on top
		pips = new ArrayList<>(pips);
		pips.sort((a, b) -> Float.compare(b.far, a.far));
		for (Pip p : pips) pip(p, cx);
	}

	private static void pip(Pip p, float cx) {
		int r = Math.round(Mth.lerp(p.far, 6f, 3f));
		float bright = Mth.lerp(p.far, 1f, 0.55f);
		int col = mix(0, p.rgb, bright);
		int line = mix(col, 0xFFFFFF, 0.45f);
		double half = SPAN / 2f - 8;
		if (Math.abs(p.yaw) > 60) {
			// out of view: clamped to the edge as a half-arrow pointing the way to turn
			boolean right = p.yaw > 0;
			float x = right ? W - PAD - 2 : PAD + 2;
			for (int k = 3; k >= 1; k--) side(x, MID, r + k, right, argb(col, 22));
			side(x + (right ? 1 : -1), MID + 1, r, right, argb(DARK, 160));
			side(x, MID, r, right, argb(line, 255));
			side(x + (right ? -1 : 1), MID, r - 1, right, argb(col, 255));
			return;
		}
		float x = cx + (float) (p.yaw / 60.0 * half);
		for (int k = 3; k >= 1; k--) diamond(x, MID, r + k, argb(col, (int) ((18 + 14 * (3 - k)) * bright)));
		diamond(x + 1, MID + 1, r, argb(DARK, 170));       // drop shadow
		diamond(x, MID, r, argb(line, 255));                // lighter outline
		diamond(x, MID, r - 1, argb(col, 255));
		if (p.pitch > 0) tri(x, MID - r - 6, 4, -1, argb(0xFFFFFF, 235));
		else if (p.pitch < 0) tri(x, MID + r + 2, 4, 1, argb(0xFFFFFF, 235));
	}

	/** Diamond of radius r centered at (x, y), row by row on whole pixels. */
	private static void diamond(float x, float y, int r, int argb) {
		if (r < 0) return;
		x = Math.round(x); y = Math.round(y);
		for (int dy = -r; dy <= r; dy++) {
			int hw = r - Math.abs(dy);
			rect(x - hw, y + dy, x + hw + 1, y + dy + 1, argb);
		}
	}

	/** Triangle with a horizontal edge at y (rows = height). dir 1 = points down, -1 = points up (y is then the tip row). */
	private static void tri(float x, float y, int rows, int dir, int argb) {
		x = Math.round(x); y = Math.round(y);
		for (int i = 0; i < rows; i++) {
			int hw = dir > 0 ? rows - 1 - i : i;
			rect(x - hw, y + i, x + hw + 1, y + i + 1, argb);
		}
	}

	/** Half-arrow: triangle with its tip at x pointing left or right, height 2r+1. */
	private static void side(float x, float y, int r, boolean right, int argb) {
		if (r < 0) return;
		x = Math.round(x); y = Math.round(y);
		for (int dy = -r; dy <= r; dy++) {
			int a = Math.abs(dy);
			if (right) rect(x - r, y + dy, x - a + 1, y + dy + 1, argb);   // tip at x, base r to the left
			else rect(x + a, y + dy, x + r + 1, y + dy + 1, argb);         // tip at x, base r to the right
		}
	}

	private Locator() {}
}
