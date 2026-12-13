package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Empty Senko panel shown for the instant between two Economy Craft menus, so the plain chest never flashes. */
final class BlankSkin extends Skin {
    private static final Identifier BG = id("textures/gui/blank_bg.png");
    private Label sys;
    @Override protected Identifier background() { return BG; }
    @Override protected void rebuild(Minecraft mc, Component title) { sys = label(mc.font, "SENKŌ-OS v2 // MARKET.SYS"); }
    @Override protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) { if (sys != null) text(g, f, sys, 7, 7, DIM); }
}
