package za.co.neroland.neroruins.recovery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import za.co.neroland.neroruins.command.GalleryLayout;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.expedition.Bearing;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.vault.VaultCacheBlock;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;
import za.co.neroland.neroruins.vault.VaultInventoryPlan;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity.GalleryRole;

/** The recovery panel reuses the Sample Vault, including in already generated Citadels. */
public final class FrontierRecovery {
    private static final Identifier SAMPLE = Identifier.fromNamespaceAndPath("nerolandcore", "raw_hematite");
    private static final Identifier UPGRADE = Identifier.fromNamespaceAndPath("nerospace", "o2_reclaimer");
    private static final Identifier SUPPLIES = Identifier.fromNamespaceAndPath("nerospace", "hull_plating");
    private static final int LIGHT_INTERVAL = 12;

    private FrontierRecovery() { }

    public static boolean nerospaceAvailable() {
        return NerospaceAir.available();
    }

    public static boolean isMars(ServerLevel level) {
        return "nerospace:mars".equals(level.dimension().identifier().toString());
    }

    public static boolean isSite(ServerLevel level, VaultCacheBlockEntity cache) {
        return nerospaceAvailable()
                && RecoveryRules.isSite(level.dimension().identifier().toString(), cache.structure(), cache.lootTable());
    }

    /** Supplies are checked in place, never by loading a neighbouring chunk or scanning a room. */
    public static void tick(Level level, BlockPos pos, BlockState state, VaultCacheBlockEntity cache) {
        if (!(level instanceof ServerLevel server) || cache.recoveryStage() == 0
                || (cache.galleryRole() != GalleryRole.LAB && !isSite(server, cache))) return;
        if (Math.floorMod(level.getGameTime() + pos.asLong(), LIGHT_INTERVAL) == 0) {
            tickLight(server, pos, state, cache);
        }
        if (cache.echoSession() != null
                && cache.getBlockState().getValue(VaultCacheBlock.RECOVERY_LIGHT) == RecoveryRules.LIGHT_STABLE) {
            FrontierEchoes.tick(server, pos, cache);
        }
    }

