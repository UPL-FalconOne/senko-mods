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
 * Base for one skinned screen.
 *
 * Dec 17 (0.8.0): every screen is drawn on the same real-pixel canvas as the main menu ({@link Px}, panel 1000x760
 * mockup pixels, 1 mockup px = 1 screen px at 1080p/1440p, 2 at 4K), with the main menu's glass, Ghost top edge,
 * Corruption bottom edge, title bar, dashed rules, fonts and buttons. The screens keep their old layouts in
 * "units" (320x240); {@link #X}/{@link #Y} turn a unit into a whole pixel, pinned so the header rule lands on 54
 * and the nav rule on 675 exactly like the main menu. Text is the main menu's Kode Mono / Tektur, snapped per glyph.
 *
 * Rules that keep it light:
 *  - rebuild() runs only when the server changes the menu (state id changes), never per frame;
 *    it turns slots into ready-made text and hit boxes.
 *  - render() only draws: fills, the cached text, one blit. No item models.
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

    // Senko Bay palette (Dec 17), same roles as the main menu:
    // Ghost = outlines / active UI, Legacy = headings + money, Reclamation = selling + gains (text tint),
    // Corruption = errors, cancel, losses (and the bottom edge), Alert = warnings + admin.
    static final int VOID = 0x080D16, GHOST = 0x00D9F2, CORRUPTION = 0xD92D83, LEGACY = 0xA99159, REC_TEXT = 0x5FB3A5, ALERT = 0xFFB000;
    public static final int CYAN = 0xFF000000 | GHOST, PINK = 0xFF000000 | CORRUPTION, DIM = 0xFF8AA3AE;
    static final int LEG = 0xFF000000 | LEGACY, REC = 0xFF000000 | REC_TEXT, ALRT = 0xFF000000 | ALERT,
            FAINT = 0xFF5B6B78, TXT = 0xFFDFE9EE;
    static final int HOVER = 0x1A00D9F2, TRACK = 0x2600D9F2;

    /** Kode Mono pixel font (Sidebar only now). */
    static final FontDescription UNIFONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouimarket", "body"));
    static final FontDescription HEAD = new FontDescription.Resource(Identifier.fromNamespaceAndPath("senkouimarket", "head"));

    public enum Input { PICKUP, QUICK_MOVE, THROW }
    public record Click(int slot, int button, Input input) {}

    /** A clickable area that forwards to one Economy Craft slot. Coordinates are in units, relative to the panel. */
    protected record Hit(int x, int y, int w, int h, int slot) {
        boolean in(double px, double py) { return px >= x && py >= y && px < x + w && py < y + h; }
    }

    /** Text measured once at rebuild: the glyph run, its width in units and how far its baseline sits below the line's centre. */
    protected record Label(Px.Txt txt, int width, int drop) {
        static final Label EMPTY = new Label(null, 0, 0);
    }

    protected AbstractContainerMenu menu;
    protected int size;                 // number of Economy Craft slots (player inventory excluded)
    protected int left, top;
    protected int lastMouseX = -1, lastMouseY = -1;
    protected final List<Hit> hits = new ArrayList<>();
    protected final Tips tips = new Tips();

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("senkouimarket", path); }

    final void bind(AbstractContainerMenu menu, int size) { this.menu = menu; this.size = size; }

    // ---------------------------------------------------------------- pixel canvas

    /** Panel size in mockup pixels (same as the main menu) and the unit -> pixel mapping. */
    static final int PW = 1000, PH = 760, CUT = 14, PAD_PX = 28;
    static final float SX = PW / (float) W;                  // 3.125 px per unit across
    static final float SY = (675 - 54) / (float) (213 - 18);  // ~3.185 px per unit down, below the header rule
    /** Font oversample for this frame (Px k): one font texel = one screen pixel. */
    static int K = 1;

    protected final Px px = new Px(PW, PH);
    private int yOff;                    // short panels sit centred in the 760 px frame

    static int X(double u) { return (int) Math.round(u * SX); }
    static int Y(double u) { return (int) Math.round(u <= 18 ? u * 3 : 54 + (u - 18) * SY); }
    static double unitX(double p) { return p / SX; }
    static double unitY(double p) { return p <= 54 ? p / 3 : 18 + (p - 54) / SY; }

    /** Mouse (GUI units) to panel units. The main menu works in mockup pixels and overrides these. */
    protected double toUX(double guiX) { return unitX(px.ux(guiX)); }
    protected double toUY(double guiY) { return unitY(px.uy(guiY) - yOff); }

    public void layout(int screenW, int screenH) {
        left = 0;
        top = 0;
        px.fit();
    }

    /** Called when the menu contents change. */
    final void refresh(Minecraft mc, Component title) {
        hits.clear();
        tips.clear();
        rebuild(mc, title);
    }

    /** Spacing rule (Dec 11): 6 units between every rule, text line, button row and the panel's bottom edge. */
    static final int G = 6, NAV_RULE = 213, NAV_Y = 219;
    /** Button padding in units: 19 px each side, like the main menu's [ CLOSE ]. */
    static final int BP = 12;

    /** Panel height in units; screens with little content (confirm, number, search boxes) shrink to fit. */
    protected int panelH() { return H; }

    protected abstract void rebuild(Minecraft mc, Component title);
    /** Kept to choose the dashed rules: blank = header rule only, others also the nav rule at 213. */
    protected abstract Identifier background();
    protected abstract void drawContent(GuiGraphicsExtractor g, Font font, int mx, int my);

    // ---------------------------------------------------------------- motion + feedback

    private static final Identifier SPOT = id("textures/gui/sheen_spot.png");
    private long openNanos = System.nanoTime(), lastFrame;
    private float parX, parY, flashStart = -9;
    private int flashSlot = -1, lastHover = -1;

    protected float now() {
        return com.senko.uimarket.Config.INSTANCE.reduceMotion ? 99f : (System.nanoTime() - openNanos) / 1e9f;
    }

    static boolean motion() { return !com.senko.uimarket.Config.INSTANCE.reduceMotion; }

    /** A new screen just opened with this skin. Subclasses that override this call super. */
    protected void opened() {
        openNanos = System.nanoTime();
        lastHover = -1;
        flashSlot = -1;          // flash times count from the open: a leftover would replay later on this screen
        flashStart = -9;
    }

    /** Balance shown at the right of the title bar ("BALANCE 9,598 両"), or null. Set in rebuild. */
    protected Px.Txt barRight;

    protected void setBalance(Font f, String digits) {
        barRight = digits == null || digits.isEmpty() ? null
                : new Px.Txt("k14", 1, 8.4f).add("BALANCE ", DIM).add(Ec.cur(digits), LEG).measure(f);
    }

    private static Px.Txt bar;
    private static int barFrom, barTo;

    private static Px.Txt bar(Font f) {
        if (bar != null) return bar;
        String rest = SYS.startsWith("ZAIBATSU-OS // ") ? SYS.substring(15) : SYS;
        int dash = rest.indexOf('-'), plus = rest.indexOf('+');
        String module = dash > 0 ? rest.substring(0, dash) : rest;
        String ver = dash > 0 ? (plus > dash ? rest.substring(dash, plus) : rest.substring(dash)) : "";
        String mcv = plus > dash && dash > 0 ? rest.substring(plus) : "";
        Px.Txt b = new Px.Txt("k14", 1, 8.4f).add("ZAIBATSU-OS ", DIM).add("//", FAINT).add(" ", DIM);
        barFrom = b.length();
        b.add(module, CYAN);
        barTo = b.length();
        b.add(ver, TXT).add(mcv, FAINT).measure(f);
        return bar = b;
    }

    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Font f = mc.font;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        int ph = Y(panelH());
        yOff = (PH - ph) / 2;
        K = px.k;
        double ux = toUX(mouseX), uy = toUY(mouseY);
        int mx = (int) Math.floor(ux), my = (int) Math.floor(uy);
        float t = now();
        long nowN = System.nanoTime();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (nowN - lastFrame) / 1e9f);
        lastFrame = nowN;
        boolean mo = motion();

        int slot = hoveredSlotAt(ux, uy);
        if (slot != lastHover) {
            if (slot >= 0) Sfx.play("hover");
            lastHover = slot;
        }

        float pxp = px.ux(mouseX) < 0 ? 0 : (float) Math.min(1, px.ux(mouseX) / PW);
        float pyp = (float) Math.max(0, Math.min(1, (px.uy(mouseY) - yOff) / ph));
        float tx = mo ? pxp - 0.5f : 0, ty = mo ? pyp - 0.5f : 0;
        parX += (tx * 14f - parX) * (1f - (float) Math.exp(-dt * 6f));
        parY += (ty * 10f - parY) * (1f - (float) Math.exp(-dt * 6f));

        px.begin(g);
        g.pose().translate(0, yOff);
        try {
            Glass.draw(g, 0, 0, PW, ph, CUT, false, VOID);
            g.enableScissor(0, 0, PW, ph);
            g.blit(RenderPipelines.GUI_TEXTURED, SPOT, Math.round(-80 + parX * 3), Math.round(-140 + parY * 3), 0f, 0f, 760, 620, 512, 512, 512, 512);
            g.disableScissor();
            Px.edge(g, 0, PW, 0, CUT, true, GHOST, 1f, 10);
            Px.edge(g, 0, PW, ph - 2, CUT, false, CORRUPTION, 1f, 10);

            // Title bar, the same as the main menu's
            Px.A = Px.easeOut(t / 0.18f);
            Px.C = mo ? Px.clamp01((t - 0.03f) / 0.3f) : 1f;
            Px.Txt b = bar(f);
            b.glow(g, f, K, PAD_PX, 36, barFrom, barTo, GHOST, .5f, 8);
            b.draw(g, f, K, PAD_PX, 36);
            if (barRight != null) barRight.draw(g, f, K, PW - PAD_PX - barRight.inkWidth(), 36);
            rule(g, 18);
            if (!background().getPath().contains("blank")) rule(g, NAV_RULE);

            Px.A = Px.easeOut((t - 0.04f) / 0.2f);
            Px.C = mo ? Px.clamp01((t - 0.06f) / 0.32f) : 1f;
            drawContent(g, f, mx, my);
        } finally {
            Px.A = 1f;
            Px.C = 1f;
            px.end(g);
        }
        if (slot >= 0) tips.render(g, f, mc, stack(slot), slot, mouseX, mouseY, g.guiWidth(), g.guiHeight());
    }

    public Click click(double mouseX, double mouseY, int button, boolean shift) {
        int slot = hoveredSlotAt(toUX(mouseX), toUY(mouseY));
        if (slot < 0 || (button != 0 && button != 1)) return null;
        clicked(slot);
        return new Click(slot, button, shift ? Input.QUICK_MOVE : Input.PICKUP);
    }

    /** Click feedback: the confirm tick and a short flash on the row or button. */
    protected void clicked(int slot) {
        Sfx.play("confirm");
        flashSlot = slot;
        flashStart = now();
    }

    public void scroll(double mouseX, double mouseY, double amount) {}

    /** Slot under the mouse as of the last frame, for the drop key. */
    public final int hoveredSlot() { return hoveredSlotAt(toUX(lastMouseX), toUY(lastMouseY)); }

    protected int hoveredSlotAt(double mx, double my) {
        for (Hit h : hits) if (h.in(mx, my)) return h.slot();
        return -1;
    }

    // ---------------------------------------------------------------- helpers

    protected final ItemStack stack(int i) {
        return i >= 0 && i < menu.slots.size() ? menu.getSlot(i).getItem() : ItemStack.EMPTY;
    }

    protected final boolean present(int i) { return !Ec.isFiller(stack(i)); }

    /** Old GUI-unit text (the HUD balance sidebar still uses it). */
    static int tw(Font f, Component c) { return (int) Math.ceil(f.width(c)); }

    static void stext(GuiGraphicsExtractor g, Font f, Component c, int x, int y, int color) {
        g.text(f, c, x, y, color, false);
    }

    protected static Component uni(String s) { return Component.literal(s).withStyle(st -> st.withFont(UNIFONT)); }

    // Fonts (mockup sizes): k15 = rows and buttons, k14 = small print, k17 = big rows, t16 = Tektur headings
    private static Label make(Font f, String font, float ls, float mono, int drop, String s, int color) {
        Px.Txt t = new Px.Txt(font, ls, mono).add(s, color).measure(f);
        return new Label(t, (int) Math.ceil(t.width / SX), drop);
    }

    /** Row / button text: Kode Mono 15 px (buttons, "[ ... ]", get the main menu's wider 2 px spacing). */
    protected static Label label(Font f, String s) {
        return s.startsWith("[ ") ? make(f, "k15", 2f, 9f, 5, s, CYAN) : make(f, "k15", 1.5f, 9f, 5, s, CYAN);
    }

    /** Small print: Kode Mono 14 px (column headers, hints, counters). */
    protected static Label small(Font f, String s) { return make(f, "k14", 1f, 8.4f, 5, s, DIM); }

    /** Big rows: Kode Mono 17 px (category grids, like the main menu's buttons). */
    protected static Label big(Font f, String s) { return make(f, "k17", 1.5f, 10.2f, 6, s, CYAN); }

    /** Headings ("> SHOP / TOOLS"): Tektur 16 px, Legacy, like the main menu's MAIN MENU. */
    protected static Label head(Font f, String s) { return make(f, "t16", 3f, 0f, 6, s, LEG); }

    /** Width in units of s set as {@link #label} text, without building glyphs (for trimming). */
    static float labelUnits(String s) {
        int n = s.codePointCount(0, s.length());
        return n * (s.startsWith("[ ") ? 11f : 10.5f) / SX;
    }

    /** Trims s with "…" to fit max units as row text. */
    static String fitUnits(String s, int max) {
        if (max <= 0) return "";
        if (labelUnits(s) <= max) return s;
        while (s.length() > 1 && labelUnits(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    /** Draws a label whose line box starts at unit y (the old 7-unit text line): centred on y + 3.5. */
    protected static void text(GuiGraphicsExtractor g, Font f, Label l, int x, int y, int color) {
        if (l == null || l.txt() == null) return;
        l.txt().drawColored(g, f, K, X(x), Y(y + 3.5) + l.drop(), color);
    }

    protected static void textRight(GuiGraphicsExtractor g, Font f, Label l, int right, int y, int color) {
        if (l == null || l.txt() == null) return;
        l.txt().drawColored(g, f, K, X(right) - l.txt().inkWidth(), Y(y + 3.5) + l.drop(), color);
    }

    protected static void textCenter(GuiGraphicsExtractor g, Font f, Label l, double cx, int y, int color) {
        if (l == null || l.txt() == null) return;
        l.txt().drawColored(g, f, K, Math.round(cx * SX - l.txt().inkWidth() / 2f), Y(y + 3.5) + l.drop(), color);
    }

    /** Filled box in units, snapped to whole pixels, faded with the screen. */
    protected static void fill(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int color) {
        g.fill(X(x0), Y(y0), X(x1), Y(y1), Px.mul(color));
    }

    /** Scissor in units (26.3 applies the pose to the scissor box). */
    protected static void scissor(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1) {
        g.enableScissor(X(x0), Y(y0), X(x1), Y(y1));
    }

    /** Dashed rule across the panel at unit y, the main menu's 3 on / 2 off at Ghost 30%. */
    protected static void rule(GuiGraphicsExtractor g, int y) {
        Px.dashed(g, PAD_PX, PW - PAD_PX, Y(y), Px.argb(GHOST, .3f));
    }

    /** 1 px outline in units. */
    protected static void hairBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        Px.box(g, X(x), Y(y), X(x + w) - X(x), Y(y + h) - Y(y), color);
    }

    /** Dashed 1 px outline in units. */
    protected static void dashedBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        int x0 = X(x), y0 = Y(y), x1 = X(x + w), y1 = Y(y + h), c = Px.mul(color);
        for (int i = x0; i < x1; i += 5) { g.fill(i, y0, Math.min(i + 3, x1), y0 + 1, c); g.fill(i, y1 - 1, Math.min(i + 3, x1), y1, c); }
        for (int i = y0; i < y1; i += 5) { g.fill(x0, i, x0 + 1, Math.min(i + 3, y1), c); g.fill(x1 - 1, i, x1, Math.min(i + 3, y1), c); }
    }

    /**
     * A list row's hover + click feedback (the main menu's look, scaled for dense lists): Ghost wash, a faint outline
     * and a solid bar on the left while hovered; a short flash after a click.
     */
    protected void rowFx(GuiGraphicsExtractor g, int slot, int hovered, double x0, double y0, double x1, double y1, int rgb) {
        int X0 = X(x0), Y0 = Y(y0), X1 = X(x1), Y1 = Y(y1);
        if (slot == hovered) {
            g.fill(X0, Y0, X1, Y1, Px.mul(Px.argb(rgb, .10f)));
            Px.box(g, X0, Y0, X1 - X0, Y1 - Y0, Px.argb(rgb, .45f));
            Px.glow(g, X0 - 1, Y0, X0 + 2, Y1, rgb, .7f, 5);
            g.fill(X0 - 1, Y0, X0 + 2, Y1, Px.mul(0xFF000000 | rgb));
        }
        flash(g, slot, X0, Y0, X1, Y1, rgb);
    }

    private void flash(GuiGraphicsExtractor g, int slot, int X0, int Y0, int X1, int Y1, int rgb) {
        float fp = (now() - flashStart) / 0.18f;
        if (slot == flashSlot && fp >= 0 && fp < 1 && motion()) g.fill(X0, Y0, X1, Y1, Px.argb(rgb, .35f * (1 - fp)));
    }

    /** "[ LABEL ]" button, the main menu's: 40 px tall outline, text centred, wash on hover. Returns its width in units. */
    protected int button(GuiGraphicsExtractor g, Font f, Label l, int x, int y, int color, int mx, int my, int slot, boolean measureOnly) {
        int w = l.width() + BP, h = 14;
        if (!measureOnly) {
            int rgb = color & 0xFFFFFF;
            int X0 = X(x), Y0 = Y(y) + (Y(y + h) - Y(y) - 40) / 2, X1 = X(x + w);
            if (mx >= x && my >= y && mx < x + w && my < y + h) g.fill(X0, Y0, X1, Y0 + 40, Px.mul(Px.argb(rgb, .16f)));
            flash(g, slot, X0, Y0, X1, Y0 + 40, rgb);
            Px.box(g, X0, Y0, X1 - X0, 40, color);
            if (l.txt() != null) l.txt().drawColored(g, f, K, X0 + Math.round((X1 - X0 - l.txt().inkWidth()) / 2f), Y0 + 25, color);
        }
        return w;
    }

    protected static String upper(Component c) { return Ec.plain(c).toUpperCase(java.util.Locale.ROOT); }
}
