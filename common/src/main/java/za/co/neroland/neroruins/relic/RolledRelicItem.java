package za.co.neroland.neroruins.relic;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import za.co.neroland.neroruins.registry.ModItems;

/**
 * A relic with rolled bonuses ({@link RelicRolls}, saved in {@code neroruins:relic_rolls}). The bonuses work while it
 * is held in either hand ({@link RolledRelics}) and can be rerolled at a Relic Bench. One without rolls (from the
 * creative tab) is blank and does nothing.
 */
public final class RolledRelicItem extends Item {
    private final RelicFamily family;

    public RolledRelicItem(RelicFamily family, Properties properties) {
        super(properties);
        this.family = family;
    }

    public RelicFamily family() { return family; }

    //? if >=1.21.5 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        lines(stack).forEach(tooltip);
    }
    //?} else if >=1.20.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(lines(stack));
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
            List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(lines(stack));
    }
    *///?}

    private List<Component> lines(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item.neroruins." + family.id() + ".tooltip")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        Optional<RelicRolls> found = rolls(stack);
        if (found.isEmpty()) {
            lines.add(Component.translatable("relic.neroruins.blank").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable("relic.neroruins.tier", found.get().tier()).withStyle(ChatFormatting.GOLD));
        for (RelicRolls.Roll roll : found.get().rolls()) {
            lines.add(Component.translatable("relic.neroruins.line", roll.amountText(),
                    Component.translatable(roll.bonus().nameKey())).withStyle(ChatFormatting.AQUA));
        }
        lines.add(Component.translatable("relic.neroruins.held").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    /** A new relic of a random family, rolled for {@code tier} (1 to 5, clamped). The same seed gives the same relic. */
    public static ItemStack create(long seed, int tier) {
        RelicFamily[] families = RelicFamily.values();
        return create(families[RelicRolls.random(~seed).nextInt(families.length)], seed, tier);
    }

    public static ItemStack create(RelicFamily family, long seed, int tier) {
        ItemStack stack = new ItemStack(ModItems.rolledRelic(family).get());
        setRolls(stack, RelicRolls.roll(seed, tier, family));
        return stack;
    }

    public static void setRolls(ItemStack stack, RelicRolls rolls) {
        //? if >=1.20.5 {
        stack.set(ModItems.RELIC_ROLLS.get(), rolls.format());
        //?} else {
        /*stack.getOrCreateTag().putString("neroruins:relic_rolls", rolls.format());
        *///?}
    }

    /** What this stack carries, or empty for another item, a blank relic or unreadable rolls. */
    public static Optional<RelicRolls> rolls(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof RolledRelicItem)) return Optional.empty();
        //? if >=1.20.5 {
        String text = stack.get(ModItems.RELIC_ROLLS.get());
        //?} else {
        /*String text = stack.hasTag() ? stack.getTag().getString("neroruins:relic_rolls") : null;
        *///?}
        return RelicRolls.parse(text);
    }
}
