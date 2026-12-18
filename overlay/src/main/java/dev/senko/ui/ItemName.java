package dev.senko.ui;

import dev.senko.ui.mixin.HudAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static dev.senko.ui.Draw.*;

/** Reskin of the vanilla "held item name" popup shown when switching items: icon + styled name on a glass strip. */
public final class ItemName {
	static final float H = 34, SIDE = 16, GAP = 10, TEXT_PX = 21, LS = 0.5f;   // mock .pop: Tektur 500 21px, letter-spacing .5, gap 10

	/** What to show right now: the stack and the fade (0..1), or null if nothing. */
	record View(ItemStack stack, Component name, float fade) {}

	static boolean editing() { return Minecraft.getInstance().gui.screen() instanceof EditScreen; }

	/** Same component vanilla builds: hover name in the rarity color, italic when renamed. */
	// name() and dominantColor() are asked for several times per frame while the popup shows; the result for the same
	// stack is reused within a game tick.
	private static ItemStack nameStack;
	private static long nameTick = Long.MIN_VALUE;
	private static Component nameValue;
	private static Component domFor;
	private static int domValue;

	static Component name(ItemStack st) {
		if (st == nameStack && nameTick == SenkoUi.ticks) return nameValue;
		nameValue = buildName(st);
		nameStack = st;
		nameTick = SenkoUi.ticks;
		return nameValue;
	}

	private static Component buildName(ItemStack st) {
		MutableComponent c = Component.empty().append(st.getHoverName()).withStyle(st.getRarity().color());
		if (st.has(DataComponents.CUSTOM_NAME)) c.withStyle(ChatFormatting.ITALIC);
		return clean(c);
	}

	static boolean pua(int cp) {
		return (cp >= 0xE000 && cp <= 0xF8FF) || (cp >= 0xF0000 && cp <= 0xFFFFD) || (cp >= 0x100000 && cp <= 0x10FFFD);
	}

	/**
	 * The popup shows the plain name only: icon glyphs other packs/mods put in names (Private Use Area characters, or
	 * text in a non-default font, e.g. ToolTips Stylized badges) are dropped, legacy section-sign color codes are turned
	 * into real styles, and spaces are collapsed and trimmed. Colors and styles of the remaining text are kept.
	 */
	static Component clean(Component in) {
		java.util.List<Style> styles = new java.util.ArrayList<>();
		java.util.List<StringBuilder> texts = new java.util.ArrayList<>();
		boolean[] space = {true};   // true at the start, so leading spaces are dropped
		in.visit((FormattedText.StyledContentConsumer<Void>) (style, text) -> {
			var font = style.getFont();
			if (font != null && !font.equals(net.minecraft.network.chat.FontDescription.DEFAULT)) return Optional.empty();
			Style cur = style;
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < text.length(); ) {
				int cp = text.codePointAt(i);
				i += Character.charCount(cp);
				if (cp == '§' && i < text.length()) {             // legacy formatting code
					ChatFormatting f = ChatFormatting.getByCode(text.charAt(i));
					i++;
					if (f != null) {
						if (sb.length() > 0) { styles.add(cur); texts.add(sb); sb = new StringBuilder(); }
						cur = f == ChatFormatting.RESET ? style : cur.applyLegacyFormat(f);
					}
					continue;
				}
				if (pua(cp) || Character.getType(cp) == Character.PRIVATE_USE) continue;
				if (Character.isWhitespace(cp)) {
					if (!space[0]) { sb.append(' '); space[0] = true; }
					continue;
				}
				sb.appendCodePoint(cp);
				space[0] = false;
			}
			if (sb.length() > 0) { styles.add(cur); texts.add(sb); }
			return Optional.empty();
		}, Style.EMPTY);
		// trim trailing spaces
		for (int i = texts.size() - 1; i >= 0; i--) {
			StringBuilder sb = texts.get(i);
			while (sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ') sb.setLength(sb.length() - 1);
			if (sb.length() > 0) break;
		}
		MutableComponent out = Component.empty();
		for (int i = 0; i < texts.size(); i++) if (texts.get(i).length() > 0) out.append(Component.literal(texts.get(i).toString()).setStyle(styles.get(i)));
		return out.getSiblings().isEmpty() ? in : out;   // never blank: fall back to the original name
	}

