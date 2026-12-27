package za.co.neroland.neroruins.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroruins.lore.LogCatalog;
import za.co.neroland.neroruins.trail.TrailWorld;
import za.co.neroland.neroruins.TestResources;

/**
 * The "Expedition Notes" NeroQuests chapter is inert data, so nothing at runtime checks it against this
 * mod. These tests do: every quest is listed once, prerequisites resolve without cycles, and every gate,
 * channel, structure tag and entity tag a quest waits on is one NeroRuins actually emits or ships.
 */
class QuestPackTest {

    private static final String ROOT = "/data/neroruins/";

    /** The record gates NeroRuins code opens today (temple_cleared has no caller, so it is excluded). */
    private static Set<String> emittedGates() {
        Set<String> gates = new HashSet<>(Set.of(RuinMilestones.FIRST_LOG.toString(),
                RuinMilestones.FIRST_VAULT.toString(), RuinMilestones.PUZZLE_SOLVER.toString()));
        for (String chapter : LogCatalog.chapters()) gates.add(RuinMilestones.codexGate(chapter).toString());
        for (TrailWorld world : TrailWorld.values()) gates.add(RuinMilestones.trailGate(world).toString());
        gates.add(RuinMilestones.TRAIL_COMPLETE.toString());
        gates.addAll(Set.of(RuinMilestones.FIRST_SITE.toString(), RuinMilestones.SITE_TIER_3.toString(),
                RuinMilestones.SITE_TIER_5.toString()));
        return gates;
    }

    private static final Set<String> EMITTED_CHANNELS = Set.of(RuinMilestones.VAULT_CLAIMED.toString());

    private static JsonObject json(String path) throws IOException {
        try (var input = QuestPackTest.class.getResourceAsStream(TestResources.path(path))) {
            assertNotNull(input, path);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** The chapters NeroRuins ships; each has a folder of the same name under {@code quests/}. */
    private static final List<String> CHAPTERS = List.of("expedition_notes", "precursor_trail", "sealed_sites");

    private static Map<String, JsonObject> quests() throws IOException, URISyntaxException {
        Map<String, JsonObject> quests = new LinkedHashMap<>();
        for (String chapter : CHAPTERS) quests.putAll(quests(chapter));
        return quests;
    }

    private static Map<String, JsonObject> quests(String chapter) throws IOException, URISyntaxException {
        Path dir = Path.of(QuestPackTest.class.getResource(ROOT + "neroquests/quests/" + chapter).toURI());
        Map<String, JsonObject> quests = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString();
                assertTrue(name.endsWith(".json"), name);
                quests.put("neroruins:" + chapter + "/" + name.substring(0, name.length() - 5),
                        json(ROOT + "neroquests/quests/" + chapter + "/" + name));
            }
        }
        return quests;
    }

    private static List<String> prerequisites(JsonObject quest) {
        return quest.has("prerequisites")
                ? quest.getAsJsonArray("prerequisites").asList().stream().map(JsonElement::getAsString).toList()
                : List.of();
    }

    /** True when every node can be peeled in dependency order (Kahn); false on a cycle. */
    static boolean acyclic(Map<String, List<String>> edges) {
        Map<String, Integer> pending = new HashMap<>();
        Map<String, List<String>> dependents = new HashMap<>();
        edges.forEach((node, requires) -> {
            pending.put(node, requires.size());
            for (String required : requires) dependents.computeIfAbsent(required, key -> new java.util.ArrayList<>()).add(node);
        });
        ArrayDeque<String> ready = new ArrayDeque<>();
        pending.forEach((node, count) -> { if (count == 0) ready.add(node); });
        int peeled = 0;
        while (!ready.isEmpty()) {
            String node = ready.poll();
            peeled++;
            for (String dependent : dependents.getOrDefault(node, List.of())) {
                if (pending.merge(dependent, -1, Integer::sum) == 0) ready.add(dependent);
            }
        }
        return peeled == edges.size();
    }

    /** The gates in {@code used} that NeroRuins never opens. */
    static Set<String> unemitted(Set<String> used) {
        Set<String> missing = new HashSet<>(used);
        missing.removeAll(emittedGates());
        return missing;
    }

    @Test
    void eachChapterListsEveryQuestExactlyOnce() throws Exception {
        for (String chapter : CHAPTERS) {
            var quests = quests(chapter);
            var listed = json(ROOT + "neroquests/chapters/" + chapter + ".json").getAsJsonArray("quests").asList()
                    .stream().map(entry -> entry.getAsJsonObject().get("quest").getAsString()).toList();
            assertEquals(listed.size(), Set.copyOf(listed).size(), chapter + ": a quest is listed twice");
            assertEquals(quests.keySet(), Set.copyOf(listed), chapter);
            var positions = json(ROOT + "neroquests/chapters/" + chapter + ".json").getAsJsonArray("quests").asList()
                    .stream().map(entry -> entry.getAsJsonObject().get("x") + "," + entry.getAsJsonObject().get("y")).toList();
            assertEquals(positions.size(), Set.copyOf(positions).size(), chapter + ": two quests share a book position");
        }
    }

