package com.senko.uiskills;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.puffish.skillsmod.api.Skill;
import net.puffish.skillsmod.client.config.ClientCategoryConfig;
import net.puffish.skillsmod.client.config.ClientIconConfig;
import net.puffish.skillsmod.client.config.skill.ClientSkillConfig;
import net.puffish.skillsmod.client.config.skill.ClientSkillDefinitionConfig;
import net.puffish.skillsmod.client.data.ClientCategoryData;

import java.util.*;

/**
 * A Senkō Paths tree read from Pufferfish's skill positions: three specs (left, centre, right) 260 units apart,
 * tier n at y = -48n, two talent slots per tier, and each rank of a talent 32 units to the right of the last.
 * The ranks of one talent become one button. Built once per category config; states are read live.
 */
public final class Tree {
    public static final int SPEC_SPACING = 260, TIER_SPACING = 48, RANK_SPACING = 32;

    public final ClientCategoryConfig config;
    public final List<Talent> talents = new ArrayList<>();
    public final List<List<Talent>> specs = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    public int maxTier = 0;
    /** The starting node (Street Contract etc.), spec -1, tier 0; null if the tree has none. */
    public Talent root;

    public static final class Talent {
        public final int spec, tier, slot;
        public final List<ClientSkillConfig> ranks = new ArrayList<>();
        public final List<ClientSkillDefinitionConfig> defs = new ArrayList<>();
        public Talent parent;
        public String name = "";
        public ItemStack icon = ItemStack.EMPTY;
        Talent(int spec, int tier, int slot) { this.spec = spec; this.tier = tier; this.slot = slot; }
        public int n() { return ranks.size(); }
        public int required() { return defs.isEmpty() ? 0 : defs.get(0).requiredSpentPoints(); }
    }

    /** What a talent button shows. */
    public enum Look { MAX, PART, OPEN, GATED, NO_POINTS, LOCKED, SEALED, OUT }

    private Tree(ClientCategoryConfig config) { this.config = config; }

    /** Cache by identity: the config is a record, and hashing its maps every frame would be wasteful. */
    private record Entry(java.lang.ref.WeakReference<ClientCategoryConfig> config, Optional<Tree> tree) {}
    private static final List<Entry> CACHE = new ArrayList<>();

    /** The tree for this category, or empty when its skills don't follow the Senkō layout. */
    public static Optional<Tree> of(ClientCategoryConfig config) {
        CACHE.removeIf(e -> e.config().get() == null);
        for (Entry e : CACHE) if (e.config().get() == config) return e.tree();
        Optional<Tree> t = parse(config);
        CACHE.add(new Entry(new java.lang.ref.WeakReference<>(config), t));
        return t;
    }

    private static Optional<Tree> parse(ClientCategoryConfig config) {
        Tree t = new Tree(config);
        Map<String, Talent> bySkill = new HashMap<>();
        Map<Long, Talent> byKey = new HashMap<>();
        for (ClientSkillConfig s : config.skills().values()) {
            if (s.isRoot()) {
                if (t.root == null) {
                    ClientSkillDefinitionConfig d = config.definitions().get(s.definitionId());
                    if (d == null) return Optional.empty();
                    t.root = new Talent(-1, 0, 0);
                    t.root.ranks.add(s);
                    t.root.defs.add(d);
                    t.root.name = d.title().getString();
                    if (d.icon() instanceof ClientIconConfig.ItemIconConfig ic) t.root.icon = ic.item();
                }
                continue;
            }
            int spec = Math.round(s.x() / (float) SPEC_SPACING);
            if (spec < -1 || spec > 1) return Optional.empty();
            int rel = s.x() - spec * SPEC_SPACING;
            int slot = rel < 0 ? 0 : 1;
            if (Math.abs(s.y()) % TIER_SPACING != 0 || s.y() >= 0) return Optional.empty();
            int tier = -s.y() / TIER_SPACING;
            long key = ((spec + 1L) << 32) | ((long) tier << 8) | slot;
            Talent tal = byKey.computeIfAbsent(key, k -> new Talent(spec + 1, tier, slot));
            tal.ranks.add(s);
            bySkill.put(s.id(), tal);
        }
        if (byKey.isEmpty()) return Optional.empty();
        for (Talent tal : byKey.values()) {
            tal.ranks.sort(Comparator.comparingInt(ClientSkillConfig::x));
            for (int i = 1; i < tal.ranks.size(); i++)
                if (tal.ranks.get(i).x() - tal.ranks.get(i - 1).x() != RANK_SPACING) return Optional.empty();
            for (ClientSkillConfig s : tal.ranks) {
                ClientSkillDefinitionConfig d = config.definitions().get(s.definitionId());
                if (d == null) return Optional.empty();
                tal.defs.add(d);
            }
            ClientSkillDefinitionConfig d0 = tal.defs.get(0);
            tal.name = stripRank(d0.title().getString(), tal.n());
            if (d0.icon() instanceof ClientIconConfig.ItemIconConfig ic) tal.icon = ic.item();
            t.maxTier = Math.max(t.maxTier, tal.tier);
        }
        // parent = the neighbour of the first rank that sits in another talent of a lower tier
        for (Talent tal : byKey.values()) {
            Collection<String> nb = config.skillNormalNeighbors().getOrDefault(tal.ranks.get(0).id(), List.of());
            for (String id : nb) {
                Talent o = bySkill.get(id);
                if (o != null && o != tal && o.tier < tal.tier) { tal.parent = o; break; }
            }
            if (tal.parent == null && t.root != null && tal.tier == 1) tal.parent = t.root;
        }
        t.talents.addAll(byKey.values());
        t.talents.sort(Comparator.comparingInt((Talent a) -> a.tier).thenComparingInt(a -> a.slot));
        for (Talent tal : t.talents) t.specs.get(tal.spec).add(tal);
        return Optional.of(t);
    }

