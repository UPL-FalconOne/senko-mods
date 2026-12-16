package com.senko.uidispatch;

import com.senko.uidispatch.Journal.Difficulty;
import com.senko.uidispatch.Journal.State;
import me.johardt.theseus.client.SenkoDispatchBridge;
import me.johardt.theseus.client.SenkoDispatchBridge.Quest;
import me.johardt.theseus.client.SenkoDispatchBridge.Reward;
import me.johardt.theseus.client.SenkoDispatchBridge.Task;
import me.johardt.theseus.client.TheseusClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static com.senko.uidispatch.Gfx.*;

/**
 * Design B v2 "Journal" (Dec 15): quest list on the left (JOURNAL = active quests grouped by type, CHAPTERS =
 * every chapter as a numbered chain), dossier for the selected quest on the right. Laid out on a 960x540 canvas and
 * scaled like the other Senkō UI screens.
 */
public final class DispatchScreen extends Screen {
    /** True while the player asked for Theseus's own screen (editing, reward choices). */
    public static boolean classic;

    private static final int CW = 960, CH = 540;
    private static final int PX = 24, PY = 12, PW = 912, PH = 516;
    private static final int LX = 36, LW = 260, LTOP = 78, LBOT = 470;
    private static final int X = 318, R2 = 638, RW = 600;
    private static final int ROW = 21, ROWGAP = 2, HEAD_H = 18;

    private static final String VERSION = version("senkouidispatch").replaceFirst("\\+.*", ""), MC_VERSION = version("minecraft");
    private static String version(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }

    private static String selected;
    private static final Set<String> openChapters = new HashSet<>();
    private float scroll;

    private float s = 1f, ox, oy;
    private int frames;
    private final long openedAt = System.currentTimeMillis();
    private List<Line> lines;
    private int linesVersion = -1;
    private final Map<String, String> fits = new HashMap<>();
    private String descFor;
    private int descVersion = -1;
    private List<FormattedCharSequence> descCache = List.of();

    private record Hit(float x, float y, float w, float h, Runnable action) {
        boolean in(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }
    private final List<Hit> hits = new ArrayList<>();

    public DispatchScreen() { super(Component.literal("Dispatch")); }

    public void refresh() { frames = 0; lines = null; }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (minecraft != null && minecraft.level != null) extractBlurredBackground(g);
        g.fill(0, 0, width, height, 0x50020308);
    }

    // ------------------------------------------------------------------ list model

    /** One line of the left list. */
    private record Line(String header, String key, int count, Quest quest, int number, String chapter) {}

    private List<Line> lines() {
        List<Line> out = new ArrayList<>();
        if ("CHAPTERS".equals(Journal.tab)) {
            for (String c : Journal.chapters()) {
                List<Quest> chain = Journal.visibleChain(c);
                if (chain.isEmpty()) continue;
                out.add(new Line(null, null, 0, null, 0, c));
                if (openChapters.contains(c)) for (Quest q : chain) out.add(new Line(null, null, 0, q, Journal.number(q), null));
            }
            return out;
        }
        Map<String, List<Quest>> bySection = new LinkedHashMap<>();
        for (String sec : Journal.sectionOrder()) bySection.put(sec, new ArrayList<>());
        List<Quest> done = new ArrayList<>(), locked = new ArrayList<>();
        for (String c : Journal.chapters()) for (Quest q : Journal.chain(c)) {
            if (!q.visible()) continue;
            State st = Journal.state(q);
            if (st == State.DONE) done.add(q);
            else if (st == State.LOCKED) locked.add(q);
            else bySection.computeIfAbsent(Journal.section(q), k -> new ArrayList<>()).add(q);
        }
        for (var e : bySection.entrySet()) {
            List<Quest> l = e.getValue();
            if (l.isEmpty()) continue;
            l.sort(Comparator.comparingInt(this::rank));
            out.add(new Line(e.getKey(), e.getKey(), l.size(), null, 0, null));
            if (!Journal.collapsed.contains(e.getKey())) for (Quest q : l) out.add(new Line(null, null, 0, q, 0, null));
        }
        out.add(new Line("COMPLETED", "COMPLETED", done.size(), null, 0, null));
        if (!Journal.collapsed.contains("COMPLETED")) for (Quest q : done) out.add(new Line(null, null, 0, q, 0, null));
        if (!locked.isEmpty()) {
            out.add(new Line("LOCKED", "LOCKED", locked.size(), null, 0, null));
            if (!Journal.collapsed.contains("LOCKED")) for (Quest q : locked) out.add(new Line(null, null, 0, q, 0, null));
        }
        return out;
    }

