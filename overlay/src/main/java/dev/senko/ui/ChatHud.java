package dev.senko.ui;

import dev.senko.ui.mixin.ChatAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static dev.senko.ui.Draw.*;

/**
 * Senkō chat: the vanilla chat, moved to the CHAT element and restyled.
 * Closed: messages float over a light glass strip with a cyan line on the left (vanilla fade timing).
 * Open: a full glass panel (cyan top, pink bottom, cut corners, frosted glass), HH:MM timestamps in a gutter on
 * the left, a thin scrollbar, and a dark input bar with a cyan outline and a ">" prompt.
 * Names: own name cyan, other players a stable colour per name, server announcements / joins amber, advancements green.
 * Everything vanilla does (hover, click, tab-complete, history, suggestions) still works: the chat is only translated.
 */
public final class ChatHud {
	static final int GLASS = rgb(6, 8, 18), STAMP = rgb(110, 125, 150), INPUT_BG = rgb(4, 6, 14), SEP = rgb(110, 125, 150),
			TRACK = rgb(60, 70, 100), GREEN = rgb(120, 230, 150), LIGHT_BLUE = rgb(150, 200, 255);
	static final int[] PALETTE = {MG, AM, GREEN, XPC, VI, LIGHT_BLUE};
	/** Timestamp gutter, in chat units (before chat scale). */
	public static final int TS_W = 32;
	/** Room at the bottom of the panel for the input bar (GUI px). */
	static final int INPUT_ROW = 17;
	static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

	/** Set at the start of every chat pass: true while the chat screen is open. */
	public static boolean open;
	public static ChatComponent current;
	private static final Map<GuiMessage, LocalTime> times = Collections.synchronizedMap(new WeakHashMap<>());

	static Minecraft mc() { return Minecraft.getInstance(); }

	// ------------------------------------------------------------------ size and position

	static double scale() { return mc().options.chatScale().get(); }
	static int lineH() { return (int) (9.0 * (mc().options.chatLineSpacing().get() + 1.0)); }

	/** Chat text width in GUI px (F7 size, else Minecraft's setting). */
	public static int width() {
		int w = Config.get().chatW;
		return w > 0 ? w : ChatComponent.getWidth(mc().options.chatWidth().get());
	}
	/** Open-chat height in GUI px. */
	public static int heightFocused() {
		int h = Config.get().chatH;
		return h > 0 ? h : ChatComponent.getHeight(mc().options.chatHeightFocused().get());
	}
	/** Closed-chat height: Minecraft's setting, never taller than the panel. */
	public static int heightUnfocused() {
		return Math.min(heightFocused(), ChatComponent.getHeight(mc().options.chatHeightUnfocused().get()));
	}

	/** Panel size in GUI px: timestamp gutter + vanilla chat box; the lines that fit the open height + padding. */
	static float panelW() {
		double s = scale();
		int maxWidth = Mth.ceil(width() / s);
		return (float) (s * (maxWidth + 12 + TS_W));
	}
	static float panelH() {
		double s = scale();
		int lines = Math.max(1, heightFocused() / lineH());
		return (float) (s * lines * lineH()) + 6 + INPUT_ROW;
	}

	/** GUI-px translation that moves vanilla's chat box onto the CHAT element (whole physical pixels). */
	public static float[] offset(int screenHeight, boolean foreground) {
		Minecraft mc = mc();
		float W = mc.getWindow().getGuiScaledWidth() * 3f, H = mc.getWindow().getGuiScaledHeight() * 3f;
		float[] b = Layout.bounds(Layout.El.CHAT, W, H);
		float dx = b[0] / 3f + (foreground ? (float) (TS_W * scale()) : 0f);
		float dy = b[3] / 3f - 3 - INPUT_ROW - (screenHeight - 40);
		int G = Boot.guiScale();
		return new float[]{Math.round(dx * G) / (float) G, Math.round(dy * G) / (float) G};
	}

