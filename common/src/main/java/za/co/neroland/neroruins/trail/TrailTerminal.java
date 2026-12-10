package za.co.neroland.neroruins.trail;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.item.StarlogItem;
import za.co.neroland.neroruins.progression.RuinMilestones;
import za.co.neroland.neroruins.registry.ModItems;

/**
 * What a Log Terminal does with Precursor Trail items in the main hand:
 *
 * <ul>
 *   <li><b>A Starlog</b> is decoded: its crew log plays, the world's record gate {@code neroruins:trail/<world>}
 *       opens, and the next world's headline ruin is charted into the player's own Expedition Record
 *       ({@link TrailCharting}). The Starlog is kept; decoding it again replays the log.</li>
 *   <li><b>Starlog Shards</b> assemble, four at a time, into the Starlog of the earliest world the player has not
 *       decoded yet.</li>
 * </ul>
 *
 * <p>Everything else falls through to the terminal's own log screen. Messages name worlds, never positions.
 */
public final class TrailTerminal {
    /** Lines of each crew log. */
    public static final int LOG_LINES = 3;

    private TrailTerminal() { }

    /** Handles a trail item at the terminal at {@code pos}; false means the terminal should open as usual. */
    public static boolean use(ServerPlayer player, BlockPos pos) {
        if (!NeroRuinsConfig.TRAIL_ENABLED.get()) return false;
        ItemStack stack = player.getMainHandItem();
        if (stack.is(ModItems.STARLOG.get())) {
            decode(player, pos, stack);
            return true;
        }
        if (stack.is(ModItems.STARLOG_SHARD.get())) {
            assemble(player, stack);
            return true;
        }
        return false;
    }

    private static void decode(ServerPlayer player, BlockPos pos, ItemStack stack) {
        Optional<TrailWorld> world = StarlogItem.world(stack);
        if (world.isEmpty()) {
            message(player, Component.translatable("trail.neroruins.unreadable"));
            return;
        }
        TrailWorld decoded = world.get();
        boolean first = !RuinMilestones.decoded(player, decoded);
        String prefix = "trail.neroruins.log." + decoded.id();
        message(player, Component.translatable(prefix + ".title"));
        for (int line = 0; line < LOG_LINES; line++) {
            message(player, Component.translatable(prefix + "." + line));
        }
        RuinMilestones.trail(player, decoded);
        ServerLevel level = (ServerLevel) player.level();
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, first ? 0.6F : 0.9F);
        Optional<TrailWorld> next = decoded.next();
        if (next.isEmpty()) {
            message(player, Component.translatable("trail.neroruins.final"));
            return;
        }
        Component nextName = Component.translatable("trail.neroruins.world." + next.get().id());
        Optional<TrailCharting.Site> site = TrailCharting.chartNext(level, player.getUUID(), decoded, pos.getX(),
                pos.getZ(), System.currentTimeMillis(), NeroRuinsConfig.RECORD_POSITIONS.get());
        if (site.isEmpty()) {
            message(player, Component.translatable("trail.neroruins.chart_unknown", nextName));
        } else if (!NeroRuinsConfig.RECORD_POSITIONS.get()) {
            message(player, Component.translatable("trail.neroruins.chart_not_recorded", nextName));
        } else {
            message(player, Component.translatable(site.get().started() ? "trail.neroruins.charted"
                    : "trail.neroruins.charted_projected", nextName));
        }
    }

    private static void assemble(ServerPlayer player, ItemStack shards) {
        if (!TrailRules.canAssemble(shards.getCount())) {
            message(player, Component.translatable("trail.neroruins.shards_needed",
                    TrailRules.SHARDS_PER_STARLOG - shards.getCount()));
            return;
        }
        Optional<TrailWorld> world = TrailRules.earliestUndecoded(candidate -> RuinMilestones.decoded(player, candidate));
        if (world.isEmpty()) {
            message(player, Component.translatable("trail.neroruins.all_decoded"));
            return;
        }
        shards.shrink(TrailRules.SHARDS_PER_STARLOG);
        ItemStack starlog = StarlogItem.of(world.get());
        if (!player.getInventory().add(starlog)) {
            player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(),
                    player.getX(), player.getY(), player.getZ(), starlog));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                1.0F, 1.0F);
        message(player, Component.translatable("trail.neroruins.assembled",
                Component.translatable("trail.neroruins.world." + world.get().id())));
    }

    private static void message(ServerPlayer player, Component text) {
        //? if >=26.1 {
        player.sendSystemMessage(text);
        //?} else {
        /*player.displayClientMessage(text, false);
        *///?}
    }
}