    private int rank(Quest q) {
        if (q.id().equals(Journal.tracked)) return 0;
        return switch (Journal.state(q)) { case CLAIM -> 1; case ACTIVE -> 2; case NEW -> 3; default -> 4; };
    }

    private static float lineH(Line l) { return (l.quest == null ? (l.chapter != null ? 26 : HEAD_H) : ROW) + ROWGAP; }

    private Quest current() {
        Quest q = Journal.quest(selected);
        if (q != null) return q;
        q = Journal.quest(Journal.tracked);
        if (q == null) for (String c : Journal.chapters()) for (Quest o : Journal.chain(c)) {
            State st = Journal.state(o);
            if (o.visible() && (st == State.ACTIVE || st == State.CLAIM)) { q = o; break; }
        }
        if (q == null) for (String c : Journal.chapters()) for (Quest o : Journal.chain(c)) if (o.visible() && Journal.state(o) == State.NEW) { q = o; break; }
        if (q != null) selected = q.id();
        return q;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (frames++ % 5 == 0) {
            try { if (Journal.update()) this.lines = null; }
            catch (RuntimeException e) { classic = true; SenkoDispatchBridge.openTheseus(); onClose(); return; }
        }
        hits.clear();
        s = Math.min(width / (float) CW, height / (float) CH) * SIZE;
        ox = (width - CW * s) / 2f;
        oy = (height - CH * s) / 2f;
        double mx = (mouseX - ox) / s, my = (mouseY - oy) / s;
        Font font = this.font;

        // While the first sync is still arriving (about a quarter second), show nothing rather than a half-filled panel.
        boolean show = Journal.complete() || System.currentTimeMillis() - openedAt > 1500;
        if (!show) return;

        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(s, s);

        glass(g, PX, PY, PW, PH);
        Edges.draw(g, PX, PY, PX + PW, PY + PH, 8, Edges.CYAN, Edges.PINK);
        fill(g, 302, 52, 303, 518, 0x242EE6E6);

        Quest q = current();
        if ((lines == null || linesVersion != Journal.version)) { lines = lines(); linesVersion = Journal.version; fits.clear(); }
        List<Line> lines = this.lines;

        // layer 1: shapes + item icons
        drawTabsShapes(g, mx, my);
        float contentH = 0;
        for (Line l : lines) contentH += lineH(l);
        float maxScroll = Math.max(0, contentH - (LBOT - LTOP));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        g.enableScissor(LX - 4, LTOP, LX + LW + 4, LBOT);
        float y = LTOP - scroll;
        for (Line l : lines) { drawLineShapes(g, l, y, mx, my); y += lineH(l); }
        g.disableScissor();
        if (q != null) drawDossierShapes(g, q, mx, my);

        // layer 2: text
        g.nextStratum();
        drawHeader(g, font);
        drawTabsText(g, font);
        g.enableScissor(LX - 4, LTOP, LX + LW + 4, LBOT);
        y = LTOP - scroll;
        for (Line l : lines) { drawLineText(g, font, l, y); y += lineH(l); }
        g.disableScissor();
        if (maxScroll > 0) {
            float th = (LBOT - LTOP) * (LBOT - LTOP) / contentH, ty = LTOP + (LBOT - LTOP - th) * scroll / maxScroll;
            fill(g, LX + LW + 2, ty, LX + LW + 4, ty + th, 0x802EE6E6);
        }
        drawLegend(g, font);
        if (q != null) drawDossierText(g, font, q, mx, my);
        else text(g, font, "NO QUESTS YET", HEAD, X, 70, MUT);

        g.pose().popMatrix();
    }

    // ------------------------------------------------------------------ header, tabs, legend

    private void drawHeader(GuiGraphicsExtractor g, Font font) {
        float tx = 40;
        tx += text(g, font, "ZAIBATSU-OS ", BAR, tx, 27, GRAY);
        tx += text(g, font, "// ", BAR, tx, 27, 0xFF3D5A60);
        tx += text(g, font, "DISPATCH.SYS", BAR, tx, 27, CYAN);
        tx += text(g, font, "-" + VERSION, BAR, tx, 27, 0xFFB8D8DC);
        text(g, font, "+" + MC_VERSION, BAR, tx, 27, 0xFF3D5A60);
        int done = 0, total = 0;
        for (Quest q : Journal.quests()) { total++; if (q.complete()) done++; }
        String name = Minecraft.getInstance().getUser().getName();
        float x = 920;
        x -= width(font, "/" + total, BODY); text(g, font, "/" + total, BODY, x, 27, MUT);
        x -= width(font, String.valueOf(done), BODY); text(g, font, String.valueOf(done), BODY, x, 27, CYAN);
        x -= width(font, " · DONE ", BODY); text(g, font, " · DONE ", BODY, x, 27, MUT);
        x -= width(font, name, BODY); text(g, font, name, BODY, x, 27, WHITE);
        x -= width(font, "USER: ", BODY); text(g, font, "USER: ", BODY, x, 27, MUT);
        rule(g, 36, 46, 888, 0x592EE6E6);
    }

