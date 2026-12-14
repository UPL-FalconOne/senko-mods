package com.senko.uiskills;

import com.google.gson.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.puffish.skillsmod.api.Skill;
import net.puffish.skillsmod.client.config.ClientCategoryConfig;
import net.puffish.skillsmod.client.config.skill.*;
import net.puffish.skillsmod.client.data.ClientCategoryData;
import java.nio.file.*;
import java.util.*;

public class LayoutCheck {
    static Component comp(JsonElement e) {
        if (e.isJsonPrimitive()) return Component.literal(e.getAsString());
        JsonArray a = e.isJsonArray() ? e.getAsJsonArray() : null;
        MutableComponent root = Component.empty();
        for (JsonElement x : a) {
            JsonObject o = x.getAsJsonObject();
            Style st = Style.EMPTY;
            if (o.has("color")) st = st.withColor(TextColor.parseColor(o.get("color").getAsString()).getOrThrow());
            if (o.has("italic")) st = st.withItalic(o.get("italic").getAsBoolean());
            root.append(Component.literal(o.get("text").getAsString()).withStyle(st));
        }
        return root;
    }
    static net.puffish.skillsmod.client.config.colors.ClientColorsConfig colors() {
        var c = new net.puffish.skillsmod.client.config.colors.ClientColorConfig(0);
        var fs = new net.puffish.skillsmod.client.config.colors.ClientFillStrokeColorsConfig(c, c);
        return new net.puffish.skillsmod.client.config.colors.ClientColorsConfig(new net.puffish.skillsmod.client.config.colors.ClientConnectionsColorsConfig(fs, fs, fs, fs, fs), null, fs);
    }
    public static void main(String[] args) throws Exception {
        String dir = args[0];
        JsonObject S = JsonParser.parseString(Files.readString(Path.of(dir, "skills.json"))).getAsJsonObject();
        JsonObject D = JsonParser.parseString(Files.readString(Path.of(dir, "definitions.json"))).getAsJsonObject();
        JsonObject C = JsonParser.parseString(Files.readString(Path.of(dir, "connections.json"))).getAsJsonObject();
        JsonObject cat = JsonParser.parseString(Files.readString(Path.of(dir, "category.json"))).getAsJsonObject();
        Map<String, ClientSkillDefinitionConfig> defs = new HashMap<>();
        for (var en : D.entrySet()) {
            JsonObject o = en.getValue().getAsJsonObject();
            defs.put(en.getKey(), new ClientSkillDefinitionConfig(en.getKey(), Component.literal(o.get("title").getAsString()), comp(o.get("description")), Component.empty(),
                null, null, 1f, 1, 0, 0, o.has("required_spent_points") ? o.get("required_spent_points").getAsInt() : 0, 0));
        }
        Map<String, ClientSkillConfig> skills = new LinkedHashMap<>();
        for (var en : S.entrySet()) {
            JsonObject o = en.getValue().getAsJsonObject();
            skills.put(en.getKey(), new ClientSkillConfig(en.getKey(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("definition").getAsString(), o.has("root") && o.get("root").getAsBoolean()));
        }
        List<ClientSkillConnectionConfig> normal = new ArrayList<>();
        for (JsonElement p : C.getAsJsonObject("normal").getAsJsonArray("bidirectional")) normal.add(new ClientSkillConnectionConfig(p.getAsJsonArray().get(0).getAsString(), p.getAsJsonArray().get(1).getAsString(), true));
        var cfg = new ClientCategoryConfig(Identifier.fromNamespaceAndPath("puffish_skills", "ronin"), 0, Component.literal(cat.get("title").getAsString()), comp(cat.get("description")), Component.empty(),
            null, null, colors(), false, Integer.MAX_VALUE, 65, defs, skills, normal, List.of());
        Tree tree = Tree.of(cfg).orElseThrow();
        System.out.println("talents " + tree.talents.size() + " maxTier " + tree.maxTier + " division=" + tree.division() + " lore=" + tree.lore());
        // scenario from the mockups: 23 spent, 2 free
        Set<String> own = new HashSet<>(List.of("root"));
        String[] full = {"mono_edge", "servo_wrist", "shred_edge", "long_blade", "katana_drills", "sweep_protocol", "breach_axe", "adrenal_pump", "riot_plating"};
        for (String k : skills.keySet()) for (String f : full) if (k.equals(f) || k.matches(f + "_\\d")) own.add(k);
        own.add("subdermal_mesh_1");
        Map<String, Skill.State> st = new HashMap<>();
        int spent = own.size();
        for (var sk : skills.values()) {
            if (own.contains(sk.id())) { st.put(sk.id(), Skill.State.UNLOCKED); continue; }
            boolean reach = false;
            for (String n : cfg.skillNormalNeighbors().getOrDefault(sk.id(), List.of())) if (own.contains(n)) reach = true;
            var d = defs.get(sk.definitionId());
            st.put(sk.id(), !reach ? Skill.State.LOCKED : (spent >= d.requiredSpentPoints() ? Skill.State.AFFORDABLE : Skill.State.AVAILABLE));
        }
        var data = new ClientCategoryData(cfg, st, spent, spent + 2, 23, 0, 612, 985);
        String[] sp = {"L", "C", "R"};
        for (var t : tree.talents) System.out.printf("%s t%-2d s%d %-22s %d/%d %-9s parent=%s%n", sp[t.spec], t.tier, t.slot, t.name, Tree.rank(data, t), t.n(), tree.look(data, t), t.parent == null ? "-" : t.parent.name);
        for (var t : tree.talents) if (Set.of("Subdermal Mesh", "Impact Gloves", "Kill Switch", "Monofilament Edge", "Brace").contains(t.name))
            System.out.println("---- " + t.name + "\n" + SenkoSkillsScreen.description(tree, data, t).getString());
    }
}
