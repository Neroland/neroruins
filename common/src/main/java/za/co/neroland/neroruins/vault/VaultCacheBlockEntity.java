package za.co.neroland.neroruins.vault;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import za.co.neroland.neroruins.recovery.FrontierEchoes;
import za.co.neroland.neroruins.registry.ModBlockEntities;

public final class VaultCacheBlockEntity extends BlockEntity implements MenuProvider {
    private String lootTable = "";
    /** Whether this cache is gated by a room puzzle (set by its template), and whether that puzzle is solved. */
    private boolean puzzle;
    private boolean solved;
    /** The structure this cache belongs to, for the scoped {@code vault_claimed} milestone channel. */
    private String structure = "";
    // World block state only: no player identifier, position history or telemetry.
    private int recoveryStage;
    private boolean echoFossilClaimed;
    private FrontierEchoes.Session echoSession;
    public enum GalleryRole { NONE, LAB, ROVER }
    private GalleryRole galleryRole = GalleryRole.NONE;
    private boolean galleryBlackBox;
    public VaultCacheBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.VAULT_CACHE.get(), pos, state); }
    public String lootTable() { return lootTable; }
    public boolean puzzle() { return puzzle; }
    public boolean sealed() { return puzzle && !solved; }
    public String structure() { return structure; }

    public int recoveryStage() { return recoveryStage; }

    public void setRecoveryStage(int stage) {
        if (stage != recoveryStage + 1 || stage > 2) return;
        recoveryStage = stage;
        setChanged();
    }

    public FrontierEchoes.Session echoSession() { return echoSession; }
    public void echoSession(FrontierEchoes.Session value) { echoSession = value; }
    public boolean echoFossilClaimed() { return echoFossilClaimed; }

    public void claimEchoFossil() {
        echoFossilClaimed = true;
        setChanged();
    }

    public GalleryRole galleryRole() { return galleryRole; }
    public boolean galleryBlackBox() { return galleryBlackBox; }

    public void setGalleryBlackBox() {
        if (galleryRole != GalleryRole.LAB || galleryBlackBox) return;
        galleryBlackBox = true;
        setChanged();
    }

    public void setRecoveryGallery(GalleryRole role) {
        demonstrationOnly();
        // No loot table, puzzle, survey identity or milestone belongs to the test props.
        lootTable = "";
        puzzle = false;
        solved = false;
        galleryRole = role;
        setChanged();
    }

    /** Detaches a showcase copy from the world's per-structure vault counts (gallery use only). */
    public void demonstrationOnly() {
        structure = "";
        galleryRole = GalleryRole.NONE;
        galleryBlackBox = false;
        recoveryStage = 0;
        echoFossilClaimed = false;
        echoSession = null;
        setChanged();
    }

    /** Marks the room puzzle solved. World state, not personal data: it stays solved for everyone. */
    public void unseal() {
        if (!puzzle || solved) return;
        solved = true;
        setChanged();
        if (level != null && getBlockState().hasProperty(VaultCacheBlock.SEALED)) {
            level.setBlock(worldPosition, getBlockState().setValue(VaultCacheBlock.SEALED, false), Block.UPDATE_ALL);
        }
    }
    public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                        worldPosition.getZ() + 0.5) <= 64.0;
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
        output.putString("loot_table", lootTable);
        output.putBoolean("puzzle", puzzle);
        output.putBoolean("solved", solved);
        output.putString("structure", structure);
        if (recoveryStage != 0) output.putInt("recovery_stage", recoveryStage);
        if (echoFossilClaimed) output.putBoolean("echo_fossil_claimed", true);
        if (galleryRole != GalleryRole.NONE) {
            output.putInt("recovery_gallery_role", galleryRole == GalleryRole.LAB ? 1 : 2);
            if (galleryBlackBox) output.putBoolean("recovery_gallery_box", true);
        }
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
        String value = input.getStringOr("loot_table", "");
        lootTable = value.length() <= 128 && Identifier.tryParse(value) != null ? value : "";
        puzzle = input.getBooleanOr("puzzle", false);
        solved = input.getBooleanOr("solved", false);
        String owner = input.getStringOr("structure", "");
        structure = owner.length() <= 128 && Identifier.tryParse(owner) != null ? owner : "";
        int recovered = input.getIntOr("recovery_stage", 0);
        recoveryStage = recovered == 1 || recovered == 2 ? recovered : 0;
        galleryRole = lootTable.isEmpty() && structure.isEmpty() ? switch (input.getIntOr("recovery_gallery_role", 0)) {
            case 1 -> GalleryRole.LAB;
            case 2 -> GalleryRole.ROVER;
            default -> GalleryRole.NONE;
        } : GalleryRole.NONE;
        galleryBlackBox = galleryRole == GalleryRole.LAB && input.getBooleanOr("recovery_gallery_box", false);
        echoFossilClaimed = recoveryStage == 2 && input.getBooleanOr("echo_fossil_claimed", false);
        echoSession = null;
    }

    public Component getDisplayName() { return Component.translatable("container.neroruins.vault_cache"); }
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new VaultCacheMenu(id, inventory, this);
    }
}
