package za.co.neroland.neroruins.registry;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.platform.Services;
import za.co.neroland.neroruins.lore.LogCatalog;

public final class ModCreativeTab {
    private static final RegistrationProvider<CreativeModeTab> TABS =
            Services.REGISTRATION.provider(Registries.CREATIVE_MODE_TAB, NeroRuinsCommon.MOD_ID);

    public static final RegistrationProvider.RegistryEntry<CreativeModeTab> TAB = TABS.register("neroruins",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.neroruins"))
                    .icon(() -> new ItemStack(Items.CHISELED_STONE_BRICKS))
                    .displayItems((parameters, output) -> {
                        accept(output, ModItems.SURVEY_HULL);
                        accept(output, ModItems.RUSTED_SURVEY_HULL);
                        accept(output, ModItems.LOG_TERMINAL);
                        accept(output, ModItems.VAULT_CACHE);
                        accept(output, ModItems.BALLAST_PLATE);
                        accept(output, ModItems.LATTICEWORK);
                        accept(output, ModItems.LATTICE_FLOOR);
                        accept(output, ModItems.RESONANCE_CRYSTAL_BLOCK);
                        accept(output, ModItems.GLYPH_STONE);
                        for (var fixture : java.util.List.of(ModItems.SEALED_DOOR, ModItems.GLYPH_CLUE, ModItems.GLYPH_LOCK,
                                ModItems.CONDUIT, ModItems.CONDUIT_SOURCE, ModItems.CONDUIT_LOCK, ModItems.RESONANCE_PYLON,
                                ModItems.RESONANCE_CLUE, ModItems.CARD_READER, ModItems.RELIC_SOCKET)) {
                            accept(output, fixture);
                        }
                        for (var shell : ModItems.REINFORCED) accept(output, shell);
                        for (var card : ModItems.KEYCARDS) accept(output, card);
                        accept(output, ModItems.RUIN_SPAWNER);
                        accept(output, ModItems.ARC_GRATE);
                        for (var egg : ModItems.SENTINEL_EGGS) {
                            accept(output, egg);
                        }
                        accept(output, ModItems.WARDEN_SENTINEL_EGG);
                        accept(output, ModItems.EXPEDITION_MAP);
                        accept(output, ModItems.SURVEY_SCANNER);
                        for (var relic : ModItems.RELICS) {
                            accept(output, relic);
                        }
                        accept(output, ModItems.ATMOSPHERE_CORE);
                        accept(output, ModItems.STARLOG_SHARD);
                        for (var world : za.co.neroland.neroruins.trail.TrailWorld.values()) {
                            acceptStack(output, () -> za.co.neroland.neroruins.item.StarlogItem.of(world));
                        }
                        for (var relic : ModItems.PRECURSOR_RELICS) {
                            accept(output, relic);
                        }
                        accept(output, ModItems.RELIC_BENCH);
                        accept(output, ModItems.PRECURSOR_GATE_CORE);
                        accept(output, ModItems.PRECURSOR_GATE_FRAME);
                        for (var expeditionKey : ModItems.EXPEDITION_KEYS) {
                            accept(output, expeditionKey);
                        }
                        for (var relic : ModItems.ROLLED_RELICS) {
                            accept(output, relic);
                        }
                        for (String id : LogCatalog.ids()) {
                            acceptStack(output, () -> {
                                ItemStack shard = new ItemStack(ModItems.DATA_SHARD.get());
                                za.co.neroland.neroruins.item.DataShardItem.setLogId(shard, id);
                                return shard;
                            });
                        }
                    })
                    .build());

    private ModCreativeTab() { }

    /** Logs the "unbound entry skipped" warning once per session, not once per item. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    private static void accept(CreativeModeTab.Output output, Supplier<? extends ItemLike> entry) {
        acceptStack(output, () -> new ItemStack(entry.get()));
    }

    private static void acceptStack(CreativeModeTab.Output output, Supplier<ItemStack> stack) {
        ItemStack resolved = resolve(stack);
        if (resolved != null) output.accept(resolved);
    }

    /**
     * Builds a tab entry, or returns {@code null} when its registry object is not bound. On Forge a client that joins
     * a server without NeroRuins has every NeroRuins id removed by registry sync, so {@code RegistryObject.get()}
     * throws when the tab is built. Skip the entry instead of crashing the creative inventory.
     */
    private static @Nullable ItemStack resolve(Supplier<ItemStack> stack) {
        try {
            return stack.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroRuinsCommon.LOGGER.warn("[NeroRuins] Skipping creative-tab entries that are not registered in this"
                        + " session (is the server running without NeroRuins?)");
            }
            return null;
        }
    }

    public static void init() { }
}
