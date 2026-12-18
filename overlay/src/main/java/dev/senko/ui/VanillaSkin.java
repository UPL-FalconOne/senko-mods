package dev.senko.ui;

import com.mojang.blaze3d.audio.ListenerTransform;
import dev.senko.ui.mixin.BossOverlayAccessor;
import dev.senko.ui.mixin.HudAccessor;
import dev.senko.ui.mixin.TabListAccessor;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static dev.senko.ui.Draw.*;

/**
 * Overlay 2.2.0: the vanilla HUD pieces in the Market look. Boss bars, action bar, titles, scoreboard sidebar,
 * tab list, sound subtitles, crosshair, jump bar and toast backgrounds. Each one has a Config toggle and falls back to
 * vanilla when it is off (or for spectators). Everything is drawn on the 3x design canvas like the frames.
 */
public final class VanillaSkin {
	private VanillaSkin() {}

	static boolean on() {
		Minecraft mc = Minecraft.getInstance();
		return !HudRenderer.useVanilla() && !mc.gui.hud.isHidden();
	}

	private static Matrix3x2fStack begin(GuiGraphicsExtractor g, String key) {
		Draw.g = g;
		Draw.alpha = 1f;
		Fx.cur = key;
		Fx.pulsePeriod = 5f;
		Matrix3x2fStack p = g.pose();
		p.pushMatrix();
		p.scale(1f / 3f);
		return p;
	}

	private static void end(Matrix3x2fStack p) {
		p.popMatrix();
		QuadBatch.flush();
		Fx.cur = null;
		Draw.alpha = 1f;
		Draw.decode = Float.NaN;
		Draw.watermark = false;
	}

	private static HudAccessor hud() { return (HudAccessor) Minecraft.getInstance().gui.hud; }

	/** Main text color of a styled component: its own color, or Text for plain white. */
	private static int colorOf(Component c, int fallback) {
		int d = ItemName.dominantColor(c);
		return d == 0xFFFFFF ? fallback : d;
	}

	// ------------------------------------------------------------------ boss bars

	private static final Set<UUID> seenBoss = new HashSet<>();
	private static final java.util.Map<UUID, Float> bossLast = new java.util.HashMap<>();

	static int bossColor(BossEvent.BossBarColor c) {
		return switch (c) {
			case PINK, RED -> MG;
			case BLUE -> CY;
			case GREEN -> REC;
			case YELLOW -> AM;
			case PURPLE -> PUR;
			default -> TXT;
		};
	}

	public static void bossBars(GuiGraphicsExtractor g, DeltaTracker d) {
		var events = ((BossOverlayAccessor) hud().senkoui$getBossOverlay()).senkoui$getEvents();
		if (events.isEmpty()) { seenBoss.clear(); return; }
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		float top = (3 + InfoPanel.bossBarShift(g.guiWidth(), g.guiHeight())) * 3f;
		g.nextStratum();
		Set<UUID> now = new HashSet<>();
		for (LerpingBossEvent e : events.values()) {
			UUID id = e.getId();
			now.add(id);
			String key = "boss:" + id;
			float prog = Math.max(0, Math.min(1, e.getProgress()));
			if (seenBoss.add(id)) { Fx.scan(key); Fx.cipherRestart(key + ".name"); Fx.sound("error"); }
			Float was = bossLast.put(id, prog);
			int col = bossColor(e.getColor());
			Matrix3x2fStack p = begin(g, key);
			try {
				p.translate((W - 600) / 2f, top);
				if (was != null && prog < was - 0.004f) Fx.ring(key, 18 + 564 * prog, col);
				strip(0, 600, 0, 58, CY, MG, 0, 0, GLASS_A);
				String name = e.getName().getString().toUpperCase(Locale.ROOT);
				float cp = Fx.cipher(key + ".name", name, 0.6f);
				if (!Float.isNaN(cp)) Draw.decode = cp;
				Draw.ls = 2; text(name, TEKB, 19, 18, 28, TXT, LEFT, true); Draw.ls = 0;
				Draw.decode = Float.NaN;
				text((int) Math.ceil(prog * 100) + "%", TEKB, 19, 582, 28, col, RIGHT, true);
				float shown = (float) Fx.tick(key + ".bar", prog);
				float s = sbar(18, 582, 36, 10, Math.max(0, Math.min(1, shown)), col, false, 6);
				int segs = switch (e.getOverlay()) { case NOTCHED_6 -> 6; case NOTCHED_10 -> 10; case NOTCHED_12 -> 12; case NOTCHED_20 -> 20; default -> 20; };
				for (int i = 1; i < segs; i++) divider(18, 582, 36, 10, s, i / (float) segs, false, argb(DARK, 235));
			} finally { end(p); }
			top += 58 + 12;
			if (top > H / 3f) break;
		}
		seenBoss.retainAll(now);
		bossLast.keySet().retainAll(now);
	}

