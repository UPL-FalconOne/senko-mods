package dev.senko.ui;

/**
 * Layout in "design pixels": 1 design px = 1 screen pixel at GUI scale 3 (1080p reference),
 * so everything scales with the GUI scale. Each element is anchored at the bottom-center of its glass strip.
 */
public final class Layout {
	public enum El {
		PLAYER(294, 157, "PLAYER"), HOTBAR(635, 157, "HOTBAR"), TARGET(294, 157, "TARGET"),
		DURABILITY(Durability.BASE_W, Durability.FULL_H, "DURABILITY"),
		LOCATOR(Locator.W, Locator.H, "LOCATOR"), ITEM_NAME(200, ItemName.H, "ITEM NAME"),
		DAY(200, DayCounter.H, "DAY"), INFO(300, InfoPanel.H, "INFO"),
		LOOK_AT(200, LookAt.H, "LOOK-AT"),
		CHAT(960, 540, "CHAT"), MINIMAP(240, 240, "MINIMAP");
		public final float w, h; public final String label;
		/** Profiler section name (F3+1). */
		public final String prof;
		El(float w, float h, String label) { this.w = w; this.h = h; this.label = label; this.prof = name().toLowerCase(java.util.Locale.ROOT); }
	}

	public static final float BOTTOM_MARGIN = 14;

	/** Current width / height of an element (the durability panel widens in exact mode and shrinks in "only low" mode). */
	public static float w(El e) {
		return e == El.DURABILITY ? Durability.width() : e == El.ITEM_NAME ? ItemName.width() : e == El.DAY ? DayCounter.width() : e == El.INFO ? InfoPanel.width() : e == El.LOOK_AT ? LookAt.width() : e == El.CHAT ? ChatHud.panelW() * 3f : e == El.MINIMAP ? MinimapFrame.w() : e.w;
	}

	/** Center x of the hotbar strip (O/H + A/B column, 9 slots and padding): the locator and item name center on it. */
	private static float stripCenter(float W, float H) {
		float[] hb = bounds(El.HOTBAR, W, H);
		return (hb[0] + hb[2]) / 2f;
	}
	public static float h(El e) { return e == El.DURABILITY ? Durability.height() : e == El.CHAT ? ChatHud.panelH() * 3f : e == El.MINIMAP ? MinimapFrame.h() : e.h; }

	/** Gap kept between the bottom-row frames (6 GUI px) and the on-screen margin every element is kept inside (4 GUI px). */
	public static final float GAP = 18, CLAMP = 12;

	private static float sc(El e) { return Config.get().pos(e).scale; }

	/** x0, y0, x1, y1 of a box of element e (current size and scale) whose bottom-center is at (ax, ay). */
	private static float[] box(El e, float ax, float ay) {
		float s = sc(e);
		return new float[]{ax - w(e) * s / 2f, ay - h(e) * s, ax + w(e) * s / 2f, ay};
	}

	/** True when two boxes are closer than gap (or overlap). */
	private static boolean near(float[] a, float[] b, float gap) {
		return a[0] < b[2] + gap && b[0] < a[2] + gap && a[1] < b[3] + gap && b[1] < a[3] + gap;
	}

	/** The day counter in its own bottom-left corner spot plus the user's offset (before any lift), for collision checks. */
	private static float[] dayBase(float W, float H) {
		Config.Pos p = Config.get().day;
		return clampBox(El.DAY, box(El.DAY, BOTTOM_MARGIN + w(El.DAY) * p.scale / 2f + p.dx, H - BOTTOM_MARGIN + p.dy), W, H);
	}

