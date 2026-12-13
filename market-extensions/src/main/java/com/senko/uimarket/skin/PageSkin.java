package com.senko.uimarket.skin;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every Economy Craft menu except the main menu and the shop item lists, drawn as the "Senko market screens" mockups.
 *
 * Economy Craft builds its menus the same way (MenuUiSupport): content in the upper rows, buttons with fixed items
 * in the bottom row (barrier = back/close, red pane = cancel, lime pane = confirm, arrows = pages, compass = search,
 * paper = page number, nether star = main menu, your own head = balance, hopper = sort/filter), and lore lines in the
 * form "Label: value". Each screen is a {@link Spec} picked by the menu title: its path line, its columns (read from
 * those lore labels), its hint line and its layout. Every click still goes to the real slot.
 */
final class PageSkin extends Skin {
    private static final Identifier LIST_BG = id("textures/gui/list_bg.png");    // rules at 18, 172, 211
    private static final Identifier PLAIN_BG = id("textures/gui/plain_bg.png");  // rules at 18, 211
    private static final Identifier BLANK_BG = id("textures/gui/blank_bg.png");  // rule at 18

    private static final int PAD = 7, BODY_W = W - PAD * 2, ROW_H = 11, LIST_Y = 47, ACT_Y = NAV_RULE - G - 14, BTN_Y = NAV_Y;
    private static final int SCROLL_X = 310, RIGHT = W - PAD - 10;

    // ------------------------------------------------------------------ specs

    enum Layout { TABLE, GRID, CONFIRM, NUMBER }
    enum Src { LABEL, COUNT }

    /** A right-hand column: header text, where the value comes from, its width, and how to show it. */
    record Col(String header, Src src, String label, int width, boolean money, boolean signed) {
        static Col label(String header, String label, int width) { return new Col(header, Src.LABEL, label, width, false, false); }
        static Col money(String header, String label, int width) { return new Col(header, Src.LABEL, label, width, true, false); }
        static Col signed(String header, String label, int width) { return new Col(header, Src.LABEL, label, width, true, true); }
        static Col count(String header, int width) { return new Col(header, Src.COUNT, null, width, false, false); }
    }

    record Spec(Layout layout, String path, String right, String nameHeader, List<Col> cols, String hint) {
        static Spec table(String path, String nameHeader, String hint, Col... cols) { return new Spec(Layout.TABLE, path, null, nameHeader, List.of(cols), hint); }
        static Spec grid(String path) { return new Spec(Layout.GRID, path, null, null, List.of(), null); }
        Spec right(String text) { return new Spec(layout, path, text, nameHeader, cols, hint); }
    }

    private static final String HINT_SHOP = "CLICK BUYS 1X. RIGHT-CLICK SELLS 1X. SHIFT FOR A STACK.";

