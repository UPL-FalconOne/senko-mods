package dev.senko.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved to config/senkoui.json (migrated from senkohud.json, which is left in place as a backup). Positions are offsets (in HUD pixels at GUI scale 3) from the default layout. */
public class Config {
	public static class Pos {
		public float dx = 0, dy = 0, scale = 1f;
		void reset() { dx = 0; dy = 0; scale = 1f; }
	}

	public Pos player = new Pos();
	public Pos hotbar = new Pos();
	public Pos target = new Pos();
	public Pos durability = new Pos();
	public Pos locator = new Pos();
	public Pos itemName = new Pos();
	public Pos day = new Pos();
	public Pos info = new Pos();
	public Pos lookAt = new Pos();
	public Pos chat = new Pos();
	/** F7 fine-tune of the Xaero minimap frame: nudge (dx, dy) and inset/outset (design px, + = bigger). */
	public Pos minimap = new Pos();
	public float minimapInset = 0;
	/** Chat size in GUI px (0 = Minecraft's chat width / focused height settings). */
	public int chatW = 0, chatH = 0;
	/** false while LOOK-AT hangs off the INFO strip (follows it); true once it has been dragged somewhere of its own. */
	public boolean lookAtFree = false;
	/** Durability panel: ALWAYS, WHEN_DAMAGED or ONLY_LOW. */
	public Durability.HideMode durabilityAutoHide = Durability.HideMode.ALWAYS;
	/** Durability values: PERCENT ("82%") or EXACT ("298/363"). */
	public Durability.ValueMode durabilityValue = Durability.ValueMode.PERCENT;
	/** Hotbar animations: SMOOTH, BOUNCY or OFF. */
	public HotbarAnim.Style hotbarAnimation = HotbarAnim.Style.SMOOTH;
	/** Which inventory row (1 = top, 3 = bottom) is the second hotbar set. */
	public int swapRow = 3;
	/** true while set B is in the live hotbar row. */
	public boolean setBLive = false;
	/** Edit screen: show the alignment grid, snap dragged frames to it, grid spacing in HUD px (GUI 3). */
	public boolean editGrid = false;
	public boolean editSnap = false;
	public int gridSize = 20;
	/** Boot-up animation on world join: FULL (10 s), QUICK (~2 s) or OFF. */
	public Boot.Mode bootAnimation = Boot.Mode.FULL;
	/** Also replay the boot (QUICK) on respawn and dimension change. */
	public boolean bootReplay = false;
	/** Any key press skips the boot animation. */
	public boolean bootSkipAnyKey = false;
	/** Note-block blips during the boot. */
	public boolean bootBeeps = false;

	// ---- Market look (2.2.0): sounds and motion, same switches as Senkō UI: Market ----
	/** Harbor Terminal UI sounds (join, chat, slot scroll, gains, low health). */
	public boolean sounds = true;
	public float soundVolume = 0.7f;
	/** The soft tick when the held slot changes. */
	public boolean slotSound = true;
	/** No pulses, scans, parallax, ticks or cipher text: elements just appear. */
	public boolean reduceMotion = false;

	// ---- vanilla HUD pieces restyled in 2.2.0 (each can go back to vanilla) ----
	public boolean styleBossBars = true;
	public boolean styleActionBar = true;
	public boolean styleTitles = true;
	public boolean styleTabList = true;
	public boolean styleSidebar = true;
	public boolean styleSubtitles = true;
	/** Off automatically while Dynamic Crosshair is installed. */
	public boolean styleCrosshair = true;
	public boolean styleToasts = true;
	public boolean styleJumpBar = true;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	public static Config get() { return instance; }

	private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("senkoui.json"); }
	/** The config file from before the rename to Senkō UI. */
	private static Path oldPath() { return FabricLoader.getInstance().getConfigDir().resolve("senkohud.json"); }

	public static void load() {
		Path p = path();
		if (!Files.exists(p) && Files.exists(oldPath())) {          // first launch after the rename: carry the layout over
			try {
				Files.copy(oldPath(), p);
				SenkoUi.LOG.info("Copied senkohud.json to senkoui.json (old file kept as a backup)");
			} catch (Exception e) {
				SenkoUi.LOG.warn("Could not copy senkohud.json to senkoui.json", e);
			}
		}
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				Config c = GSON.fromJson(r, Config.class);
				if (c != null) instance = c;
			} catch (Exception e) {
				SenkoUi.LOG.warn("Could not read senkoui.json, using defaults", e);
			}
		}
		if (instance.player == null) instance.player = new Pos();
		if (instance.hotbar == null) instance.hotbar = new Pos();
		if (instance.target == null) instance.target = new Pos();
		if (instance.durability == null) instance.durability = new Pos();
		if (instance.locator == null) instance.locator = new Pos();
		if (instance.itemName == null) instance.itemName = new Pos();
		if (instance.day == null) instance.day = new Pos();
		if (instance.info == null) instance.info = new Pos();
		if (instance.lookAt == null) instance.lookAt = new Pos();
		if (instance.chat == null) instance.chat = new Pos();
		instance.chat.scale = 1f;
		if (instance.minimap == null) instance.minimap = new Pos();
		instance.minimap.scale = 1f;
		if (instance.durabilityAutoHide == null) instance.durabilityAutoHide = Durability.HideMode.ALWAYS;
		if (instance.hotbarAnimation == null) instance.hotbarAnimation = HotbarAnim.Style.SMOOTH;
		if (instance.durabilityValue == null) instance.durabilityValue = Durability.ValueMode.PERCENT;
		instance.swapRow = Math.max(1, Math.min(3, instance.swapRow));
		if (instance.bootAnimation == null) instance.bootAnimation = Boot.Mode.FULL;
		if (instance.gridSize != 10 && instance.gridSize != 20 && instance.gridSize != 40) instance.gridSize = 20;
	}

	public static void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer w = Files.newBufferedWriter(path())) { GSON.toJson(instance, w); }
		} catch (Exception e) {
			SenkoUi.LOG.warn("Could not save senkoui.json", e);
		}
	}

	public Pos pos(Layout.El e) {
		return switch (e) { case PLAYER -> player; case HOTBAR -> hotbar; case TARGET -> target; case DURABILITY -> durability; case LOCATOR -> locator; case ITEM_NAME -> itemName; case DAY -> day; case INFO -> info; case LOOK_AT -> lookAt; case CHAT -> chat; case MINIMAP -> minimap; };
	}

	public static void reset(Pos p) { p.reset(); }
}
