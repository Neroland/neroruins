package za.co.neroland.neroruins.loot;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * Writes a chart fragment item. The only place NeroRuins touches NeroMaps' item, and only by id: the item is looked
 * up in the item registry, and on 1.20.5 and later the {@code neromaps:chart_fragment} data component is set by
 * decoding a plain item-stack compound through vanilla's {@link ItemStack#CODEC}, which resolves the component type
 * by its registry id. Before 1.20.5 the same compound goes under the item NBT key. No class, codec or reflection
 * from NeroMaps is used, and nothing is declared in any manifest.
 */
final class ChartFragmentItem {

    static final Identifier ITEM = Identifier.fromNamespaceAndPath("neromaps", "chart_fragment");

    private ChartFragmentItem() {
    }

    /** Whether the fragment item exists in this game (NeroMaps installed and registering it). */
    static boolean available() {
        return BuiltInRegistries.ITEM.containsKey(ITEM);
    }

    /** The fragment compound, exactly as the contract writes it ({@code cover} left out: no coverage). */
    static CompoundTag fragmentTag(ChartFragmentRules.Fragment fragment) {
        ChartFragmentRules.Chart chart = fragment.chart();
        CompoundTag mark = new CompoundTag();
        mark.putInt("x", chart.mark().x());
        mark.putInt("z", chart.mark().z());
        mark.putString("label_key", chart.mark().labelKey());
        CompoundTag chartTag = new CompoundTag();
        chartTag.putString("dim", chart.dimension());
        chartTag.putInt("ox", chart.originX());
        chartTag.putInt("oz", chart.originZ());
        chartTag.put("mark", mark);
        CompoundTag tag = new CompoundTag();
        tag.putString("set", fragment.set());
        tag.putInt("index", fragment.index());
        tag.putInt("count", fragment.count());
        tag.put("chart", chartTag);
        return tag;
    }

    /** One fragment item, or empty when the item (or, on component lines, its component) does not exist. */
    static Optional<ItemStack> create(ServerLevel level, ChartFragmentRules.Fragment fragment) {
        if (!available()) return Optional.empty();
        //? if >=1.20.5 {
        CompoundTag components = new CompoundTag();
        components.put(ChartFragmentRules.DATA_KEY, fragmentTag(fragment));
        CompoundTag stack = new CompoundTag();
        stack.putString("id", ITEM.toString());
        stack.putInt("count", 1);
        stack.put("components", components);
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return ItemStack.CODEC.parse(ops, stack).result().filter(item -> !item.isEmpty());
        //?} else {
        /*ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ITEM));
        if (stack.isEmpty()) return Optional.empty();
        stack.getOrCreateTag().put(ChartFragmentRules.DATA_KEY, fragmentTag(fragment));
        return Optional.of(stack);
        *///?}
    }
}