    private static final String[] TABS = {"JOURNAL", "CHAPTERS"};

    private void drawTabsShapes(GuiGraphicsExtractor g, double mx, double my) {
        for (int i = 0; i < 2; i++) {
            boolean on = TABS[i].equals(Journal.tab);
            float x = LX + i * 78;
            if (on) fill(g, x, 54, x + 72, 71, 0x1F2EE6E6);
            box(g, x, 54, 72, 17, on ? CYAN : 0x402EE6E6);
            String t = TABS[i];
            hits.add(new Hit(x, 54, 72, 17, () -> { Journal.tab = t; scroll = 0; lines = null; Journal.savePrefs(); click(); }));
        }
    }

    private void drawTabsText(GuiGraphicsExtractor g, Font font) {
        for (int i = 0; i < 2; i++) {
            boolean on = TABS[i].equals(Journal.tab);
            textCenter(g, font, TABS[i], BODY, LX + i * 78 + 36, midY(BODY, 54, 17), on ? CYAN : 0xFF3D5A60);
        }
    }

    private void drawLegend(GuiGraphicsExtractor g, Font font) {
        float y = 478;
        if (Journal.anyDifficulty()) {
            text(g, font, "DIFFICULTY", BODY, 38, y, MUT);
            float x = 38;
            for (Difficulty d : Difficulty.values()) {
                x += mark(g, SQUARE, x, y + 13, d.color) + 4;
                x += text(g, font, d.name(), BODY, x, y + 13, d.color) + 9;
            }
        }
        float x = 38;
        x += mark(g, PIN, x, y + 28, CYAN) + 4;
        x += text(g, font, "PINNED TO HUD · ", BODY, x, y + 28, MUT);
        x += mark(g, STAR, x, y + 28, PINK) + 4;
        text(g, font, "TRACKED · TAB: SWITCH VIEW", BODY, x, y + 28, MUT);
    }

    // ------------------------------------------------------------------ left list

    private void drawLineShapes(GuiGraphicsExtractor g, Line l, float y, double mx, double my) {
        boolean vis = y + lineH(l) > LTOP && y < LBOT;
        boolean hov = vis && my >= LTOP && my < LBOT && mx >= LX && mx < LX + LW && my >= y && my < y + lineH(l) - ROWGAP;
        if (l.header != null) {
            float w = 9 * l.header.length() / 1.6f + 40;
            fill(g, LX + 40 + Math.min(w, 200), y + 8, LX + LW, y + 9, 0x242EE6E6);
            if (vis) hits.add(new Hit(LX, y, LW, HEAD_H, () -> toggle(Journal.collapsed, l.key)));
            return;
        }
        if (l.chapter != null) {
            boolean open = openChapters.contains(l.chapter);
            List<Quest> chain = Journal.visibleChain(l.chapter);
            long done = chain.stream().filter(Quest::complete).count();
            boolean anyOpen = chain.stream().anyMatch(Quest::unlocked);
            box(g, LX, y, LW, 24, open ? CYAN : (anyOpen ? 0x402EE6E6 : 0x403C505A));
            if (open || hov) fill(g, LX + 1, y + 1, LX + LW - 1, y + 23, 0x142EE6E6);
            if (anyOpen) {
                fill(g, LX + 8, y + 18, LX + LW - 8, y + 20, 0x262EE6E6);
                fill(g, LX + 8, y + 18, LX + 8 + (LW - 16) * (float) done / Math.max(1, chain.size()), y + 20, done == chain.size() ? CYAN : PINK);
            }
            if (vis) hits.add(new Hit(LX, y, LW, 24, () -> toggle(openChapters, l.chapter)));
            return;
        }
        Quest q = l.quest;
        boolean sel = q.id().equals(selected), tracked = q.id().equals(Journal.tracked);
        if (tracked && !sel) { fill(g, LX, y, LX + LW, y + ROW, 0x10FF3EA5); fill(g, LX, y, LX + 2, y + ROW, PINK); }
        if (sel) { fill(g, LX, y, LX + LW, y + ROW, 0x10FFFFFF); box(g, LX, y, LW, ROW, WHITE); }
        else if (hov) fill(g, LX, y, LX + LW, y + ROW, 0x0C2EE6E6);
        float ix = LX + 8 + (l.number > 0 ? 14 : 0);
        if (vis) {
            g.pose().pushMatrix();
            g.pose().translate(ix, y + 3);
            g.pose().scale(0.9375f, 0.9375f);
            g.item(q.icon(), 0, 0);
            g.pose().popMatrix();
            hits.add(new Hit(LX, y, LW, ROW, () -> { selected = q.id(); click(); }));
        }
        Difficulty d = Journal.difficulty(q);
    }