	// ------------------------------------------------------------------ action bar (18 above the item name popup)

	private static Component lastAction;

	public static void actionBar(GuiGraphicsExtractor g, DeltaTracker d) {
		HudAccessor h = hud();
		Component msg = h.senkoui$getOverlayMessage();
		int time = h.senkoui$getOverlayMessageTime();
		if (msg == null || time <= 0) { lastAction = null; return; }
		float t = time - d.getGameTimeDeltaPartialTick(false);
		float a = Math.min(1f, t / 20f);
		if (a <= 0.02f) return;
		if (msg != lastAction) { Fx.cipherRestart("action"); lastAction = msg; }
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		float[] ib = Layout.bounds(Layout.El.ITEM_NAME, W, H);
		g.nextStratum();
		Matrix3x2fStack p = begin(g, "action");
		try {
			Draw.alpha = a;
			float tw = textWidth(msg, 19);
			float w = Math.min(W - 40, tw + 60);
			float y0 = ib[1] - Layout.GAP - 34;
			p.translate(W / 2f - w / 2f, y0);
			strip(0, w, 0, 34, -1, -1, 0, 0, 184);
			rect(0, 0, 3, 34, argb(RECD, 255));
			rect(w - 3, 0, w, 34, argb(RECD, 255));
			float cp = Fx.cipher("action", msg.getString(), 0.4f);
			if (!Float.isNaN(cp)) Draw.decode = cp;
			if (a * 255 >= 8) textComp(msg, 19, (w - tw) / 2f, 18, 255, true);
		} finally { end(p); }
	}

	// ------------------------------------------------------------------ title + subtitle

	private static Component lastTitle;

	public static void title(GuiGraphicsExtractor g, DeltaTracker d) {
		HudAccessor h = hud();
		Component title = h.senkoui$getTitle();
		int tt = h.senkoui$getTitleTime();
		if (title == null || tt <= 0) { lastTitle = null; return; }
		float t = tt - d.getGameTimeDeltaPartialTick(false);
		int in = Math.max(1, h.senkoui$getTitleFadeIn()), stay = h.senkoui$getTitleStay(), out = Math.max(1, h.senkoui$getTitleFadeOut());
		float a = 1f;
		if (tt > out + stay) a = (in + stay + out - t) / in;
		if (tt <= out) a = t / out;
		a = Math.max(0, Math.min(1, a));
		if (a <= 0.02f) return;
		if (title != lastTitle) { lastTitle = title; Fx.cipherRestart("title"); Fx.cipherRestart("subtitle"); Fx.sound("confirm"); }
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		g.nextStratum();
		Matrix3x2fStack p = begin(g, null);
		try {
			Draw.alpha = a;
			String s = title.getString().toUpperCase(Locale.ROOT);
			float px = 104;
			Draw.ls = 10;
			while (px > 30 && textWidth(s, TEKB, px) > W - 160) px -= 8;
			float base = H / 2f - 40;
			float cp = Fx.cipher("title", s, 0.7f);
			if (!Float.isNaN(cp)) Draw.decode = cp;
			glowText(s, TEKB, px, W / 2f, base, CY, CENTER);
			text(s, TEKB, px, W / 2f, base, colorOf(title, TXT), CENTER, true);
			Draw.decode = Float.NaN;
			// dashed Ghost rule, as wide as the title (at most 760)
			float rw = Math.min(760, Math.max(240, textWidth(s, TEKB, px)));
			Draw.ls = 0;
			for (float x = W / 2f - rw / 2f; x < W / 2f + rw / 2f; x += 10) rect(x, base + 18, Math.min(x + 6, W / 2f + rw / 2f), base + 20, argb(CY, 77));
			Component sub = h.senkoui$getSubtitle();
			if (sub != null && !sub.getString().isEmpty()) {
				float sp = 30;
				float sw = textWidth(sub, sp);
				while (sp > 14 && sw > W - 160) { sp -= 4; sw = textWidth(sub, sp); }
				float cs = Fx.cipher("subtitle", sub.getString(), 0.7f);
				if (!Float.isNaN(cs)) Draw.decode = cs;
				if (ItemName.dominantColor(sub) == 0xFFFFFF) { Draw.ls = 2; glowText(sub.getString(), KODE, sp, W / 2f, base + 64, CY, CENTER); text(sub.getString(), KODE, sp, W / 2f, base + 64, CY, CENTER, true); Draw.ls = 0; }
				else textComp(sub, sp, W / 2f - sw / 2f, base + 54, 255, true);
			}
		} finally { end(p); }
	}

