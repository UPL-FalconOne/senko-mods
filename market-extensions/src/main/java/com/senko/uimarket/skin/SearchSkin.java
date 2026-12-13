package com.senko.uimarket.skin;

import com.senko.uimarket.mixin.AnvilScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Economy Craft's typing box (TextInputUi, an anvil menu), mockup screen 35. Typing still goes to the anvil's own
 * text field (so the server sees every change, as before); this only draws it. Clicking the result row confirms,
 * which is the same as taking the anvil's result item.
 */
final class SearchSkin extends Skin {
    private static final Identifier BG = id("textures/gui/blank_bg.png");
    private static final int PAD = 7, BODY_W = W - PAD * 2, RESULT = 2, BOX_Y = 24 + 7 + G, HINT_Y = BOX_Y + 20 + G, ROW_Y = HINT_Y + 7 + G;

    @Override protected int panelH() { return (ready ? ROW_Y + 13 : HINT_Y + 7) + G + 1; }

    private Label sys, path, hintLabel, result, confirm;
    private boolean ready;
    private int confirmW;

    @Override protected Identifier background() { return BG; }

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        sys = label(f, "SENKŌ-OS v2 // MARKET.SYS");
        path = label(f, "> " + upper(title));
        String placeholder = upper(stack(RESULT).getHoverName());
        String hint = "";
        for (Component c : Ec.lore(stack(RESULT))) hint = Ec.plain(c).toUpperCase(java.util.Locale.ROOT);
        ready = Ec.isBold(stack(RESULT).getHoverName());
        hintLabel = label(f, ready ? hint : placeholder);
        result = label(f, ready ? placeholder : hint);
        confirm = label(f, "[ CONFIRM ]");
        confirmW = confirm.width() + 8;
        if (ready) hits.add(new Hit(PAD, ROW_Y, BODY_W, 13, RESULT));
    }

    @Override
    public Click click(double mouseX, double mouseY, int button, boolean shift) {
        int slot = hoveredSlotAt(mouseX - left, mouseY - top);
        return slot == RESULT && button == 0 ? new Click(RESULT, 0, Input.PICKUP) : null;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) {
        text(g, f, sys, PAD, 7, DIM);
        text(g, f, path, PAD, 24, CYAN);
        hairBox(g, PAD, BOX_Y, BODY_W, 20, 0x592EE6E6);
        hairBox(g, PAD + 4, BOX_Y + 3, BODY_W - 8, 14, CYAN);
        String typed = "";
        if (SkinManager.screen() instanceof AnvilScreenAccessor a) {
            EditBox box = a.senko$name();
            if (box != null) typed = box.getValue();
        }
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        Label value = label(f, typed.toUpperCase(java.util.Locale.ROOT) + (blink ? "_" : " "));
        text(g, f, value, PAD + 8, BOX_Y + 6, CYAN);

        text(g, f, hintLabel, PAD + 4, HINT_Y, DIM);
        if (ready) {
            int y = ROW_Y;
            boolean hover = mx >= PAD && mx < PAD + BODY_W && my >= y && my < y + 13;
            g.fill(PAD, y, PAD + BODY_W, y + 13, hover ? HOVER : 0x142EE6E6);
            text(g, f, result, PAD + 4, y + 3, CYAN);
            text(g, f, confirm, PAD + BODY_W - confirmW, y + 3, CYAN);
        }
    }
}
