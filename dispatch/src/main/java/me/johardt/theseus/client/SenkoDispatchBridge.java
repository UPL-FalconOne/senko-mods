package me.johardt.theseus.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.johardt.theseus.core.QuestDefinition;
import me.johardt.theseus.core.QuestNetwork;
import me.johardt.theseus.platform.Platform;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.util.*;

/**
 * Senkō UI: Dispatch's only contact with Theseus internals. It lives in Theseus's client package so it can use
 * Theseus's own (package-private) snapshot, icon and title code, and turns that into plain public records.
 * Everything Dispatch sends goes through Theseus's own action packet, exactly as the original quest screen does.
 * If a Theseus update renames something here, this file is the one to patch.
 */
public final class SenkoDispatchBridge {
    private SenkoDispatchBridge() {}

    public record Task(String id, String title, ItemStack icon, int progress, int target, boolean manual) {
        public boolean done() { return progress >= target; }
    }
    public record Reward(String id, String title, ItemStack icon, int amount, boolean claimed, boolean selectable, String kind) {}
    public record Quest(String id, String chapter, int x, int y, String title, String subtitle, List<String> description,
                        ItemStack icon, boolean visible, boolean unlocked, boolean complete, boolean rewardsAvailable,
                        boolean pinned, boolean detailed, List<Task> tasks, List<Reward> rewards, Set<String> dependencies,
                        JsonObject senko) {
        public int progressSum() { int s = 0; for (Task t : tasks) s += Math.min(t.progress, t.target); return s; }
        public int targetSum() { int s = 0; for (Task t : tasks) s += t.target; return s; }
        public boolean started() { for (Task t : tasks) if (t.progress > 0) return true; return false; }
        public String meta(String key) {
            return senko != null && senko.has(key) && senko.get(key).isJsonPrimitive() ? senko.get(key).getAsString() : "";
        }
    }
    public record Snapshot(Object identity, List<String> chapters, Set<String> loaded, List<Quest> quests) {}

    private static Field snapshotsField;

    private static QuestClientSnapshot current() {
        try {
            if (snapshotsField == null) {
                snapshotsField = TheseusClient.class.getDeclaredField("snapshots");
                snapshotsField.setAccessible(true);
            }
            return (QuestClientSnapshot) snapshotsField.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Theseus changed: TheseusClient.snapshots not found", e);
        }
    }

    /** Cheap change check: differs whenever anything Dispatch shows could have changed. */
    public static long fingerprint() {
        QuestClientSnapshot snap = current();
        long h = System.identityHashCode(snap) * 31L + snap.loadedChapters().size();
        for (QuestClientSnapshot.ClientQuest q : snap.quests()) {
            h = h * 31 + q.progress().hashCode();
            h = h * 31 + (q.unlocked() ? 1 : 0) + (q.complete() ? 2 : 0) + (q.claimed() ? 4 : 0) + (q.pinned() ? 8 : 0)
                    + (q.raw().has("progress") ? 16 : 0) + q.claimedRewards().size() * 32;
        }
        return h * 31 + snap.quests().size();
    }

    public static Snapshot read() {
        QuestClientSnapshot snap = current();
        Map<String, QuestClientSnapshot.ClientQuest> byId = new HashMap<>();
        for (QuestClientSnapshot.ClientQuest q : snap.quests()) byId.put(q.definition().id(), q);
        List<String> chapters = new ArrayList<>(snap.groups());
        List<Quest> out = new ArrayList<>();
        for (QuestClientSnapshot.ClientQuest cq : snap.quests()) {
            QuestDefinition d = cq.definition();
            String chapter = null;
            int x = 0, y = 0;
            for (String c : chapters) {
                QuestDefinition.GroupDisplay p = d.display().groups().get(c);
                if (p != null) { chapter = c; x = p.x(); y = p.y(); break; }
            }
            if (chapter == null) continue;
            boolean detailed = cq.raw().has("progress");
            List<Task> tasks = new ArrayList<>();
            for (QuestDefinition.Task t : d.tasks().values()) {
                tasks.add(new Task(t.id(), QuestPresentation.taskTitle(t), QuestPresentation.taskIcon(t),
                        cq.progress().getOrDefault(t.id(), 0), Math.max(1, t.target()), manual(t)));
            }
            List<Reward> rewards = new ArrayList<>();
            for (QuestDefinition.Reward r : d.rewards().values()) {
                rewards.add(new Reward(r.id(), QuestPresentation.rewardTitle(r), QuestPresentation.rewardIcon(r), r.amount(),
                        cq.claimedRewards().contains(r.id()), r.kind() == QuestDefinition.RewardKind.SELECTABLE, r.kind().name()));
            }
            JsonElement senko = cq.raw().get("senko");
            out.add(new Quest(d.id(), chapter, x, y, d.title(), d.subtitle(), d.description(), QuestPresentation.questIcon(d),
                    visible(cq, byId), cq.unlocked(), cq.complete(), cq.rewardsAvailable(), cq.pinned(), detailed,
                    tasks, rewards, d.dependencies(), senko != null && senko.isJsonObject() ? senko.getAsJsonObject() : null));
        }
        return new Snapshot(snap, chapters, new HashSet<>(snap.loadedChapters()), out);
    }

    private static boolean manual(QuestDefinition.Task task) {
        if (task.kind() == QuestDefinition.TaskKind.CHECK) return true;
        if (task.kind() != QuestDefinition.TaskKind.ITEM && task.kind() != QuestDefinition.TaskKind.XP) return false;
        String key = task.kind() == QuestDefinition.TaskKind.XP ? "collectionType" : "collection";
        String c = task.source().has(key) ? task.source().get(key).getAsString().toLowerCase(Locale.ROOT) : "automatic";
        return c.endsWith("manual");
    }

    /** Theseus's own visibility rule (QuestScreenActions.isVisible). */
    private static boolean visible(QuestClientSnapshot.ClientQuest q, Map<String, QuestClientSnapshot.ClientQuest> byId) {
        if (!q.partyRewardSource().isEmpty()) return true;
        return switch (q.definition().settings().hiddenUntil()) {
            case IN_PROGRESS -> q.unlocked();
            case COMPLETED -> q.complete();
            case DEPENDENCIES_VISIBLE -> q.definition().dependencies().isEmpty() || q.unlocked()
                    || q.definition().dependencies().stream().anyMatch(id -> byId.containsKey(id) && byId.get(id).complete());
            default -> true;
        };
    }

    /** Asks the server for a chapter's full quest data (tasks, progress, descriptions). */
    public static void loadChapter(String chapter) {
        if (current().requestChapter(chapter)) Platform.sendToServer(new QuestNetwork.ActionPayload("load_chapter", chapter));
    }

    public static void pin(String questId) { Platform.sendToServer(new QuestNetwork.ActionPayload("pin", questId)); }

    public static void submit(String questId, String taskId) {
        Platform.sendToServer(new QuestNetwork.ActionPayload("submit", questId + "|" + taskId));
    }

    /** Claims every reward of a quest. Quests with a choice of rewards go through Theseus's own screen instead. */
    public static void claim(String questId) {
        JsonObject payload = new JsonObject();
        payload.addProperty("quest", questId);
        payload.add("selections", new JsonObject());
        Platform.sendToServer(new QuestNetwork.ActionPayload("claim", QuestScreen.GSON.toJson(payload)));
    }

    /** Opens Theseus's own quest screen (the server answers with an "open" sync). */
    public static void openTheseus() { TheseusClient.openQuestScreen(); }

    public static boolean isTheseusScreen(Object screen) { return screen instanceof QuestScreen; }
}
