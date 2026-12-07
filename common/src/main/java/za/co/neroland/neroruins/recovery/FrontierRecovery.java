package za.co.neroland.neroruins.recovery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;
import za.co.neroland.neroruins.vault.VaultInventoryPlan;

/** Server-side controller for the Martian Sample Vault; no ticking, packets, or world scans. */
public final class FrontierRecovery {
    private static final Identifier SAMPLE = Identifier.fromNamespaceAndPath("nerolandcore", "raw_hematite");
    private static final Identifier UPGRADE = Identifier.fromNamespaceAndPath("nerospace", "o2_reclaimer");
    private static final Identifier SUPPLIES = Identifier.fromNamespaceAndPath("nerospace", "hull_plating");

    private FrontierRecovery() { }

    public static boolean isSite(ServerLevel level, VaultCacheBlockEntity cache) {
        return RecoveryRules.isSite(level.dimension().identifier().toString(), cache.structure(), cache.lootTable());
    }

    /** True when this interaction belongs to the recovery panel rather than the regular vault menu. */
    public static boolean use(ServerPlayer player, ServerLevel level, VaultCacheBlockEntity cache) {
        if (!isSite(level, cache)) return false;
        if (player.isSpectator() || !cache.stillValid(player)) return true;
        if (!NeroRuinsConfig.VAULTS_ENABLED.get()) return tell(player, "disabled");

        var stage = RecoveryRules.readStage(cache.recoveryStage());
        boolean claimed = false;
        if (stage == RecoveryRules.Stage.OFFLINE && !cache.sealed()) {
            var pos = cache.getBlockPos();
            var location = new ClaimLedger.Location(level.dimension().identifier().toString(),
                    pos.getX(), pos.getY(), pos.getZ());
            claimed = ClaimLedger.get(level.getServer()).lastClaim(location, player.getUUID()) != null;
        }

        var pos = cache.getBlockPos();
        if (cache.sealed() || RecoveryRules.action(stage, claimed, true, true) == RecoveryRules.Action.OPEN_VAULT) {
            return tell(player, "open_vault");
        }
        boolean signal = level.hasNeighborSignal(pos);
        var air = signal ? NerospaceAir.at(level, pos.above()) : NerospaceAir.State.VACUUM;
        if (air == NerospaceAir.State.UNAVAILABLE) return tell(player, "air_unavailable");

        return switch (RecoveryRules.action(stage, claimed, signal, air == NerospaceAir.State.BREATHABLE)) {
            case OPEN_VAULT -> tell(player, "open_vault");
            case NO_SIGNAL -> tell(player, "no_signal");
            case NO_AIR -> tell(player, "no_air");
            case COMMISSION -> {
                cache.setRecoveryStage(1);
                yield tell(player, "online");
            }
            case ANALYSE -> exchange(player, level, cache, UPGRADE, 1, RecoveryRules.FIRST_SAMPLES, true);
            case RESUPPLY -> exchange(player, level, cache, SUPPLIES, 2, RecoveryRules.RESUPPLY_SAMPLES, false);
        };
    }

    private static boolean exchange(ServerPlayer player, ServerLevel level, VaultCacheBlockEntity cache,
            Identifier rewardId, int count, int cost, boolean firstAnalysis) {
        ItemStack reward = item(level, rewardId, count);
        if (reward.isEmpty() || !BuiltInRegistries.ITEM.containsKey(SAMPLE)) return tell(player, "unavailable");

        // Plan both sides on copies; a full inventory or insufficient samples changes nothing.
        Inventory inventory = player.getInventory();
        List<ItemStack> slots = new ArrayList<>(36);
        int remaining = cost;
        for (int i = 0; i < 36; i++) {
            ItemStack copy = inventory.getItem(i).copy();
            if (remaining > 0 && !copy.isEmpty() && SAMPLE.equals(BuiltInRegistries.ITEM.getKey(copy.getItem()))) {
                int consumed = Math.min(copy.getCount(), remaining);
                copy.shrink(consumed);
                remaining -= consumed;
            }
            slots.add(copy.isEmpty() ? ItemStack.EMPTY : copy);
        }
        if (remaining != 0) return tell(player, firstAnalysis ? "need_samples" : "need_resupply");
        var plan = VaultInventoryPlan.create(slots, List.of(reward), inventory.getMaxStackSize());
        if (plan.isEmpty()) return tell(player, "full");
        for (int i = 0; i < slots.size(); i++) inventory.setItem(i, plan.get().get(i));
        if (firstAnalysis) cache.setRecoveryStage(2);
        inventory.setChanged();
        player.inventoryMenu.broadcastChanges();
        return tell(player, firstAnalysis ? "analysed" : "resupplied");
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

    private static boolean tell(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.translatable("message.neroruins.recovery." + message));
        return true;
    }
}
