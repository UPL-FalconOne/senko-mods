package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Base for one skinned screen. 320x240 GUI units, centred.
 *
 * Rules that keep it light:
 *  - rebuild() runs only when the server changes the menu (state id changes), never per frame;
 *    it turns slots into ready-made text and hit boxes.
 *  - render() only draws: two texture quads, the cached text, a few fills. No item models.
 *  - Tooltips are converted once per item, the first time it is hovered.
 */
public abstract class Skin {
    /** Unified Senkō UI title bar: ZAIBATSU-OS // MARKETS.SYS-<mod version>+<MC version>, read from mod metadata. */
    protected static final String SYS = sysTitle();

    private static String sysTitle() {
        net.fabricmc.loader.api.FabricLoader fl = net.fabricmc.loader.api.FabricLoader.getInstance();
        String v = fl.getModContainer("senkouimarket").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        if (!v.contains("+")) v += fl.getModContainer("minecraft").map(m -> "+" + m.getMetadata().getVersion().getFriendlyString()).orElse("");
        return "ZAIBATSU-OS // MARKETS.SYS-" + v;
    }

    public static final int W = 320, H = 240;
    public static final int CYAN = 0xFF2EE6E6, PINK = 0xFFFF3EA5, DIM = 0xFF5F8C96;
    static final int HOVER = 0x242EE6E6, TRACK = 0x142EE6E6;

    /** Minecraft's built-in Unifont ("Force Unicode Font" font). No font file is shipped. */
    static final FontDescription UNIFONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouimarket", "plex")); // IBM Plex Mono + Plex JP 両 (Talon, Dec 11)
    static final Identifier OVERLAY = id("textures/gui/overlay.png");

    public enum Input { PICKUP, QUICK_MOVE, THROW }
    public record Click(int slot, int button, Input input) {}

    /** A clickable area that forwards to one Economy Craft slot. Coordinates are relative to the panel. */
    protected record Hit(int x, int y, int w, int h, int slot) {
        boolean in(double px, double py) { return px >= x && py >= y && px < x + w && py < y + h; }
    }

    /** Text measured once at rebuild. */
    protected record Label(Component text, int width) {
        static final Label EMPTY = new Label(Component.empty(), 0);
    }

