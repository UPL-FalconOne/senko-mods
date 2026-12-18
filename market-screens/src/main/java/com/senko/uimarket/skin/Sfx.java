package com.senko.uimarket.skin;

import com.senko.uimarket.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.HashMap;
import java.util.Map;

/** Senkō UI sounds (assets/senkouimarket/sounds.json). Placeholder tones until the designed pack lands. */
final class Sfx {
    private Sfx() {}
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();
    private static long lastHover;

    static void play(String name) {
        Config c = Config.INSTANCE;
        if (!c.sounds || c.soundVolume <= 0) return;
        if (name.equals("hover")) {                       // never machine-gun the tick when sweeping across rows
            long now = System.currentTimeMillis();
            if (now - lastHover < 45) return;
            lastHover = now;
        }
        SoundEvent e = EVENTS.computeIfAbsent(name, n -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("senkouimarket", "ui." + n)));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, 1.0f, Math.min(1f, c.soundVolume)));
    }
}
