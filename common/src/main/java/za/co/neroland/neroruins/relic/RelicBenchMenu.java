package za.co.neroland.neroruins.relic;

import java.util.Optional;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import za.co.neroland.neroruins.item.DataShardItem;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.registry.ModMenuTypes;

/**
 * The Relic Bench: one relic slot, three data shard slots (shards do not stack) and the player's inventory. Button
 * {@code n} rerolls the relic's bonus {@code n} for one data shard, whatever log the shard carries. The server decides
 * everything; the screen reads the relic from its slot. What is on the bench goes back to the player on closing.
 */
public final class RelicBenchMenu extends AbstractContainerMenu {
    public static final int RELIC_SLOT = 0;
    public static final int SHARD_SLOTS = 3;
    private static final int BENCH_SLOTS = 1 + SHARD_SLOTS;
    // Where the screen draws the slots.
    public static final int RELIC_X = 14, RELIC_Y = 40, SHARD_X = 14, SHARD_Y = 80;
    public static final int INVENTORY_X = 52, INVENTORY_Y = 138;

    private final ContainerLevelAccess access;
    private final SimpleContainer bench = new SimpleContainer(BENCH_SLOTS);

    public RelicBenchMenu(int id, Inventory inventory) { this(id, inventory, ContainerLevelAccess.NULL); }

    @SuppressWarnings("this-escape")
    public RelicBenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenuTypes.RELIC_BENCH.get(), id);
        this.access = access;
        addSlot(new BenchSlot(bench, RELIC_SLOT, RELIC_X, RELIC_Y));
        for (int i = 0; i < SHARD_SLOTS; i++) addSlot(new BenchSlot(bench, 1 + i, SHARD_X + i * 18, SHARD_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int x = INVENTORY_X + column * 18, y = INVENTORY_Y + row * 18;
                //? if >=26.4 {
                addSlot(new Slot(inventory, 9 + row * 9 + column, x, y, Slot.Section.INVENTORY));
                //?} else {
                /*addSlot(new Slot(inventory, 9 + row * 9 + column, x, y));
                *///?}
            }
        }
        for (int column = 0; column < 9; column++) {
            //? if >=26.4 {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58, Slot.Section.HOTBAR));
            //?} else {
            /*addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
            *///?}
        }
    }

    private static boolean isRelic(ItemStack stack) { return stack.getItem() instanceof RolledRelicItem; }
    private static boolean isShard(ItemStack stack) { return stack.getItem() instanceof DataShardItem; }

    private static final class BenchSlot extends Slot {
        private final boolean relic;

        BenchSlot(Container container, int index, int x, int y) {
            //? if >=26.4 {
            super(container, index, x, y, Slot.Section.INPUT);
            //?} else {
            /*super(container, index, x, y);
            *///?}
            this.relic = index == RELIC_SLOT;
        }

        @Override
        public boolean mayPlace(ItemStack stack) { return relic ? isRelic(stack) : isShard(stack); }

        @Override
        public int getMaxStackSize() { return 1; }
    }

    public ItemStack relic() { return bench.getItem(RELIC_SLOT); }

    public boolean hasShard() { return shardSlot() >= 0; }

    private int shardSlot() {
        for (int i = 1; i < BENCH_SLOTS; i++) if (isShard(bench.getItem(i))) return i;
        return -1;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer) || button < 0 || button >= RelicRolls.MAX_ROLLS || !stillValid(player)) return false;
        ItemStack relic = relic();
        Optional<RelicRolls> rolls = RolledRelicItem.rolls(relic);
        int shard = shardSlot();
        if (rolls.isEmpty() || button >= rolls.get().rolls().size() || shard < 0
                || !(relic.getItem() instanceof RolledRelicItem item)) return false;
        bench.removeItem(shard, 1);
        ItemStack rerolled = relic.copy();
        RolledRelicItem.setRolls(rerolled, RelicRolls.reroll(rolls.get(), button, player.level().getRandom().nextLong(),
                item.family()));
        bench.setItem(RELIC_SLOT, rerolled);
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.8F));
        return true;
    }

    @Override
    public boolean stillValid(Player player) { return stillValid(access, player, ModBlocks.RELIC_BENCH.get()); }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, bench));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int end = BENCH_SLOTS + 36;
        if (index < BENCH_SLOTS) {
            if (!moveItemStackTo(stack, BENCH_SLOTS, end, true)) return ItemStack.EMPTY;
        } else if (isRelic(stack)) {
            if (!moveItemStackTo(stack, RELIC_SLOT, RELIC_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (isShard(stack)) {
            if (!moveItemStackTo(stack, 1, BENCH_SLOTS, false)) return ItemStack.EMPTY;
        } else if (index < end - 9) {
            if (!moveItemStackTo(stack, end - 9, end, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, BENCH_SLOTS, end - 9, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }
}