	// ------------------------------------------------------------------ scoreboard sidebar (right edge, centered)

	private static final Comparator<PlayerScoreEntry> ORDER =
			Comparator.comparing(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

	public static void sidebar(GuiGraphicsExtractor g, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		Scoreboard sb = mc.level.getScoreboard();
		Objective obj = null;
		PlayerTeam team = sb.getPlayersTeam(mc.player.getScoreboardName());
		if (team != null && team.getColor().isPresent()) obj = sb.getDisplayObjective(team.getColor().get().displaySlot());
		if (obj == null) obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (obj == null) return;
		NumberFormat fmt = obj.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
		record Row(Component name, Component score, int value, String owner) {}
		List<Row> rows = new ArrayList<>();
		for (PlayerScoreEntry e : sb.listPlayerScores(obj).stream().filter(x -> !x.isHidden()).sorted(ORDER).limit(15).toList()) {
			MutableComponent n = PlayerTeam.formatNameForTeam(sb.getPlayersTeam(e.owner()), e.ownerName());
			rows.add(new Row(n, e.formatValue(fmt), e.value(), e.owner()));
		}
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		g.nextStratum();
		Matrix3x2fStack p = begin(g, "sidebar");
		try {
			Draw.watermark = true;
			Component head = obj.getDisplayName();
			Draw.ls = 3; float w = Math.max(330, textWidth(head.getString().toUpperCase(Locale.ROOT), TEKB, 22) + 60); Draw.ls = 0;
			for (Row r : rows) w = Math.max(w, textWidth(r.name, 18) + textWidth(r.score, 18) + 60);
			w = Math.min(w, W / 3f);
			float h = 54 + rows.size() * 33 + 14;
			p.translate(W - Layout.BOTTOM_MARGIN - w, Math.round(H / 2f - h / 2f));
			strip(0, w, 0, h, CY, MG, 0, 0, GLASS_A);
			Draw.ls = 3; text(head.getString().toUpperCase(Locale.ROOT), TEKB, 22, w / 2f, 36, LEG, CENTER, true); Draw.ls = 0;
			for (float x = 18; x < w - 18; x += 10) rect(x, 50, Math.min(x + 6, w - 18), 52, argb(CY, 77));
			float y = 54 + 33 / 2f;
			for (Row r : rows) {
				if (ItemName.dominantColor(r.name) == 0xFFFFFF) textMid(r.name.getString(), KODE, 18, 18, y, GRAY, LEFT, true);
				else textComp(r.name, 18, 18, y, 255, true);
				String key = "sidebar." + r.owner;
				Fx.tick(key, r.value);
				int tc = Fx.tickColor(key, -1);
				String sv = r.score.getString();
				if (tc != -1 || ItemName.dominantColor(r.score) == 0xFFFFFF) textMid(sv, KODE, 18, w - 18, y, tc != -1 ? tc : TXT, RIGHT, true);
				else textComp(r.score, 18, w - 18 - textWidth(r.score, 18), y, 255, true);
				y += 33;
			}
		} finally { end(p); }
	}

	// ------------------------------------------------------------------ tab list

	private static boolean tabWas;

	/** True when our tab list handles this frame (vanilla still draws lists with a score objective). */
	public static boolean tabList(GuiGraphicsExtractor g, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return true;
		Scoreboard sb = mc.level.getScoreboard();
		Objective obj = sb.getDisplayObjective(DisplaySlot.LIST);
		if (obj != null) return false;
		PlayerTabOverlay tab = hud().senkoui$getTabList();
		List<PlayerInfo> infos = mc.player.connection.getListedOnlinePlayers().stream()
				.sorted(Comparator.comparingInt((PlayerInfo i) -> -i.getTabListOrder())
						.thenComparingInt(i -> i.getGameMode() == GameType.SPECTATOR ? 1 : 0)
						.thenComparing(i -> i.getTeam() == null ? "" : i.getTeam().getName())
						.thenComparing(i -> i.getProfile().name(), String::compareToIgnoreCase))
				.limit(80).toList();
		boolean show = mc.options.keyPlayerList.isDown() && (!mc.isLocalServer() || infos.size() > 1);
		tab.setVisible(show);
		if (show != tabWas) Fx.sound(show ? "open" : "close");
		if (show && !tabWas) Fx.scan("tab");
		tabWas = show;
		if (!show) return true;
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		float[] ib = Layout.bounds(Layout.El.INFO, W, H);
		g.nextStratum();
		Matrix3x2fStack p = begin(g, "tab");
		try {
			Draw.watermark = true;
			Component header = ((TabListAccessor) tab).senkoui$getHeader(), footer = ((TabListAccessor) tab).senkoui$getFooter();
			String[] hl = header == null ? new String[0] : header.getString().split("\n");
			String[] fl = footer == null ? new String[0] : footer.getString().split("\n");
			int cols = infos.size() > 20 ? 2 : 1;
			int perCol = (infos.size() + cols - 1) / cols;
			float w = Math.min(W - 40, cols == 1 ? 900 : 1400);
			float h = 64 + hl.length * 30 + 14 + perCol * 40 + (fl.length > 0 ? 14 + fl.length * 28 : 0) + 20;
			p.translate(Math.round((W - w) / 2f), ib[3] + Layout.GAP);
			strip(0, w, 0, h, CY, MG, 0, 0, GLASS_A);
			// title bar: ZAIBATSU-OS // HUD.SYS-<ver>+<mc>   PLAYERS n
			String sys = SenkoUi.SYS;
			int sl = sys.indexOf("//");
			String os = sys.substring(0, sl).trim(), rest = sys.substring(sl + 2).trim();
			int dash = rest.indexOf('-'), plus = rest.indexOf('+');
			String mod = dash > 0 ? rest.substring(0, dash) : rest;
			String ver = dash > 0 ? rest.substring(dash, plus > dash ? plus : rest.length()) : "";
			String mcv = plus > 0 ? rest.substring(plus) : "";
			float x = 24, by = 40;
			text(os, KODE, 17, x, by, GRAY, LEFT, true); x += textWidth(os + " ", KODE, 17);
			text("//", KODE, 17, x, by, DIMT, LEFT, true); x += textWidth("// ", KODE, 17);
			glowText(mod, KODE, 17, x, by, CY, LEFT); x += textWidth(mod, KODE, 17);
			text(ver, KODE, 17, x, by, TXT, LEFT, true); x += textWidth(ver, KODE, 17);
			text(mcv, KODE, 17, x, by, DIMT, LEFT, true);
			Draw.ls = 2; text("PLAYERS " + infos.size(), TEKB, 17, w - 24, by, LEG, RIGHT, true); Draw.ls = 0;
			float y = 64;
			for (String l : hl) { y += 30; Draw.ls = 2; text(l, TEKTUR, 20, w / 2f, y - 8, TXT, CENTER, true); Draw.ls = 0; }
			y += 6;
			for (float dx = 24; dx < w - 24; dx += 10) rect(dx, y, Math.min(dx + 6, w - 24), y + 2, argb(CY, 77));
			y += 8;
			float colW = (w - 48) / cols;
			for (int i = 0; i < infos.size(); i++) {
				PlayerInfo info = infos.get(i);
				int c = i / perCol, r = i % perCol;
				float rx = 24 + c * colW, ry = y + r * 40, cy = ry + 20;
				PlayerFaceExtractor.extractRenderState(g, info.getSkin().body().texturePath(), Math.round(rx), Math.round(cy - 12), 24, info.showHat(), false, -1);
				Component name = tab.getNameForDisplay(info);
				boolean self = info.getProfile().id().equals(mc.player.getUUID());
				if (ItemName.dominantColor(name) == 0xFFFFFF) textMid(name.getString(), KODE, 20, rx + 38, cy, self ? CY : TXT, LEFT, true);
				else textComp(name, 20, rx + 38, cy, 255, true);
				// signal bars: 4 steps by latency, Reclamation when lit
				int ms = info.getLatency(), lit = ms < 0 ? 0 : ms < 150 ? 4 : ms < 300 ? 3 : ms < 600 ? 2 : ms < 1000 ? 1 : 0;
				float bx = rx + colW - 32;
				for (int k = 0; k < 4; k++) {
					float bh = 6 + k * 4;
					rect(bx + k * 8, cy + 9 - bh, bx + k * 8 + 5, cy + 9, argb(k < lit ? REC : rgb(45, 58, 70), 255));
				}
			}
			y += perCol * 40;
			if (fl.length > 0) {
				y += 14;
				for (String l : fl) { y += 28; text(l, KODE, 16, w - 24, y - 8, DIMT, RIGHT, true); }
			}
		} finally { end(p); }
		return true;
	}

	// ------------------------------------------------------------------ sound subtitles (bottom-right)

	private static final class Sub { Component text; Vec3 at; long time; }
	private static final List<Sub> SUBS = new ArrayList<>();
	private static boolean listening;
	private static final SoundEventListener LISTENER = new SoundEventListener() {
		@Override public void onPlaySound(SoundInstance sound, WeighedSoundEvents ev, float range) {
			Component t = ev.getSubtitle();
			if (t == null) return;
			Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
			synchronized (SUBS) {
				for (Sub s : SUBS) if (s.text.equals(t)) { s.at = at; s.time = System.currentTimeMillis(); return; }
				Sub s = new Sub(); s.text = t; s.at = at; s.time = System.currentTimeMillis();
				SUBS.add(s);
			}
		}
	};

	public static void subtitles(GuiGraphicsExtractor g, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		boolean want = mc.options.showSubtitles().get();
		if (want != listening) {
			if (want) mc.getSoundManager().addListener(LISTENER); else mc.getSoundManager().removeListener(LISTENER);
			listening = want;
			synchronized (SUBS) { SUBS.clear(); }
		}
		if (!want) return;
		double life = 3000.0 * mc.options.notificationDisplayTime().get();
		long now = System.currentTimeMillis();
		List<Sub> list;
		synchronized (SUBS) { SUBS.removeIf(s -> now - s.time > life); list = new ArrayList<>(SUBS); }
		if (list.isEmpty()) return;
		ListenerTransform lt = mc.getSoundManager().getListenerTransform();
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		float w = 300;
		for (Sub s : list) w = Math.max(w, textWidth(s.text, 17) + 80);
		g.nextStratum();
		Matrix3x2fStack p = begin(g, null);
		try {
			float y = H - Layout.BOTTOM_MARGIN;
			for (int i = list.size() - 1; i >= 0; i--) {
				Sub s = list.get(i);
				y -= 30;
				float age = (now - s.time) / (float) life;
				Draw.alpha = age < 0.8f ? 1f : Math.max(0.15f, 1 - (age - 0.8f) / 0.2f);
				p.pushMatrix();
				p.translate(W - Layout.BOTTOM_MARGIN - w, y);
				strip(0, w, 0, 30, -1, -1, 0, 0, 184);
				rect(w - 3, 0, w, 30, argb(CY, 153));
				Vec3 dv = s.at.subtract(lt.position()).normalize();
				double right = lt.right().dot(dv), fwd = lt.forward().dot(dv);
				if (fwd <= 0.5) {
					if (right < 0) text("<", TEKB, 18, 12, 22, CY, LEFT, true);
					else if (right > 0) text(">", TEKB, 18, w - 14, 22, CY, RIGHT, true);
				}
				float tw = textWidth(s.text, 17);
				if (ItemName.dominantColor(s.text) == 0xFFFFFF) textMid(s.text.getString(), KODE, 17, w / 2f, 15, TXT, CENTER, true);
				else textComp(s.text, 17, w / 2f - tw / 2f, 15, 255, true);
				p.popMatrix();
				y -= 4;
			}
		} finally { end(p); }
	}

	// ------------------------------------------------------------------ crosshair

	public static boolean dynamicCrosshair() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("dynamiccrosshair");
	}

