package za.co.neroland.neroruins.item;

import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import za.co.neroland.neroruins.command.GalleryCommands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import za.co.neroland.neroruins.worldgen.structure.FrontierRover;
import za.co.neroland.neroruins.recovery.FrontierRecovery;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import za.co.neroland.neroruins.expedition.Bearing;
import za.co.neroland.neroruins.expedition.RuinLocator;

/**
 * Pings for the nearest ruin complex and reports a compass point and distance band on the action bar. The search
 * is bounded by {@link RuinLocator} and the scanner has a cooldown, so repeated use cannot drive chunk loading.
 */
public final class SurveyScannerItem extends Item {
    public static final int COOLDOWN_TICKS = 200;
    private static final TagKey<Structure> FRONTIER_ROVERS = TagKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath("neroruins", "frontier_rovers"));
    // Vanilla structure locate searches by placement grid. Cap both range and query frequency.
    private static final int ROVER_SEARCH_RADIUS = 3;

    public SurveyScannerItem(Properties properties) { super(properties); }

    @Override
    //? if >=1.21.2 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel server) {
            //? if >=1.21.2 {
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
            //?} else {
            /*player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            *///?}
            var gallery = GalleryCommands.recoveryTarget(server, serverPlayer);
            Component reading = gallery.isPresent() ? roverBearing(serverPlayer, gallery.get(),
                    "message.neroruins.recovery.gallery_bearing")
                    : player.isShiftKeyDown() && FrontierRecovery.isMars(server) && FrontierRecovery.nerospaceAvailable() ? roverSignal(server, serverPlayer)
                    : RuinLocator.nearest(server, serverPlayer.blockPosition(), found -> false)
                            .<Component>map(found -> Component.translatable("message.neroruins.scanner.signal",
                                    Component.translatable("family.neroruins." + found.family()),
                                    Bearing.describe(found.x() - serverPlayer.getBlockX(), found.z() - serverPlayer.getBlockZ())))
                            .orElseGet(() -> Component.translatable("message.neroruins.scanner.none"));
            serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(reading));
        }
        //? if >=1.21.2 {
        return InteractionResult.SUCCESS;
        //?} else {
        /*return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        *///?}
    }
    private static Component roverSignal(ServerLevel level, ServerPlayer player) {
        var pos = level.findNearestMapStructure(FRONTIER_ROVERS, player.blockPosition(), ROVER_SEARCH_RADIUS, false);
        if (pos == null) return Component.translatable("message.neroruins.recovery.no_signal_found");
        // Vanilla locate returns the placement grid, not the wreck itself. Once the start chunk is
        // present, give the actual outline center and elevation without pulling in any extra chunks.
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null) {
            for (var start : chunk.getAllStarts().entrySet()) {
                if (start.getKey() instanceof FrontierRover && start.getValue().isValid()) {
                    BlockPos center = start.getValue().getBoundingBox().getCenter();
                    int dx = center.getX() - player.getBlockX();
                    int dz = center.getZ() - player.getBlockZ();
                    long distance = Math.round(Math.hypot(dx, dz));
                    if (distance <= 3) return Component.translatable("message.neroruins.recovery.rover_here", center.getY());
                    return Component.translatable("message.neroruins.recovery.rover_precise",
                            Bearing.describe(dx, dz), distance, center.getY());
                }
            }
        }
        return roverBearing(player, pos, "message.neroruins.recovery.bearing");
    }

    private static Component roverBearing(ServerPlayer player, BlockPos pos, String key) {
        int dx = pos.getX() - player.getBlockX();
        int dz = pos.getZ() - player.getBlockZ();
        return Component.translatable(key, Bearing.describe(dx, dz),
                Math.round(Math.hypot(dx, dz)));
    }
}
