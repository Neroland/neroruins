package za.co.neroland.neroruins.link;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.resources.Identifier;

import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.lore.LogCatalog;
import za.co.neroland.neroruins.progression.RuinMilestones;
import za.co.neroland.neroruins.run.RunRules;
import za.co.neroland.neroruins.run.Twist;

/**
 * Pure JSON shaping for the link module's sections (schema {@value RuinsLinkModule#SCHEMA_VERSION}). Takes one
 * player's already-scoped records and writes what a companion client may see of them.
 *
 * <p><b>What is never written:</b> a coordinate (hub positions, vault positions), a player UUID or name, a held
 * reward's or waiting stack's items, a loot table, a sealed site's
 * seed, id or gate, or anything about a player other than the one whose records were passed in.
 * Worlds are named by dimension id only.
 */
final class RuinsLinkJson {

    /** The size classes a ruin hub can have, smallest first. */
    static final List<String> SIZE_CLASSES = List.of("outpost", "complex", "citadel");

    /** Loot tier names, index = tier. Loot tables are {@code neroruins:tier/<n>}. */
    static final List<String> LOOT_TIERS = List.of("salvage", "supplies", "components", "schematics", "relics");

    /** English family names, for clients without the lang file; {@code family.neroruins.<id>} is the key. */
    private static final Map<String, String> FAMILY_NAMES = Map.of(
            "bunker", "Survey Bunker",
            "survey_lab", "Survey Lab",
            "crash_site", "Crash Site",
            "colony_field", "Colony Field",
            "lattice_temple", "Lattice Temple",
            "halcyon_ark", "Halcyon Ark");

    private static final List<String> LOOT_TIER_NAMES = List.of(
            "Salvage", "Supplies", "Components", "Schematics and keycards", "Relics");

    private RuinsLinkJson() {
    }

    /** {@code catalogue}: static mod data, identical for every player. */
    static JsonObject catalogue() {
        JsonObject root = new JsonObject();
        JsonArray families = new JsonArray();
        for (String family : RuinMilestones.FAMILIES) {
            JsonObject row = new JsonObject();
            row.addProperty("id", family);
            row.addProperty("key", "family.neroruins." + family);
            row.addProperty("name", FAMILY_NAMES.getOrDefault(family, family));
            RuinMilestones.discoveredGate(family).ifPresent(gate -> row.addProperty("gate", gate.toString()));
            families.add(row);
        }
        root.add("families", families);

        JsonArray sizes = new JsonArray();
        for (String size : SIZE_CLASSES) {
            JsonObject row = new JsonObject();
            row.addProperty("id", size);
            row.addProperty("key", "size.neroruins." + size);
            sizes.add(row);
        }
        root.add("size_classes", sizes);

        JsonArray tiers = new JsonArray();
        for (int tier = 0; tier < LOOT_TIERS.size(); tier++) {
            JsonObject row = new JsonObject();
            row.addProperty("tier", tier);
            row.addProperty("id", LOOT_TIERS.get(tier));
            row.addProperty("name", LOOT_TIER_NAMES.get(tier));
            row.addProperty("loot_table", "neroruins:tier/" + tier);
            tiers.add(row);
        }
        root.add("loot_tiers", tiers);

        JsonArray chapters = new JsonArray();
        for (String chapter : LogCatalog.chapters()) {
            JsonObject row = new JsonObject();
            row.addProperty("id", chapter);
            row.addProperty("title_key", "codex.neroruins." + chapter + ".title");
            row.addProperty("logs", 6);
            row.addProperty("gate", RuinMilestones.codexGate(chapter).toString());
            chapters.add(row);
        }
        root.add("codex_chapters", chapters);
        root.addProperty("total_logs", LogCatalog.ids().size());
        return root;
    }

    /**
     * {@code archive}: the player's own archived logs (id, chapter, first read) sorted by id, and per-chapter
     * progress. Unknown ids (a data-pack log, say) are listed without a chapter and count toward no chapter.
     */
    static JsonObject archive(Map<String, Long> archive) {
        JsonObject root = new JsonObject();
        JsonArray logs = new JsonArray();
        new TreeMap<>(archive).forEach((id, readAt) -> {
            JsonObject row = new JsonObject();
            row.addProperty("id", id);
            LogCatalog.chapterOf(id).ifPresent(chapter -> row.addProperty("chapter", chapter));
            LogCatalog.translationPrefix(id).ifPresent(prefix -> row.addProperty("key", prefix));
            row.addProperty("read_at", readAt);
            logs.add(row);
        });
        root.add("logs", logs);

        Set<String> read = archive.keySet();
        JsonArray chapters = new JsonArray();
        int complete = 0;
        for (String chapter : LogCatalog.chapters()) {
            int count = LogCatalog.chapterReadCount(chapter, read);
            boolean done = LogCatalog.chapterComplete(chapter, read);
            if (done) complete++;
            JsonObject row = new JsonObject();
            row.addProperty("id", chapter);
            row.addProperty("read", count);
            row.addProperty("of", 6);
            row.addProperty("complete", done);
            chapters.add(row);
        }
        root.add("chapters", chapters);
        root.addProperty("logs_read", (int) read.stream().filter(id -> LogCatalog.chapterOf(id).isPresent()).count());
        root.addProperty("total_logs", LogCatalog.ids().size());
        root.addProperty("chapters_complete", complete);
        return root;
    }

