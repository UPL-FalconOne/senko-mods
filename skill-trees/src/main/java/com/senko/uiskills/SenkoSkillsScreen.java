package com.senko.uiskills;

import com.mojang.blaze3d.platform.InputConstants;
import com.senko.uiskills.Tree.Look;
import com.senko.uiskills.Tree.Talent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.puffish.skillsmod.client.SkillsClientMod;
import net.puffish.skillsmod.client.config.ClientIconConfig;
import net.puffish.skillsmod.client.data.ClientCategoryData;
import net.puffish.skillsmod.client.data.ClientSkillScreenData;
import net.puffish.skillsmod.client.network.packets.out.SkillClickOutPacket;

import java.util.*;

import static com.senko.uiskills.Gfx.*;

/**
 * Design B "Dossier" (Talon, Dec 13): spec rail on the left, one spec's talents as cards in the middle,
 * details of the hovered talent on the right. Laid out on a 960x540 canvas (GUI scale 2 at 1080p) and scaled to fit.
 * Click a card to learn its next rank, the same click Pufferfish's own screen sends.
 */
public final class SenkoSkillsScreen extends Screen {
    private static final int CW = 960, CH = 540;
    private static final int PX = 24, PY = 12, PW = 912, PH = 516;
    private static final int CARD_W = 150, CARD_H = 28;
    /** Talon, Dec 13: 75% of full-screen size. */
    private static final float SIZE = Gfx.SIZE;
    private static final int ROOT_X = 36, ROOT_Y = 120, ROOT_W = 170, SPEC_Y = 158;
    private static final String[] SPEC_KEY = {"L", "C", "R"};

    /** Spec names per tree (not in Pufferfish's data): left, centre, right; then roles. */
    private static final Map<String, String[]> SPECS = Map.of(
            "miner", new String[]{"TUNNEL RAT", "EXCAVATOR", "PROSPECTOR", "SURVIVAL", "SPEED", "LOOT"},
            "ronin", new String[]{"BULWARK", "EDGE", "GHOST", "TANK", "MELEE", "RANGED / STEALTH"},
            "tidewalker", new String[]{"DOCKHAND", "DIVER", "ANGLER", "HARBOR WORK", "UNDERWATER", "FISHING"},
            "greenline", new String[]{"COOK", "GROWER", "RANCHER", "FOOD", "CROPS", "ANIMALS"},
            "reclamation", new String[]{"RIGGER", "TIMBER", "SALVAGER", "BUILDING AT HEIGHT", "LUMBER", "REPAIR / RECYCLE"});

    /** The mod's real version, shown in the title (Talon, Dec 13: "PATHS.SYS-0.1.4"). */
    private static final String VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("senkouiskills")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
    private static final String MC_VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");

    private static final Map<Identifier, Integer> lastSpec = new HashMap<>();

    private final ClientSkillScreenData data;
    private Identifier categoryId;
    private int spec = -1;
    private Talent shown;           // talent in the detail pane (last hovered)

    private float s = 1f;
    private float ox, oy;

    /** Hit boxes of the last frame, canvas coordinates. */
    private record Hit(int x, int y, int w, int h, Runnable action, Talent talent) {
        boolean in(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }
    private final List<Hit> hits = new ArrayList<>();

    public SenkoSkillsScreen(ClientSkillScreenData data, Optional<Identifier> categoryId) {
        super(Component.literal("Skills"));
        this.data = data;
        this.categoryId = categoryId.orElse(null);
    }

    /** True when every visible category follows the Senkō layout. */
    public static boolean supports(ClientSkillScreenData data) {
        if (data.getCategoriesCount() == 0) return false;
        return data.streamCategories().allMatch(c -> Tree.of(c.getConfig()).isPresent());
    }