	// ------------------------------------------------------------------ closed chat: per-line glass

	/** Background of one closed-chat line (chat-local coordinates, alpha = vanilla's fade). */
	public static void lineBackground(ChatComponent.ChatGraphicsAccess g, int x0, int y0, int x1, int y1, float alpha) {
		if (open) return;                               // the open panel draws its own glass
		float a = alpha * Boot.chatAlpha();
		if (a <= 0.004f) return;
		g.fill(x0, y0, x1, y1, argb(GLASS, (int) (102 * a)));
		g.fill(x0, y0, x0 + 1, y1, argb(CY, (int) (230 * a)));
		g.fill(x0 + 1, y0, x0 + 2, y1, argb(CY, (int) (55 * a)));
		g.fill(x0 + 2, y0, x0 + 3, y1, argb(CY, (int) (20 * a)));
	}

	// ------------------------------------------------------------------ open chat: panel, scrollbar, input bar

	/** Full glass panel behind the open chat (GUI pose). */
	public static void drawPanel(GuiGraphicsExtractor gg) {
		Prof.push("senkoui");
		Prof.push("chat");
		try {
			panel(gg);
		} finally {
			QuadBatch.flush();
			Prof.pop();
			Prof.pop();
		}
	}

	private static void panel(GuiGraphicsExtractor gg) {
		Draw.g = gg;
		Draw.alpha = 1f;
		float W = gg.guiWidth() * 3f, H = gg.guiHeight() * 3f;
		float[] b = Layout.bounds(Layout.El.CHAT, W, H);
		Matrix3x2fStack p = gg.pose();
		p.pushMatrix();
		p.scale(1f / 3f);
		try {
			Draw.noTraces = true;
			strip(b[0], b[2], b[1], b[3], CY, MG, 0, 6, Draw.GLASS_A);
		} finally {
			Draw.noTraces = false;
			p.popMatrix();
		}
		// scrollbar on the right edge
		if (current == null) return;
		ChatAccessor acc = (ChatAccessor) current;
		List<GuiMessage.Line> lines = acc.senkoui$trimmed();
		int per = current.getLinesPerPage(), total = lines.size();
		if (total <= per) return;
		int G = Boot.guiScale();
		int X1 = Math.round(b[2] / 3f * G), Y0 = Math.round(b[1] / 3f * G), Y1 = Math.round(b[3] / 3f * G);
		int x = X1 - 4 * G, top = Y0 + 6 * G, bot = Y1 - 4 * G, h = bot - top;
		int th = Math.max(4 * G, h * per / total);
		int pos = acc.senkoui$scroll();
		int tb = bot - Math.round((h - th) * (pos / (float) Math.max(1, total - per)));
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		QuadBatch.fill(gg, x, top, x + G, bot, argb(TRACK, 200));
		QuadBatch.fill(gg, x, tb - th, x + G, tb, argb(CY, 255));
		QuadBatch.fill(gg, x - 1, tb - th, x, tb, argb(CY, 60));
		QuadBatch.fill(gg, x + G, tb - th, x + G + 1, tb, argb(CY, 60));
		p.popMatrix();
	}

	/** Input bar box (GUI px): bottom of the chat panel, 4 px in from its sides, just above the pink line. */
	public static int[] inputBox() {
		Minecraft mc = mc();
		float W = mc.getWindow().getGuiScaledWidth() * 3f, H = mc.getWindow().getGuiScaledHeight() * 3f;
		float[] b = Layout.bounds(Layout.El.CHAT, W, H);
		int x0 = Math.round(b[0] / 3f) + 4, x1 = Math.round(b[2] / 3f) - 4, y1 = Math.round(b[3] / 3f) - 3;
		return new int[]{x0, y1 - 13, x1, y1};
	}