    protected AbstractContainerMenu menu;
    protected int size;                 // number of Economy Craft slots (player inventory excluded)
    protected int left, top;
    protected int lastMouseX = -1, lastMouseY = -1;
    protected final List<Hit> hits = new ArrayList<>();
    private final Tips tips = new Tips();

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("senkouimarket", path); }

    final void bind(AbstractContainerMenu menu, int size) { this.menu = menu; this.size = size; }

    public final void layout(int screenW, int screenH) {
        left = (screenW - W) / 2;
        top = (screenH - panelH()) / 2;
    }

    /** Called when the menu contents change. */
    final void refresh(Minecraft mc, Component title) {
        hits.clear();
        tips.clear();
        rebuild(mc, title);
    }

    /** Spacing rule (Talon, Dec 11): 6 units between every rule, text line, button row and the panel's bottom edge. */
    static final int G = 6, NAV_RULE = 213, NAV_Y = 219;

    /** Panel height; screens with little content (confirm, number, search boxes) shrink to fit. */
    protected int panelH() { return H; }

    protected abstract void rebuild(Minecraft mc, Component title);
    protected abstract Identifier background();
    protected abstract void drawContent(GuiGraphicsExtractor g, Font font, int mx, int my);

    public final void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        int mx = mouseX - left, my = mouseY - top;
        int ph = panelH();
        if (ph == H) {
            g.blit(RenderPipelines.GUI_TEXTURED, background(), left, top, 0f, 0f, W, H, W * 2, H * 2, W * 2, H * 2);
            // Scanlines go on the background, under the text, so letters stay clean.
            g.blit(RenderPipelines.GUI_TEXTURED, OVERLAY, left, top, 0f, 0f, W, H, W * 2, H * 2, W * 2, H * 2);
        } else {
            glass(g, left, top, ph);
        }
        Edges.draw(g, left, top, left + W, top + ph, 4, Edges.CYAN, Edges.PINK);   // Senko UI glowing edges
        g.pose().pushMatrix();
        g.pose().translate(left, top);
        drawContent(g, font, mx, my);
        g.pose().popMatrix();
        int slot = hoveredSlotAt(mx, my);
        if (slot >= 0) tips.render(g, font, mc, stack(slot), slot, mouseX, mouseY, g.guiWidth(), g.guiHeight());
    }

    public Click click(double mouseX, double mouseY, int button, boolean shift) {
        int slot = hoveredSlotAt(mouseX - left, mouseY - top);
        if (slot < 0 || (button != 0 && button != 1)) return null;
        return new Click(slot, button, shift ? Input.QUICK_MOVE : Input.PICKUP);
    }

    public void scroll(double mouseX, double mouseY, double amount) {}

    /** A new screen just opened with this skin. */
    protected void opened() {}

    /** Slot under the mouse as of the last frame, for the drop key. */
    public final int hoveredSlot() { return hoveredSlotAt(lastMouseX - left, lastMouseY - top); }

    protected int hoveredSlotAt(double mx, double my) {
        for (Hit h : hits) if (h.in(mx, my)) return h.slot();
        return -1;
    }

    // ---------------------------------------------------------------- helpers

    protected final ItemStack stack(int i) {
        return i >= 0 && i < menu.slots.size() ? menu.getSlot(i).getItem() : ItemStack.EMPTY;
    }

    protected final boolean present(int i) { return !Ec.isFiller(stack(i)); }

    /** Text scale (Talon, Dec 11: smaller text at GUI scale 2). Widths in Labels are already scaled. */
    static final float TS = 1.0f;
    static int tw(Font f, Component c) { return (int) Math.ceil(f.width(c) * TS); }

    /** Draws text at the skin's text scale, nudged down 1 unit to sit centred where full-size text sat. */
    static void stext(GuiGraphicsExtractor g, Font f, Component c, int x, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(TS, TS);
        g.text(f, c, 0, 0, color, false);
        g.pose().popMatrix();
    }

    protected static Component uni(String s) { return Component.literal(s).withStyle(st -> st.withFont(UNIFONT)); }

    protected static Label label(Font font, String s) {
        Component c = uni(s);
        return new Label(c, tw(font, c));
    }

    protected static void text(GuiGraphicsExtractor g, Font f, Label l, int x, int y, int color) {
        stext(g, f, l.text(), x, y, color);
    }

    protected static void textRight(GuiGraphicsExtractor g, Font f, Label l, int right, int y, int color) {
        stext(g, f, l.text(), right - l.width(), y, color);
    }

    /** Short panels: the same glass as the textures (Senko UI navy at 80%, scanlines, header rule at 18), drawn live. */
    private static void glass(GuiGraphicsExtractor g, int x, int y, int h) {
        int c = 0xCC060812, cut = 4;
        g.fill(x, y + cut, x + W, y + h - cut, c);
        for (int i = 0; i < cut; i++) {
            g.fill(x, y + i, x + W - (cut - i), y + i + 1, c);
            g.fill(x + (cut - i), y + h - 1 - i, x + W, y + h - i, c);
        }
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        for (int yy = (y + 2) * 2 + 1; yy < (y + h - 2) * 2; yy += 4) g.fill(x * 2 + 2, yy, (x + W) * 2 - 2, yy + 1, 0x0FFFFFFF);
        int ry = (y + 18) * 2;
        for (int xx = (x + 7) * 2; xx < (x + W - 7) * 2; xx += 7) g.fill(xx, ry, Math.min(xx + 4, (x + W - 7) * 2), ry + 1, 0x5A2EE6E6);
        g.pose().popMatrix();
    }

    /** 1 px outline at GUI scale 2 (half a GUI unit), like the mock's 1px CSS borders. */
    protected static void hairBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        int x2 = x * 2, y2 = y * 2, w2 = w * 2, h2 = h * 2;
        g.fill(x2, y2, x2 + w2, y2 + 1, color);
        g.fill(x2, y2 + h2 - 1, x2 + w2, y2 + h2, color);
        g.fill(x2, y2, x2 + 1, y2 + h2, color);
        g.fill(x2 + w2 - 1, y2, x2 + w2, y2 + h2, color);
        g.pose().popMatrix();
    }

    /** "[ LABEL ]" button: outline + text, highlighted on hover. Returns its width. Adds a hit box. */
    protected int button(GuiGraphicsExtractor g, Font f, Label l, int x, int y, int color, int mx, int my, int slot, boolean measureOnly) {
        int w = l.width() + 8, h = 14;
        if (!measureOnly) {
            if (mx >= x && my >= y && mx < x + w && my < y + h) g.fill(x, y, x + w, y + h, (color & 0x00FFFFFF) | 0x29000000);
            hairBox(g, x, y, w, h, color);
            text(g, f, l, x + 4, y + 3, color);
        }
        return w;
    }

    protected static String upper(Component c) { return Ec.plain(c).toUpperCase(java.util.Locale.ROOT); }
}