    private void drawLineText(GuiGraphicsExtractor g, Font font, Line l, float y) {
        if (y + lineH(l) < LTOP || y > LBOT) return;
        if (l.header != null) {
            boolean c = Journal.collapsed.contains(l.key);
            int col = l.header.equals("LOCKED") ? 0xFF33464C : MUT;
            float hy = midY(BODY, y, HEAD_H);
            mark(g, c ? SHUT : OPEN, LX + 2, hy, col);
            text(g, font, l.header + " · " + l.count, BODY, LX + 12, hy, col);
            return;
        }
        if (l.chapter != null) {
            List<Quest> chain = Journal.visibleChain(l.chapter);
            long done = chain.stream().filter(Quest::complete).count();
            boolean anyOpen = chain.stream().anyMatch(Quest::unlocked);
            boolean open = openChapters.contains(l.chapter);
            String n = fit(font, l.chapter.toUpperCase(Locale.ROOT), 190);
            text(g, font, n, BODY, LX + 8, y + 3, open ? WHITE : (anyOpen ? CYAN : 0xFF3D5258));
            String r = done == chain.size() ? "✓" : done + "/" + chain.size();
            textRight(g, font, r, BODY, LX + LW - 8, y + 3, done == chain.size() ? CYAN : (open ? PINK : MUT));
            return;
        }
        Quest q = l.quest;
        State st = Journal.state(q);
        boolean sel = q.id().equals(selected);
        float ix = LX + 8 + (l.number > 0 ? 14 : 0);
        if (st == State.LOCKED || st == State.DONE) fill(g, ix, y + 3, ix + 15, y + 18, st == State.LOCKED ? 0xC0060812 : 0x70060812);
        if (l.number > 0) text(g, font, String.format("%02d", l.number), BODY, LX + 4, midY(BODY, y, ROW), st == State.LOCKED ? DARKNUM : MUT);
        Difficulty d = Journal.difficulty(q);
        int col = switch (st) {
            case LOCKED -> DIM;
            case DONE -> GRAY;
            default -> d != null ? d.color : (sel ? WHITE : CYAN);
        };
        float ry0 = midY(BODY, y, ROW);
        if (d != null && st != State.LOCKED) mark(g, SQUARE, ix + 20, ry0, d.color);
        float nx = ix + (d != null && st != State.LOCKED ? 31 : 22);
        String right = switch (st) {
            case CLAIM -> "CLAIM";
            case DONE -> "✓";
            case LOCKED -> "LOCKED";
            case NEW -> q.detailed() ? "NEW" : "…";
            case ACTIVE -> q.progressSum() + "/" + q.targetSum();
        };
        int rc = switch (st) { case CLAIM, NEW -> GOLD; case DONE -> CYAN; case LOCKED -> DIM; default -> sel ? PINK : GRAY; };
        float rw = width(font, right, BODY);
        boolean tr = q.id().equals(Journal.tracked);
        float mw = (tr ? 13 : 0) + (q.pinned() ? 11 : 0);
        if (mw > 0) mw += 4;
        text(g, font, fit(font, q.title(), (int) (LX + LW - 8 - rw - 6 - mw - nx)), BODY, nx, midY(BODY, y, ROW), col);
        textRight(g, font, right, BODY, LX + LW - 8, midY(BODY, y, ROW), rc);
        if (mw > 0) {
            float mx = LX + LW - 8 - rw - 6 - mw;
            if (tr) mx += mark(g, STAR, mx, ry0, PINK) + 4;
            if (q.pinned()) mark(g, PIN, mx, ry0, CYAN);
        }
    }

    private String fit(Font font, String s, int w) {
        String key = w + "|" + s;
        String hit = fits.get(key);
        if (hit != null) return hit;
        String out = s;
        if (width(font, s, BODY) > w) {
            while (out.length() > 1 && width(font, out + "…", BODY) > w) out = out.substring(0, out.length() - 1);
            out = out + "…";
        }
        if (fits.size() > 2000) fits.clear();
        fits.put(key, out);
        return out;
    }

