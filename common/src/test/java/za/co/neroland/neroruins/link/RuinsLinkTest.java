package za.co.neroland.neroruins.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.lore.LogCatalog;
import za.co.neroland.neroruins.progression.RuinMilestones;
import za.co.neroland.neroruins.run.RunRules;
import za.co.neroland.neroruins.run.Twist;

/**
 * The link module answers for the requesting player only, never writes a coordinate, a UUID or a held reward's
 * items, and keeps working (empty) for a player with no records.
 */
class RuinsLinkTest {
    private static final UUID ASKER = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    /** Fake per-player stores holding rows for two players; the provider may only ever read the asker's. */
    private static final class Store implements RuinsLinkSource {
        final Map<UUID, Map<String, Long>> archives = new HashMap<>();
        final Map<UUID, List<ExpeditionRecord.Discovery>> discoveries = new HashMap<>();
        final Map<UUID, Map<ClaimLedger.Location, Long>> claims = new HashMap<>();
        final Map<UUID, Map<ClaimLedger.Location, ClaimLedger.Reservation>> held = new HashMap<>();
        final Map<UUID, Set<Identifier>> gates = new HashMap<>();
        final Map<UUID, Runs> runs = new HashMap<>();
        final Set<UUID> asked = new HashSet<>();

        @Override
        public Map<String, Long> archive(UUID player) {
            asked.add(player);
            return archives.getOrDefault(player, Map.of());
        }

        @Override
        public List<ExpeditionRecord.Discovery> discoveries(UUID player) {
            asked.add(player);
            return discoveries.getOrDefault(player, List.of());
        }

        @Override
        public Map<ClaimLedger.Location, Long> claims(UUID player) {
            asked.add(player);
            return claims.getOrDefault(player, Map.of());
        }

        @Override
        public Map<ClaimLedger.Location, ClaimLedger.Reservation> heldRewards(UUID player) {
            asked.add(player);
            return held.getOrDefault(player, Map.of());
        }

        @Override
        public boolean gateOpen(UUID player, Identifier gate) {
            asked.add(player);
            return gates.getOrDefault(player, Set.of()).contains(gate);
        }

        @Override
        public Runs runs(UUID player) {
            asked.add(player);
            return runs.getOrDefault(player, Runs.NONE);
        }
    }

    private static Store populated() {
        Store store = new Store();
        store.archives.put(ASKER, Map.of("neroruins:earth.1", 10L, "neroruins:earth.2", 20L));
        store.archives.put(OTHER, Map.of("neroruins:mars.1", 30L));
        store.discoveries.put(ASKER, List.of(new ExpeditionRecord.Discovery("neroruins:bunker_earth", "bunker",
                "outpost", "minecraft:overworld", Optional.of(new ExpeditionRecord.Hub(12345, 61, -6789)), 5L)));
        store.discoveries.put(OTHER, List.of(new ExpeditionRecord.Discovery("neroruins:survey_lab", "survey_lab",
                "citadel", "nerospace:mars", Optional.of(new ExpeditionRecord.Hub(-4242, 40, 4242)), 6L)));
        store.claims.put(ASKER, Map.of(new ClaimLedger.Location("minecraft:overworld", 12345, 61, -6789), 100L));
        store.claims.put(OTHER, Map.of(new ClaimLedger.Location("nerospace:mars", -4242, 40, 4242), 200L));
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:diamond");
        store.held.put(ASKER, Map.of(new ClaimLedger.Location("minecraft:overworld", 777, 70, 888),
                new ClaimLedger.Reservation("neroruins:chests/bunker_vault", 150L, null, List.of(item))));
        store.gates.put(ASKER, Set.of(RuinMilestones.FIRST_LOG));
        store.gates.put(OTHER, Set.of(RuinMilestones.FIRST_VAULT, RuinMilestones.TEMPLE_CLEARED));
        store.runs.put(ASKER, new RuinsLinkSource.Runs(2, 4, 3, Optional.of(new RuinsLinkSource.Inside(3,
                EnumSet.of(Twist.values()[1], Twist.values()[0]), 21 * RunRules.TICKS_PER_MINUTE + 5, true, 2))));
        store.runs.put(OTHER, new RuinsLinkSource.Runs(5, 987654, 0, Optional.empty()));
        return store;
    }

    private static String all(RuinsLinkSnapshots provider, UUID player) {
        StringBuilder out = new StringBuilder();
        for (String section : RuinsLinkModule.SECTIONS) {
            out.append(provider.snapshot(player, section, Map.of())).append('\n');
        }
        return out.toString();
    }

    @Test
    void onlyTheAskersRecordsAreReadOrShown() {
        Store store = populated();
        String json = all(new RuinsLinkSnapshots(store), ASKER);
        assertEquals(Set.of(ASKER), store.asked);
        assertFalse(json.contains("mars.1"));
        assertFalse(json.contains("nerospace:mars"));
        assertFalse(json.contains("survey_lab\",\"size_class\""));
        assertFalse(json.contains("987654"));
        assertFalse(json.contains(OTHER.toString()));
        assertFalse(json.contains(ASKER.toString()));
    }

    @Test
    void noCoordinateOrHeldItemIsEverWritten() {
        String json = all(new RuinsLinkSnapshots(populated()), ASKER);
        for (String coordinate : List.of("12345", "-6789", "777", "888")) {
            assertFalse(json.contains(coordinate), coordinate);
        }
        assertFalse(json.contains("minecraft:diamond"));
        assertFalse(json.contains("bunker_vault"));
        assertFalse(json.contains("\"x\""));
        assertFalse(json.contains("\"hub\""));
    }