	/**
	 * Default anchor (bottom-center) for the element on a canvas of size W x H design px.
	 * Bottom row: [durability] gap [player] gap [hotbar, centered] gap [target]. On narrow screens the durability panel
	 * lifts above the player frame when it would crowd the day counter, and the day counter lifts above that column
	 * when the player frame itself would.
	 */
	public static float[] defaultAnchor(El e, float W, float H) {
		float bottom = H - BOTTOM_MARGIN;
		// the whole hotbar strip is centered on the screen (not just its 9 slots, which sit 28.5 px right of it)
		float hbHalf = 635f * sc(El.HOTBAR) / 2f;
		float hotbarLeft = W / 2f - hbHalf, hotbarRight = W / 2f + hbHalf;
		return switch (e) {
			case PLAYER -> new float[]{hotbarLeft - GAP - 147f * sc(El.PLAYER), bottom};
			case HOTBAR -> new float[]{W / 2f, bottom};
			case TARGET -> new float[]{hotbarRight + GAP + 147f * sc(El.TARGET), bottom};
			// left of the player frame (gap, same bottom); lifted above it, left-aligned, when it would crowd the day counter
			case DURABILITY -> {
				float[] pb = bounds(El.PLAYER, W, H);
				float half = w(e) * sc(e) / 2f;
				float[] side = box(e, pb[0] - GAP - half, pb[3]);
				if (side[0] >= CLAMP && !near(side, dayBase(W, H), GAP)) yield new float[]{pb[0] - GAP - half, pb[3]};
				yield new float[]{pb[0] + half, pb[1] - GAP};
			}
			// docked to the hotbar: same width and edges as the hotbar strip, bottom 8 px above it
			case LOCATOR -> new float[]{stripCenter(W, H), bounds(El.HOTBAR, W, H)[1] - 8f};
			// stacked above the locator bar (whether or not it is showing), 10 px gap
			case ITEM_NAME -> new float[]{stripCenter(W, H), bounds(El.LOCATOR, W, H)[1] - 10f};
			// bottom-left corner (same gap from the left edge as the hotbar has from the bottom); if the player frame
			// would crowd it, lifted above the durability / player column, left edge unchanged
			case DAY -> {
				float x = BOTTOM_MARGIN + w(e) * sc(e) / 2f;
				float[] base = box(e, x, bottom);
				float[] pb = bounds(El.PLAYER, W, H);
				if (!near(base, pb, GAP)) yield new float[]{x, bottom};
				float top = Math.min(pb[1], bounds(El.DURABILITY, W, H)[1]);
				yield new float[]{x, top - GAP};
			}
			// top-center, top edge the same gap from the screen top as the hotbar has from the bottom; center-anchored
			case INFO -> new float[]{W / 2f, BOTTOM_MARGIN + h(e) * sc(e)};
			// hangs off the bottom of the INFO strip (shared edge, centered on it) until dragged free; then the
			// offset is from the top-center of the screen
			case LOOK_AT -> {
				if (Config.get().lookAtFree) yield new float[]{W / 2f, 0};
				float[] ib = bounds(El.INFO, W, H);
				yield new float[]{(ib[0] + ib[2]) / 2f, ib[3] + h(e) * sc(e)};
			}
			// bottom-left, lifted above whatever sits under it at the left (day counter, durability, player frame)
			case CHAT -> {
				float w = w(e) * sc(e), x0 = BOTTOM_MARGIN, y = bottom;
				for (El o : new El[]{El.DAY, El.DURABILITY, El.PLAYER}) {
					float[] ob = bounds(o, W, H);
					if (ob[0] < x0 + w + GAP && ob[2] > x0 - GAP) y = Math.min(y, ob[1] - GAP);
				}
				// on narrow screens a wide chat can reach over the hotbar column: then it goes above that too
				for (El o : new El[]{El.HOTBAR, El.LOCATOR, El.TARGET}) {
					float[] ob = bounds(o, W, H);
					if (ob[0] < x0 + w && ob[2] > x0) y = Math.min(y, ob[1] - GAP);
				}
				yield new float[]{x0 + w / 2f, y};
			}
			// follows Xaero's minimap (not movable here)
			case MINIMAP -> MinimapFrame.anchor();
		};
	}

	/** Default position plus the user's F7 offset, then kept fully on screen (4 GUI px margin). */
	public static float[] anchor(El e, float W, float H) {
		float[] a = defaultAnchor(e, W, H);
		if (e == El.MINIMAP) return a;
		Config.Pos p = Config.get().pos(e);
		float[] b = clampBox(e, box(e, a[0] + p.dx, a[1] + p.dy), W, H);
		return new float[]{(b[0] + b[2]) / 2f, b[3]};
	}

	private static float[] clampBox(El e, float[] b, float W, float H) {
		float dx = 0, dy = 0;
		if (b[2] - b[0] <= W - 2 * CLAMP) { if (b[0] < CLAMP) dx = CLAMP - b[0]; else if (b[2] > W - CLAMP) dx = W - CLAMP - b[2]; }
		if (b[3] - b[1] <= H - 2 * CLAMP) { if (b[1] < CLAMP) dy = CLAMP - b[1]; else if (b[3] > H - CLAMP) dy = H - CLAMP - b[3]; }
		return new float[]{b[0] + dx, b[1] + dy, b[2] + dx, b[3] + dy};
	}

	/** Screen-space (design px) bounds: x0, y0, x1, y1. */
	public static float[] bounds(El e, float W, float H) {
		float[] a = anchor(e, W, H);
		float s = Config.get().pos(e).scale;
		return new float[]{a[0] - w(e) * s / 2f, a[1] - h(e) * s, a[0] + w(e) * s / 2f, a[1]};
	}

	/** Map a point in the element's local coordinates to design px. */
	public static float[] toScreen(El e, float W, float H, float lx, float ly) {
		float[] a = anchor(e, W, H);
		float s = Config.get().pos(e).scale;
		return new float[]{a[0] + s * (lx - w(e) / 2f), a[1] + s * (ly - h(e))};
	}

	private Layout() {}
}
