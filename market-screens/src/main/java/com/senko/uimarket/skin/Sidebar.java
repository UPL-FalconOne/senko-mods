package com.senko.uimarket.skin;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Economy Craft's "Balance" sidebar as a Senko glass panel: navy glass (Senko UI's 6,8,18 at 80%), cyan top line,
 * pink bottom line, cut top-right / bottom-left corners, faint scanlines, Plex Mono text. Your own row is pink.
 * Same place as the vanilla sidebar (right edge, vertically centred).
 */
public final class Sidebar {
    private Sidebar() {}

    private static final int GLASS = 0xE6060812, SCAN = 0x0FFFFFFF, MAX_ROWS = 10, ROW_H = 9, PAD = 4, CUT = 3;
    // 3/4 size (Talon, Dec 11): its own Plex font at 5.25 (drawn natively, no scaling blur)
    // the "BANK OF SENKŌ BAY" stamp: pink, 3/4 of the row text (Talon, Dec 11)
    private static final net.minecraft.network.chat.FontDescription TINY =
            new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("senkouimarket", "plex_tiny"));
    private static final int TITLE_H = 7;
    private static final net.minecraft.network.chat.FontDescription SMALL =
            new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("senkouimarket", "plex_small"));
    private static final Comparator<PlayerScoreEntry> ORDER =
            Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

    public static boolean handles(Objective o) { return "eco_balance".equals(o.getName()); }

    private static Component plex(String s) { return Component.literal(s).withStyle(st -> st.withFont(SMALL)); }

    /** Text with a 1 physical px dark drop shadow (readability over the open world). */
    private static void st(GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, Component c, int x, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x + 0.5f, y + 0.5f);
        g.text(f, c, 0, 0, 0xE6000000, false);
        g.pose().popMatrix();
        Skin.stext(g, f, c, x, y, color);
    }

    public static void draw(GuiGraphicsExtractor g, Objective o) {
        Minecraft mc = Minecraft.getInstance();
        Font f = mc.font;
        Scoreboard board = o.getScoreboard();
        NumberFormat fmt = o.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        List<PlayerScoreEntry> entries = board.listPlayerScores(o).stream().filter(e -> !e.isHidden()).sorted(ORDER).limit(MAX_ROWS).toList();
        String self = mc.player == null ? "" : mc.player.getScoreboardName();

        // Talon (Dec 11): fixed two-line header instead of the objective title
        Component title = Component.literal("BANK OF SENKŌ BAY").withStyle(st -> st.withFont(TINY)), sub = plex("CURRENT BALANCE");
        int n = entries.size();
        Component[] rank = new Component[n], name = new Component[n], value = new Component[n];
        boolean[] mine = new boolean[n];
        int rankW = 0, nameW = 0, valueW = 0;
        for (int i = 0; i < n; i++) {
            PlayerScoreEntry e = entries.get(i);
            rank[i] = plex(String.format("%02d", i + 1));
            name[i] = plex(Ec.clean(PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), e.ownerName()).getString()));
            value[i] = plex(Ec.clean(e.formatValue(fmt).getString()));
            mine[i] = e.owner().equals(self);
            rankW = Math.max(rankW, f.width(rank[i]));
            nameW = Math.max(nameW, f.width(name[i]));
            valueW = Math.max(valueW, f.width(value[i]));
        }
        int inner = Math.max(Math.max(f.width(title), f.width(sub)), rankW + 5 + nameW + 9 + valueW);
        int w = inner + PAD * 2;
        int h = 4 + TITLE_H + ROW_H + 3 + n * ROW_H + 3;
        int x1 = g.guiWidth() - 3, x0 = x1 - w;
        int y0 = g.guiHeight() / 2 - h / 2;
        // Docked under Senko UI's Xaero minimap frame when there is one: same left/right edges, 2 units below
        float[] dock = null;   // Talon (Dec 11): docking under the minimap looked off; back on the right edge (MinimapDock kept for later)
        if (dock != null) {
            int fx0 = Math.round(dock[0]), fx1 = Math.round(dock[2]);
            x1 = fx1;
            x0 = Math.min(fx0, fx1 - w);
            w = x1 - x0;
            y0 = Math.round(dock[3]) + 2;
        }
        int y1 = y0 + h;

        // glass with cut top-right and bottom-left corners
        g.fill(x0, y0 + CUT, x1, y1 - CUT, GLASS);
        for (int i = 0; i < CUT; i++) {
            g.fill(x0 + (CUT - i), y0 + i, x1, y0 + i + 1, GLASS);
            g.fill(x0 + (CUT - i), y1 - 1 - i, x1, y1 - i, GLASS);
        }
        // no scanlines on the sidebar: it sits over the bright world all the time (Talon picked F)
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        // dashed rule under the title
        int ry = (y0 + 4 + TITLE_H + ROW_H) * 2;
        for (int x = (x0 + PAD) * 2; x < (x1 - PAD) * 2; x += 7) g.fill(x, ry, Math.min(x + 4, (x1 - PAD) * 2), ry + 1, 0x5A2EE6E6);
        g.pose().popMatrix();
        Edges.draw(g, x0, y0, x1, y1, CUT, Edges.CYAN, Edges.PINK, true);

        st(g, f, title, x0 + PAD, y0 + 4, Skin.PINK);
        st(g, f, sub, x0 + PAD, y0 + 4 + TITLE_H, Skin.DIM);
        int y = y0 + 4 + TITLE_H + ROW_H + 4;
        for (int i = 0; i < n; i++) {
            int c = mine[i] ? Skin.PINK : Skin.CYAN;
            st(g, f, rank[i], x0 + PAD, y, Skin.DIM);
            st(g, f, name[i], x0 + PAD + rankW + 5, y, c);
            st(g, f, value[i], x1 - PAD - f.width(value[i]), y, c);
            y += ROW_H;
        }
    }
}
