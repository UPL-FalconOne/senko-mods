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
    private static final int PAD = 9, BODY_W = W - PAD * 2, RESULT = 2, BOX_Y = 24 + 7 + G, HINT_Y = BOX_Y + 20 + G, ROW_Y = HINT_Y + 7 + G;

    @Override protected int panelH() { return (ready ? ROW_Y + 13 : HINT_Y + 7) + G + 1; }

    private Label path, hintLabel, result, confirm;
    private boolean ready;
    private int confirmW;

    @Override protected Identifier background() { return BG; }

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        path = head(f, "> " + upper(title));
        String placeholder = upper(stack(RESULT).getHoverName());
        String hint = "";
        for (Component c : Ec.lore(stack(RESULT))) hint = Ec.plain(c).toUpperCase(java.util.Locale.ROOT);
        ready = Ec.isBold(stack(RESULT).getHoverName());
        hintLabel = small(f, ready ? hint : placeholder);
        result = label(f, ready ? placeholder : hint);
        confirm = label(f, "[ CONFIRM ]");
        confirmW = confirm.width() + 4;
        if (ready) hits.add(new Hit(PAD, ROW_Y, BODY_W, 13, RESULT));
    }

    @Override
    public Click click(double mouseX, double mouseY, int button, boolean shift) {
        int slot = hoveredSlotAt(toUX(mouseX), toUY(mouseY));
        if (slot != RESULT || button != 0) return null;
        clicked(RESULT);
        return new Click(RESULT, 0, Input.PICKUP);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) {
        text(g, f, path, PAD, 24, LEG);
        hairBox(g, PAD, BOX_Y, BODY_W, 20, Px.argb(GHOST, .35f));
        fill(g, PAD + 4, BOX_Y + 3, PAD + BODY_W - 4, BOX_Y + 17, Px.argb(GHOST, .06f));
        hairBox(g, PAD + 4, BOX_Y + 3, BODY_W - 8, 14, CYAN);
        String typed = "";
        if (SkinManager.screen() instanceof AnvilScreenAccessor a) {
            EditBox box = a.senko$name();
            if (box != null) typed = box.getValue();
        }
        String up = typed.toUpperCase(java.util.Locale.ROOT);
        if (!up.equals(lastTyped)) { lastTyped = up; value = label(f, fitUnits(up, BODY_W - 24)); }
        text(g, f, value, PAD + 9, BOX_Y + 6, TXT);
        if ((System.currentTimeMillis() / 500) % 2 == 0) {
            int x = X(PAD + 9) + (value.txt() == null ? 0 : Math.round(value.txt().width)) + 1;
            int base = Y(BOX_Y + 6 + 3.5) + 5;           // block cursor, cap height, on the text's baseline
            g.fill(x, base - 11, x + 8, base, Px.mul(CYAN));
        }

        text(g, f, hintLabel, PAD + 4, HINT_Y, DIM);
        if (ready) {
            int y = ROW_Y;
            fill(g, PAD, y, PAD + BODY_W, y + 13, Px.argb(REC_TEXT, .08f));
            rowFx(g, RESULT, hoveredSlotAt(mx, my), PAD, y, PAD + BODY_W, y + 13, REC_TEXT);
            text(g, f, result, PAD + 5, y + 3, REC);
            textRight(g, f, confirm, PAD + BODY_W - 5, y + 3, REC);
        }
    }

    private String lastTyped;
    private Label value = Label.EMPTY;
}