    /** Picks the screen by Economy Craft's (English) menu title. */
    private Spec spec(String title, Component titleC) {
        String up = upper(titleC);
        // Admin > Settings categories share names with player pages ("Auction House", "Orders"): their header says
        // "Changes save straight to config.json", so check that before the title switch
        if (!"Settings".equals(title) && anyLore("Changes save straight to config.json"))
            return Spec.table("ADMIN / SETTINGS / " + up, "", null, Col.label("", "now", 110)).right("SAVES TO CONFIG.JSON");
        switch (title) {
            case "Shop": return Spec.grid("SHOP // SELECT CATEGORY");
            case "Leaderboards": return Spec.grid("LEADERBOARDS");
            case "Auction House": return Spec.table("AUCTION HOUSE", "ITEM", "CLICK A LISTING TO BUY IT. CLICK YOUR OWN TO REMOVE IT.",
                    Col.label("SELLER", "seller", 62), Col.count("QTY", 30), Col.money("PRICE", "price", 52));
            case "Orders": return Spec.table("ORDERS", "ITEM", "CLICK A REQUEST TO FULFILL IT. CLICK YOUR OWN TO REMOVE IT.",
                    Col.label("FROM", "requester", 62), Col.label("AMOUNT", "amount", 44), Col.money("REWARD", "reward", 52));
            case "Deliveries": return Spec.table("DELIVERIES // " + contentCount() + " WAITING", "ITEM", "CLICK A DELIVERY TO CLAIM IT.", Col.count("QTY", 40));
            case "Pay who?": return Spec.table("PAY WHO?", "PLAYER", "CLICK A PLAYER TO CHOOSE THEM.",
                    Col.label("STATUS", "status", 60), Col.money("BALANCE", "balance", 60));
            case "Pick a player": return Spec.table("ADMIN / PICK A PLAYER", "PLAYER", null, Col.money("BALANCE", "balance", 70));
            case "Transactions": return Spec.table("TRANSACTIONS", "ENTRY", null, Col.signed("AMOUNT", "amount", 70));
            case "Autosell": return Spec.table("SELL ITEMS / AUTOSELL", "ITEM", null, Col.money("SELL", "sell", 60));
            case "Admin": return Spec.table("ADMIN", "", null, Col.label("", "items", 90));
            case "Reset Tools": return Spec.table("ADMIN / RESET TOOLS", "", null);
            case "Settings": return Spec.table("ADMIN / SERVER SETTINGS", "", null).right("SAVES TO CONFIG.JSON");
            case "Shop Editor": return Spec.table("SHOP EDITOR", "CATEGORY", null, Col.label("ITEMS", "items", 60));
            case "Edit Item": return Spec.table("EDIT ITEM", "", null, Col.label("", "now", 110));
            case "Edit Category": return Spec.table("EDIT CATEGORY", "", null, Col.label("", "now", 110));
            default: break;
        }
        if (title.endsWith("'s Transactions")) return Spec.table("ADMIN / " + up, "ENTRY", null, Col.signed("AMOUNT", "amount", 70));
        if (title.startsWith("Top ")) return Spec.table("LEADERBOARDS / " + up, "PLAYER", null, Col.label("", "*", 90));
        if (title.endsWith(" Contents")) return Spec.table(up, "ITEM", null, Col.count("AMOUNT", 50));
        if (anyLore("Category") && (anyLore("Buy") || anyLore("Sell"))) return Spec.table("SHOP EDITOR / " + up, "ITEM", null,
                Col.money("BUY", "buy", 56), Col.money("SELL", "sell", 56));
        if (anyLore("You have")) return Spec.table(up, "ITEM", null, Col.label("YOU HAVE", "you have", 60));
        if (anyLore("Click to view items")) return Spec.grid("SHOP / " + up + " // SELECT TYPE");
        if (anyLore("Now")) return Spec.table(up, "", null, Col.label("", "now", 110));
        return Spec.table(up, "", null, Col.label("", "*", 100));
    }

    // ------------------------------------------------------------------ state built in rebuild()

    private enum Kind { CONTENT, ACTION, NAV_LEFT, NAV_RIGHT, PAGE, BALANCE, TOGGLE, SKIP }
    private record Cell(Label text, int color) {}
    private record Row(int slot, Label num, Label name, int nameColor, List<Cell> cells, List<Label> lore) {}
    private record Btn(int slot, Label label, int color, int x, int y, int w) {}

    private final List<Row> rows = new ArrayList<>();
    private final List<Btn> buttons = new ArrayList<>();
    private final List<Label> headers = new ArrayList<>();
    private int[] colRight = new int[0];
    private Spec spec;
    private int hintRule = -1;
    // confirm / number boxes: path (24..31) G box (20) G [type-a-value (14) G] rule G nav (14) G edge
    private static final int BOX_Y = 24 + 7 + G, CONFIRM_RULE = BOX_Y + 20 + G, NUMBER_RULE = BOX_Y + 20 + G + 14 + G;

    @Override protected int panelH() {
        if (spec == null) return H;
        return switch (spec.layout()) {
            case CONFIRM -> CONFIRM_RULE + G + 14 + G + 1;
            case NUMBER -> NUMBER_RULE + G + 14 + G + 1;
            default -> H;
        };
    }
    private boolean twoRows;
    private Label sys, path, right, bal, yen, balWord, page, hint, nameHeader, empty, numName, numValue;
    private boolean hasBal;
    private int scroll, listBottom, gridRowH, numSlot = -1;

    @Override protected void opened() { scroll = 0; }

    @Override
    protected Identifier background() {
        if (spec == null) return BLANK_BG;
        return switch (spec.layout()) {
            case TABLE -> PLAIN_BG;   // the hint rule is drawn at run time (its height depends on the action row)
            case GRID -> PLAIN_BG;
            case CONFIRM, NUMBER -> BLANK_BG;
        };
    }

    private int contentCount() {
        int n = 0;
        for (int i = 0; i < footerStart(); i++) if (kind(i, false, true, "") == Kind.CONTENT) n++;
        return n;
    }

