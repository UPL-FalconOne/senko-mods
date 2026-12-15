package com.senko.uidispatch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import me.johardt.theseus.client.SenkoDispatchBridge;
import me.johardt.theseus.client.SenkoDispatchBridge.Quest;
import me.johardt.theseus.client.SenkoDispatchBridge.Snapshot;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * The journal's view of Theseus's quest data: quests sorted into sections and chain order, the player's tracked quest,
 * and a short log of what changed this session.
 *
 * Optional per-quest data comes from a "senko" object in the quest file, which Theseus passes through untouched:
 * {"senko": {"giver": "Captain Kuroda · The Last Watch", "where": "Seawall Gate", "difficulty": "fair",
 * "section": "STORY", "turnin": "..."}}. Every field is optional.
 */
final class Journal {
    private Journal() {}

    enum State { ACTIVE, NEW, CLAIM, DONE, LOCKED }

    static State state(Quest q) {
        if (q.complete()) return q.rewardsAvailable() ? State.CLAIM : State.DONE;
        if (!q.unlocked()) return State.LOCKED;
        return q.started() ? State.ACTIVE : State.NEW;
    }

    // ------------------------------------------------------------------ snapshot cache

    private static Object identity;
    private static Snapshot snap;
    private static final Map<String, Quest> byId = new LinkedHashMap<>();
    /** chapter -> quests in chain order */
    private static final Map<String, List<Quest>> chains = new LinkedHashMap<>();
    private static final Set<Object> requestedFor = Collections.newSetFromMap(new WeakHashMap<>());

    /** Re-reads Theseus's data when it changed; asks for any chapter whose full data isn't loaded yet. */
    static void update() {
        Snapshot s = SenkoDispatchBridge.read();
        if (snap != null && s.identity() == identity && s.loaded().equals(snap.loaded()) && sameStates(s)) return;
        Map<String, Quest> before = new HashMap<>(byId);
        identity = s.identity();
        snap = s;
        byId.clear();
        for (Quest q : s.quests()) {
            // A fresh index sync has no task data until its chapter arrives: keep the last details meanwhile.
            Quest o = before.get(q.id());
            if (!q.detailed() && o != null && o.detailed())
                q = new Quest(q.id(), q.chapter(), q.x(), q.y(), q.title(), q.subtitle(), o.description(), q.icon(), q.visible(),
                        q.unlocked(), q.complete(), q.rewardsAvailable(), q.pinned(), true, o.tasks(), o.rewards(), q.dependencies(), o.senko());
            byId.put(q.id(), q);
        }
        buildChains();
        log(before);
        if (requestedFor.add(s.identity()) || !s.loaded().containsAll(s.chapters())) {
            for (String c : s.chapters()) if (!s.loaded().contains(c)) SenkoDispatchBridge.loadChapter(c);
        }
    }

    private static boolean sameStates(Snapshot s) {
        if (s.quests().size() != byId.size()) return false;
        for (Quest q : s.quests()) {
            Quest o = byId.get(q.id());
            if (o == null || o.unlocked() != q.unlocked() || o.complete() != q.complete() || o.pinned() != q.pinned()
                    || o.rewardsAvailable() != q.rewardsAvailable() || o.detailed() != q.detailed() || o.progressSum() != q.progressSum()) return false;
        }
        return true;
    }

    static boolean ready() { return snap != null; }
    static List<String> chapters() { return snap == null ? List.of() : snap.chapters(); }
    static Quest quest(String id) { return id == null ? null : byId.get(id); }
    static Collection<Quest> quests() { return byId.values(); }
    static List<Quest> chain(String chapter) { return chains.getOrDefault(chapter, List.of()); }

    /** Chain order inside a chapter: by dependency depth, then by position on Theseus's map. */
    private static void buildChains() {
        chains.clear();
        Map<String, Integer> depth = new HashMap<>();
        for (String c : snap.chapters()) {
            List<Quest> list = new ArrayList<>();
            for (Quest q : byId.values()) if (q.chapter().equals(c)) list.add(q);
            list.sort(Comparator.comparingInt((Quest q) -> depth(q, c, depth, new HashSet<>())).thenComparingInt(Quest::y).thenComparingInt(Quest::x));
            chains.put(c, list);
        }
    }

    private static int depth(Quest q, String chapter, Map<String, Integer> memo, Set<String> seen) {
        Integer m = memo.get(q.id());
        if (m != null) return m;
        if (!seen.add(q.id())) return 0;
        int d = 0;
        for (String dep : q.dependencies()) {
            Quest p = byId.get(dep);
            if (p != null && p.chapter().equals(chapter)) d = Math.max(d, depth(p, chapter, memo, seen) + 1);
        }
        memo.put(q.id(), d);
        return d;
    }

    /** 1-based place of a quest in its chapter's chain. */
    static int number(Quest q) { return chain(q.chapter()).indexOf(q) + 1; }

