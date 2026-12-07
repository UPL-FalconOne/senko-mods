package dev.senko.hud;

/**
 * Layout in "design pixels": 1 design px = 1 screen pixel at GUI scale 3 (1080p reference),
 * so everything scales with the GUI scale. Each element is anchored at the bottom-center of its glass strip.
 */
public final class Layout {
	public enum El {
		PLAYER(294, 157, "PLAYER"), HOTBAR(635, 157, "HOTBAR"), TARGET(294, 157, "TARGET");
		public final float w, h; public final String label;
		El(float w, float h, String label) { this.w = w; this.h = h; this.label = label; }
	}

	public static final float BOTTOM_MARGIN = 14;

	/** Default anchor (bottom-center) for the element on a canvas of size W x H design px. */
	public static float[] defaultAnchor(El e, float W, float H) {
		float bottom = H - BOTTOM_MARGIN;
		float hotbarLeft = W / 2f - 348f;          // x0 - (sw+gap) - PAD, x0 = (W-546)/2
		float hotbarRight = hotbarLeft + 635f;
		return switch (e) {
			case PLAYER -> new float[]{hotbarLeft - 147f, bottom};
			case HOTBAR -> new float[]{hotbarLeft + 317.5f, bottom};
			case TARGET -> new float[]{hotbarRight + 147f, bottom};
		};
	}

	public static float[] anchor(El e, float W, float H) {
		float[] a = defaultAnchor(e, W, H);
		Config.Pos p = Config.get().pos(e);
		return new float[]{a[0] + p.dx, a[1] + p.dy};
	}

	/** Screen-space (design px) bounds: x0, y0, x1, y1. */
	public static float[] bounds(El e, float W, float H) {
		float[] a = anchor(e, W, H);
		float s = Config.get().pos(e).scale;
		return new float[]{a[0] - e.w * s / 2f, a[1] - e.h * s, a[0] + e.w * s / 2f, a[1]};
	}

	/** Map a point in the element's local coordinates to design px. */
	public static float[] toScreen(El e, float W, float H, float lx, float ly) {
		float[] a = anchor(e, W, H);
		float s = Config.get().pos(e).scale;
		return new float[]{a[0] + s * (lx - e.w / 2f), a[1] + s * (ly - e.h)};
	}

	private Layout() {}
}
