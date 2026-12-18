package com.senko.uimarket;

import com.senko.uimarket.skin.Skin;
import com.senko.uimarket.skin.SkinManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Senko UI Market: a look-only skin over Economy Craft's chest menus.
 *
 * Nothing runs until a container screen opens. No ticking, no file writes, no caches on disk.
 * Clicks are forwarded to Economy Craft's real slots, so the mod still decides what happens.
 */
public final class SenkoUiMarketClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Market home close animation (draws for 0.16 s after the menu closes, nothing otherwise)
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("senkouimarket", "hub_close"),
                (g, delta) -> com.senko.uimarket.skin.HubSkin.drawClosing(g));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> acs)) return;
            // Mouse wheel scrolls the skin's list. Registered per screen, so it costs nothing elsewhere.
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hAmount, vAmount) -> {
                Skin skin = SkinManager.active(acs);
                if (skin == null) return true;   // not an Economy Craft menu: vanilla handles it
                skin.scroll(mx, my, vAmount);
                return false;
            });
            ScreenEvents.remove(screen).register(SkinManager::forget);
        });
    }
}