    @Test
    void sectionsCarryTheAskersOwnCounts() {
        RuinsLinkSnapshots provider = new RuinsLinkSnapshots(populated());

        JsonObject archive = provider.snapshot(ASKER, RuinsLinkModule.SECTION_ARCHIVE, Map.of());
        assertEquals(2, archive.get("logs_read").getAsInt());
        assertEquals(LogCatalog.ids().size(), archive.get("total_logs").getAsInt());
        assertEquals(0, archive.get("chapters_complete").getAsInt());

        JsonObject expeditions = provider.snapshot(ASKER, RuinsLinkModule.SECTION_EXPEDITIONS, Map.of());
        assertEquals(1, expeditions.get("total").getAsInt());
        assertEquals(1, expeditions.getAsJsonObject("per_family").get("bunker").getAsInt());

        JsonObject vaults = provider.snapshot(ASKER, RuinsLinkModule.SECTION_VAULTS, Map.of());
        assertEquals(1, vaults.get("claimed").getAsInt());
        assertEquals(1, vaults.get("held_rewards").getAsInt());
        assertEquals(100L, vaults.get("last_claimed_at").getAsLong());
        assertEquals(1, vaults.getAsJsonObject("claimed_per_dimension").get("minecraft:overworld").getAsInt());

        JsonObject milestones = provider.snapshot(ASKER, RuinsLinkModule.SECTION_MILESTONES, Map.of());
        assertEquals(1, milestones.get("open").getAsInt());
        assertEquals(RuinsLinkJson.milestoneGates().size(), milestones.get("total").getAsInt());
    }

    @Test
    void runsHoldOnlyCountsAndTheOpenSite() {
        RuinsLinkSnapshots provider = new RuinsLinkSnapshots(populated());
        JsonObject runs = provider.snapshot(ASKER, RuinsLinkModule.SECTION_RUNS, Map.of());
        assertEquals(Set.of("best_tier", "clears", "waiting_stacks", "in_site", "site"), runs.keySet());
        assertEquals(2, runs.get("best_tier").getAsInt());
        assertEquals(4, runs.get("clears").getAsInt());
        assertEquals(3, runs.get("waiting_stacks").getAsInt());
        assertTrue(runs.get("in_site").getAsBoolean());

        JsonObject site = runs.getAsJsonObject("site");
        assertEquals(Set.of("tier", "twists", "minutes_left", "warden_beaten", "party_size"), site.keySet());
        assertEquals(3, site.get("tier").getAsInt());
        assertEquals(2, site.getAsJsonArray("twists").size());
        assertEquals(RuinsLinkJson.twistId(Twist.values()[0]), site.getAsJsonArray("twists").get(0).getAsString());
        assertEquals(21, site.get("minutes_left").getAsInt());
        assertTrue(site.get("warden_beaten").getAsBoolean());
        assertEquals(2, site.get("party_size").getAsInt());

        JsonObject outside = provider.snapshot(UUID.randomUUID(), RuinsLinkModule.SECTION_RUNS, Map.of());
        assertFalse(outside.get("in_site").getAsBoolean());
        assertFalse(outside.has("site"));
        assertEquals(0, outside.get("best_tier").getAsInt());
    }

    @Test
    void theSchemaMovedWithTheRunsSection() {
        assertEquals(2, RuinsLinkModule.SCHEMA_VERSION);
        assertTrue(RuinsLinkModule.SECTIONS.contains("runs"));
    }

    @Test
    void aPlayerWithNoRecordsGetsEmptySections() {
        RuinsLinkSnapshots provider = new RuinsLinkSnapshots(new Store());
        UUID stranger = UUID.randomUUID();
        assertEquals(0, provider.snapshot(stranger, RuinsLinkModule.SECTION_ARCHIVE, Map.of())
                .getAsJsonArray("logs").size());
        assertEquals(0, provider.snapshot(stranger, RuinsLinkModule.SECTION_EXPEDITIONS, Map.of())
                .get("total").getAsInt());
        JsonObject vaults = provider.snapshot(stranger, RuinsLinkModule.SECTION_VAULTS, Map.of());
        assertEquals(0, vaults.get("claimed").getAsInt());
        assertFalse(vaults.has("last_claimed_at"));
        assertEquals(0, provider.snapshot(stranger, RuinsLinkModule.SECTION_MILESTONES, Map.of())
                .get("open").getAsInt());
    }

    @Test
    void catalogueIsTheSameForEveryoneAndUnknownSectionsAreEmpty() {
        RuinsLinkSnapshots provider = new RuinsLinkSnapshots(populated());
        JsonObject first = provider.snapshot(ASKER, RuinsLinkModule.SECTION_CATALOGUE, Map.of());
        assertEquals(first, provider.snapshot(OTHER, RuinsLinkModule.SECTION_CATALOGUE, Map.of()));
        assertEquals(RuinMilestones.FAMILIES.size(), first.getAsJsonArray("families").size());
        assertEquals(5, first.getAsJsonArray("loot_tiers").size());
        assertEquals(LogCatalog.chapters().size(), first.getAsJsonArray("codex_chapters").size());
        assertTrue(provider.snapshot(ASKER, "nope", Map.of()).entrySet().isEmpty());
        assertTrue(provider.snapshot(null, RuinsLinkModule.SECTION_ARCHIVE, Map.of()).entrySet().isEmpty());
    }

    @Test
    void discoveryAdvertisesEverySectionAndNoAction() {
        RuinsLinkSnapshots provider = new RuinsLinkSnapshots(new Store());
        assertEquals(RuinsLinkModule.SECTIONS, provider.sections());
        assertEquals(RuinsLinkModule.MODULE_ID, provider.moduleId());
        assertEquals("neroruins", RuinsLinkModule.MODULE_ID);
    }
}