	/** Moves vanilla's input field into the input bar (text 3 px below the box top, after the ">" prompt). */
	public static void placeInput(net.minecraft.client.gui.components.EditBox input) {
		int[] r = inputBox();
		int x = r[0] + 10, y = r[1] + 3, w = Math.max(20, r[2] - x - 3);
		if (input.getX() != x) input.setX(x);
		if (input.getY() != y) input.setY(y);
		if (input.getWidth() != w) input.setWidth(w);
	}

	/** The chat input bar: dark box, 1px cyan outline, ">" prompt (drawn at the bottom of the chat panel). */
	public static void inputBar(GuiGraphicsExtractor gg) {
		int[] r = inputBox();
		int x0 = r[0], y0 = r[1], x1 = r[2], y1 = r[3];
		int G = Boot.guiScale();
		QuadBatch.fill(gg, x0, y0, x1, y1, argb(INPUT_BG, 235));
		Matrix3x2fStack p = gg.pose();
		p.pushMatrix();
		p.scale(1f / G);
		int X0 = x0 * G, Y0 = y0 * G, X1 = x1 * G, Y1 = y1 * G;
		int c = argb(CY, 255);
		QuadBatch.fill(gg, X0, Y0, X1, Y0 + 1, c);
		QuadBatch.fill(gg, X0, Y1 - 1, X1, Y1, c);
		QuadBatch.fill(gg, X0, Y0, X0 + 1, Y1, c);
		QuadBatch.fill(gg, X1 - 1, Y0, X1, Y1, c);
		QuadBatch.fill(gg, X0, Y0 - 1, X1, Y0, argb(CY, 45));
		QuadBatch.fill(gg, X0, Y1, X1, Y1 + 1, argb(CY, 45));
		p.popMatrix();
		gg.text(mc().font, Draw.plex(">"), x0 + 3, y0 + 3, argb(CY, 255), true);
		QuadBatch.flush();
	}

	/** Glass colour for the command suggestion / usage boxes. */
	public static int suggestionFill() { return argb(GLASS, 214); }

	// ------------------------------------------------------------------ timestamps

	public static void received(GuiMessage m) { times.putIfAbsent(m, LocalTime.now()); }

	/** Formatted "HH:MM" per message, so each visible line doesn't re-format its time every frame. */
	private static final Map<GuiMessage, String> stamps = Collections.synchronizedMap(new WeakHashMap<>());

	public static String stamp(GuiMessage m) {
		String s = stamps.get(m);
		if (s != null) return s;
		LocalTime t = times.get(m);
		if (t == null) {
			int ticks = mc().gui.hud.getGuiTicks() - m.addedTime();
			t = LocalTime.now().minusNanos(Math.max(0, ticks) * 50_000_000L);
			times.putIfAbsent(m, t);                     // remember it, so the minute can't flip on a later frame
		}
		s = t.format(HHMM);
		stamps.put(m, s);
		return s;
	}

	/** Whether the line at page index i is the first (top) line of its message. */
	public static boolean firstLine(GuiMessage.Line line, int i) {
		if (current == null) return true;
		ChatAccessor acc = (ChatAccessor) current;
		List<GuiMessage.Line> lines = acc.senkoui$trimmed();
		int k = i + acc.senkoui$scroll() + 1;
		return k >= lines.size() || lines.get(k).parent() != line.parent();
	}

	// ------------------------------------------------------------------ names