    private Optional<ClientCategoryData> category() {
        if (categoryId != null) {
            Optional<ClientCategoryData> c = data.getCategory(categoryId);
            if (c.isPresent()) return c;
        }
        Optional<ClientCategoryData> first = data.streamCategories().findFirst();
        first.ifPresent(c -> categoryId = c.getConfig().id());
        return first;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (minecraft != null && minecraft.level != null) extractBlurredBackground(g);   // frosted glass needs the blur (as Dispatch)
        g.fill(0, 0, width, height, 0x50020308);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        Optional<ClientCategoryData> oc = category();
        if (oc.isEmpty()) { onClose(); return; }
        ClientCategoryData cat = oc.get();
        Optional<Tree> ot = Tree.of(cat.getConfig());
        if (ot.isEmpty()) { onClose(); return; }
        Tree tree = ot.get();
        if (spec < 0) spec = lastSpec.getOrDefault(categoryId, busiestSpec(tree, cat));

        s = Math.min(width / (float) CW, height / (float) CH) * SIZE;
        ox = (width - CW * s) / 2f;
        oy = (height - CH * s) / 2f;
        double mx = (mouseX - ox) / s, my = (mouseY - oy) / s;

        Font font = this.font;
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(s, s);

        glass(g, PX, PY, PW, PH);
        Edges.draw(g, PX, PY, PX + PW, PY + PH, 8, Edges.CYAN, Edges.PINK);

        String[] names = SPECS.getOrDefault(categoryId.getPath(), new String[]{"LEFT", "CENTER", "RIGHT", "", "", ""});
        Talent hover = null;
        for (Talent t : tree.specs.get(spec)) if (in(mx, my, cardX(t), cardY(t), CARD_W, CARD_H)) hover = t;
        if (tree.root != null && in(mx, my, ROOT_X, ROOT_Y, ROOT_W, CARD_H)) hover = tree.root;
        if (hover != null) shown = hover;
        if (shown == null || (shown != tree.root && (!tree.talents.contains(shown) || shown.spec != spec))) shown = firstUseful(tree, cat);

        // --- layer 1: shapes and item icons
        drawConnections(g, tree, cat);
        for (Talent t : tree.specs.get(spec)) drawCard(g, tree, cat, t, t == hover);
        if (tree.root != null) drawCard(g, tree, cat, tree.root, tree.root == hover);
        drawRailShapes(g, tree, cat, names, mx, my);
        drawDetailShapes(g, tree, cat);

        // --- layer 2: dimming over icons, then all text
        g.nextStratum();
        for (Talent t : tree.specs.get(spec)) dimIcon(g, tree, cat, t);
        if (tree.root != null) dimIcon(g, tree, cat, tree.root);
        drawHeader(g, font, cat, tree);
        drawRailText(g, font, tree, cat, names);
        drawCenterText(g, font, tree, cat, names);
        for (Talent t : tree.specs.get(spec)) drawCardText(g, font, tree, cat, t);
        if (tree.root != null) drawCardText(g, font, tree, cat, tree.root);
        drawDetailText(g, font, tree, cat, mx, my);
        drawFooter(g, font, mx, my);

        g.pose().popMatrix();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private int busiestSpec(Tree tree, ClientCategoryData cat) {
        int best = 1, bp = -1;
        for (int i = 0; i < 3; i++) { int p = tree.specPoints(cat, i); if (p > bp) { bp = p; best = i; } }
        return bp == 0 ? 1 : best;
    }

    private Talent firstUseful(Tree tree, ClientCategoryData cat) {
        if (tree.root != null && Tree.rank(cat, tree.root) == 0) return tree.root;
        List<Talent> list = tree.specs.get(spec);
        for (Talent t : list) if (tree.canLearn(cat, t)) return t;
        for (Talent t : list) if (Tree.rank(cat, t) < t.n()) return t;
        return list.isEmpty() ? null : list.get(list.size() - 1);
    }

    // ------------------------------------------------------------------ layout

    private static int cardX(Talent t) { return t.spec < 0 ? ROOT_X : (t.slot == 0 ? 268 : 438); }
    private static int cardW(Talent t) { return t.spec < 0 ? ROOT_W : CARD_W; }
    private int cardY(Talent t) { return t.spec < 0 ? ROOT_Y : 80 + (t.tier - 1) * 39 + (t.tier >= 11 ? 22 : 0); }
    private static int tierY(int tier) { return 80 + (tier - 1) * 39 + (tier >= 11 ? 22 : 0); }

    // ------------------------------------------------------------------ header / footer

    private void drawHeader(GuiGraphicsExtractor g, Font font, ClientCategoryData cat, Tree tree) {
        // Unified Senkō UI title bar (Talon, Dec 13): ZAIBATSU-OS // PATHS.SYS-<mod version>+<MC version>
        float tx = 40;
        tx += text(g, font, "ZAIBATSU-OS ", BODY, tx, 27, GRAY);
        tx += text(g, font, "// ", BODY, tx, 27, 0xFF3D5A60);
        tx += text(g, font, "PATHS.SYS", BODY, tx, 27, CYAN);
        tx += text(g, font, "-" + VERSION, BODY, tx, 27, 0xFFB8D8DC);
        text(g, font, "+" + MC_VERSION, BODY, tx, 27, 0xFF3D5A60);
        int limit = cat.getConfig().levelLimit();
        String lv = String.valueOf(cat.getCurrentLevel());
        String tail = limit > 0 && limit < Integer.MAX_VALUE ? "/" + limit : "";
        int x = 920 - width(font, tail, BODY);
        text(g, font, tail, BODY, x, 27, MUT);
        x -= width(font, lv, BODY);
        text(g, font, lv, BODY, x, 27, CYAN);
        x -= width(font, "LEVEL ", BODY);
        text(g, font, "LEVEL ", BODY, x, 27, MUT);
        rule(g, 36, 46, 888, 0x5A2EE6E6);
    }

    private void drawFooter(GuiGraphicsExtractor g, Font font, double mx, double my) {
        String close = "[ CLOSE ]";
        int w = width(font, close, BODY) + 16, x = 920 - w, y = 488;
        boolean h = in(mx, my, x, y, w, 15);
        if (h) fill(g, x, y, x + w, y + 15, 0x29FF3EA5);
        box(g, x, y, w, 15, PINK);
        textCenter(g, font, close, BODY, x + w / 2f, midY(BODY, y, 15), PINK);
        hits.add(new Hit(x, y, w, 15, this::onClose, null));
    }

    // ------------------------------------------------------------------ left rail

    private void drawRailShapes(GuiGraphicsExtractor g, Tree tree, ClientCategoryData cat, String[] names, double mx, double my) {
        if (cat.getConfig().icon() instanceof ClientIconConfig.ItemIconConfig ic) {
            g.pose().pushMatrix();
            g.pose().translate(36, 58);
            g.pose().scale(1.5f, 1.5f);
            g.item(ic.item(), 0, 0);
            g.pose().popMatrix();
        }
        int y = SPEC_Y;
        for (int i = 0; i < 3; i++) {
            boolean on = i == spec, h = in(mx, my, 36, y, 170, 46);
            if (on) fill(g, 36, y, 206, y + 46, 0x1A2EE6E6);
            else if (h) fill(g, 36, y, 206, y + 46, 0x0F2EE6E6);
            box(g, 36, y, 170, 46, on ? CYAN : (h ? 0x802EE6E6 : 0x402EE6E6));
            int p = tree.specPoints(cat, i), max = Math.max(1, tree.specRanks(i));
            fill(g, 44, y + 33, 198, y + 36, 0x262EE6E6);
            fill(g, 44, y + 33, 44 + Math.min(154, 154 * p / max), y + 36, CYAN);
            final int idx = i;
            hits.add(new Hit(36, y, 170, 46, () -> setSpec(idx), null));
            y += 52;
        }
        rule(g, 36, 320, 170, 0x5A2EE6E6);
        if (cat.hasExperience() && !capped(cat)) {
            float prog = Math.max(0f, Math.min(1f, cat.getExperienceProgress()));
            fill(g, 36, 392, 206, 395, 0x26FF3EA5);
            fill(g, 36, 392, 36 + Math.round(170 * prog), 395, PINK);
        }
        // more than one path unlocked: arrows to switch
        if (data.getCategoriesCount() > 1) {
            hits.add(new Hit(150, 56, 24, 16, () -> cycleCategory(-1), null));
            hits.add(new Hit(180, 56, 24, 16, () -> cycleCategory(1), null));
        }
    }

    private void drawRailText(GuiGraphicsExtractor g, Font font, Tree tree, ClientCategoryData cat, String[] names) {
        text(g, font, tree.pathName().toUpperCase(Locale.ROOT), HEAD, 68, 58, CYAN);
        text(g, font, tree.division(), BODY, 68, 76, MUT);
        String lore = tree.lore();
        if (tree.root != null && Tree.rank(cat, tree.root) == 0) {
            int a = (int) (180 + 75 * Math.sin(System.currentTimeMillis() / 320.0));
            int c = (a << 24) | 0x2EE6E6;
            text(g, font, "START HERE:", BODY, 36, 94, c);
            text(g, font, "LEARN " + tree.root.name.toUpperCase(Locale.ROOT) + " BELOW", BODY, 36, 105, c);
        } else if (!lore.isEmpty()) {
            List<FormattedCharSequence> lines = split(font, t("\"" + lore + "\"", BODY, Style.EMPTY.withItalic(true)), 170);
            int y = 94;
            for (FormattedCharSequence l : lines) { seq(g, font, l, BODY, 36, y, GRAY); y += 11; if (y > 105) break; }
        }
        if (data.getCategoriesCount() > 1) {
            text(g, font, "<", HEAD, 158, 58, CYAN);
            text(g, font, ">", HEAD, 188, 58, CYAN);
        }
        int y = SPEC_Y;
        for (int i = 0; i < 3; i++) {
            boolean on = i == spec;
            text(g, font, names[i], BODY, 44, y + 6, on ? CYAN : 0xFFB8D8DC);
            textRight(g, font, String.valueOf(tree.specPoints(cat, i)), BODY, 198, y + 6, PINK);
            text(g, font, names[i + 3], BODY, 44, y + 19, MUT);
            y += 52;
        }
        text(g, font, "POINTS AVAILABLE", BODY, 36, 330, MUT);
        text(g, font, String.valueOf(cat.getPointsLeft()), BIG, 36, 352, PINK);
        int x = 36;
        x += text(g, font, "SPENT ", BODY, x, 380, MUT);
        x += text(g, font, String.valueOf(cat.getSpentPoints()), BODY, x, 380, CYAN);
        if (capped(cat)) {
            text(g, font, "ALL POINTS EARNED", BODY, 36, 394, PINK);
        } else if (cat.hasExperience()) {
            text(g, font, " · NEXT LEVEL", BODY, x, 380, MUT);
            text(g, font, cat.getCurrentExperience() + " / " + cat.getRequiredExperience() + " XP", BODY, 36, 400, MUT);
        }
        text(g, font, "CLICK: LEARN A RANK", BODY, 36, 460, MUT);
        text(g, font, "TAB: NEXT SPEC", BODY, 36, 470, MUT);
        text(g, font, "RESPEC: ZAIBATSU TRAINER", BODY, 36, 480, MUT);
    }

    /** No more points to earn: max level, or every point the path can give is already spent (level limit + starting point). */
    private static boolean capped(ClientCategoryData cat) {
        int limit = cat.getConfig().levelLimit();
        return cat.getCurrentLevel() >= limit || (cat.getPointsLeft() == 0 && cat.getSpentPoints() >= limit + 1);
    }

    private void setSpec(int i) {
        if (i == spec) return;
        spec = i;
        shown = null;
        lastSpec.put(categoryId, i);
        click();
    }

    private void cycleCategory(int dir) {
        List<ClientCategoryData> list = data.streamCategories().toList();
        if (list.size() < 2) return;
        int i = 0;
        for (int k = 0; k < list.size(); k++) if (list.get(k).getConfig().id().equals(categoryId)) i = k;
        categoryId = list.get(Math.floorMod(i + dir, list.size())).getConfig().id();
        spec = -1;
        shown = null;
        click();
    }

    // ------------------------------------------------------------------ centre: cards

    private void drawCenterText(GuiGraphicsExtractor g, Font font, Tree tree, ClientCategoryData cat, String[] names) {
        int x = 232;
        x += text(g, font, names[spec], HEAD, x, 58, CYAN);
        String role = names[spec + 3];
        text(g, font, "  // " + (role.isEmpty() ? "" : role + " · ") + tree.specPoints(cat, spec) + " POINTS", BODY, x, 57.4f, MUT);
        for (int tier = 1; tier <= tree.maxTier; tier++) {
            int req = requiredFor(tree, tier);
            textRight(g, font, String.valueOf(req), BODY, 260, tierY(tier) + 10, cat.getSpentPoints() >= req ? CYAN : DARKNUM);
        }
        textRight(g, font, "BLACK PROTOCOL · ONE OF 3", BODY, 590, tierY(tree.maxTier) - 17, VIOLET);
    }

    private int requiredFor(Tree tree, int tier) {
        for (Talent t : tree.talents) if (t.tier == tier) return t.required();
        return 0;
    }

    private void drawConnections(GuiGraphicsExtractor g, Tree tree, ClientCategoryData cat) {
        fill(g, 216, 56, 217, 516, 0x262EE6E6);
        fill(g, 612, 56, 613, 516, 0x262EE6E6);
        int by = tierY(tree.maxTier) - 19;
        rule(g, 262, by, 330, 0xA6B04DFF);
        List<Talent> list = tree.specs.get(spec);
        for (Talent t : list) {
            Talent p = t.parent;
            if (p == null || p.spec < 0) continue;
            boolean lit = Tree.rank(cat, p) >= p.n();
            boolean done = Tree.rank(cat, t) >= t.n();
            int col = lit && done ? PINK : (lit ? 0xFF2E8F96 : 0xFF1C282C);
            int ax = cardX(p) + 12, ay = cardY(p) + CARD_H, bx = cardX(t) + 12, bot = cardY(t);
            boolean blocked = false;
            if (p.slot == t.slot)
                for (Talent o : list) if (o != t && o != p && o.slot == t.slot && o.tier > p.tier && o.tier < t.tier) blocked = true;
            if (p.slot == t.slot && !blocked) {
                vline(g, ax, ay, bot, col);
            } else if (p.slot == t.slot) {
                int gx = cardX(t) - 8;
                vline(g, ax, ay, ay + 5, col);
                hline(g, ax, gx, ay + 5, col);
                vline(g, gx, ay + 5, bot - 5, col);
                hline(g, gx, bx, bot - 5, col);
                vline(g, bx, bot - 5, bot, col);
            } else {
                vline(g, ax, ay, ay + 5, col);
                hline(g, ax, bx, ay + 5, col);
                vline(g, bx, ay + 5, bot, col);
            }
        }
    }

    private int border(Look l) {
        return switch (l) {
            case MAX -> PINK;
            case PART, OPEN -> CYAN;
            case GATED, NO_POINTS -> 0x4D2EE6E6;
            case LOCKED, OUT -> 0xFF1F2A2E;
            case SEALED -> 0xFF4A2A6E;
        };
    }

    private int textColor(Look l) {
        return switch (l) {
            case MAX -> PINK;
            case PART, OPEN -> CYAN;
            case GATED, NO_POINTS -> 0xFF4F6E74;
            case LOCKED, OUT -> 0xFF3A4A4E;
            case SEALED -> 0xFF7A5A9E;
        };
    }

    private void drawCard(GuiGraphicsExtractor g, Tree tree, ClientCategoryData cat, Talent t, boolean hover) {
        Look l = tree.look(cat, t);
        int x = cardX(t), y = cardY(t), CARD_W = cardW(t);
        int bg = switch (l) {
            case MAX -> 0x14FF3EA5;
            case PART, OPEN -> 0x142EE6E6;
            default -> 0xE605070D;
        };
        fill(g, x, y, x + CARD_W, y + CARD_H, bg);
        if (hover) {
            fill(g, x, y, x + CARD_W, y + CARD_H, 0x12FFFFFF);
            box(g, x - 1, y - 1, CARD_W + 2, CARD_H + 2, 0x59FFFFFF);
            box(g, x, y, CARD_W, CARD_H, 0xFFFFFFFF);
        } else if (l == Look.GATED || l == Look.NO_POINTS) dashBox(g, x, y, CARD_W, CARD_H, border(l));
        else if (tree.canLearn(cat, t)) {
            glow(g, x, y, CARD_W, CARD_H);
            box(g, x, y, CARD_W, CARD_H, CYAN);
        }
        else box(g, x, y, CARD_W, CARD_H, border(l));
        if (!t.icon.isEmpty()) g.item(t.icon, x + 5, y + 6);
        // rank pips
        int r = Tree.rank(cat, t), tc = textColor(l);
        int px = x + 27, py = y + 20;
        for (int i = 0; i < t.n(); i++) {
            int c = i < r ? tc : ((l == Look.OPEN || l == Look.PART) ? 0x592EE6E6 : 0x405A6E78);
            fill(g, px, py, px + 7, py + 3, c);
            px += 9;
        }
        hits.add(new Hit(x, y, CARD_W, CARD_H, () -> learn(tree, cat, t), t));
    }

    /** Pulsing cyan glow around a talent you can learn right now (Talon, Dec 13). */
    private static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        double p = 0.6 + 0.4 * Math.sin(System.currentTimeMillis() / 320.0);
        glowBox(g, x, y, w, h, CYAN, p);
        fill(g, x, y, x + w, y + h, (int) (0x1C * p) << 24 | 0x2EE6E6);
    }

