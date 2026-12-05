package za.co.neroland.neroruins.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.expedition.RuinLocator;
import za.co.neroland.neroruins.platform.Services;
import za.co.neroland.neroruins.worldgen.structure.ComplexHub;
import za.co.neroland.neroruins.worldgen.structure.SatelliteStructure;

/**
 * Adds at most one NeroMaps chart fragment to a vault roll, by code, at the one place vault loot is rolled
 * ({@code VaultRewardService}). Off unless NeroMaps is loaded (checked once at init through the platform seam), its
 * {@code neromaps:chart_fragment} item exists, and {@code loot.chartFragmentChance} is above zero.
 *
 * <p>The charted ruin comes only from world data the server already holds: candidate hub chunks are found with the
 * structure placement's own arithmetic around the vault, and a candidate counts only when vanilla's structure check
 * answers {@code START_PRESENT}, which it does only from chunk data already loaded or saved, never by generating
 * anything. The walk is capped at {@link #MAX_PRESENCE_CHECKS} checks. No player record is read: not the opener's,
 * not anyone else's. No position or player is logged.
 */
public final class ChartFragmentLoot {

    /** Rings of each hub set's spacing grid walked around the vault. */
    static final int MAX_RINGS = 3;
    /** Most structure-presence checks per roll. */
    static final int MAX_PRESENCE_CHECKS = 48;

    private static volatile boolean mapsLoaded;

    private ChartFragmentLoot() {
    }

    /** Resolves whether NeroMaps is loaded, once, from common init (never on a tick path). */
    public static void init() {
        mapsLoaded = Services.PLATFORM.isModLoaded(ChartFragmentRules.MAP_MOD);
    }

    /**
     * Adds a fragment to {@code rewards} when the chance roll for {@code claimSeed} passes and a known target exists.
     * Never throws: a failure only means no fragment.
     */
    public static void addTo(List<ItemStack> rewards, ServerLevel level, BlockPos vault, long claimSeed) {
        if (!mapsLoaded || !ChartFragmentRules.rolls(NeroRuinsConfig.CHART_FRAGMENT_CHANCE.get(), claimSeed)) return;
        try {
            if (!ChartFragmentItem.available()) return;
            int sourceTier = sourceTier(level, vault);
            if (sourceTier < 0) return;
            Optional<ChartFragmentRules.Candidate> target = ChartFragmentRules.pick(sourceTier, vault.getX(),
                    vault.getZ(), known(level, vault, sourceTier));
            if (target.isEmpty()) return;
            ChartFragmentRules.build(level.dimension().identifier().toString(), target.get(), vault.asLong())
                    .flatMap(fragment -> ChartFragmentItem.create(level, fragment))
                    .ifPresent(rewards::add);
        } catch (RuntimeException failure) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] Chart fragment skipped ({})", failure.getClass().getName());
        }
    }

    /**
     * The tier of the ruin the vault belongs to, from the structure references of the vault's own (loaded) chunk:
     * the highest complex hub's size class, or outpost for a satellite cache; -1 when it is in no NeroRuins ruin.
     */
    static int sourceTier(ServerLevel level, BlockPos vault) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(vault.getX() >> 4, vault.getZ() >> 4);
        if (chunk == null) return -1;
        int tier = -1;
        for (Map.Entry<Structure, LongSet> entry : chunk.getAllReferences().entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            if (entry.getKey() instanceof ComplexHub hub) {
                tier = Math.max(tier, ChartFragmentRules.tier(hub.sizeClass()));
            } else if (entry.getKey() instanceof SatelliteStructure) {
                tier = Math.max(tier, 0);
            }
        }
        return tier;
    }

    /** Complex hubs of an eligible tier this world has already generated near the vault. */
    static List<ChartFragmentRules.Candidate> known(ServerLevel level, BlockPos vault, int sourceTier) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        StructureManager manager = level.structureManager();
        long seed = state.getLevelSeed();
        int originX = vault.getX() >> 4;
        int originZ = vault.getZ() >> 4;
        int budget = MAX_PRESENCE_CHECKS;
        List<ChartFragmentRules.Candidate> found = new ArrayList<>();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (budget <= 0) break;
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) continue;
            List<ComplexHub> hubs = new ArrayList<>();
            for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                if (entry.structure().value() instanceof ComplexHub hub
                        && ChartFragmentRules.eligibleTier(sourceTier, ChartFragmentRules.tier(hub.sizeClass()))) {
                    hubs.add(hub);
                }
            }
            if (hubs.isEmpty()) continue;
            int spacing = spread.spacing();
            for (int ring = 0; ring <= MAX_RINGS && budget > 0; ring++) {
                for (int[] cell : RuinLocator.ringCells(ring)) {
                    if (budget <= 0) break;
                    ChunkPos candidate = spread.getPotentialStructureChunk(seed,
                            originX + cell[0] * spacing, originZ + cell[1] * spacing);
                    int chunkX = candidate.getMinBlockX() >> 4;
                    int chunkZ = candidate.getMinBlockZ() >> 4;
                    if (!spread.isStructureChunk(state, chunkX, chunkZ)) continue;
                    for (ComplexHub hub : hubs) {
                        if (budget-- <= 0) break;
                        if (manager.checkStructurePresence(candidate, hub, spread, false)
                                != StructureCheckResult.START_PRESENT) continue;
                        Identifier id = RuinLocator.structureId(level, hub);
                        if (id == null) continue;
                        found.add(new ChartFragmentRules.Candidate(id.toString(), hub.family(), hub.sizeClass(),
                                (chunkX << 4) + 8, (chunkZ << 4) + 8));
                    }
                }
            }
        }
        return found;
    }
}
