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
import za.co.neroland.neroruins.registry.ModBlockEntities;

public final class VaultCacheBlockEntity extends BlockEntity implements MenuProvider {
    private String lootTable = "";
    /** Whether this cache is gated by a room puzzle (set by its template), and whether that puzzle is solved. */
    private boolean puzzle;
    private boolean solved;
    /** The structure this cache belongs to, for the scoped {@code vault_claimed} milestone channel. */
    private String structure = "";
    /** A demo-world copy: it pays out to every visitor again and again and records no claim. */
    private boolean exhibit;
    /** Mixed into the reward roll of a cache on ground that is used again; 0 for every other cache. */
    private long salt;
    public VaultCacheBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.VAULT_CACHE.get(), pos, state); }
    public String lootTable() { return lootTable; }
    public boolean puzzle() { return puzzle; }
    public boolean sealed() { return puzzle && !solved; }
    public String structure() { return structure; }
    public boolean exhibit() { return exhibit; }

    /** Detaches a showcase copy from the world's per-structure vault counts (gallery use only). */
    public void demonstrationOnly() {
        structure = "";
        setChanged();
    }

    /**
     * Turns this cache into a demo-world exhibit: {@link VaultRewardService} rolls its table on every use, keeps no
     * claim or reservation and reports no milestone, so it never runs empty and stores nothing about a visitor.
     */
    public void exhibitOnly() {
        exhibit = true;
        demonstrationOnly();
    }

    public long salt() { return salt; }

    /** A sealed site's cache: the table for its tier, and a salt so the next site on this ground rolls anew. */
    public void prepare(String table, long rollSalt) {
        lootTable = table;
        salt = rollSalt;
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
        if (exhibit) output.putBoolean("exhibit", true);
        if (salt != 0L) output.putLong("salt", salt);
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
        exhibit = input.getBooleanOr("exhibit", false);
        salt = input.getLongOr("salt", 0L);
        String owner = input.getStringOr("structure", "");
        structure = owner.length() <= 128 && Identifier.tryParse(owner) != null ? owner : "";
    }

    public Component getDisplayName() { return Component.translatable("container.neroruins.vault_cache"); }
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new VaultCacheMenu(id, inventory, this);
    }
}