    private void dimIcon(GuiGraphicsExtractor g, Tree tree, ClientCategoryData cat, Talent t) {
        Look l = tree.look(cat, t);
        int a = switch (l) {
            case GATED, NO_POINTS -> 0x8C;
            case LOCKED, OUT, SEALED -> 0xB8;
            default -> 0;
        };
        if (a > 0) fill(g, cardX(t) + 5, cardY(t) + 6, cardX(t) + 21, cardY(t) + 22, (a << 24) | 0x05070D);
    }

    private void drawCardText(GuiGraphicsExtractor g, Font font, Tree tree, ClientCategoryData cat, Talent t) {
        Look l = tree.look(cat, t);
        int x = cardX(t), y = cardY(t), tc = textColor(l), CARD_W = cardW(t);
        text(g, font, t.name.toUpperCase(Locale.ROOT), BODY, x + 27, y + 4, tc);
        int r = Tree.rank(cat, t);
        String right = switch (l) {
            case MAX, PART, OPEN -> r + "/" + t.n();
            case GATED -> t.required() + " PTS";
            case NO_POINTS -> "NO POINTS";
            case SEALED -> "SEALED";
            case OUT -> "LOCKED OUT";
            case LOCKED -> "";
        };
        int rc = l == Look.SEALED ? VIOLET : (l == Look.GATED || l == Look.NO_POINTS ? 0xFF4F6E74 : tc);
        if (!right.isEmpty()) textRight(g, font, right, BODY, x + CARD_W - 6, y + 15, rc);
    }