    private void toggle(Set<String> set, String key) {
        if (!set.remove(key)) set.add(key);
        lines = null;
        Journal.savePrefs();
        click();
    }

    // ------------------------------------------------------------------ dossier

    private int descLines;

    private List<FormattedCharSequence> description(Font font, Quest q) {
        if (q.id().equals(descFor) && descVersion == Journal.version) return descCache;
        List<FormattedCharSequence> desc = new ArrayList<>();
        if (!q.detailed()) desc.addAll(split(font, t("Loading…", BODY), 300));
        else for (String line : q.description()) {
            String clean = clean(line);
            if (!clean.isBlank()) desc.addAll(split(font, t(clean, BODY), 300));
        }
        if (desc.isEmpty() && !q.subtitle().isBlank()) desc.addAll(split(font, t(q.subtitle(), BODY), 300));
        descLines = Math.min(desc.size(), 6);
        descFor = q.id();
        descVersion = Journal.version;
        descCache = desc;
        return desc;
    }

    private void drawDossierShapes(GuiGraphicsExtractor g, Quest q, double mx, double my) {
        description(font, q);
        State st = Journal.state(q);
        int frame = st == State.ACTIVE || st == State.CLAIM ? PINK : (st == State.LOCKED ? DIM : CYAN);
        fill(g, X, 58, X + 48, 106, 0xFF05070D);
        box(g, X, 58, 48, 48, frame);
        if (st == State.ACTIVE) glowBox(g, X, 58, 48, 48, 0xFF3EA5, 0.5);
        g.pose().pushMatrix();
        g.pose().translate(X + 6, 64);
        g.pose().scale(2.25f, 2.25f);
        g.item(q.icon(), 0, 0);
        g.pose().popMatrix();

        // chain strip
        List<Quest> chain = Journal.visibleChain(q.chapter());
        int n = Math.min(chain.size(), 24);
        float cell = n > 16 ? 9 : 11, gap = 4, cx = X + RW - n * (cell + gap) + gap;
        for (int i = 0; i < n; i++) {
            Quest c = chain.get(i);
            State cs = Journal.state(c);
            int col = c == q ? PINK : (cs == State.DONE || cs == State.CLAIM ? CYAN : (cs == State.LOCKED ? 0xFF22323A : CYAN));
            float x = cx + i * (cell + gap);
            if (c == q || cs == State.DONE || cs == State.CLAIM) fill(g, x, 64, x + cell, 64 + cell, col);
            else box(g, x, 64, cell, cell, col);
            Quest cc = c;
            hits.add(new Hit(x, 64, cell, cell, () -> { selected = cc.id(); click(); }));
        }
        rule(g, X, 116, RW, 0x592EE6E6);

        // giver box
        float gy = giverTop(q);
        if (hasGiverBox(q)) {
            fill(g, X, gy, X + 300, gy + giverH(q), 0x0AFFD100);
            box(g, X, gy, 300, giverH(q), 0x59FFD100);
        }
        // objectives bars + hand-in buttons
        float oy = gy + (hasGiverBox(q) ? giverH(q) + 12 : 0) + 16;
        for (Task t : q.tasks()) {
            if (!t.done()) {
                fill(g, X + 12, oy + 13, X + 300, oy + 16, 0x262EE6E6);
                fill(g, X + 12, oy + 13, X + 12 + 288f * t.progress() / t.target(), oy + 16, PINK);
            }
            if (t.manual() && !t.done() && q.unlocked() && !q.complete()) {
                Task tt = t;
                float bx = X + 300 - 58;
                hits.add(new Hit(bx, oy - 2, 58, 12, () -> { SenkoDispatchBridge.submit(q.id(), tt.id()); click(); refresh(); }));
            }
            oy += 22;
        }
        // rewards
        float ry = 142;
        for (Reward r : shownRewards(q)) {
            boolean ryo = isRyo(r);
            int bc = r.claimed() ? 0x403C505A : (ryo ? 0x66FFD100 : 0x592EE6E6);
            box(g, R2, ry, 280, 30, bc);
            if (!ryo && !r.kind().equals("COMMAND")) {
                g.item(r.icon(), R2 + 10, (int) ry + 7);
                if (r.claimed()) fill(g, R2 + 10, ry + 7, R2 + 26, ry + 23, 0x90060812);
            }
            ry += 36;
            if (ry > 250) break;
        }
        // buttons
        float bx = X;
        bx = button(g, bx, STAR, q.id().equals(Journal.tracked) ? "UNTRACK" : "TRACK", PINK, true, mx, my, () -> {
            Journal.tracked = q.id().equals(Journal.tracked) ? null : q.id(); Journal.savePrefs(); lines = null; click(); });
        long pins = Journal.quests().stream().filter(Quest::pinned).count();
        bx = button(g, bx, PIN, (q.pinned() ? "UNPIN" : "PIN TO HUD") + " · " + pins, CYAN, q.unlocked() && !q.complete() || q.pinned(), mx, my, () -> {
            SenkoDispatchBridge.pin(q.id()); click(); refresh(); });
        boolean selectable = q.rewards().stream().anyMatch(r -> r.selectable() && !r.claimed());
        if (q.rewardsAvailable() && selectable)
            bx = button(g, bx, null, "CHOOSE REWARD", GOLD, true, mx, my, this::openClassic);
        else
            bx = button(g, bx, null, q.rewardsAvailable() ? "CLAIM" : (q.complete() ? "CLAIMED" : "CLAIM · NOT READY"), GOLD, q.rewardsAvailable(), mx, my, () -> {
                SenkoDispatchBridge.claim(q.id()); click(); refresh(); });
        button(g, bx, null, "CLASSIC VIEW", MUT, true, mx, my, this::openClassic);
        closeButton(g, mx, my);
    }