    private boolean anyLore(String label) {
        String want = label.toLowerCase(Locale.ROOT);
        for (int i = 0; i < Math.min(size, footerStart()); i++) {
            for (Component c : Ec.lore(stack(i))) {
                String t = Ec.plain(c).toLowerCase(Locale.ROOT);
                if (t.startsWith(want)) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ slot roles

    static boolean isPane(ItemStack s) { return s.is(Items.STAINED_GLASS_PANE.red()) || s.is(Items.STAINED_GLASS_PANE.lime()); }

    private Kind kind(int i, boolean footerRow, boolean hasContentRows, String self) {
        ItemStack s = stack(i);
        if (Ec.isFiller(s)) return Kind.SKIP;
        String name = Ec.plain(s.getHoverName());
        if (s.is(Items.PLAYER_HEAD) && !self.isEmpty() && name.equalsIgnoreCase(self) && footerRow) return Kind.BALANCE;
        if (s.is(Items.PLAYER_HEAD) && footerRow) return Kind.SKIP;     // e.g. the transactions header head
        boolean bold = Ec.isBold(s.getHoverName());
        if (bold) {
            if (s.is(Items.BARRIER)) return Kind.NAV_LEFT;
            // Arrows are page buttons only when they say "page"; others (e.g. "Symbol position") are settings rows
            if (s.is(Items.ARROW)) return name.toLowerCase(Locale.ROOT).contains("page") ? Kind.NAV_LEFT : Kind.CONTENT;
            if (isPane(s)) {
                if (name.startsWith("+") || name.startsWith("-")) return Kind.ACTION;
                boolean red = s.is(Items.STAINED_GLASS_PANE.red());
                if (red && name.equalsIgnoreCase("Cancel")) return Kind.NAV_LEFT;
                if (size == 9) return red ? Kind.NAV_LEFT : Kind.NAV_RIGHT;
                if (footerRow) return red && !name.equalsIgnoreCase("Clear search") ? Kind.ACTION : red ? Kind.NAV_RIGHT : Kind.NAV_RIGHT;
                return Kind.CONTENT;
            }
            if (s.is(Items.COMPASS) || s.is(Items.NETHER_STAR)) return Kind.NAV_RIGHT;
            if (s.is(Items.PAPER) && footerRow && name.startsWith("Page ")) return Kind.PAGE;
            if (s.is(Items.HOPPER) && footerRow) return Kind.TOGGLE;
        }
        if (footerRow && hasContentRows) return Kind.ACTION;
        return Kind.CONTENT;
    }

    private int footerStart() {
        if (size <= 9) return size;
        int f = size - 9;
        for (int i = f; i < size; i++) {
            ItemStack s = stack(i);
            if (!Ec.isFiller(s) && Ec.isBold(s.getHoverName()) && (s.is(Items.BARRIER) || s.is(Items.ARROW)
                    || s.is(Items.COMPASS) || s.is(Items.NETHER_STAR) || s.is(Items.PAPER) || isPane(s))) return f;
        }
        return size;
    }

    /** Lore lines "Label: value" as a map (lower-case label -> value). */
    private static Map<String, String> loreMap(ItemStack s, List<String> order) {
        Map<String, String> m = new HashMap<>();
        for (Component c : Ec.lore(s)) {
            String t = Ec.plain(c);
            int colon = t.indexOf(':');
            if (colon <= 0) continue;
            String k = t.substring(0, colon).strip().toLowerCase(Locale.ROOT), v = t.substring(colon + 1).strip();
            if (!m.containsKey(k)) { m.put(k, v); order.add(k); }
        }
        return m;
    }

    private static final java.util.Set<String> NOT_VALUES = java.util.Set.of("click", "left-click", "right-click", "shift-click", "ctrl+q");

    private static String moneyText(String v, boolean signed) {
        String digits = Ec.money(":" + v);
        if (digits.isEmpty()) return v.toUpperCase(Locale.ROOT);
        String sign = signed && (v.startsWith("-") || v.startsWith("+")) ? v.substring(0, 1) : "";
        return sign + Ec.cur(digits);
    }

    private static boolean hasClick(ItemStack s) {
        for (Component c : Ec.lore(s)) {
            String t = Ec.plain(c).toLowerCase(Locale.ROOT);
            if (t.startsWith("click") || t.startsWith("left-click") || t.startsWith("right-click") || t.startsWith("now:")) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ rebuild (only when the menu changes)

    @Override
    protected void rebuild(Minecraft mc, Component title) {
        Font f = mc.font;
        rows.clear();
        buttons.clear();
        headers.clear();
        numSlot = -1;
        String self = mc.player == null ? "" : mc.player.getName().getString();

        sys = label(f, "SENKŌ-OS v2 // MARKET.SYS");
        yen = label(f, Ec.symPrefix());
        balWord = label(f, "BAL");
        hasBal = false;
        page = Label.EMPTY;
        right = Label.EMPTY;

        // Special boxes Economy Craft reuses everywhere
        boolean confirm = size == 9 && stack(2).is(Items.STAINED_GLASS_PANE.red()) && stack(6).is(Items.STAINED_GLASS_PANE.lime());
        boolean number = size == 27 && stack(13).is(Items.NAME_TAG) && stack(18).is(Items.STAINED_GLASS_PANE.red())
                && stack(26).is(Items.STAINED_GLASS_PANE.lime());
        String titleS = Ec.plain(title);
        spec = confirm ? new Spec(Layout.CONFIRM, upper(title), null, null, List.of(), null)
                : number ? new Spec(Layout.NUMBER, upper(title), null, null, List.of(), null)
                : spec(titleS, title);
        path = label(f, "> " + spec.path());
        if (spec.right() != null) right = label(f, spec.right());

        int footer = footerStart();
        boolean hasContentRows = footer > 0 && footer < size;
        List<Integer> content = new ArrayList<>(), actions = new ArrayList<>(), left = new ArrayList<>(), rightNav = new ArrayList<>();
        int toggle = -1;
        for (int i = 0; i < size; i++) {
            switch (kind(i, i >= footer, hasContentRows, self)) {
                case CONTENT -> content.add(i);
                case ACTION -> actions.add(i);
                case NAV_LEFT -> left.add(i);
                case NAV_RIGHT -> rightNav.add(i);
                case PAGE -> page = label(f, upper(stack(i).getHoverName()));
                case TOGGLE -> toggle = i;
                case BALANCE -> {
                    hasBal = true;
                    List<Component> l = Ec.lore(stack(i));
                    if (!l.isEmpty()) Ec.learn(Ec.plain(l.get(0)));
                    bal = label(f, l.isEmpty() ? "" : Ec.amt(Ec.money(l.get(0).getString())));
                    yen = label(f, Ec.symPrefix());
                    hits.add(new Hit(W - PAD - 90, 5, 90, 11, i));
                    // Autosell shows how many items are listed on the balance head? No: on its own line. Keep header only.
                }
                case SKIP -> {}
            }
        }

        // Sort / filter button top right: "[ SORT: RECENTLY LISTED ]" from the bold "• " option in its lore
        if (toggle >= 0 && spec.right() == null) {
            String chosen = "";
            for (Component line : Ec.lore(stack(toggle))) {
                String t = Ec.plain(line);
                if (t.startsWith("•") && Ec.isBold(line)) chosen = t.substring(1).strip().toUpperCase(Locale.ROOT);
            }
            Label l = label(f, "[ " + upper(stack(toggle).getHoverName()) + (chosen.isEmpty() ? "" : ": " + chosen) + " ]");
            int w = l.width() + 8;
            buttons.add(new Btn(toggle, l, CYAN, W - PAD - w, 21, w));
            hits.add(new Hit(W - PAD - w, 21, w, 14, toggle));
        }
        if ("SELL ITEMS / AUTOSELL".equals(spec.path())) right = label(f, "LISTED " + content.stream().filter(i -> !stack(i).is(Items.ITEM_FRAME)).count() + "/" + content.size());

        // Economy Craft puts an info item (the page's own title and a description) at the top of some pages.
        // It is not clickable, and the mockups show it as the path line, so it is left out of the list.
        final String titleUp = Ec.plain(title).toUpperCase(Locale.ROOT);
        content.removeIf(i -> {
            if (i != 4) return false;
            ItemStack s = stack(i);
            if (hasClick(s) || s.is(Items.PLAYER_HEAD)) return false;
            String n = Ec.plain(s.getHoverName()).toUpperCase(Locale.ROOT);
            boolean sameAsTitle = !n.isEmpty() && (titleUp.contains(n) || n.contains(titleUp));
            return sameAsTitle || Ec.hasColor(s.getHoverName(), ChatFormatting.YELLOW);
        });

        // Content
        switch (spec.layout()) {
            case TABLE -> buildTable(f, content, actions);
            case GRID -> buildGrid(f, content);
            case CONFIRM -> buildConfirm(f, content);
            case NUMBER -> buildNumber(f, content, actions);
        }
        hint = spec.hint() == null ? Label.EMPTY : label(f, spec.hint());
        empty = label(f, "NOTHING HERE YET.");

        // Grid screens have no action row in the mockups: their extra buttons (Edit shop...) sit in the nav bar, right side
        if (spec.layout() == Layout.GRID) { rightNav.addAll(actions); actions.clear(); }

        // Action buttons, right-aligned above the nav bar (Sell an item, Deliveries, New request, Drop all...)
        // Talon (Dec 11): hint text and action buttons centred, in a compact band just above the bottom rule
        twoRows = false;
        // band above the nav rule: [rule] G hint(7) G [buttons(14) G] [nav rule]
        hintRule = spec.hint() == null ? -1 : actions.isEmpty() ? NAV_RULE - G - 7 - G : NAV_RULE - G - 14 - G - 7 - G;
        int actY = ACT_Y;
        if (spec.layout() == Layout.TABLE || spec.layout() == Layout.GRID) {
            List<Label> ls = new ArrayList<>();
            int total = 0;
            for (int slot : actions) {
                Label l = label(f, "[ " + upper(stack(slot).getHoverName()) + " ]");
                ls.add(l);
                total += l.width() + 8;
            }
            total += Math.max(0, actions.size() - 1) * 6;
            twoRows = total > BODY_W;
            if (twoRows) {
                if (spec.layout() == Layout.TABLE) listBottom = actY - 14 - G - G;
                // Too many for one row (Autosell's 5 "Add item" slots): "How this works" right-aligned on the top row,
                // the rest left-aligned and wrapping onto a second row (Talon, Dec 11)
                int help = -1;
                for (int n = 0; n < actions.size(); n++) if (stack(actions.get(n)).is(Items.BOOK) || upper(stack(actions.get(n)).getHoverName()).startsWith("HOW ")) help = n;
                int top = actY - 14 - G, rowRight = W - PAD;
                if (help >= 0) {
                    Label hl = ls.get(help);
                    int hw = hl.width() + 8;
                    buttons.add(new Btn(actions.get(help), hl, CYAN, W - PAD - hw, top, hw));
                    hits.add(new Hit(W - PAD - hw, top, hw, 14, actions.get(help)));
                    rowRight = W - PAD - hw - 6;
                }
                int x = PAD, y = top;
                for (int n = 0; n < actions.size(); n++) {
                    if (n == help) continue;
                    int slot = actions.get(n);
                    Label l = ls.get(n);
                    int w = l.width() + 8;
                    if (x + w > (y == top ? rowRight : W - PAD)) { x = PAD; y += 14 + G; }
                    buttons.add(new Btn(slot, l, CYAN, x, y, w));
                    hits.add(new Hit(x, y, w, 14, slot));
                    x += w + 6;
                }
                actions.clear();   // placed; the list below uses twoRows for its height
            }
            int x = (W - total) / 2;
            for (int n = 0; n < actions.size(); n++) {
                int slot = actions.get(n);
                Label l = ls.get(n);
                int w = l.width() + 8;
                buttons.add(new Btn(slot, l, upper(stack(slot).getHoverName()).equals("DROP ALL") ? PINK : CYAN, x, actY, w));
                hits.add(new Hit(x, actY, w, 14, slot));
                x += w + 6;
            }
        }

        // Nav bar (confirm and number boxes place their own)
        int navY = spec.layout() == Layout.CONFIRM ? CONFIRM_RULE + G : spec.layout() == Layout.NUMBER ? NUMBER_RULE + G : BTN_Y;
        int x = PAD;
        for (int slot : left) {
            ItemStack s = stack(slot);
            String name = upper(s.getHoverName());
            boolean arrow = s.is(Items.ARROW);
            Label l = label(f, arrow ? (name.contains("PREV") ? "[ < ]" : "[ > ]") : "[ " + name + " ]");
            int w = l.width() + 8;
            buttons.add(new Btn(slot, l, arrow ? CYAN : PINK, x, navY, w));
            hits.add(new Hit(x, navY, w, 14, slot));
            x += w + 6;
        }
        int r = W - PAD;
        for (int n = rightNav.size() - 1; n >= 0; n--) {
            int slot = rightNav.get(n);
            ItemStack s = stack(slot);
            String name = upper(s.getHoverName());
            Label l = label(f, "[ " + name + " ]");
            int w = l.width() + 8;
            r -= w;
            boolean pink = s.is(Items.NETHER_STAR) || s.is(Items.STAINED_GLASS_PANE.red());
            // Main menu sits on the left in the mockups
            if (s.is(Items.NETHER_STAR)) {
                r += w;
                buttons.add(new Btn(slot, l, PINK, x, navY, w));
                hits.add(new Hit(x, navY, w, 14, slot));
                x += w + 6;
                continue;
            }
            buttons.add(new Btn(slot, l, pink ? PINK : CYAN, r, navY, w));
            hits.add(new Hit(r, navY, w, 14, slot));
            r -= 6;
        }

        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private void buildTable(Font f, List<Integer> content, List<Integer> actions) {
        Font font = f;
        List<Col> cols = spec.cols();
        colRight = new int[cols.size()];
        int rx = RIGHT;
        for (int c = cols.size() - 1; c >= 0; c--) { colRight[c] = rx; rx -= cols.get(c).width(); }
        int nameMax = rx - (PAD + 4) - 4;
        nameHeader = label(f, spec.nameHeader() == null ? "" : spec.nameHeader());
        for (Col c : cols) headers.add(label(f, c.header()));

        for (int slot : content) {
            ItemStack s = stack(slot);
            // Item-frame "Add..." spots and similar buttons inside the grid become action buttons
            if (s.is(Items.ITEM_FRAME) && Ec.isBold(s.getHoverName())) { actions.add(slot); continue; }
            List<String> order = new ArrayList<>();
            Map<String, String> lore = loreMap(s, order);
            List<Cell> cells = new ArrayList<>();
            for (Col c : cols) {
                String v;
                int color = CYAN;
                if (c.src() == Src.COUNT) v = String.valueOf(s.getCount());
                else if ("*".equals(c.label())) {
                    v = "";
                    for (String k : order) if (!NOT_VALUES.contains(k)) { v = lore.get(k); break; }
                    v = v.toUpperCase(Locale.ROOT);
                } else {
                    v = lore.getOrDefault(c.label(), "");
                    if (c.money()) v = moneyText(v, c.signed());
                    v = v.toUpperCase(Locale.ROOT);
                    if (c.label().equals("items") && !v.isEmpty() && cols.size() == 1 && c.header().isEmpty()) v = v + " ITEMS";
                }
                if (v.equals("YOU")) color = PINK;
                if (v.equals("OFFLINE")) color = DIM;
                if (c.signed() && v.startsWith("-")) color = PINK;
                cells.add(new Cell(label(f, fit(font, v, c.width() - 4)), color));
            }
            String name = Ec.rowName(s).toUpperCase(Locale.ROOT);
            rows.add(new Row(slot, Label.EMPTY, label(f, fit(font, name, nameMax)), CYAN, cells, List.of()));
        }
        listBottom = hintRule >= 0 ? hintRule - G + 2 : actions.isEmpty() ? NAV_RULE - G + 2 : ACT_Y - G + 2;
    }

    private void buildGrid(Font f, List<Integer> content) {
        listBottom = NAV_RULE - G;
        int n = 0;
        for (int slot : content) {
            rows.add(new Row(slot, label(f, String.format("%02d", ++n)), label(f, fit(f, Ec.rowName(stack(slot)).toUpperCase(Locale.ROOT), 120)), CYAN, List.of(), List.of()));
        }
        int perCol = Math.max(1, (rows.size() + 1) / 2);
        gridRowH = Math.min(36, (listBottom - 40) / perCol);
        int colW = (BODY_W - 8) / 2;
        for (int i = 0; i < rows.size(); i++) {
            int col = i / perCol, row = i % perCol;
            hits.add(new Hit(PAD + col * (colW + 8), 40 + row * gridRowH, colW, gridRowH, rows.get(i).slot()));
        }
    }

    private void buildConfirm(Font f, List<Integer> content) {
        for (int slot : content) {
            rows.add(new Row(slot, Label.EMPTY, label(f, fit(f, Ec.rowName(stack(slot)).toUpperCase(Locale.ROOT), BODY_W - 12)), CYAN, List.of(), List.of()));
            hits.add(new Hit(PAD, 38, BODY_W, 20, slot));
            break;
        }
    }

    private void buildNumber(Font f, List<Integer> content, List<Integer> actions) {
        // steps 0-3 (minus) and 5-8 (plus) become boxes; slot 4 is the value; slot 13 "Type a value"
        for (int slot = 0; slot < 9; slot++) {
            if (Ec.isFiller(stack(slot))) continue;
            int x = boxX(slot), w = slot == 4 ? 74 : 27;
            hits.add(new Hit(x, BOX_Y, w, 20, slot));
        }
        actions.removeIf(s -> s < 9);
        ItemStack v = stack(4);
        numSlot = 4;
        numName = label(f, fit(f, Ec.plain(v.getItemName()).toUpperCase(Locale.ROOT), 70));
        numValue = label(f, upper(v.getHoverName()));
        for (int slot : content) {
            if (slot == 13) {
                Label l = label(f, "[ " + upper(stack(13).getHoverName()) + " ]");
                int w = l.width() + 8;
                buttons.add(new Btn(13, l, CYAN, PAD, BOX_Y + 20 + G, w));
                hits.add(new Hit(PAD, BOX_Y + 20 + G, w, 14, 13));
            }
        }
        for (int slot = 0; slot < 9; slot++) if (slot != 4 && !Ec.isFiller(stack(slot))) rows.add(new Row(slot, Label.EMPTY, label(f, upper(stack(slot).getHoverName())), slot < 4 ? PINK : CYAN, List.of(), List.of()));
    }

    private static int boxX(int slot) {
        if (slot < 4) return PAD + slot * 29;
        if (slot == 4) return PAD + 4 * 29;
        return PAD + 4 * 29 + 76 + (slot - 5) * 29;
    }

    private static String fit(Font f, String s, int max) {
        if (max <= 0) return "";
        if (tw(f, uni(s)) <= max) return s;
        while (s.length() > 1 && tw(f, uni(s + "…")) > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ------------------------------------------------------------------ scrolling and hover

    private int listH() { return listBottom - LIST_Y; }
    private int maxScroll() { return spec != null && spec.layout() == Layout.TABLE ? Math.max(0, rows.size() * ROW_H - listH()) : 0; }

    @Override
    public void scroll(double mouseX, double mouseY, double amount) {
        scroll = Mth.clamp(scroll - (int) Math.round(amount * ROW_H * 2), 0, maxScroll());
    }

    @Override
    protected int hoveredSlotAt(double mx, double my) {
        if (spec != null && spec.layout() == Layout.TABLE && mx >= PAD && mx < PAD + BODY_W - 4 && my >= LIST_Y && my < listBottom) {
            int i = (int) ((my - LIST_Y + scroll) / ROW_H);
            return i >= 0 && i < rows.size() ? rows.get(i).slot() : -1;
        }
        return super.hoveredSlotAt(mx, my);
    }

    // ------------------------------------------------------------------ drawing (cached labels only)

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Font f, int mx, int my) {
        text(g, f, sys, PAD, 7, DIM);
        if (hasBal) {
            int r = W - PAD;
            textRight(g, f, bal, r, 7, DIM);
            textRight(g, f, yen, r - bal.width() - 1, 7, PINK);
            textRight(g, f, balWord, r - bal.width() - yen.width() - 4, 7, DIM);
        }
        text(g, f, path, PAD, 24, CYAN);
        if (right.width() > 0) textRight(g, f, right, W - PAD, 24, DIM);

        int hovered = hoveredSlotAt(mx, my);
        switch (spec.layout()) {
            case TABLE -> drawTable(g, f, hovered);
            case GRID -> drawGrid(g, f, hovered);
            case CONFIRM -> {
                dashedBox(g, PAD, BOX_Y, BODY_W, 20, 0x592EE6E6);
                if (!rows.isEmpty()) {
                    if (rows.get(0).slot() == hovered) g.fill(PAD, BOX_Y, PAD + BODY_W, BOX_Y + 20, HOVER);
                    text(g, f, rows.get(0).name(), PAD + 4, BOX_Y + 6, CYAN);
                }
                dashedRule(g, CONFIRM_RULE);
            }
            case NUMBER -> {
                for (Row r : rows) {
                    int x = boxX(r.slot());
                    if (r.slot() == hovered) g.fill(x, BOX_Y, x + 27, BOX_Y + 20, (r.nameColor() & 0x00FFFFFF) | 0x29000000);
                    hairBox(g, x, BOX_Y, 27, 20, r.nameColor());
                    text(g, f, r.name(), x + (27 - r.name().width()) / 2, BOX_Y + 6, r.nameColor());
                }
                int cx = boxX(4);
                g.fill(cx, BOX_Y, cx + 74, BOX_Y + 20, hovered == 4 ? 0x332EE6E6 : 0x1F2EE6E6);
                hairBox(g, cx, BOX_Y, 74, 20, CYAN);
                text(g, f, numName, cx + (74 - numName.width()) / 2, BOX_Y + 2, CYAN);
                text(g, f, numValue, cx + (74 - numValue.width()) / 2, BOX_Y + 11, CYAN);
                dashedRule(g, NUMBER_RULE);
            }
        }

        if (spec.layout() == Layout.TABLE || spec.layout() == Layout.GRID) {
            if (hintRule >= 0) dashedRule(g, hintRule);
            if (hint.width() > 0) text(g, f, hint, (W - hint.width()) / 2, hintRule + G, DIM);
            if (page.width() > 0) text(g, f, page, (W - page.width()) / 2, BTN_Y + 3, DIM);
        }
        for (Btn b : buttons) button(g, f, b.label(), b.x(), b.y(), b.color(), mx, my, b.slot(), false);
    }

    private void drawTable(GuiGraphicsExtractor g, Font f, int hovered) {
        text(g, f, nameHeader, PAD + 2, 37, DIM);
        for (int c = 0; c < headers.size(); c++) textRight(g, f, headers.get(c), colRight[c], 37, DIM);
        g.enableScissor(PAD, LIST_Y, PAD + BODY_W, listBottom);
        int first = scroll / ROW_H, last = Math.min(rows.size() - 1, (scroll + listH()) / ROW_H);
        for (int i = first; i <= last; i++) {
            Row r = rows.get(i);
            int y = LIST_Y + i * ROW_H - scroll;
            if (r.slot() == hovered) g.fill(PAD, y, PAD + BODY_W - 4, y + ROW_H, HOVER);
            text(g, f, r.name(), PAD + 10, y + 2, r.nameColor());
            for (int c = 0; c < r.cells().size(); c++) textRight(g, f, r.cells().get(c).text(), colRight[c], y + 2, r.cells().get(c).color());
        }
        g.disableScissor();
        if (rows.isEmpty()) text(g, f, empty, PAD + 10, LIST_Y + 2, DIM);
        int max = maxScroll();
        if (max > 0) {
            g.fill(SCROLL_X, LIST_Y, SCROLL_X + 2, listBottom, TRACK);
            int thumb = Math.max(12, listH() * listH() / (rows.size() * ROW_H));
            int ty = LIST_Y + (listH() - thumb) * scroll / max;
            g.fill(SCROLL_X, ty, SCROLL_X + 2, ty + thumb, CYAN);
        }
    }

    private void drawGrid(GuiGraphicsExtractor g, Font f, int hovered) {
        int perCol = Math.max(1, (rows.size() + 1) / 2), colW = (BODY_W - 8) / 2;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int col = i / perCol, row = i % perCol;
            int x = PAD + col * (colW + 8), y = 40 + row * gridRowH;
            if (r.slot() == hovered) g.fill(x, y, x + colW, y + gridRowH, HOVER);
            int ty = y + (gridRowH - 8) / 2;
            text(g, f, r.num(), x + 3, ty, DIM);
            text(g, f, r.name(), x + 17, ty, CYAN);
        }
        if (rows.isEmpty()) text(g, f, empty, PAD + 3, 44, DIM);
    }

    private static void dashedRule(GuiGraphicsExtractor g, int y) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        for (int x = PAD * 2; x < (W - PAD) * 2; x += 7) g.fill(x, y * 2, Math.min(x + 4, (W - PAD) * 2), y * 2 + 1, 0x5A2EE6E6);
        g.pose().popMatrix();
    }

    private static void dashedBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        int x2 = x * 2, y2 = y * 2, w2 = w * 2, h2 = h * 2;
        for (int i = 0; i < w2; i += 7) {
            g.fill(x2 + i, y2, Math.min(x2 + i + 4, x2 + w2), y2 + 1, color);
            g.fill(x2 + i, y2 + h2 - 1, Math.min(x2 + i + 4, x2 + w2), y2 + h2, color);
        }
        for (int i = 0; i < h2; i += 7) {
            g.fill(x2, y2 + i, x2 + 1, Math.min(y2 + i + 4, y2 + h2), color);
            g.fill(x2 + w2 - 1, y2 + i, x2 + w2, Math.min(y2 + i + 4, y2 + h2), color);
        }
        g.pose().popMatrix();
    }
}
