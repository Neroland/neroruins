package za.co.neroland.neroruins.gate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import za.co.neroland.neroruins.run.SiteRuns;

/** The ring of a Precursor Gate. Inside a sealed site it cannot be mined, so the way out always stands. */
public final class PrecursorGateFrameBlock extends Block {
    public PrecursorGateFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=1.20.5 {
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter getter, BlockPos pos) {
    //?} else {
    /*public float getDestroyProgress(BlockState state, Player player, BlockGetter getter, BlockPos pos) {
    *///?}
        return fixed(getter) ? 0.0F : super.getDestroyProgress(state, player, getter, pos);
    }

    static boolean fixed(BlockGetter getter) {
        return getter instanceof Level level && SiteRuns.isSite(level);
    }
}