    private static boolean isRyo(Reward r) { return r.kind().equals("COMMAND") && r.title().contains("Ryō"); }

    /** Rewards worth showing: command rewards without a real title are bookkeeping (tags, scores), not prizes. */
    private static List<Reward> shownRewards(Quest q) {
        List<Reward> out = new ArrayList<>();
        for (Reward r : q.rewards()) {
            if (r.kind().equals("COMMAND")) {
                String t = r.title().trim();
                if (t.isEmpty() || t.equals(r.id()) || t.equalsIgnoreCase("Reward") || t.equalsIgnoreCase("Command reward")) continue;
            }
            out.add(r);
        }
        return out;
    }

    private boolean hasGiverBox(Quest q) { return !q.meta("giver").isEmpty() || !q.meta("where").isEmpty() || !q.meta("turnin").isEmpty() || q.tasks().stream().anyMatch(Task::manual); }
    private float giverH(Quest q) {
        int n = 1 + (q.meta("giver").isEmpty() ? 0 : 1) + (q.meta("where").isEmpty() ? 0 : 1);
        return 10 + n * 12;
    }
    private float giverTop(Quest q) { return 126 + Math.max(2, descLines) * 13 + 12; }

    private final Map<String, float[]> buttons = new HashMap<>();
    private record Btn(float x, float w, String[] icon, String label, int color, boolean enabled, boolean hover) {}
    private final List<Btn> btns = new ArrayList<>();

    private float button(GuiGraphicsExtractor g, float x, String[] icon, String label, int color, boolean enabled, double mx, double my, Runnable action) {
        float w = width(font, "[ " + label + " ]", BODY) + 14 + (icon != null ? 16 : 0);
        boolean hov = enabled && mx >= x && mx < x + w && my >= 490 && my < 506;
        int c = enabled ? color : DIM;
        if (hov) fill(g, x, 490, x + w, 506, (0x1F << 24) | (color & 0xFFFFFF));
        box(g, x, 490, w, 16, c);
        btns.add(new Btn(x, w, icon, label, c, enabled, hov));
        if (enabled) hits.add(new Hit(x, 490, w, 16, action));
        return x + w + 8;
    }

    private void closeButton(GuiGraphicsExtractor g, double mx, double my) {
        float w = width(font, "[ CLOSE ]", BODY) + 14, x = X + RW - w;
        boolean hov = mx >= x && mx < x + w && my >= 490 && my < 506;
        fill(g, x, 490, x + w, 506, hov ? 0x33FF3EA5 : 0x14FF3EA5);
        box(g, x, 490, w, 16, PINK);
        btns.add(new Btn(x, w, null, "CLOSE", PINK, true, hov));
        hits.add(new Hit(x, 490, w, 16, this::onClose));
    }

