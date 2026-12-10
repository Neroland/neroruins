package za.co.neroland.neroruins.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A plain Precursor Trail item with one tooltip line, {@code item.neroruins.<id>.tooltip} (the Starlog Shard). */
public final class TrailItem extends Item {
    public TrailItem(Properties properties) { super(properties); }

    //? if >=1.21.5 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(line());
    }
    //?} else if >=1.20.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(line());
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
            java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(line());
    }
    *///?}

    private Component line() {
        return Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY);
    }
}
