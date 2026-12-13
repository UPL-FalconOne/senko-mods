package com.senko.uimarket.skin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Some Economy Craft buttons (Transactions) close the menu, read data in the background, then open the next menu.
 * In between there is no screen at all, so the world flashed. This empty Senko panel covers that gap; the next menu
 * replaces it, and it closes itself after 1.5 s if nothing comes (Esc closes it too).
 */
public final class HoldScreen extends Screen {
    private final long start = System.currentTimeMillis();
    private final BlankSkin skin = new BlankSkin();

    public HoldScreen() { super(Component.empty()); }

    @Override protected void init() {
        if (minecraft.player != null) skin.bind(minecraft.player.inventoryMenu, 0);
        skin.refresh(minecraft, Component.empty());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x50000000);
        if (width >= Skin.W && height >= Skin.H) {
            skin.layout(width, height);
            skin.render(g, mouseX, mouseY);
        }
    }

    @Override public void tick() { if (System.currentTimeMillis() - start > 1500) onClose(); }

    @Override public boolean isPauseScreen() { return false; }
}