    private void drawDossierText(GuiGraphicsExtractor g, Font font, Quest q, double mx, double my) {
        State st = Journal.state(q);
        if (st == State.LOCKED || st == State.DONE) fill(g, X + 6, 64, X + 42, 100, st == State.LOCKED ? 0xB0060812 : 0x50060812);
        text(g, font, fit(font, q.title(), 330), BIG, X + 60, 62, WHITE);
        float x = X + 60;
        Difficulty d = Journal.difficulty(q);
        if (d != null) { x += mark(g, SQUARE, x, 82, d.color) + 5; x += text(g, font, d.name() + " ", BODY, x, 82, d.color); }
        String where = Journal.section(q) + " · " + q.chapter().toUpperCase(Locale.ROOT) + " · " + String.format("%02d", Math.max(1, Journal.number(q)));
        text(g, font, (d != null ? "· " : "") + fit(font, where, (int) (X + 430 - x)), BODY, x, 82, MUT);
        String status = switch (st) {
            case ACTIVE -> "IN PROGRESS"; case NEW -> "NEW"; case CLAIM -> "COMPLETE · REWARD READY"; case DONE -> "✓ COMPLETE"; case LOCKED -> "LOCKED";
        };
        int sc = switch (st) { case ACTIVE -> PINK; case NEW, CLAIM -> GOLD; case DONE -> CYAN; default -> DIM; };
        float sx = X + 60 + text(g, font, status, BODY, X + 60, 95, sc);
        if (q.id().equals(Journal.tracked)) { sx += 10; sx += mark(g, STAR, sx, 95, PINK) + 5; text(g, font, "TRACKING", BODY, sx, 95, PINK); }
        List<Quest> chain = Journal.visibleChain(q.chapter());
        long done = chain.stream().filter(Quest::complete).count();
        textRight(g, font, q.chapter().toUpperCase(Locale.ROOT).replaceAll(":.*", "") + " · " + done + " / " + chain.size(), BODY, X + RW, 82, MUT);

        // description
        List<FormattedCharSequence> desc = description(font, q);
        for (int i = 0; i < descLines; i++) seq(g, font, desc.get(i), BODY, X, 126 + i * 13, LIGHT);

        // giver box
        float gy = giverTop(q);
        if (hasGiverBox(q)) {
            float y = gy + 6;
            if (!q.meta("giver").isEmpty()) {
                text(g, font, "GIVER", BODY, X + 8, y, MUT);
                mark(g, GEM, X + 60, y, GOLD);
                text(g, font, fit(font, q.meta("giver"), 222), BODY, X + 69, y, WHITE);
                y += 12;
            }
            if (!q.meta("where").isEmpty()) { kv(g, font, "WHERE", q.meta("where"), y, WHITE); y += 12; }
            String turn = q.meta("turnin");
            if (turn.isEmpty()) turn = q.tasks().stream().anyMatch(Task::manual) ? "Hand in items below when you have them" : "Automatic when all objectives are done";
            kv(g, font, "TURN IN", turn, y, CYAN);
        }
        // objectives
        float oy = gy + (hasGiverBox(q) ? giverH(q) + 12 : 0);
        text(g, font, "OBJECTIVES", BODY, X, oy, MUT);
        oy += 16;
        int left = 0;
        for (Task t : q.tasks()) {
            boolean dn = t.done();
            if (!dn) left += t.target() - t.progress();
            mark(g, dn ? SQUARE : BOX, X, oy, dn ? CYAN : WHITE);
            text(g, font, fit(font, t.title(), 220), BODY, X + 10, oy, dn ? CYAN : WHITE);
            if (t.manual() && !dn && q.unlocked() && !q.complete()) {
                textRight(g, font, "[ HAND IN ]", BODY, X + 300, oy, GOLD);
            } else {
                textRight(g, font, dn ? "✓" : (t.target() > 1 ? t.progress() + " / " + t.target() : "—"), BODY, X + 300, oy, dn ? CYAN : PINK);
            }
            oy += 22;
        }
        if (q.detailed() && !q.tasks().isEmpty() && !q.complete()) {
            int pct = Math.round(100f * q.progressSum() / Math.max(1, q.targetSum()));
            text(g, font, pct + "% DONE" + (left > 0 ? " · " + left + " TO GO" : ""), BODY, X, oy + 2, MUT);
        }

        // right column
        fill(g, R2 - 12, 124, R2 - 11, 374, 0x242EE6E6);
        text(g, font, "REWARDS", BODY, R2, 126, MUT);
        float ry = 142;
        List<Reward> shown = shownRewards(q);
        if (shown.isEmpty()) text(g, font, "—", BODY, R2, ry + 4, MUT);
        for (Reward r : shown) {
            boolean ryo = isRyo(r);
            int col = r.claimed() ? GRAY : WHITE;
            if (ryo) {
                text(g, font, "両", HEAD, R2 + 12, midY(HEAD, ry, 30), r.claimed() ? GRAY : GOLD);
                text(g, font, r.title(), HEAD, R2 + 34, midY(HEAD, ry, 30), col);
            } else {
                if (r.kind().equals("COMMAND")) mark(g, GEM, R2 + 14, midY(BODY, ry, 30), r.claimed() ? GRAY : GOLD);
                String title = r.title() + (r.kind().equals("ITEM") && r.amount() > 1 && !r.title().matches(".*\\d.*") ? " ×" + r.amount() : "");
                text(g, font, fit(font, title, 200), HEAD, R2 + 34, midY(HEAD, ry, 30), col);
            }
            String tag = r.claimed() ? "CLAIMED" : (ryo ? "PAID ON CLAIM" : "");
            if (!tag.isEmpty()) textRight(g, font, tag, BODY, R2 + 272, midY(BODY, ry, 30), r.claimed() ? CYAN : MUT);
            ry += 36;
            if (ry > 250) break;
        }
        float ny = Math.max(ry + 8, 222);
        List<Quest> next = Journal.unlocksNext(q);
        if (!next.isEmpty()) {
            text(g, font, "UNLOCKS NEXT", BODY, R2, ny, MUT);
            ny += 16;
            for (int i = 0; i < Math.min(2, next.size()); i++) { ny = questLink(g, font, next.get(i), ny); }
            ny += 8;
        }
        List<Quest> same = Journal.sameGiver(q);
        if (!same.isEmpty() && ny < 340) {
            text(g, font, "ALSO FROM " + Journal.giverName(q).toUpperCase(Locale.ROOT), BODY, R2, ny, MUT);
            ny += 16;
            for (int i = 0; i < Math.min(2, same.size()) && ny < 372; i++) ny = questLink(g, font, same.get(i), ny);
        }

        // recent
        rule(g, X, 392, RW, 0x592EE6E6);
        text(g, font, "RECENT", BODY, X, 400, MUT);
        List<Journal.Entry> rec = Journal.recent();
        if (rec.isEmpty()) text(g, font, "Nothing yet this session.", BODY, X, 416, 0xFF3D5A60);
        long now = System.currentTimeMillis();
        for (int i = 0; i < Math.min(3, rec.size()); i++) {
            var e = rec.get(i);
            long m = (now - e.time()) / 60000;
            float x0 = X + text(g, font, (m < 1 ? "now" : m + "m") + " · ", BODY, X, 416 + i * 14, MUT);
            text(g, font, fit(font, e.text(), (int) (X + RW - x0)), BODY, x0, 416 + i * 14, e.color());
        }

        // buttons
        for (Btn b : btns) {
            float by = midY(BODY, 490, 16);
            if (b.icon == null) { textCenter(g, font, "[ " + b.label + " ]", BODY, b.x + b.w / 2f, by, b.color); continue; }
            float tx = b.x + 7;
            tx += text(g, font, "[ ", BODY, tx, by, b.color);
            tx += mark(g, b.icon, tx, by, b.color) + 5;
            text(g, font, b.label + " ]", BODY, tx, by, b.color);
        }
        btns.clear();
    }

