package dev.senko.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved to config/senkohud.json. Positions are offsets (in HUD pixels at GUI scale 3) from the default layout. */
public class Config {
	public static class Pos {
		public float dx = 0, dy = 0, scale = 1f;
		void reset() { dx = 0; dy = 0; scale = 1f; }
	}

	public Pos player = new Pos();
	public Pos hotbar = new Pos();
	public Pos target = new Pos();
	/** Which inventory row (1 = top, 3 = bottom) is the second hotbar set. */
	public int swapRow = 3;
	/** true while set B is in the live hotbar row. */
	public boolean setBLive = false;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	public static Config get() { return instance; }

	private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("senkohud.json"); }

	public static void load() {
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				Config c = GSON.fromJson(r, Config.class);
				if (c != null) instance = c;
			} catch (Exception e) {
				SenkoHud.LOG.warn("Could not read senkohud.json, using defaults", e);
			}
		}
		if (instance.player == null) instance.player = new Pos();
		if (instance.hotbar == null) instance.hotbar = new Pos();
		if (instance.target == null) instance.target = new Pos();
		instance.swapRow = Math.max(1, Math.min(3, instance.swapRow));
	}

	public static void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer w = Files.newBufferedWriter(path())) { GSON.toJson(instance, w); }
		} catch (Exception e) {
			SenkoHud.LOG.warn("Could not save senkohud.json", e);
		}
	}

	public Pos pos(Layout.El e) {
		return switch (e) { case PLAYER -> player; case HOTBAR -> hotbar; case TARGET -> target; };
	}

	public static void reset(Pos p) { p.reset(); }
}
