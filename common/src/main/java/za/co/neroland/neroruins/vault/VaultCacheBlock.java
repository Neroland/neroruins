package za.co.neroland.neroruins.vault;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.neroruins.menu.MenuOpener;
import za.co.neroland.neroruins.recovery.FrontierRecovery;
import za.co.neroland.neroruins.registry.ModBlockEntities;

public final class VaultCacheBlock extends BaseEntityBlock {
    public static final MapCodec<VaultCacheBlock> CODEC = BlockCodecs.simple(VaultCacheBlock::new);
    /** Visual only: whether the room puzzle still seals this cache. The block entity is authoritative. */
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    public static final IntegerProperty RECOVERY_LIGHT = IntegerProperty.create("recovery_light", 0, 4);

    @SuppressWarnings("this-escape")
    public VaultCacheBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SEALED, false).setValue(RECOVERY_LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEALED, RECOVERY_LIGHT);
    }
    protected MapCodec<VaultCacheBlock> codec() { return CODEC; }
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new VaultCacheBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel) || state.getValue(SEALED)) return null;
        return createTickerHelper(type, ModBlockEntities.VAULT_CACHE.get(), FrontierRecovery::tick);
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // On the gallery console the scanner is a tool, not a competing right-click action.
        if (stack.is(za.co.neroland.neroruins.registry.ModItems.SURVEY_SCANNER.get())
                && level.getBlockEntity(pos) instanceof VaultCacheBlockEntity cache
                && cache.galleryRole() != VaultCacheBlockEntity.GalleryRole.NONE) {
            return useWithoutItem(state, level, pos, player, hit);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    //?}

    //? if >=1.20.5 {
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    //?} else {
    /*public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
    *///?}
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof VaultCacheBlockEntity cache) {
            if (level instanceof ServerLevel galleryLevel && cache.galleryRole() != VaultCacheBlockEntity.GalleryRole.NONE) {
                FrontierRecovery.use(serverPlayer, galleryLevel, cache, !player.isShiftKeyDown());
                return InteractionResult.SUCCESS;
            }
            if (level instanceof ServerLevel serverLevel && player.isShiftKeyDown()
                    && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()
                    && FrontierRecovery.use(serverPlayer, serverLevel, cache, hit.getDirection() == Direction.UP)) {
                return InteractionResult.SUCCESS;
            }
            return MenuOpener.openOrConsume(serverPlayer, cache);
        }
        return InteractionResult.SUCCESS;
    }
}
