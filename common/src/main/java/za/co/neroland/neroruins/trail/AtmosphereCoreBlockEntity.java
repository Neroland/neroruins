package za.co.neroland.neroruins.trail;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import za.co.neroland.nerolandcore.energy.EnergyBuffer;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.compat.NerospaceCompat;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.registry.ModBlockEntities;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;

/**
 * The Atmosphere Core's state: an energy buffer (exposed on Neroland Core's energy capability by each loader) and
 * whether the ruin's puzzle has primed it. Every {@link AtmosphereCoreRules#REFRESH_TICKS} ticks it decides its
 * state ({@link AtmosphereCoreRules#state}); a breathing core on an airless Nerospace world refreshes an expiring
 * oxygen source centred on itself, a dormant one withdraws it.
 *
 * <p>The source id names the block position only, never a player. {@link #setRemoved()} runs on chunk unload too,
 * so it touches no world state (the source simply expires); a real removal withdraws the source at once
 * ({@code preRemoveSideEffects}, or the block's {@code onRemove} before 1.21.5). Primed is found from the sealed
 * vault beside the core: once that vault has been opened by solving the puzzle, the core stays primed for good.
 */
public final class AtmosphereCoreBlockEntity extends BlockEntity {
    /** How far from the core a vault counts as "its" vault. */
    static final int VAULT_REACH = 6;
    private static final int VAULT_RESCAN_TICKS = 1200;

    private final EnergyBuffer energy = new EnergyBuffer(AtmosphereCoreRules.CAPACITY, AtmosphereCoreRules.MAX_INSERT, 0,
            this::setChanged);
    private boolean primed;
    private int cooldown;
    private int rescan;
    private boolean contributing;
    private AtmosphereCoreRules.State state = AtmosphereCoreRules.State.DORMANT;

    public AtmosphereCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ATMOSPHERE_CORE.get(), pos, state);
    }

    /** The energy buffer, for Neroland Core's energy capability on each loader. Insert-only. */
    public NeroEnergyStorage getEnergy() {
        return energy;
    }

    public boolean primed() {
        return primed;
    }

    /** Primes the core for good (the ruin's puzzle was solved). */
    public void prime() {
        if (!primed) {
            primed = true;
            cooldown = 0;
            setChanged();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, AtmosphereCoreBlockEntity core) {
        if (!(level instanceof ServerLevel server)) return;
        if (--core.cooldown > 0) return;
        core.cooldown = AtmosphereCoreRules.REFRESH_TICKS;
        if (!core.primed && --core.rescan <= 0) {
            core.rescan = VAULT_RESCAN_TICKS / AtmosphereCoreRules.REFRESH_TICKS;
            if (vaultOpened(server, pos)) core.prime();
        }
        long cost = AtmosphereCoreRules.costPerRefresh(NeroRuinsConfig.ATMOSPHERE_CORE_ENERGY.get());
        core.state = AtmosphereCoreRules.state(core.primed, core.energy.getAmount(), cost);
        long spend = AtmosphereCoreRules.cost(core.state, cost);
        if (spend > 0) core.energy.consume((int) Math.min(Integer.MAX_VALUE, spend));
        boolean active = AtmosphereCoreRules.breathing(core.state);
        if (blockState.getValue(AtmosphereCoreBlock.ACTIVE) != active) {
            server.setBlock(pos, blockState.setValue(AtmosphereCoreBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
        boolean nerospace = NerospaceCompat.available();
        if (AtmosphereCoreRules.contributes(core.state, nerospace, nerospace && NerospaceCompat.airless(server))) {
            NerospaceCompat.contribute(server, sourceId(pos), pos,
                    AtmosphereCoreRules.radius(NeroRuinsConfig.ATMOSPHERE_CORE_RADIUS.get()),
                    AtmosphereCoreRules.STRENGTH, AtmosphereCoreRules.SOURCE_DURATION_TICKS);
            core.contributing = true;
        } else if (core.contributing) {
            NerospaceCompat.remove(server, sourceId(pos));
            core.contributing = false;
        }
    }

    /** Whether a vault within reach has been opened. Reads only chunks already loaded; never loads one. */
    static boolean vaultOpened(ServerLevel level, BlockPos pos) {
        int reachSq = VAULT_REACH * VAULT_REACH;
        for (int cx = (pos.getX() - VAULT_REACH) >> 4; cx <= (pos.getX() + VAULT_REACH) >> 4; cx++) {
            for (int cz = (pos.getZ() - VAULT_REACH) >> 4; cz <= (pos.getZ() + VAULT_REACH) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof VaultCacheBlockEntity cache && cache.puzzle() && !cache.sealed()
                            && entity.getBlockPos().distSqr(pos) <= reachSq) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** The oxygen source id: the block position only. */
    static Identifier sourceId(BlockPos pos) {
        return Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID,
                "atmosphere_core/" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ());
    }

    /** Withdraws this core's oxygen source at once (real removal only). */
    void withdraw() {
        if (level instanceof ServerLevel server) NerospaceCompat.remove(server, sourceId(worldPosition));
        contributing = false;
    }

    /** A one-line reading for a player who right-clicks the core. */
    Component status() {
        String key = switch (state) {
            case PRIMED -> "block.neroruins.atmosphere_core.status.primed";
            case POWERED -> "block.neroruins.atmosphere_core.status.powered";
            case DORMANT -> "block.neroruins.atmosphere_core.status.dormant";
        };
        Component reading = Component.translatable(key, energy.getAmount(), energy.getCapacity());
        if (!NerospaceCompat.available()) {
            return Component.translatable("block.neroruins.atmosphere_core.status.decorative", reading);
        }
        return reading;
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        withdraw();
        super.preRemoveSideEffects(pos, state);
    }
    //?}

    @Override
    public void setRemoved() {
        // Also runs on chunk unload: no world access here. The source expires on its own.
        contributing = false;
        super.setRemoved();
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else if >=1.20.5 {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        ValueOutput output = ValueOutput.of(tag, net.minecraft.core.RegistryAccess.EMPTY);
    *///?}
        output.putInt("energy", energy.getRaw());
        output.putBoolean("primed", primed);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?} else {
    /*@Override
    public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        ValueInput input = ValueInput.of(tag, net.minecraft.core.RegistryAccess.EMPTY);
    *///?}
        energy.setRaw(input.getIntOr("energy", 0));
        primed = input.getBooleanOr("primed", false);
    }
}
