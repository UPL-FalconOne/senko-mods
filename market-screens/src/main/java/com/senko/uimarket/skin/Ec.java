package com.senko.uimarket.skin;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads what Economy Craft put on its menu items (names and lore). Pure functions, no state. */
final class Ec {
    private Ec() {}

    private static final Pattern MONEY = Pattern.compile("\\d[\\d,.\\u00a0]*[kKmMbB]?");

    /** Economy Craft fills empty spots with a gray glass pane named "". */
    static boolean isFiller(ItemStack s) {
        return s.isEmpty() || (s.is(Items.STAINED_GLASS_PANE.gray()) && s.getHoverName().getString().isBlank());
    }

    /** True for characters Unifont can't draw: resource-pack icon glyphs live in the private-use areas. */
    static boolean isIconChar(int cp) { return (cp >= 0xE000 && cp <= 0xF8FF) || cp >= 0xF0000; }

    /** Text of a component without icon glyphs (parts in a resource-pack font, or private-use characters), trimmed. */
    static String plain(Component c) {
        StringBuilder sb = new StringBuilder();
        c.visit((Style st, String txt) -> {
            if (st.getFont().equals(net.minecraft.network.chat.FontDescription.DEFAULT))
                txt.codePoints().filter(cp -> !isIconChar(cp)).forEach(sb::appendCodePoint);
            return Optional.empty();
        }, Style.EMPTY);
        return clean(sb.toString()).strip();
    }

    private static final Pattern LEGACY_CODE = Pattern.compile("\u00a7.?");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    /**
     * Strips what makes names look different from each other: legacy colour codes (a section sign plus one character,
     * which other mods put in names for rarity colours and which our upper-casing would turn into stray letters),
     * invisible/format characters, odd space characters and icon glyphs. Runs of spaces become one space.
     */
    static String clean(String t) {
        t = LEGACY_CODE.matcher(t).replaceAll("");
        StringBuilder sb = new StringBuilder(t.length());
        t.codePoints().forEach(cp -> {
            int type = Character.getType(cp);
            if (isIconChar(cp) || type == Character.CONTROL || type == Character.FORMAT
                    || type == Character.UNASSIGNED || type == Character.PRIVATE_USE || type == Character.SURROGATE) return;
            sb.appendCodePoint(Character.isWhitespace(cp) || Character.isSpaceChar(cp) ? ' ' : cp);
        });
        return SPACES.matcher(sb).replaceAll(" ");
    }

    /**
     * Name for a list row. Enchanted books show their enchantments ("FIRE ASPECT II") and music discs
     * their song ("C418 - CAT"), since every book and disc otherwise has the same name.
     */
    static String rowName(ItemStack s) {
        // A custom name that differs from the item's own name wins (e.g. the "Discs" category icon is a music disc)
        if (s.has(DataComponents.CUSTOM_NAME)) {
            String custom = plain(s.getHoverName());
            if (!custom.isEmpty() && !custom.equalsIgnoreCase(plain(s.getItemName()))) return custom;
        }
        net.minecraft.world.item.enchantment.ItemEnchantments stored = s.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null && !stored.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (var e : stored.entrySet()) {
                String n = plain(net.minecraft.world.item.enchantment.Enchantment.getFullname(e.getKey(), e.getIntValue()));
                if (n.isEmpty()) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(n);
            }
            if (sb.length() > 0) return sb.toString();
        }
        var song = net.minecraft.world.item.JukeboxSong.fromStack(s);
        if (song.isPresent()) {
            String n = plain(song.get().value().description());
            if (!n.isEmpty()) return n;
        }
        return plain(s.getHoverName());
    }

    static List<Component> lore(ItemStack s) {
        ItemLore l = s.get(DataComponents.LORE);
        return l == null ? List.of() : l.lines();
    }

    /** First money amount in a line, digits only (the skin draws its own 両). Empty if none. */
    static String money(String line) {
        int colon = line.indexOf(':');
        Matcher m = MONEY.matcher(colon >= 0 ? line.substring(colon) : line);
        if (!m.find()) return "";
        String v = m.group().replace(' ', ' ').trim();
        while (!v.isEmpty() && (v.endsWith(",") || v.endsWith("."))) v = v.substring(0, v.length() - 1);
        return v;
    }

    // Currency symbol as Economy Craft formats it (Currency Symbol + Symbol Position settings), learned from balance lines.
    static String sym = "\u4e21";
    static boolean symSuffix = false;

    /** Reads the symbol from a "Balance: X" line, e.g. "Balance: 両12,480" or "Balance: 12,480 coins". */
    static void learn(String line) {
        int colon = line.indexOf(':');
        String v = (colon >= 0 ? line.substring(colon + 1) : line).strip();
        Matcher m = MONEY.matcher(v);
        if (!m.find()) return;
        String pre = v.substring(0, m.start()).replace("-", "").strip();
        String post = v.substring(m.end()).strip();
        if (!pre.isEmpty()) { sym = pre; symSuffix = false; }
        else if (!post.isEmpty()) { sym = post; symSuffix = true; }
        else { sym = ""; symSuffix = false; }
    }

    /** Symbol for the separate pink label drawn before an amount (empty when the symbol goes after). */
    /** The learned currency symbol and whether it goes after the number. */
    static String sym() { return sym; }
    static boolean symAfter() { return symSuffix; }

    static String symPrefix() { return symSuffix ? "" : sym; }

    /** Amount text to draw after the pink prefix label: adds the symbol when it goes after the number. */
    static String amt(String digits) {
        if (digits.isEmpty() || !symSuffix || sym.isEmpty()) return digits;
        return digits + (Character.isLetter(sym.codePointAt(0)) ? " " : "") + sym;
    }

    /** Full money text with the symbol in its place. */
    static String cur(String digits) {
        if (digits.isEmpty()) return "";
        return symSuffix ? amt(digits) : sym + digits;
    }

    static boolean anyLoreContains(ItemStack s, String needle) {
        for (Component c : lore(s)) if (c.getString().contains(needle)) return true;
        return false;
    }

    /** True if any part of the line has this colour (Economy Craft colour-codes states, e.g. GREEN = ready). */
    static boolean hasColor(Component line, ChatFormatting f) {
        TextColor want = TextColor.fromLegacyFormat(f);
        return line.visit((Style st, String txt) -> {
            if (!txt.isBlank() && want.equals(st.getColor())) return Optional.of(Boolean.TRUE);
            return Optional.empty();
        }, Style.EMPTY).isPresent();
    }

    static boolean isBold(Component line) {
        return line.visit((Style st, String txt) -> {
            if (txt.chars().anyMatch(Character::isLetterOrDigit) && st.isBold()) return Optional.of(Boolean.TRUE);
            return Optional.empty();
        }, Style.EMPTY).isPresent();
    }
}