	static View view() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return null;
		if (editing()) {
			ItemStack held = mc.player.getInventory().getSelectedItem();
			if (!held.isEmpty()) return new View(held, name(held), 1f);
			return new View(new ItemStack(Items.NETHERITE_SWORD),
					Component.literal("Zanshin, Edge of the Blackout").withStyle(s -> s.withColor(0xE6CC80)), 1f);
		}
		HudAccessor hud = (HudAccessor) mc.gui.hud;
		int timer = hud.senkoui$getToolHighlightTimer();
		ItemStack last = hud.senkoui$getLastToolHighlight();
		if (timer <= 0 || last == null || last.isEmpty()) return null;
		int a = Math.min(255, (int) (timer * 256f / 10f));   // vanilla's fade
		if (a <= 0) return null;
		return new View(last, name(last), a / 255f);
	}

	/** Local width (design px at this element's scale) of the content, so the strip hugs the name. */
	public static float width() {
		View v = view();
		Component c = v == null ? Component.literal("Item") : v.name;
		int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		float s = Config.get().itemName.scale;
		float physPer = s / 3f * G;
		String plain = (String) Draw.flat(c, 0xFFFFFF)[0];
		float tw = PxFont.width(PxFont.Face.TEKM, TEXT_PX * physPer, plain, LS * physPer) / physPer;
		return Math.round(SIDE + iconSize() + GAP + tw + SIDE);
	}

	static float iconSize() { return 24; }

	/** Dominant (most characters) color of the styled name; white for plain common items. */
	static int dominantColor(Component c) {
		if (c == domFor) return domValue;
		domValue = countColors(c);
		domFor = c;
		return domValue;
	}

	private static int countColors(Component c) {
		Map<Integer, Integer> count = new HashMap<>();
		c.visit((FormattedText.StyledContentConsumer<Void>) (style, text) -> {
			TextColor tc = style.getColor();
			int col = tc == null ? 0xFFFFFF : tc.getValue() & 0xFFFFFF;
			int n = text.strip().length();
			if (n > 0) count.merge(col, n, Integer::sum);
			return Optional.empty();
		}, Style.EMPTY);
		int best = 0xFFFFFF, bn = -1;
		for (var e : count.entrySet()) if (e.getValue() > bn) { bn = e.getValue(); best = e.getKey(); }
		return best;
	}

	static void draw() {
		View v = view();
		if (v == null) return;
		float w = width();
		float prev = Draw.alpha;
		Draw.alpha = prev * v.fade;
		try {
			int dom = dominantColor(v.name);
			int line = dom == 0xFFFFFF ? CY : dom;
			strip(0, w, 0, H, line, 0);
			float cy = H / 2f + 1;   // centered in the area under the 2px top line
			// icon: g.item can't fade, so it shows while the popup is mostly visible
			if (v.fade > 0.35f) {
				int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
				float physPer = pose().m00() * G;
				float target = iconSize() * physPer;
				float size = target >= 16 ? (float) Math.floor(target / 16f) * 16f : Math.max(4, Math.round(target));
				org.joml.Vector2f p = pose().transformPosition(SIDE + iconSize() / 2f, cy, new org.joml.Vector2f());
				int X = Math.round(p.x * G - size / 2f), Y = Math.round(p.y * G - size / 2f);
				Matrix3x2fStack ps = pose();
				ps.pushMatrix();
				ps.identity();
				ps.translate(X / (float) G, Y / (float) G);
				ps.scale(size / 16f / G);
				g.item(v.stack, 0, 0);
				ps.popMatrix();
			}
			if (Draw.alpha * 255 >= 8) {
				float dprev = Draw.decode, cp = Fx.cipher("item_name", v.name.getString(), 0.45f);   // cipher reveal per new name
				if (!Float.isNaN(cp)) Draw.decode = cp;
				Draw.compFont = TEKTUR;
				Draw.ls = LS;
				try { textComp(v.name, TEXT_PX, SIDE + iconSize() + GAP, cy, 255, false); }
				finally { Draw.decode = dprev; Draw.compFont = KODE; Draw.ls = 0; }
			}
		} finally {
			Draw.alpha = prev;
		}
	}

	private ItemName() {}
}