    // ------------------------------------------------------------------ right: details

    private void drawDetailShapes(GuiGraphicsExtractor g, Tree tree, ClientCategoryData cat) {
        if (shown == null) return;
        Look l = tree.look(cat, shown);
        boolean bp = tree.isProtocol(shown);
        int bc = bp ? 0xFF4A2A6E : border(l);
        fill(g, 628, 76, 668, 116, bp ? 0xFF0C0818 : 0xFF05070D);
        if (l == Look.GATED || l == Look.NO_POINTS) dashBox(g, 628, 76, 40, 40, bc); else box(g, 628, 76, 40, 40, bc);
        if (!shown.icon.isEmpty()) {
            g.pose().pushMatrix();
            g.pose().translate(632, 80);
            g.pose().scale(2f, 2f);
            g.item(shown.icon, 0, 0);
            g.pose().popMatrix();
        }
    }

    private void drawDetailText(GuiGraphicsExtractor g, Font font, Tree tree, ClientCategoryData cat, double mx, double my) {
        text(g, font, "DETAILS", BODY, 628, 60, MUT);
        if (shown == null) return;
        Talent t = shown;
        Look l = tree.look(cat, t);
        boolean bp = tree.isProtocol(t);
        String[] names = SPECS.getOrDefault(categoryId.getPath(), new String[]{"LEFT", "CENTER", "RIGHT"});
        text(g, font, t.name, HEAD, 678, 80, 0xFFFFFFFF);
        text(g, font, t.spec < 0 ? "STARTING CONTRACT · " + tree.pathName().toUpperCase(Locale.ROOT) : (bp ? "BLACK PROTOCOL · " : "TIER " + t.tier + " · ") + names[t.spec], BODY, 678, 98, bp ? VIOLET : MUT);

        int y = 130;
        for (FormattedCharSequence line : split(font, description(tree, cat, t), 290)) {
            seq(g, font, line, BODY, 628, y, 0xFFFFFFFF);
            y += 12;
            if (y > 250) break;
        }

        rule(g, 628, 262, 292, 0x5A2EE6E6);
        int r = Tree.rank(cat, t);
        if (r >= t.n()) {
            text(g, font, "MAXED", BODY, 628, 272, PINK);
        } else {
            text(g, font, "TO UNLOCK", BODY, 628, 272, MUT);
            int cy = 288;
            int req = t.required();
            if (req > 0) cy = step(g, font, "Spend " + req + " points in " + tree.pathName(), cat.getSpentPoints() + " / " + req, cat.getSpentPoints() >= req, cy);
            if (t.parent != null) {
                int pr = Tree.rank(cat, t.parent);
                cy = step(g, font, (t.parent.spec < 0 ? "Learn " : "Max ") + t.parent.name, pr + " / " + t.parent.n(), pr >= t.parent.n(), cy);
            }
            if (l != Look.OUT) cy = step(g, font, "A free point", String.valueOf(cat.getPointsLeft()), cat.getPointsLeft() > 0, cy);
            if (bp) step(g, font, "No other Black Protocol", l == Look.OUT ? "TAKEN" : "OK", l != Look.OUT, cy);
        }

        // learn button
        String label;
        boolean can = tree.canLearn(cat, t);
        if (r >= t.n()) label = "[ MAXED ]";
        else if (can) label = "[ LEARN RANK " + (r + 1) + " ]";
        else if (l == Look.OUT) label = "[ LOCKED OUT ]";
        else if (cat.getSpentPoints() < t.required()) label = "[ LEARN · NEEDS " + (t.required() - cat.getSpentPoints()) + " MORE POINTS SPENT ]";
        else if (cat.getPointsLeft() <= 0) label = "[ NO POINTS LEFT ]";
        else label = "[ LOCKED ]";
        int w = width(font, label, BODY) + 16, bx = 628, by = 488;
        int col = can ? CYAN : 0xFF3D5A60;
        if (can && in(mx, my, bx, by, w, 15)) fill(g, bx, by, bx + w, by + 15, 0x292EE6E6);
        box(g, bx, by, w, 15, can ? CYAN : DARKNUM);
        textCenter(g, font, label, BODY, bx + w / 2f, midY(BODY, by, 15), col);
        if (can) hits.add(new Hit(bx, by, w, 15, () -> learn(tree, cat, t), null));
    }

