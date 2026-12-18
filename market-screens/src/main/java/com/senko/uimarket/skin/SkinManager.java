package com.senko.uimarket.skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Set;

/**
 * Decides whether the open chest menu is an Economy Craft screen we skin, and keeps that skin up to date.
 *
 * Cost per frame while any container is open: one reference compare and one int compare.
 * The menu's state id changes every time the server sends new slot contents, so detection and
 * rebuild run only then (a few times per click at most), never per frame or per tick.
 */
public final class SkinManager {
    private SkinManager() {}

    /** Economy Craft's hub title ("economycraft.hub.title"). Add other languages here if the server uses them. */
    private static final Set<String> HUB_TITLES = Set.of("EconomyCraft");
    /** Shop item lore line text ("economycraft.shop.action.buy_one"), English server language. */
    private static final String SHOP_BUY_ONE = "Buy 1x";

    private static Screen screen;
    private static Skin skin;
    private static int lastState = Integer.MIN_VALUE;

    private static final HubSkin HUB = new HubSkin();
    private static final ShopListSkin SHOP_LIST = new ShopListSkin();
    private static final PageSkin PAGES = new PageSkin();
    private static final BlankSkin BLANK = new BlankSkin();
    private static final SellSkin SELL = new SellSkin();
    private static final SearchSkin SEARCH = new SearchSkin();

    /** The screen a skin is showing on (the search skin reads the anvil's text field from it). */
    public static Screen screen() { return screen; }

    // Last click on a skinned menu (for HoldScreen): when, and whether it was a Back/Close (barrier) button
    private static long lastClickMs;
    private static boolean lastClickClose;

    public static void noteClick(ItemStack clicked) {
        lastClickMs = System.currentTimeMillis();
        lastClickClose = clicked.is(Items.BARRIER);
    }

    /** True right after a non-close button click, when Economy Craft may be closing the menu to open another. */
    public static boolean expectingNextMenu() {
        return !lastClickClose && System.currentTimeMillis() - lastClickMs < 1000;
    }
    private static long lastSkinned;
    /** The Sell menu takes items from your inventory into its slots, so it keeps the normal chest look for now. */
    private static final Set<String> VANILLA_TITLES = Set.of();

    public static Skin active(AbstractContainerScreen<?> s) {
        if (s != screen) {
            screen = s;
            skin = null;
            lastState = Integer.MIN_VALUE;
        }
        if (!(s instanceof ContainerScreen) && !(s instanceof net.minecraft.client.gui.screens.inventory.AnvilScreen)) return null;
        AbstractContainerMenu menu = s.getMenu();
        int state = menu.getStateId();
        if (state != lastState) {
            lastState = state;
            Skin before = skin;
            skin = detect(s, menu);
            // Economy Craft opens the next menu before it sends what is in it. For that moment the menu is empty,
            // so it would flash as a plain chest: if we were just showing a skin, show an empty Senko panel instead.
            if (skin == null && System.currentTimeMillis() - lastSkinned < 1500 && allEmpty(menu)) {
                BLANK.bind(menu, Math.max(0, menu.slots.size() - 36));
                skin = BLANK;
            }
            if (skin != null) {
                if (skin != before) skin.opened();             // fresh screen: reset scroll position
                skin.refresh(Minecraft.getInstance(), s.getTitle());
            }
        }
        if (skin != null && (s.width < Skin.W || s.height < Skin.H)) return null;   // window too small: show the normal chest
        if (skin != null && skin != BLANK) lastSkinned = System.currentTimeMillis();
        return skin;
    }

    public static void forget(Screen s) {
        if (s == screen && skin == HUB) HUB.startClose();
        if (s == screen) { screen = null; skin = null; lastState = Integer.MIN_VALUE; }
    }

    private static Skin detect(AbstractContainerScreen<?> s, AbstractContainerMenu menu) {
        int size = menu.slots.size() - 36;                     // Economy Craft adds the 36 player inventory slots last
        if (s instanceof net.minecraft.client.gui.screens.inventory.AnvilScreen) {
            // Economy Craft's typing box: paper in, result named "Search: ..." with a "Type in the field above" / "Click here to confirm" hint
            if (size != 3 || !item(menu, 0).is(Items.PAPER)) return null;
            for (net.minecraft.network.chat.Component c : Ec.lore(item(menu, 2))) {
                String t = Ec.plain(c);
                if (t.startsWith("Type in the field") || t.startsWith("Click here to confirm")) { SEARCH.bind(menu, size); return SEARCH; }
            }
            return null;
        }
        if (size == 54 && "Sell".equals(s.getTitle().getString()) && Ec.isBold(item(menu, 53).getHoverName())) { SELL.bind(menu, size); return SELL; }
        if (size < 9 || size > 54 || size % 9 != 0) return null;
        String title = s.getTitle().getString();

        if (size == 45 && HUB_TITLES.contains(title)) {
            HUB.bind(menu, size);
            return HUB;
        }

        // Shop item list: footer row = balance, sort (hopper), ..., back, search; items say "Left-click: Buy 1x".
        int f = size - 9;
        if (f >= 9 && item(menu, f + 1).is(Items.HOPPER) && !Ec.isFiller(item(menu, f + 7)) && !Ec.isFiller(item(menu, f + 8))) {
            for (int i = 0; i < f; i++) {
                if (Ec.anyLoreContains(item(menu, i), SHOP_BUY_ONE)) {
                    SHOP_LIST.bind(menu, size);
                    return SHOP_LIST;
                }
            }
        }
        // Every other Economy Craft menu: it always has at least one of its bold-named buttons.
        if (!VANILLA_TITLES.contains(title) && hasEcButton(menu, size)) {
            PAGES.bind(menu, size);
            return PAGES;
        }
        return null;   // anything else (other mods' chests, real chests) stays normal
    }

    private static boolean allEmpty(AbstractContainerMenu menu) {
        int n = Math.max(0, menu.slots.size() - 36);
        for (int i = 0; i < n; i++) if (!item(menu, i).isEmpty()) return false;
        return true;
    }

    private static boolean hasEcButton(AbstractContainerMenu menu, int size) {
        for (int i = 0; i < size; i++) {
            ItemStack s = item(menu, i);
            if (s.isEmpty() || !s.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) continue;
            if (!(s.is(Items.BARRIER) || s.is(Items.ARROW) || s.is(Items.COMPASS) || s.is(Items.NETHER_STAR)
                    || s.is(Items.STAINED_GLASS_PANE.red()) || s.is(Items.STAINED_GLASS_PANE.lime()))) continue;
            if (Ec.isBold(s.getHoverName())) return true;
        }
        return false;
    }

    private static ItemStack item(AbstractContainerMenu m, int i) { return m.getSlot(i).getItem(); }
}