    /**
     * {@code expeditions}: the player's own discoveries, oldest first, as structure type, family, size class,
     * world and first-entry time. The hub position is never written, even when the record still holds it.
     */
    static JsonObject expeditions(List<ExpeditionRecord.Discovery> discoveries) {
        List<ExpeditionRecord.Discovery> sorted = new ArrayList<>(discoveries);
        sorted.sort(Comparator.comparingLong(ExpeditionRecord.Discovery::firstSeen)
                .thenComparing(ExpeditionRecord.Discovery::structure)
                .thenComparing(ExpeditionRecord.Discovery::dimension));
        JsonObject root = new JsonObject();
        JsonArray rows = new JsonArray();
        Map<String, Integer> perFamily = new TreeMap<>();
        for (ExpeditionRecord.Discovery discovery : sorted) {
            JsonObject row = new JsonObject();
            row.addProperty("structure", discovery.structure());
            row.addProperty("family", discovery.family());
            row.addProperty("size_class", discovery.sizeClass());
            row.addProperty("dimension", discovery.dimension());
            row.addProperty("first_seen", discovery.firstSeen());
            rows.add(row);
            perFamily.merge(discovery.family(), 1, Integer::sum);
        }
        root.add("discoveries", rows);
        JsonObject families = new JsonObject();
        perFamily.forEach(families::addProperty);
        root.add("per_family", families);
        root.addProperty("total", sorted.size());
        return root;
    }

    /**
     * {@code vaults}: how many vaults the player has claimed and how many held rewards wait for them, counted per
     * world, plus their latest claim time. No position, loot table or item is written.
     */
    static JsonObject vaults(Map<ClaimLedger.Location, Long> claims,
            Map<ClaimLedger.Location, ClaimLedger.Reservation> heldRewards) {
        JsonObject root = new JsonObject();
        root.addProperty("claimed", claims.size());
        root.add("claimed_per_dimension", perDimension(claims.keySet()));
        long latest = claims.values().stream().mapToLong(Long::longValue).max().orElse(0L);
        if (latest > 0L) root.addProperty("last_claimed_at", latest);
        root.addProperty("held_rewards", heldRewards.size());
        root.add("held_per_dimension", perDimension(heldRewards.keySet()));
        return root;
    }

    /** The NeroRuins record gates a client may show, in a fixed order. Hook gates are quest plumbing, not shown. */
    static List<Identifier> milestoneGates() {
        List<Identifier> gates = new ArrayList<>();
        gates.add(RuinMilestones.FIRST_LOG);
        gates.add(RuinMilestones.FIRST_VAULT);
        gates.add(RuinMilestones.PUZZLE_SOLVER);
        gates.add(RuinMilestones.TEMPLE_CLEARED);
        for (String family : RuinMilestones.FAMILIES) {
            RuinMilestones.discoveredGate(family).ifPresent(gates::add);
        }
        for (String chapter : LogCatalog.chapters()) {
            gates.add(RuinMilestones.codexGate(chapter));
        }
        // Precursor Trail records: rows of the same shape, so the section's schema is unchanged.
        for (za.co.neroland.neroruins.trail.TrailWorld world : za.co.neroland.neroruins.trail.TrailWorld.values()) {
            gates.add(RuinMilestones.trailGate(world));
        }
        gates.add(RuinMilestones.TRAIL_COMPLETE);
        gates.add(RuinMilestones.FIRST_SITE);
        gates.add(RuinMilestones.SITE_TIER_3);
        gates.add(RuinMilestones.SITE_TIER_5);
        return List.copyOf(gates);
    }

    /** {@code milestones}: each record gate with whether the player has opened it. */
    static JsonObject milestones(List<Identifier> gates, Predicate<Identifier> open) {
        JsonObject root = new JsonObject();
        JsonArray rows = new JsonArray();
        int opened = 0;
        for (Identifier gate : gates) {
            boolean isOpen = open.test(gate);
            if (isOpen) opened++;
            JsonObject row = new JsonObject();
            row.addProperty("gate", gate.toString());
            row.addProperty("open", isOpen);
            rows.add(row);
        }
        root.add("gates", rows);
        root.addProperty("open", opened);
        root.addProperty("total", gates.size());
        return root;
    }

    /**
     * {@code runs}: the player's best sealed site tier, sites cleared and stacks waiting to be given back, and,
     * only while they are in an open site, how that site stands. The party is a count.
     */
    static JsonObject runs(RuinsLinkSource.Runs runs) {
        JsonObject root = new JsonObject();
        root.addProperty("best_tier", runs.bestTier());
        root.addProperty("clears", runs.clears());
        root.addProperty("waiting_stacks", runs.waitingStacks());
        root.addProperty("in_site", runs.inside().isPresent());
        runs.inside().ifPresent(inside -> {
            JsonObject site = new JsonObject();
            site.addProperty("tier", inside.tier());
            JsonArray twists = new JsonArray();
            inside.twists().stream().sorted().map(RuinsLinkJson::twistId).forEach(twists::add);
            site.add("twists", twists);
            site.addProperty("minutes_left", Math.max(1, inside.ticksLeft() / RunRules.TICKS_PER_MINUTE));
            site.addProperty("warden_beaten", inside.wardenBeaten());
            site.addProperty("party_size", inside.partySize());
            root.add("site", site);
        });
        return root;
    }

    /** The twist's id: the end of its lang key {@code twist.neroruins.<id>}. */
    static String twistId(Twist twist) {
        return twist.name().toLowerCase(Locale.ROOT);
    }

    private static JsonObject perDimension(Collection<ClaimLedger.Location> locations) {
        Map<String, Integer> counts = new TreeMap<>();
        for (ClaimLedger.Location location : locations) {
            counts.merge(location.dimension(), 1, Integer::sum);
        }
        JsonObject out = new JsonObject();
        counts.forEach(out::addProperty);
        return out;
    }
}