    private int step(GuiGraphicsExtractor g, Font font, String what, String value, boolean done, int y) {
        if (done) fill(g, 628, y + 4, 634, y + 10, CYAN); else box(g, 628, y + 4, 6, 6, GRAY);
        text(g, font, what, BODY, 640, y, done ? CYAN : GRAY);
        textRight(g, font, done ? "✓" : value, BODY, 920, y, done ? CYAN : PINK);
        return y + 14;
    }

    /**
     * The talent's own tooltip text, cleaned up: "Rank r/N" from live state, requirement lines only while unmet
     * (the points one with progress), and at rank 0 no "Next rank" preview.
     */
    static Component description(Tree tree, ClientCategoryData cat, Talent t) {
        int r = Tree.rank(cat, t);
        int di = r == 0 ? 0 : Math.min(r, t.n()) - 1;
        List<Tree.Piece> pieces = Tree.pieces(t.defs.get(di).description());
        MutableComponent out = Component.empty();
        boolean skipNext = false;
        for (Tree.Piece p : pieces) {
            String s = p.text();
            String trimmed = s.strip();
            if (skipNext) { skipNext = false; continue; }
            if (trimmed.matches("Rank \\d+/\\d+")) {
                s = s.replace(trimmed, "Rank " + r + "/" + t.n());
            } else if (trimmed.startsWith("Requires ")) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("Requires (\\d+) points? in (.+)").matcher(trimmed);
                if (m.matches()) {
                    int n = Integer.parseInt(m.group(1));
                    String what = m.group(2);
                    if (what.equalsIgnoreCase(tree.pathName())) {
                        if (cat.getSpentPoints() >= n) continue;
                        s = s + " (" + cat.getSpentPoints() + "/" + n + ")";
                    } else if (t.parent != null && Tree.rank(cat, t.parent) >= t.parent.n()) {
                        continue;
                    }
                }
            } else if (r == 0 && trimmed.equals("Next rank:")) {
                skipNext = true;
                continue;
            }
            out.append(Component.literal(s).withStyle(p.style().withFont(BODY)));
        }
        return out;
    }

    // ------------------------------------------------------------------ input

    private void learn(Tree tree, ClientCategoryData cat, Talent t) {
        shown = t;
        if (minecraft == null || minecraft.player == null || minecraft.player.isSpectator()) return;
        if (!tree.canLearn(cat, t)) return;
        Tree.next(cat, t).ifPresent(skill -> {
            SkillsClientMod.getInstance().getPacketSender().send(new SkillClickOutPacket(cat.getConfig().id(), skill.id()));
            click();
        });
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double mx = (event.x() - ox) / s, my = (event.y() - oy) / s;
            for (Hit h : List.copyOf(hits)) if (h.in(mx, my)) { h.action().run(); return true; }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (SkillsClientMod.OPEN_KEY_BINDING.matches(event)) { onClose(); return true; }
        if (event.key() == InputConstants.KEY_TAB) { setSpec((spec + 1) % 3); return true; }
        return super.keyPressed(event);
    }
}