    private float questLink(GuiGraphicsExtractor g, Font font, Quest o, float y) {
        Difficulty d = Journal.difficulty(o);
        State st = Journal.state(o);
        int col = st == State.LOCKED ? GRAY : (d != null ? d.color : CYAN);
        mark(g, NEXT, R2, y, col);
        text(g, font, fit(font, o.title(), 220), BODY, R2 + 9, y, col);
        hits.add(new Hit(R2, y - 2, 280, 13, () -> { selected = o.id(); click(); }));
        return y + 14;
    }

    private void kv(GuiGraphicsExtractor g, Font font, String k, String v, float y, int col) {
        text(g, font, k, BODY, X + 8, y, MUT);
        text(g, font, fit(font, v, 230), BODY, X + 60, y, col);
    }

    /** Theseus descriptions are light markdown: drop the markup, keep the words. */
    private static String clean(String s) {
        return s.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1").replaceAll("[*_`#>]", "").replaceAll("&[0-9a-fk-or]", "").replaceAll("§.", "").trim();
    }

    // ------------------------------------------------------------------ input

    private void openClassic() {
        classic = true;
        click();
        SenkoDispatchBridge.openTheseus();
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mx = (event.x() - ox) / s, my = (event.y() - oy) / s;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.in(mx, my)) { h.action.run(); return true; }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        double mx = (x - ox) / s;
        if (mx < 302) { scroll -= (float) dy * 24; return true; }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (TheseusClient.OPEN_QUESTS.matches(event)) { onClose(); return true; }
        if (event.key() == 258 /* Tab */) {
            Journal.tab = "JOURNAL".equals(Journal.tab) ? "CHAPTERS" : "JOURNAL";
            scroll = 0;
            lines = null;
            Journal.savePrefs();
            return true;
        }
        return super.keyPressed(event);
    }
}