    private static void tickLight(ServerLevel server, BlockPos pos, BlockState state, VaultCacheBlockEntity cache) {
        int previous = state.getValue(VaultCacheBlock.RECOVERY_LIGHT);
        boolean supplied = NeroRuinsConfig.VAULTS_ENABLED.get() && suppliedPower(server, pos)
                && NerospaceAir.at(server, pos.above()) == NerospaceAir.State.BREATHABLE;
        if (!supplied) FrontierEchoes.cancel(server, pos, cache);
        int next = RecoveryRules.light(previous, true, supplied);
        if (previous == next) return;
        // No neighbours are modified: the panel's actual light level rises as its four strips illuminate.
        server.setBlock(pos, state.setValue(VaultCacheBlock.RECOVERY_LIGHT, next), Block.UPDATE_CLIENTS);
        if (next == 0) {
            server.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F, 0.7F);
            return;
        }
        float pitch = 0.65F + next * 0.12F;
        server.playSound(null, pos, next == 1 ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.NOTE_BLOCK_HAT.value(),
                SoundSource.BLOCKS, 0.7F, pitch);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.05,
                pos.getZ() + 0.5, next * 3, 0.32, 0.08, 0.32, 0.03);
        if (next == RecoveryRules.LIGHT_STABLE) {
            server.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.65F, 0.9F);
            for (ServerPlayer player : server.players()) {
                if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 144.0) {
                    player.connection.send(new ClientboundSetActionBarTextPacket(message("stable")));
                }
            }
        }
    }

    private static boolean suppliedPower(ServerLevel level, BlockPos pos) {
        for (var direction : Direction.values()) {
            var neighbor = pos.relative(direction);
            if (!loaded(level, neighbor)) continue;
            BlockState state = level.getBlockState(neighbor);
            if (state.getSignal(level, neighbor, direction) > 0) return true;
            if (!state.isRedstoneConductor(level, neighbor)) continue;
            for (var input : Direction.values()) {
                var source = neighbor.relative(input);
                if (!source.equals(pos) && loaded(level, source)
                        && level.getBlockState(source).getDirectSignal(level, source, input) > 0) return true;
            }
        }
        return false;
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    /** True when this interaction belongs to the recovery panel rather than the regular vault menu. */
    public static boolean use(ServerPlayer player, ServerLevel level, VaultCacheBlockEntity cache, boolean topFace) {
        boolean gallery = cache.galleryRole() != GalleryRole.NONE;
        if (!gallery && !isSite(level, cache)) return false;
        if (gallery && !player.getAbilities().instabuild) return tell(player, "gallery_creative");
        if (gallery && !nerospaceAvailable()) return tell(player, "air_unavailable");
        if (gallery && !isMars(level)) return tell(player, "gallery_mars_only");
        if (player.isSpectator() || !cache.stillValid(player)) return true;
        if (!NeroRuinsConfig.VAULTS_ENABLED.get()) return tell(player, "disabled");

        if (cache.galleryRole() == GalleryRole.ROVER) return galleryRover(player, level, cache);
        var stage = RecoveryRules.readStage(cache.recoveryStage());
        var pos = cache.getBlockPos();
        boolean claimed = gallery;
        if (!gallery && stage == RecoveryRules.Stage.OFFLINE && !cache.sealed()) {
            var location = new ClaimLedger.Location(level.dimension().identifier().toString(),
                    pos.getX(), pos.getY(), pos.getZ());
            claimed = ClaimLedger.get(level.getServer()).lastClaim(location, player.getUUID()) != null;
        }
        if (cache.sealed() || (stage == RecoveryRules.Stage.OFFLINE && !claimed)) return tell(player, "open_vault");

        boolean signal = suppliedPower(level, pos);
        var air = NerospaceAir.at(level, pos.above());
        int light = cache.getBlockState().getValue(VaultCacheBlock.RECOVERY_LIGHT);
        status(player, stage, signal, air, light);
        if (air == NerospaceAir.State.UNAVAILABLE) return tell(player, "air_unavailable");
        boolean booted = light == RecoveryRules.LIGHT_STABLE;
        return switch (RecoveryRules.action(stage, claimed, signal, air == NerospaceAir.State.BREATHABLE, booted)) {
            case OPEN_VAULT -> tell(player, "open_vault");
            case NO_SIGNAL -> tell(player, "no_signal");
            case NO_AIR -> tell(player, "no_air");
            case BOOTING -> tell(player, "booting");
            case COMMISSION -> {
                cache.setRecoveryStage(1);
                yield tell(player, "online");
            }
            case DECODE -> {
                if (!gallery) yield exchange(player, level, cache, true);
                if (!cache.galleryBlackBox()) yield guideToRover(player, cache);
                cache.setRecoveryStage(2);
                tell(player, "transmission_one");
                tell(player, "transmission_two");
                yield tell(player, "gallery_decoded");
            }
            case RESUPPLY -> {
                if (!topFace) yield gallery ? tell(player, "gallery_resupply") : exchange(player, level, cache, false);
                FrontierEchoes.start(player, level, cache);
                yield true;
            }
        };
    }

    private static boolean exchange(ServerPlayer player, ServerLevel level, VaultCacheBlockEntity cache, boolean decode) {
        ItemStack reward = item(level, decode ? UPGRADE : SUPPLIES, decode ? 1 : 2);
        if (reward.isEmpty() || !BuiltInRegistries.ITEM.containsKey(SAMPLE)) return tell(player, "unavailable");

        Inventory inventory = player.getInventory();
        List<ItemStack> slots = new ArrayList<>(36);
        int remaining = decode ? 1 : RecoveryRules.RESUPPLY_SAMPLES;
        for (int i = 0; i < 36; i++) {
            ItemStack copy = inventory.getItem(i).copy();
            if (remaining > 0 && !copy.isEmpty() && (decode ? copy.is(ModItems.ROVER_BLACK_BOX.get())
                    : SAMPLE.equals(BuiltInRegistries.ITEM.getKey(copy.getItem())))) {
                int consumed = Math.min(copy.getCount(), remaining);
                copy.shrink(consumed);
                remaining -= consumed;
            }
            slots.add(copy.isEmpty() ? ItemStack.EMPTY : copy);
        }
        if (remaining != 0) return tell(player, decode ? "rover_signal" : "need_resupply");
        var plan = VaultInventoryPlan.create(slots, List.of(reward), inventory.getMaxStackSize());
        if (plan.isEmpty()) return tell(player, "full");
        for (int i = 0; i < slots.size(); i++) inventory.setItem(i, plan.get().get(i));
        if (decode) cache.setRecoveryStage(2);
        inventory.setChanged();
        player.inventoryMenu.broadcastChanges();
        if (decode) transmission(player);
        return tell(player, decode ? "analysed" : "resupplied");
    }

    private static boolean galleryRover(ServerPlayer player, ServerLevel level, VaultCacheBlockEntity cache) {
        BlockPos lab = cache.getBlockPos().offset(GalleryLayout.Recovery.LAB_X - GalleryLayout.Recovery.ROVER_X, 0, 0);
        if (!loaded(level, lab) || !(level.getBlockEntity(lab) instanceof VaultCacheBlockEntity panel)
                || panel.galleryRole() != GalleryRole.LAB || panel.recoveryStage() == 0) {
            return tell(player, "gallery_commission_first");
        }
        if (panel.galleryBlackBox()) return tell(player, "gallery_box");
        panel.setGalleryBlackBox();
        level.playSound(null, cache.getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                SoundSource.BLOCKS, 0.9F, 1.2F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cache.getBlockPos().getX() + 0.5,
                cache.getBlockPos().getY() + 0.9, cache.getBlockPos().getZ() + 0.5,
                16, 0.3, 0.13, 0.3, 0.02);
        return tell(player, "gallery_box");
    }

    private static boolean guideToRover(ServerPlayer player, VaultCacheBlockEntity cache) {
        BlockPos rover = cache.getBlockPos().offset(GalleryLayout.Recovery.ROVER_X - GalleryLayout.Recovery.LAB_X, 0, 0);
        int dx = rover.getX() - player.getBlockX();
        int dz = rover.getZ() - player.getBlockZ();
        player.sendSystemMessage(Component.translatable("message.neroruins.recovery.gallery_scan",
                Bearing.describe(dx, dz), Math.round(Math.hypot(dx, dz))));
        return true;
    }

    private static void status(ServerPlayer player, RecoveryRules.Stage stage, boolean signal,
            NerospaceAir.State air, int light) {
        var power = message(signal ? "status_power_on" : "status_power_off")
                .withStyle(signal ? ChatFormatting.GREEN : ChatFormatting.RED);
        var pressure = message(switch (air) {
            case BREATHABLE -> "status_air_on";
            case VACUUM -> "status_air_off";
            case UNAVAILABLE -> "status_air_unknown";
        }).withStyle(air == NerospaceAir.State.BREATHABLE ? ChatFormatting.GREEN : ChatFormatting.RED);
        var task = message(!signal || air != NerospaceAir.State.BREATHABLE ? "status_restore"
                : stage == RecoveryRules.Stage.OFFLINE ? "status_commission"
                : light < RecoveryRules.LIGHT_STABLE ? "status_boot"
                : stage == RecoveryRules.Stage.ONLINE ? "status_find_box" : "status_replay")
                .withStyle(ChatFormatting.AQUA);
        player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable(
                "message.neroruins.recovery.status", power, pressure, task)));
    }

    private static void transmission(ServerPlayer player) {
        tell(player, "transmission_one");
        tell(player, "transmission_two");
        tell(player, "echo_hint");
    }

    private static ItemStack item(ServerLevel level, Identifier id, int count) {
        if (!BuiltInRegistries.ITEM.containsKey(id)) return ItemStack.EMPTY;
        //? if >=1.20.5 {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", id.toString());
        stack.putInt("count", count);
        return ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack)
                .result().orElse(ItemStack.EMPTY);
        //?} else {
        /*return new ItemStack(BuiltInRegistries.ITEM.get(id), count);
        *///?}
    }

    public static void hint(ServerPlayer player) { tell(player, "hint"); }

    private static MutableComponent message(String key) { return Component.translatable("message.neroruins.recovery." + key); }

    private static boolean tell(ServerPlayer player, String key) {
        player.sendSystemMessage(message(key));
        return true;
    }
}
