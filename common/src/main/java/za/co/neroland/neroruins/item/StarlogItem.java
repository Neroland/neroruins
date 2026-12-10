package za.co.neroland.neroruins.item;

import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.trail.TrailWorld;

/**
 * A Starlog: one world's flight record from the Halcyon expedition. Its only data is the world it belongs to
 * ({@code neroruins:starlog_world}, one of the seven trail ids). Decoded by using it on a Log Terminal (see
 * {@code trail.TrailTerminal}); the Starlog is kept, so its crew log can be replayed or handed to a friend.
 */
public final class StarlogItem extends Item {
    public StarlogItem(Properties properties) { super(properties); }

    @Override
    public Component getName(ItemStack stack) {
        return world(stack)
                .<Component>map(world -> Component.translatable("item.neroruins.starlog.named",
                        Component.translatable("trail.neroruins.world." + world.id())))
                .orElseGet(() -> super.getName(stack));
    }

    //? if >=1.21.5 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(line(stack));
        tooltip.accept(hint());
    }
    //?} else if >=1.20.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(line(stack));
        tooltip.add(hint());
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
            java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(line(stack));
        tooltip.add(hint());
    }
    *///?}

    private static Component line(ItemStack stack) {
        return world(stack).<Component>map(world -> Component.translatable("item.neroruins.starlog.tooltip.world",
                        Component.translatable("trail.neroruins.world." + world.id())).withStyle(ChatFormatting.GRAY))
                .orElseGet(() -> Component.translatable("item.neroruins.starlog.tooltip.blank")
                        .withStyle(ChatFormatting.GRAY));
    }

    private static Component hint() {
        return Component.translatable("item.neroruins.starlog.tooltip.hint")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
    }

    /** A Starlog for {@code world}. */
    public static ItemStack of(TrailWorld world) {
        ItemStack stack = new ItemStack(ModItems.STARLOG.get());
        setWorld(stack, world);
        return stack;
    }

    public static void setWorld(ItemStack stack, TrailWorld world) {
        //? if >=1.20.5 {
        stack.set(ModItems.STARLOG_WORLD.get(), world.id());
        //?} else {
        /*stack.getOrCreateTag().putString("neroruins:starlog_world", world.id());
        *///?}
    }

    /** The world this Starlog belongs to, or empty for a blank or unreadable one. */
    public static Optional<TrailWorld> world(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        //? if >=1.20.5 {
        String id = stack.get(ModItems.STARLOG_WORLD.get());
        //?} else {
        /*String id = stack.hasTag() ? stack.getTag().getString("neroruins:starlog_world") : null;
        *///?}
        return TrailWorld.byId(id);
    }
}