	public static void crosshair(GuiGraphicsExtractor g, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		if (!mc.options.getCameraType().isFirstPerson()) return;
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		g.nextStratum();
		Matrix3x2fStack p = begin(g, null);
		try {
			p.translate(Math.round(W / 2f), Math.round(H / 2f));
			int edge = argb(DARK, 205);
			float[][] arms = {{-18, -1.5f, -6, 1.5f}, {6, -1.5f, 18, 1.5f}, {-1.5f, -18, 1.5f, -6}, {-1.5f, 6, 1.5f, 18}};
			for (float[] a : arms) rect(a[0] - 1.5f, a[1] - 1.5f, a[2] + 1.5f, a[3] + 1.5f, edge);
			for (float[] a : arms) { rect(a[0] - 1, a[1] - 1, a[2] + 1, a[3] + 1, argb(CY, 60)); rect(a[0], a[1], a[2], a[3], argb(CY, 255)); }
			if (mc.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR && mc.player != null) {
				float s = mc.player.getAttackStrengthScale(0f);
				boolean full = s >= 1f && mc.crosshairPickEntity instanceof LivingEntity le && le.isAlive() && mc.player.getCurrentItemAttackStrengthDelay() > 5f;
				if (full) { rect(-4, 26, 4, 34, edge); rect(-3, 27, 3, 33, argb(MG, 255)); }
				else if (s < 1f) {
					rect(-19, 27, 19, 33, edge);
					rect(-18, 28, -18 + 36 * s, 32, argb(CY, 255));
				}
			}
		} finally { end(p); }
	}

