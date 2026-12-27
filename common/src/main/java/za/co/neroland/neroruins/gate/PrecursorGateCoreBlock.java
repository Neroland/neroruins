package za.co.neroland.neroruins.gate;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
//? if >=1.21.2 {
import net.minecraft.world.level.block.state.properties.EnumProperty;
//?} else {
/*import net.minecraft.world.level.block.state.properties.DirectionProperty;
*///?}
import net.minecraft.world.phys.BlockHitResult;
import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.neroruins.registry.ModBlockEntities;

/**
 * The heart of a Precursor Gate: the middle block of the ring's bottom edge. {@link #FACING} is the side its emblem is
 * on, so the ring stands across that direction. {@link #OPEN} is whether players can walk through.
 */
public final class PrecursorGateCoreBlock extends BaseEntityBlock {
    public static final MapCodec<PrecursorGateCoreBlock> CODEC = BlockCodecs.simple(PrecursorGateCoreBlock::new);
    //? if >=1.21.2 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    //?} else {
    /*public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    *///?}
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    @SuppressWarnings("this-escape")
    public PrecursorGateCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    protected MapCodec<PrecursorGateCoreBlock> codec() { return CODEC; }
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PrecursorGateBlockEntity(pos, state); }

    @Override
    //? if >=1.20.5 {
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter getter, BlockPos pos) {
    //?} else {
    /*public float getDestroyProgress(BlockState state, Player player, BlockGetter getter, BlockPos pos) {
    *///?}
        return PrecursorGateFrameBlock.fixed(getter) ? 0.0F : super.getDestroyProgress(state, player, getter, pos);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return createTickerHelper(type, ModBlockEntities.PRECURSOR_GATE.get(), PrecursorGateBlockEntity::serverTick);
    }

    @Override
    //? if >=1.20.5 {
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    //?} else {
    /*public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
    *///?}
        // A key in hand opens the gate itself (ExpeditionKeyItem).
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof ExpeditionKeyItem
                || player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof ExpeditionKeyItem) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
            visitor.sendSystemMessage(PrecursorGates.status(server, pos, state.getValue(FACING)));
        }
        return InteractionResult.SUCCESS;
    }
}