    static String stripRank(String title, int n) {
        if (n > 1 && title.endsWith(" I")) return title.substring(0, title.length() - 2);
        return title;
    }

    // ------------------------------------------------------------------ live state

    public static int rank(ClientCategoryData data, Talent t) {
        int r = 0;
        for (ClientSkillConfig s : t.ranks) if (data.getSkillState(s) == Skill.State.UNLOCKED) r++;
        return r;
    }

    public static Optional<ClientSkillConfig> next(ClientCategoryData data, Talent t) {
        int r = rank(data, t);
        return r < t.n() ? Optional.of(t.ranks.get(r)) : Optional.empty();
    }

    public boolean isProtocol(Talent t) { return t.tier == maxTier && t.spec >= 0; }

    public Look look(ClientCategoryData data, Talent t) {
        int r = rank(data, t);
        if (r >= t.n()) return Look.MAX;
        Skill.State st = data.getSkillState(t.ranks.get(r));
        if (st == null) st = Skill.State.LOCKED;
        boolean bp = isProtocol(t);
        switch (st) {
            case AFFORDABLE: return r > 0 ? Look.PART : Look.OPEN;
            case EXCLUDED: return Look.OUT;
            case AVAILABLE:
                if (r > 0) return Look.PART;
                if (bp) return Look.SEALED;
                if (data.getSpentPoints() < t.defs.get(r).requiredSpentPoints()) return Look.GATED;
                return Look.NO_POINTS;
            default:
                if (r > 0) return Look.PART;
                return bp ? Look.SEALED : Look.LOCKED;
        }
    }

    public boolean canLearn(ClientCategoryData data, Talent t) {
        return next(data, t).map(s -> data.getSkillState(s) == Skill.State.AFFORDABLE).orElse(false);
    }

    public int specPoints(ClientCategoryData data, int spec) {
        int p = 0;
        for (Talent t : specs.get(spec)) p += rank(data, t);
        return p;
    }

    public int specRanks(int spec) {
        int p = 0;
        for (Talent t : specs.get(spec)) p += t.n();
        return p;
    }

    // ------------------------------------------------------------------ text

    /** One styled piece of a description. */
    public record Piece(String text, Style style) {}

    public static List<Piece> pieces(Component c) {
        List<Piece> out = new ArrayList<>();
        c.visit((style, text) -> { if (!text.isEmpty()) out.add(new Piece(text, style)); return Optional.empty(); }, Style.EMPTY);
        return out;
    }

    public String pathName() { return config.title().getString(); }

    /** "Senkō Zaibatsu Security Contractors." -> "SECURITY CONTRACTORS" */
    public String division() {
        for (Piece p : pieces(config.description())) {
            String s = p.text().trim();
            if (s.isEmpty() || p.style().isItalic()) continue;
            s = s.replaceFirst("^Senkō Zaibatsu ", "").replaceFirst("\\.$", "");
            return s.toUpperCase(Locale.ROOT);
        }
        return "";
    }

    public String lore() {
        for (Piece p : pieces(config.description())) if (p.style().isItalic()) return p.text().trim();
        return "";
    }
}