	// ------------------------------------------------------------------ jump bar (locator slot)

	public static void jumpBar(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		var pl = mc.player;
		if (pl == null) return;
		float W = g.guiWidth() * 3f, H = g.guiHeight() * 3f;
		Matrix3x2fStack p = begin(g, "jump");
		try {
			HudRenderer.beginEl(Layout.El.LOCATOR, W, H);
			try {
				float w = Layout.w(Layout.El.LOCATOR), h = Layout.h(Layout.El.LOCATOR);
				strip(0, w, 0, h, CY, -1, 0, 0, GLASS_A);
				Draw.ls = 2; textMid("JUMP", TEKB, 14, 12, h / 2f + 1, GRAY, LEFT, true); Draw.ls = 0;
				float f = pl.getJumpRidingScale();
				var v = pl.jumpableVehicle();
				boolean cool = v != null && v.getJumpCooldown() > 0;
				float s = sbar(78, w - 12, h / 2f - 4, 9, Math.max(0, Math.min(1, f)), cool ? DIMT : f > 0.9f ? AM : CY, false, 4);
				for (int i = 1; i < 20; i++) divider(78, w - 12, h / 2f - 4, 9, s, i / 20f, false, argb(DARK, 240));
			} finally { p.popMatrix(); }
		} finally { end(p); }
	}

