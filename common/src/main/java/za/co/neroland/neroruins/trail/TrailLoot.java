package za.co.neroland.neroruins.trail;

import java.util.List;
import java.util.Optional;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.item.StarlogItem;
import za.co.neroland.neroruins.progression.RuinMilestones;
import za.co.neroland.neroruins.registry.ModItems;

/**
 * The Precursor Trail's vault extras, added by code at the one place vault loot is rolled. A vault is a trail
 * vault only when it is in a trail world, belongs to that world's headline ruin and rolls its Starlog table
 * ({@link TrailRules#siteAt}); then it adds that world's Starlog and, by a roll seeded from the vault's own claim
 * seed, its Precursor relic (always, in the Origin Vault). Claiming the Origin Vault opens
 * {@code neroruins:trail/complete}. Nothing is stored here.
 */
public final class TrailLoot {
    private TrailLoot() { }

    /** Adds the trail extras to a vault roll, never past {@code maxStacks}. Never throws. */
    public static void addTo(List<ItemStack> rewards, ServerLevel level, String structure, String table, long seed,
            int maxStacks) {
        if (!NeroRuinsConfig.TRAIL_ENABLED.get()) return;
        try {
            Optional<TrailWorld> world = TrailRules.siteAt(level.dimension().identifier().toString(), structure, table);
            if (world.isEmpty()) return;
            if (rewards.size() < maxStacks) rewards.add(StarlogItem.of(world.get()));
            if (rewards.size() < maxStacks
                    && TrailRules.relicDrops(world.get(), NeroRuinsConfig.PRECURSOR_RELIC_CHANCE.get(), seed)) {
                rewards.add(new ItemStack(relic(TrailRules.relicFor(world.get()))));
            }
        } catch (RuntimeException | LinkageError failure) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] Trail vault extras skipped ({})", failure.getClass().getName());
        }
    }

    /** Called after a vault is claimed: the Origin Vault opens the trail's closing record gate. */
    public static void claimed(ServerPlayer player, ServerLevel level, String structure, String table) {
        if (!NeroRuinsConfig.TRAIL_ENABLED.get()) return;
        if (TrailRules.finale(level.dimension().identifier().toString(), structure, table)) {
            RuinMilestones.trailComplete(player);
        }
    }

    private static net.minecraft.world.item.Item relic(String id) {
        return switch (id) {
            case TrailRules.REBREATHER -> ModItems.PRECURSOR_REBREATHER.get();
            case TrailRules.GRAVITY_ANCHOR -> ModItems.GRAVITY_ANCHOR.get();
            default -> ModItems.ORIGIN_LODESTAR.get();
        };
    }
}
