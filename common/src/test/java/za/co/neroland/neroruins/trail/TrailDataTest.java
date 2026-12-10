package za.co.neroland.neroruins.trail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

/**
 * The Precursor Trail's hand-authored and generated data agree with the code: every stop's ruin, vault table,
 * gate, log and world name exists; the relics and Starlog items have their assets and lang; every Nerospace id is
 * optional so the mod loads without Nerospace.
 */
class TrailDataTest {

    private static Path resources() {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("common/src/main/resources");
            if (Files.isDirectory(candidate.resolve("data/neroruins"))) return candidate;
        }
        throw new IllegalStateException("NeroRuins source resources not found");
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String path(String id) {
        return id.substring("neroruins:".length());
    }

    @Test
    void everyStopHasItsRuinVaultGateAndLog() throws IOException {
        Path data = resources().resolve("data/neroruins");
        JsonObject lang = read(resources().resolve("assets/neroruins/lang/en_us.json"));
        for (TrailWorld world : TrailWorld.values()) {
            assertTrue(Files.isRegularFile(data.resolve("worldgen/structure/" + path(world.site()) + ".json")), world.site());
            assertTrue(Files.isRegularFile(data.resolve("loot_table/" + path(world.vaultTable()) + ".json")),
                    world.vaultTable());
            JsonObject gate = read(data.resolve("neroland_gates/" + world.gatePath() + ".json"));
            assertEquals("player", gate.get("scope").getAsString());
            assertFalse(gate.has("requires"), "a trail gate is a record and never gates anything");
            assertTrue(lang.has("trail.neroruins.world." + world.id()), world.id());
            for (String line : List.of("title", "0", "1", "2")) {
                assertTrue(lang.has("trail.neroruins.log." + world.id() + "." + line), world.id() + "." + line);
            }
        }
        JsonObject complete = read(data.resolve("neroland_gates/trail/complete.json"));
        assertEquals("player", complete.get("scope").getAsString());
        assertFalse(complete.has("requires"));
    }

    @Test
    void precursorRelicsAreSeparateFromTheNineAndNeverCommodities() throws IOException {
        Path root = resources();
        JsonObject lang = read(root.resolve("assets/neroruins/lang/en_us.json"));
        Set<String> precursor = new HashSet<>();
        for (JsonElement value : read(root.resolve("data/neroruins/tags/item/precursor_relics.json")).getAsJsonArray("values")) {
            precursor.add(value.getAsString());
        }
        assertEquals(Set.of("neroruins:" + TrailRules.REBREATHER, "neroruins:" + TrailRules.GRAVITY_ANCHOR,
                "neroruins:" + TrailRules.ORIGIN_LODESTAR), precursor);
        Set<String> nine = new HashSet<>();
        for (JsonElement value : read(root.resolve("data/neroruins/tags/item/relics.json")).getAsJsonArray("values")) {
            nine.add(value.getAsString());
        }
        for (String relic : precursor) assertFalse(nine.contains(relic), relic + " must not join the nine relics");
        Set<String> never = new HashSet<>();
        for (JsonElement value : read(root.resolve("data/neroeconomy/tags/item/never_commodity.json")).getAsJsonArray("values")) {
            never.add(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
        }
        for (String relic : precursor) {
            String name = path(relic);
            assertTrue(never.contains(relic), relic);
            for (String key : List.of("item.neroruins." + name, "item.neroruins." + name + ".tooltip.0",
                    "item.neroruins." + name + ".tooltip.1", "item.neroruins." + name + ".passive")) {
                assertTrue(lang.has(key), key);
            }
            assertItemAssets(root, name);
        }
        for (String name : List.of("starlog", "starlog_shard")) {
            assertTrue(never.contains("neroruins:" + name), name);
            assertTrue(lang.has("item.neroruins." + name), name);
            assertItemAssets(root, name);
        }
    }

    private static void assertItemAssets(Path root, String name) {
        assertTrue(Files.isRegularFile(root.resolve("assets/neroruins/items/" + name + ".json")), name);
        assertTrue(Files.isRegularFile(root.resolve("assets/neroruins/models/item/" + name + ".json")), name);
        assertTrue(Files.isRegularFile(root.resolve("assets/neroruins/textures/item/" + name + ".png")), name);
    }

    @Test
    void theAtmosphereCoreHasBothLooksAndNoDrop() throws IOException {
        Path root = resources();
        JsonObject variants = read(root.resolve("assets/neroruins/blockstates/atmosphere_core.json")).getAsJsonObject("variants");
        assertEquals(Set.of("active=false", "active=true"), variants.keySet());
        for (String key : variants.keySet()) {
            String model = variants.getAsJsonObject(key).get("model").getAsString();
            assertTrue(Files.isRegularFile(root.resolve("assets/neroruins/models/" + path(model) + ".json")), model);
        }
        assertFalse(Files.exists(root.resolve("data/neroruins/loot_table/blocks/atmosphere_core.json")));
        for (String status : List.of("primed", "powered", "dormant", "decorative")) {
            assertTrue(read(root.resolve("assets/neroruins/lang/en_us.json"))
                    .has("block.neroruins.atmosphere_core.status." + status), status);
        }
    }

    @Test
    void everyNerospaceIdIsOptional() throws IOException {
        Path tags = resources().resolve("data/neroruins/tags/item/loot");
        for (TrailWorld world : TrailWorld.values()) {
            JsonObject tag = read(tags.resolve("host_" + world.id() + ".json"));
            assertTrue(tag.getAsJsonArray("values").size() > 0, world.id());
            for (JsonElement value : tag.getAsJsonArray("values")) {
                assertTrue(value.isJsonObject(), world.id() + ": " + value);
                assertFalse(value.getAsJsonObject().get("required").getAsBoolean(), world.id() + ": " + value);
            }
        }
    }
}