	/** Restyles vanilla chat formats (player chat, announcements, joins, advancements); everything else is untouched. */
	public static Component restyle(Component c) {
		try {
			if (!(c.getContents() instanceof TranslatableContents tc)) return c;
			String key = tc.getKey();
			Object[] args = tc.getArgs();
			switch (key) {
				case "chat.type.text" -> {
					if (args.length < 2) return c;
					Component name = asComponent(args[0]);
					return wrap(c, Component.empty().append(colorName(name, nameColor(name.getString()))).append(sep()).append(asComponent(args[1])));
				}
				case "chat.type.announcement" -> {
					if (args.length < 2) return c;
					Component name = asComponent(args[0]);
					MutableComponent n = Component.literal("[").withColor(AM).append(colorName(name, AM)).append(Component.literal("]").withColor(AM));
					return wrap(c, Component.empty().append(n).append(sep()).append(asComponent(args[1])));
				}
				case "multiplayer.player.joined", "multiplayer.player.joined.renamed", "multiplayer.player.left" -> {
					return c.getStyle().getColor() == null || isYellow(c.getStyle().getColor()) ? c.copy().withStyle(c.getStyle().withColor(AM)) : c;
				}
				default -> {
					if (key.startsWith("chat.type.advancement.") && c.getStyle().getColor() == null) return c.copy().withStyle(c.getStyle().withColor(GREEN));
					return c;
				}
			}
		} catch (Throwable t) {
			return c;
		}
	}

	private static boolean isYellow(TextColor col) { return col.getValue() == 0xFFFF55; }
	private static Component sep() { return Component.literal(" > ").withColor(SEP); }
	private static Component asComponent(Object o) { return o instanceof Component k ? k : Component.literal(String.valueOf(o)); }

	/** Keeps the original style (click / hover / insertion) and siblings; only the content is rebuilt. */
	private static Component wrap(Component original, MutableComponent body) {
		MutableComponent out = body.withStyle(original.getStyle());
		for (Component s : original.getSiblings()) out.append(s);
		return out;
	}

	/** The name with its own style kept (hover card, click to message); colour set unless the server gave one. */
	private static Component colorName(Component name, int rgb) {
		Style st = name.getStyle();
		if (st.getColor() != null && !name.getSiblings().isEmpty()) return name;
		if (st.getColor() != null) return name;
		return name.copy().withStyle(st.withColor(rgb));
	}

	static int nameColor(String name) {
		var p = mc().player;
		if (p != null && p.getName().getString().equalsIgnoreCase(name)) return CY;
		return PALETTE[Math.floorMod(name.toLowerCase(java.util.Locale.ROOT).hashCode(), PALETTE.length)];
	}

	// ------------------------------------------------------------------ edit screen

	/** Preview card for the edit screen: the open panel with three sample lines. */
	public static void drawPreview(GuiGraphicsExtractor gg) {
		drawPanel(gg);
		float W = gg.guiWidth() * 3f, H = gg.guiHeight() * 3f;
		float[] b = Layout.bounds(Layout.El.CHAT, W, H);
		var font = mc().font;
		double s = scale();
		int x = Math.round(b[0] / 3f), bottom = Math.round(b[3] / 3f) - 3 - INPUT_ROW;
		String[][] rows = {{"12:04", "Senko", " > ", "systems online"}, {"12:05", "Patrick", " > ", "nice hud"}, {"12:05", "[Server]", " > ", "welcome to Senko Bay"}};
		int[] cols = {CY, nameColor("Patrick"), AM};
		Matrix3x2fStack p = gg.pose();
		p.pushMatrix();
		p.translate(x, bottom);
		p.scale((float) s);
		for (int i = 0; i < rows.length; i++) {
			int y = -(rows.length - i) * lineH() + 1;
			gg.text(font, Draw.plex(rows[i][0]), 4, y, argb(STAMP, 255), true);
			int tx = 4 + TS_W;
			gg.text(font, Draw.plex(rows[i][1]), tx, y, argb(cols[i], 255), true);
			tx += Draw.pw(rows[i][1]);
			gg.text(font, Draw.plex(rows[i][2]), tx, y, argb(SEP, 255), true);
			tx += Draw.pw(rows[i][2]);
			gg.text(font, Draw.plex(rows[i][3]), tx, y, argb(0xFFFFFF, 255), true);
		}
		p.popMatrix();
		inputBar(gg);
	}

	private ChatHud() {}
}
