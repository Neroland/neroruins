package za.co.neroland.neroruins.trail;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.expedition.RuinLocator;
import za.co.neroland.neroruins.worldgen.structure.ComplexHub;
import za.co.neroland.neroruins.worldgen.structure.FamilyToggles;

/**
 * Charts the next trail world's headline ruin after a Starlog is decoded: the site nearest the terminal's x/z in
 * that world, written into the decoder's own Expedition Record as a chart.
 *
 * <p>Nothing is loaded or generated. Candidate hub chunks come from the structure placement's own arithmetic, and
 * vanilla's structure check answers from chunk data already loaded or saved, or from the biome source alone for a
 * chunk never generated ({@code CHUNK_LOAD_NEEDED}: the placement and biomes allow a start there). A started site
 * ({@code START_PRESENT}) is preferred; otherwise the nearest allowed one is charted as the Starlog's projection. The
 * walk is capped at {@link #MAX_PRESENCE_CHECKS}. The chart is stored only while position recording is on; nothing
 * is logged with a position or a player.
 */
public final class TrailCharting {
    static final int MAX_RINGS = 4;
    static final int MAX_PRESENCE_CHECKS = 64;

    private TrailCharting() { }

    /** A charted site: structure id, chunk-centre x/z and the target world's sea level. */
    public record Site(String structure, String dimension, int x, int y, int z, boolean started) { }

    /** Finds and records the chart for the decoder; returns the site when one was charted. Never throws. */
    public static Optional<Site> chartNext(ServerLevel from, java.util.UUID player, TrailWorld decoded, int x, int z,
            long now, boolean recordPositions) {
        Optional<TrailWorld> next = decoded.next();
        if (next.isEmpty()) return Optional.empty();
        try {
            Optional<Site> site = find(from.getServer(), next.get(), x, z);
            if (site.isEmpty() || !recordPositions) return site;
            Site found = site.get();
            ExpeditionRecord.get(from.getServer()).chart(player, new ExpeditionRecord.Chart(found.structure(),
                    found.dimension(), new ExpeditionRecord.Hub(found.x(), found.y(), found.z()), now));
            return site;
        } catch (RuntimeException | LinkageError failure) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] Trail chart skipped ({})", failure.getClass().getName());
            return Optional.empty();
        }
    }

    /** The nearest site of {@code world}'s headline ruin around x/z in that world, or empty. */
    public static Optional<Site> find(MinecraftServer server, TrailWorld world, int x, int z) {
        Identifier dimensionId = Identifier.tryParse(world.dimension());
        if (server == null || dimensionId == null) return Optional.empty();
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (level == null) return Optional.empty();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        StructureManager manager = level.structureManager();
        long seed = state.getLevelSeed();
        int originX = x >> 4;
        int originZ = z >> 4;
        int budget = MAX_PRESENCE_CHECKS;
        Site best = null;
        long bestDistance = Long.MAX_VALUE;
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            ComplexHub hub = null;
            for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                if (entry.structure().value() instanceof ComplexHub candidateHub
                        && FamilyToggles.enabled(candidateHub.family())) {
                    Identifier id = RuinLocator.structureId(level, candidateHub);
                    if (id != null && id.toString().equals(world.site())) hub = candidateHub;
                }
            }
            if (hub == null) continue;
            int spacing = spread.spacing();
            for (int ring = 0; ring <= MAX_RINGS && budget > 0; ring++) {
                for (int[] cell : RuinLocator.ringCells(ring)) {
                    if (budget-- <= 0) break;
                    ChunkPos candidate = spread.getPotentialStructureChunk(seed,
                            originX + cell[0] * spacing, originZ + cell[1] * spacing);
                    int chunkX = candidate.getMinBlockX() >> 4;
                    int chunkZ = candidate.getMinBlockZ() >> 4;
                    if (!spread.isStructureChunk(state, chunkX, chunkZ)) continue;
                    StructureCheckResult result = manager.checkStructurePresence(candidate, hub, spread, false);
                    boolean started = result == StructureCheckResult.START_PRESENT;
                    if (!started && result != StructureCheckResult.CHUNK_LOAD_NEEDED) continue;
                    int siteX = (chunkX << 4) + 8;
                    int siteZ = (chunkZ << 4) + 8;
                    long distance = TrailChartRules.rank(started, siteX - (long) x, siteZ - (long) z);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new Site(world.site(), world.dimension(), siteX, seaLevel(level), siteZ, started);
                    }
                }
                if (best != null && best.started()) break;
            }
        }
        return Optional.ofNullable(best);
    }

    private static int seaLevel(Level level) {
        return level.getSeaLevel();
    }
}
