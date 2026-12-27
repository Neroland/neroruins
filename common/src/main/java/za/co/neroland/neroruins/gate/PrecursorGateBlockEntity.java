package za.co.neroland.neroruins.gate;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import za.co.neroland.neroruins.registry.ModBlockEntities;
import za.co.neroland.neroruins.run.SiteRun;
import za.co.neroland.neroruins.run.SiteRuns;

/**
 * Watches the opening of a gate and shows whether the site behind it is open. It saves only whether it is
 * for show: the run ledger knows which gate a site belongs to.
 */
public final class PrecursorGateBlockEntity extends BlockEntity {
    private static final int LOOK_INTERVAL = 10;

    private boolean exhibit;

    public PrecursorGateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRECURSOR_GATE.get(), pos, state);
    }

    /** Makes this gate a showpiece for good: it keeps the look it has, moves nobody and no key opens a site at it. */
    public void exhibitOnly() {
        exhibit = true;
        setChanged();
    }

    public boolean exhibit() {
        return exhibit;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, PrecursorGateBlockEntity gate) {
        if (gate.exhibit || !(level instanceof ServerLevel server)) return;
        long time = server.getGameTime() + pos.asLong();
        Direction front = state.getValue(PrecursorGateCoreBlock.FACING);
        if (time % LOOK_INTERVAL == 0 && !SiteRuns.isSite(server)) look(server, pos, state, front);
        if (time % 2 != 0 || !state.getValue(PrecursorGateCoreBlock.OPEN)) return;
        List<ServerPlayer> passing = server.getEntitiesOfClass(ServerPlayer.class, PrecursorGates.passage(pos, front));
        for (ServerPlayer player : passing) SiteRuns.step(player, server, pos, front);
    }

    private static void look(ServerLevel level, BlockPos pos, BlockState state, Direction front) {
        SiteRun run = SiteRuns.at(level, pos);
        if (run != null && run.isBuilding()) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 2.5, pos.getZ() + 0.5, 24,
                    0.7, 0.9, 0.7, 0.02);
        }
        boolean open = run != null && run.isOpen() && PrecursorGates.faults(level, pos, front) == 0;
        if (open == state.getValue(PrecursorGateCoreBlock.OPEN)) return;
        level.setBlock(pos, state.setValue(PrecursorGateCoreBlock.OPEN, open), Block.UPDATE_ALL);
        level.playSound(null, pos, open ? SoundEvents.END_PORTAL_FRAME_FILL : SoundEvents.BEACON_DEACTIVATE,
                SoundSource.BLOCKS, 1.0F, 0.6F);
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
        if (exhibit) output.putBoolean("exhibit", true);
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
        exhibit = input.getBooleanOr("exhibit", false);
    }
}