	// ------------------------------------------------------------------ toast backgrounds

	private static final Set<String> TOAST_BG = Set.of("toast/advancement", "toast/recipe", "toast/system", "toast/tutorial", "toast/now_playing");

	/** Called for every 6-int blitSprite: true when it was a toast background and we drew glass instead. */
	public static boolean toastBackground(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h) {
		if (!id.getNamespace().equals("minecraft") || !TOAST_BG.contains(id.getPath())) return false;
		if (!Config.get().styleToasts || HudRenderer.useVanilla()) return false;
		GuiGraphicsExtractor prevG = Draw.g;
		float prevA = Draw.alpha;
		String prevKey = Fx.cur;
		Draw.g = g;
		Draw.alpha = 1f;
		Fx.cur = null;
		Matrix3x2fStack p = g.pose();
		p.pushMatrix();
		p.translate(x, y);
		p.scale(1f / 3f);
		try {
			int top = id.getPath().equals("toast/advancement") ? LEG : CY;
			strip(0, w * 3f, 0, h * 3f, top, MG, 0, 0, GLASS_A);
		} finally {
			p.popMatrix();
			QuadBatch.flush();
			Draw.g = prevG;
			Draw.alpha = prevA;
			Fx.cur = prevKey;
		}
		return true;
	}
}
