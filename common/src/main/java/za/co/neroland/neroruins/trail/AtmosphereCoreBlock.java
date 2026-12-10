package za.co.neroland.neroruins.trail;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.neroruins.registry.ModBlockEntities;

/**
 * Atmosphere Core: a Precursor machine in the inner room of a headline ruin on an airless world. Unbreakable, like
 * every ruin fixture. {@code active} shows whether it is making air (primed by the ruin's puzzle, or running on
 * energy). Right-click reads its state. With Nerospace it keeps the ruin breathable; without, it is a lit relic.
 */
public final class AtmosphereCoreBlock extends BaseEntityBlock {
    public static final MapCodec<AtmosphereCoreBlock> CODEC = BlockCodecs.simple(AtmosphereCoreBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    @SuppressWarnings("this-escape")
    public AtmosphereCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    protected MapCodec<AtmosphereCoreBlock> codec() { return CODEC; }
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AtmosphereCoreBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return createTickerHelper(type, ModBlockEntities.ATMOSPHERE_CORE.get(), AtmosphereCoreBlockEntity::serverTick);
    }

    @Override
    //? if >=1.20.5 {
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    //?} else {
    /*public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
    *///?}
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof AtmosphereCoreBlockEntity core) {
            Component status = core.status();
            //? if >=26.1 {
            serverPlayer.sendSystemMessage(status);
            //?} else {
            /*serverPlayer.displayClientMessage(status, false);
            *///?}
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.20.5 && <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AtmosphereCoreBlockEntity core) {
            core.withdraw();
        }
        super.onRemove(state, level, pos, newState, moved);
    }
    *///?}
    //? if <1.20.5 {
    /*@Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AtmosphereCoreBlockEntity core) {
            core.withdraw();
        }
        super.onRemove(state, level, pos, newState, moved);
    }
    *///?}
}
