package com.senko.uimarket;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** config/senkouimarket.json. Read once at start; edit the file and restart to change. */
public final class Config {
    /** Turns off the opening animation, signal pulse, parallax, scan and other motion. */
    public boolean reduceMotion = false;
    /** Senkō UI sounds (open, hover, confirm, money). */
    public boolean sounds = true;
    /** Sound volume, 0 to 1. */
    public float soundVolume = 0.5f;

    public static final Config INSTANCE = load();

    private static Config load() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("senkouimarket.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Config c = null;
        try { if (Files.exists(p)) c = gson.fromJson(Files.readString(p), Config.class); } catch (Exception ignored) {}
        if (c == null) c = new Config();
        try { Files.writeString(p, gson.toJson(c)); } catch (Exception ignored) {}
        return c;
    }
}