    @Test
    void theTrailChapterWaitsOnEveryTrailGateInOrder() throws Exception {
        var quests = quests("precursor_trail");
        String previous = null;
        for (TrailWorld world : TrailWorld.values()) {
            JsonObject quest = quests.get("neroruins:precursor_trail/" + world.id());
            assertNotNull(quest, world.id());
            assertEquals(RuinMilestones.trailGate(world).toString(),
                    quest.getAsJsonArray("objectives").get(0).getAsJsonObject().get("gate").getAsString());
            if (previous != null) assertEquals(List.of("neroruins:precursor_trail/" + previous), prerequisites(quest));
            previous = world.id();
        }
        assertEquals(RuinMilestones.TRAIL_COMPLETE.toString(), quests.get("neroruins:precursor_trail/complete")
                .getAsJsonArray("objectives").get(0).getAsJsonObject().get("gate").getAsString());
    }

    @Test
    void prerequisitesExistAndFormNoCycle() throws Exception {
        var quests = quests();
        Map<String, List<String>> edges = new HashMap<>();
        quests.forEach((id, quest) -> {
            for (String required : prerequisites(quest)) assertTrue(quests.containsKey(required), id + " -> " + required);
            edges.put(id, prerequisites(quest));
        });
        assertTrue(acyclic(edges));
        assertFalse(acyclic(Map.of("a", List.of("b"), "b", List.of("a"))), "a cycle must be detected");
    }

    @Test
    void everyTriggerIsOneNeroRuinsEmitsOrShips() throws Exception {
        Set<String> gates = new HashSet<>();
        for (var entry : quests().entrySet()) {
            for (var element : entry.getValue().getAsJsonArray("objectives")) {
                JsonObject objective = element.getAsJsonObject();
                switch (objective.get("type").getAsString()) {
                    case "neroquests:gate_open" -> gates.add(objective.get("gate").getAsString());
                    case "neroquests:custom_event" -> {
                        assertTrue(EMITTED_CHANNELS.contains(objective.get("channel").getAsString()), entry.getKey());
                        assertEquals("server", entry.getValue().get("scope").getAsString(),
                                entry.getKey() + ": a world-audience event needs a server-scope quest");
                        if (objective.has("event_scope")) {
                            String structure = objective.get("event_scope").getAsString();
                            json(ROOT + "worldgen/structure/" + structure.substring("neroruins:".length()) + ".json");
                        }
                    }
                    case "neroquests:visit_structure" -> {
                        String tag = objective.get("tag").getAsString();
                        var values = json(ROOT + "tags/worldgen/structure/" + tag.substring("neroruins:".length()) + ".json")
                                .getAsJsonArray("values");
                        for (var value : values) {
                            json(ROOT + "worldgen/structure/" + value.getAsString().substring("neroruins:".length()) + ".json");
                        }
                    }
                    case "neroquests:kill_entity" -> json(ROOT + "tags/entity_type/"
                            + objective.get("tag").getAsString().substring("neroruins:".length()) + ".json");
                    case "neroquests:collect_item" -> json(ROOT + "tags/item/"
                            + objective.get("tag").getAsString().substring("neroruins:".length()) + ".json");
                    case "neroquests:craft_item" -> json(ROOT + "recipe/"
                            + objective.get("item").getAsString().substring("neroruins:".length()) + ".json");
                    default -> throw new AssertionError(entry.getKey() + ": unchecked objective type " + objective.get("type"));
                }
            }
        }
        assertEquals(Set.of(), unemitted(gates), "a quest waits on a gate nothing opens");
        for (String gate : gates) json(ROOT + "neroland_gates/" + gate.substring("neroruins:".length()) + ".json");
        assertEquals(Set.of("neroruins:temple_cleared"), unemitted(Set.of("neroruins:temple_cleared", "neroruins:first_log")),
                "a gate with no caller must be reported");
    }

    @Test
    void everyQuestTextHasAnEnglishString() throws Exception {
        JsonObject lang = json("/assets/neroruins/lang/en_us.json");
        for (var quest : quests().values()) {
            assertTrue(lang.has(quest.get("title").getAsString()), quest.get("title").getAsString());
            assertTrue(lang.has(quest.get("description").getAsString()), quest.get("description").getAsString());
        }
    }

    @Test
    void everyTrophyWaitsOnAShippedGateAndHasItsStrings() throws Exception {
        JsonObject lang = json("/assets/neroruins/lang/en_us.json");
        Set<String> gates = new HashSet<>();
        Path dir = Path.of(QuestPackTest.class.getResource(ROOT + "neroland_trophies").toURI());
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.sorted().toList()) {
                JsonObject trophy = json(ROOT + "neroland_trophies/" + file.getFileName());
                assertTrue(lang.has(trophy.get("title").getAsString()), trophy.toString());
                assertTrue(lang.has(trophy.get("description").getAsString()), trophy.toString());
                assertTrue(lang.has("nerotrophies.category." + trophy.get("category").getAsString()));
                assertTrue(Set.of("bronze", "silver", "gold", "nero").contains(trophy.get("tier").getAsString()));
                String icon = trophy.get("icon").getAsString().substring("neroruins:".length());
                json("/assets/neroruins/items/" + icon + ".json");
                String gate = trophy.getAsJsonObject("trigger").get("gate").getAsString();
                json(ROOT + "neroland_gates/" + gate.substring("neroruins:".length()) + ".json");
                gates.add(gate);
            }
        }
        assertEquals(Set.of(RuinMilestones.FIRST_SITE.toString(), RuinMilestones.SITE_TIER_3.toString(),
                RuinMilestones.SITE_TIER_5.toString()), gates);
    }

    @Test
    void codexGatesExistOnlyForRealChapters() {
        assertEquals("neroruins:codex/lattice", RuinMilestones.codexGate("lattice").toString());
        assertThrows(IllegalArgumentException.class, () -> RuinMilestones.codexGate("atlantis"));
    }
}
