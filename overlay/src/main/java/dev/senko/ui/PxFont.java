package dev.senko.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Pixel-exact text for the HUD (2.2.0-a.2), the same recipe as the Market screens: each face/size is its own TTF font
 * at oversample 1 (font/px/*.json, tools/make_px_fonts.py), drawn with 1 font unit = 1 screen pixel, so glyphs are
 * rasterized at their real size with light hinting and never resampled. Characters are placed one by one like Chrome:
 * fixed advances, letter-spacing after each, every glyph snapped to a whole pixel. All coordinates here are screen px.
 */
public final class PxFont {
	private PxFont() {}

	public enum Face {
		KODE("kode", 0.6f), TEKM("tekm", 0f), TEKB("tekb", 0f);
		final String id; final float mono;
		Face(String id, float mono) { this.id = id; this.mono = mono; }
	}

	/** A loaded size: the font to draw with and the scale from its size to the size asked for (1 when exact). */
	record Res(FontDescription desc, float scale, float em) {}

	private static final Map<String, Boolean> EXISTS = new HashMap<>();
	private static final Map<String, Res> RES = new HashMap<>();

	private static boolean exists(Face f, int thirds) {
		String key = f.id + "_" + thirds;
		return EXISTS.computeIfAbsent(key, k -> Minecraft.getInstance().getResourceManager()
				.getResource(SenkoUi.id("font/px/" + k + ".json")).isPresent());
	}

	/** The font for this face at em screen px: the exact size if generated, else the nearest one scaled. */
	static Res res(Face f, float em) {
		int t = Math.max(3, Math.round(em * 3));
		String key = f.id + t;
		Res r = RES.get(key);
		if (r != null) return r;
		int best = -1;
		for (int d = 0; d <= 360 && best < 0; d++) {
			if (exists(f, t + d)) best = t + d;
			else if (t - d >= 3 && exists(f, t - d)) best = t - d;
		}
		if (best < 0) best = 45;
		r = new Res(new FontDescription.Resource(SenkoUi.id("px/" + f.id + "_" + best)), t / (float) best, t / 3f);
		RES.put(key, r);
		return r;
	}

	/** Forget cached lookups (after a resource reload). */
	public static void reset() { EXISTS.clear(); RES.clear(); GLYPH.clear(); ADV.clear(); }

	private static final Map<FontDescription, Map<Integer, Component>> GLYPH = new HashMap<>();
	private static final Map<FontDescription, Map<Integer, Float>> ADV = new HashMap<>();

	private static Component glyph(Res r, int cp) {
		return GLYPH.computeIfAbsent(r.desc, k -> new HashMap<>()).computeIfAbsent(cp,
				c -> Component.literal(new String(Character.toChars(c))).withStyle(Style.EMPTY.withFont(r.desc)));
	}

	/** Advance of one character in screen px. */
	static float adv(Face f, Res r, int cp) {
		if (f.mono > 0 && cp < 0x2E80) return f.mono * r.em;
		Float a = ADV.computeIfAbsent(r.desc, k -> new HashMap<>()).get(cp);
		if (a == null) {
			a = Minecraft.getInstance().font.getSplitter().stringWidth(glyph(r, cp));
			ADV.get(r.desc).put(cp, a);
		}
		return a * r.scale;
	}

	/** Width in screen px, without the letter-spacing after the last character. */
	public static float width(Face f, float em, String s, float ls) {
		if (s.isEmpty()) return 0;
		Res r = res(f, em);
		float w = 0;
		int n = 0;
		for (int i = 0; i < s.length(); ) {
			int cp = s.codePointAt(i);
			w += adv(f, r, cp) + ls;
			i += Character.charCount(cp);
			n++;
		}
		return n == 0 ? 0 : w - ls;
	}

	/** Per-character color for a styled run (null = one color). */
	public interface Colors { int at(int index); }

	/**
	 * Draws s with its left edge at screen x and its baseline on screen row baseline. argb includes alpha.
	 * The pose is left as it was.
	 */
	public static void draw(GuiGraphicsExtractor g, Face f, float em, String s, float x, int baseline, int argb, float ls, Colors colors) {
		if (s.isEmpty() || (argb >>> 24) < 4) return;
		Res r = res(f, em);
		Font font = Minecraft.getInstance().font;
		int G = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		Matrix3x2fStack p = g.pose();
		p.pushMatrix();
		p.identity();
		p.scale(1f / G);
		float cx = x;
		int idx = 0;
		for (int i = 0; i < s.length(); ) {
			int cp = s.codePointAt(i);
			if (cp != ' ') {
				int c = colors == null ? argb : (colors.at(idx) & 0xFFFFFF) | (argb & 0xFF000000);
				if (r.scale == 1f) g.text(font, glyph(r, cp), Math.round(cx), baseline - 7, c, false);
				else {
					p.pushMatrix();
					p.translate(Math.round(cx), baseline);
					p.scale(r.scale);
					g.text(font, glyph(r, cp), 0, -7, c, false);
					p.popMatrix();
				}
			}
			cx += adv(f, r, cp) + ls;
			i += Character.charCount(cp);
			idx++;
		}
		p.popMatrix();
	}
}
