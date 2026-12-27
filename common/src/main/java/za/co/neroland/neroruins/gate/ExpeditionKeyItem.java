package za.co.neroland.neroruins.gate;

import java.util.List;
import java.util.OptionalLong;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.run.SitePlan;
import za.co.neroland.neroruins.run.SiteRuns;
import za.co.neroland.neroruins.run.Twist;

/**
 * Opens a sealed site of its tier at a Precursor Gate and is used up by it. A crafted key leads to a random site; a
 * key won in a site has a seed, so it says beforehand which twists wait.
 */
public final class ExpeditionKeyItem extends Item {
    private final int tier;

    public ExpeditionKeyItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public int tier() { return tier; }

    public static ItemStack create(int tier, long seed) {
        ItemStack stack = new ItemStack(ModItems.EXPEDITION_KEYS.get(tier - 1).get());
        //? if >=1.20.5 {
        stack.set(ModItems.RUN_SEED.get(), seed);
        //?} else {
        /*stack.getOrCreateTag().putLong("neroruins:run_seed", seed);
        *///?}
        return stack;
    }

    public static OptionalLong seed(ItemStack stack) {
        //? if >=1.20.5 {
        Long seed = stack.get(ModItems.RUN_SEED.get());
        return seed == null ? OptionalLong.empty() : OptionalLong.of(seed);
        //?} else {
        /*return stack.hasTag() && stack.getTag().contains("neroruins:run_seed")
                ? OptionalLong.of(stack.getTag().getLong("neroruins:run_seed")) : OptionalLong.empty();
        *///?}
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos core = PrecursorGates.core(level, context.getClickedPos());
        if (core == null) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (PrecursorGates.exhibit(level, core)) {
            player.sendSystemMessage(Component.translatable("message.neroruins.gate.exhibit"));
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        SiteRuns.Opened result = PrecursorGates.faults(level, core,
                level.getBlockState(core).getValue(PrecursorGateCoreBlock.FACING)) > 0
                ? SiteRuns.Opened.INCOMPLETE
                : SiteRuns.open(player, server, core, tier, seed(stack).orElseGet(server.getRandom()::nextLong));
        player.sendSystemMessage(result.message());
        if (result != SiteRuns.Opened.OPENED) return InteractionResult.FAIL;
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }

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
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("item.neroruins.expedition_key.tooltip", tier).withStyle(ChatFormatting.GRAY));
        OptionalLong seed = seed(stack);
        if (seed.isEmpty()) {
            lines.add(Component.translatable("item.neroruins.expedition_key.unknown").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            for (Twist twist : SitePlan.create(seed.getAsLong(), tier).twists()) {
                lines.add(Component.translatable("item.neroruins.expedition_key.twist",
                        Component.translatable(twist.translationKey())).withStyle(ChatFormatting.AQUA));
            }
        }
        return lines;
    }
}