    /** Quests that list this one as a dependency. */
    static List<Quest> unlocksNext(Quest q) {
        List<Quest> out = new ArrayList<>();
        for (Quest o : byId.values()) if (o.dependencies().contains(q.id()) && o.visible()) out.add(o);
        return out;
    }

    /** Other open quests from the same giver. */
    static List<Quest> sameGiver(Quest q) {
        String g = giverName(q);
        List<Quest> out = new ArrayList<>();
        if (g.isEmpty()) return out;
        for (Quest o : byId.values()) {
            if (o == q || !giverName(o).equals(g)) continue;
            State st = state(o);
            if (st == State.ACTIVE || st == State.NEW) out.add(o);
        }
        return out;
    }

    static String giverName(Quest q) {
        String g = q.meta("giver");
        int i = g.indexOf('·');
        return (i > 0 ? g.substring(0, i) : g).trim();
    }

    // ------------------------------------------------------------------ sections

    /** Section of a quest: senko.section, else from the chapter name (Act/Arrival = STORY, *Guild = GUILDS). */
    static String section(Quest q) {
        String s = q.meta("section");
        if (!s.isEmpty()) return s.toUpperCase(Locale.ROOT);
        String c = q.chapter(), l = c.toLowerCase(Locale.ROOT);
        if (l.startsWith("act ") || l.startsWith("arrival") || l.startsWith("prologue") || l.startsWith("epilogue") || l.startsWith("main")) return "STORY";
        if (l.contains("guild")) return "GUILDS";
        return c.toUpperCase(Locale.ROOT);
    }

    /** Sections in display order: STORY, GUILDS, then the rest in chapter order. */
    static List<String> sectionOrder() {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        out.add("STORY");
        out.add("GUILDS");
        for (String c : chapters()) for (Quest q : chain(c)) out.add(section(q));
        return new ArrayList<>(out);
    }

    // ------------------------------------------------------------------ difficulty

    enum Difficulty {
        TRIVIAL(0xFF7D8A8F), EASY(0xFF4FD67A), FAIR(0xFFF2D14B), HARD(0xFFFF9A3C), DEADLY(0xFFFF4D5E);
        final int color;
        Difficulty(int c) { color = c; }
    }

    static Difficulty difficulty(Quest q) {
        String d = q.meta("difficulty").toUpperCase(Locale.ROOT);
        for (Difficulty v : Difficulty.values()) if (v.name().equals(d)) return v;
        return null;
    }

    static boolean anyDifficulty() {
        for (Quest q : byId.values()) if (difficulty(q) != null) return true;
        return false;
    }

    // ------------------------------------------------------------------ recent log (this session only)

    record Entry(long time, String text, int color) {}
    private static final Deque<Entry> recent = new ArrayDeque<>();

    static List<Entry> recent() { return new ArrayList<>(recent); }

    private static void add(String text, int color) {
        recent.addFirst(new Entry(System.currentTimeMillis(), text, color));
        while (recent.size() > 6) recent.removeLast();
    }

    private static void log(Map<String, Quest> before) {
        if (before.isEmpty()) return;
        for (Quest q : byId.values()) {
            Quest o = before.get(q.id());
            if (o == null) continue;
            if (!o.complete() && q.complete()) add(q.title() + " completed" + (q.rewardsAvailable() ? " · reward ready to claim" : ""), Gfx.GOLD);
            else if (!o.unlocked() && q.unlocked() && q.visible()) add("New: " + q.title() + (giverName(q).isEmpty() ? "" : " from " + giverName(q)), Gfx.CYAN);
            else if (o.detailed() && q.detailed() && q.progressSum() > o.progressSum()) {
                for (int i = 0; i < q.tasks().size() && i < o.tasks().size(); i++) {
                    var t = q.tasks().get(i);
                    if (t.progress() > o.tasks().get(i).progress()) {
                        add(q.title() + ": " + t.title() + " " + Math.min(t.progress(), t.target()) + " / " + t.target(), Gfx.LIGHT);
                        break;
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ prefs (config/senkoui-dispatch.json)

    static String tracked;
    static final Set<String> collapsed = new HashSet<>(Set.of("COMPLETED", "LOCKED"));
    static String tab = "JOURNAL";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("senkoui-dispatch.json"); }

    static void loadPrefs() {
        try {
            if (!Files.exists(file())) return;
            JsonObject o = GSON.fromJson(Files.readString(file()), JsonObject.class);
            if (o.has("tracked")) tracked = o.get("tracked").getAsString();
            if (o.has("tab")) tab = o.get("tab").getAsString();
            if (o.has("collapsed")) { collapsed.clear(); o.getAsJsonArray("collapsed").forEach(e -> collapsed.add(e.getAsString())); }
        } catch (Exception ignored) {}
    }

    static void savePrefs() {
        try {
            JsonObject o = new JsonObject();
            if (tracked != null) o.addProperty("tracked", tracked);
            o.addProperty("tab", tab);
            o.add("collapsed", GSON.toJsonTree(collapsed));
            Files.writeString(file(), GSON.toJson(o));
        } catch (Exception ignored) {}
    }
}
