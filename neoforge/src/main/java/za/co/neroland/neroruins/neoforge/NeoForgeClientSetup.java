package za.co.neroland.neroruins.neoforge;

import net.neoforged.bus.api.IEventBus;
//? if >=1.20.4 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?}
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import za.co.neroland.neroruins.client.LogTerminalScreen;
import za.co.neroland.neroruins.registry.ModMenuTypes;

public final class NeoForgeClientSetup {
    private NeoForgeClientSetup() { }
    public static void init(IEventBus bus) {
        //? if >=26.4 {
        // 26.4 keeps menu screens and renderers in client registries, filled through RegisterEvent.
        bus.addListener(NeoForgeClientSetup::onRegisterClientRegistries);
        //?} else if >=1.20.4 {
        /*bus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenuTypes.LOG_TERMINAL.get(), LogTerminalScreen::new));
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenuTypes.VAULT_CACHE.get(),
                za.co.neroland.neroruins.client.VaultCacheScreen::new));
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenuTypes.GLYPH_LOCK.get(),
                za.co.neroland.neroruins.client.GlyphLockScreen::new));
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenuTypes.RELIC_BENCH.get(),
                za.co.neroland.neroruins.client.RelicBenchScreen::new));
        *///?} else {
        /*bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.LOG_TERMINAL.get(), LogTerminalScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.VAULT_CACHE.get(),
                    za.co.neroland.neroruins.client.VaultCacheScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.GLYPH_LOCK.get(),
                    za.co.neroland.neroruins.client.GlyphLockScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.RELIC_BENCH.get(),
                    za.co.neroland.neroruins.client.RelicBenchScreen::new);
        }));
        *///?}
        //? if <26.4 {
        /*bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(
                za.co.neroland.neroruins.registry.ModBlockEntities.LOG_TERMINAL.get(),
                context -> new za.co.neroland.neroruins.client.LogTerminalRenderer()));
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(
                za.co.neroland.neroruins.registry.ModBlockEntities.PRECURSOR_GATE.get(),
                context -> new za.co.neroland.neroruins.client.PrecursorGateRenderer()));
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> za.co.neroland.neroruins.client.GuardianRenderers.registerAll(
                new za.co.neroland.neroruins.client.GuardianRenderers.Sink() {
                    @Override
                    public <E extends net.minecraft.world.entity.Entity> void register(net.minecraft.world.entity.EntityType<? extends E> type,
                            net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
                        event.registerEntityRenderer(type, provider);
                    }
                }));
        *///?}
    }

    //? if >=26.4 {
    private static void onRegisterClientRegistries(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper -> {
            screen(helper, ModMenuTypes.LOG_TERMINAL.get(), LogTerminalScreen::new);
            screen(helper, ModMenuTypes.VAULT_CACHE.get(), za.co.neroland.neroruins.client.VaultCacheScreen::new);
            screen(helper, ModMenuTypes.GLYPH_LOCK.get(), za.co.neroland.neroruins.client.GlyphLockScreen::new);
            screen(helper, ModMenuTypes.RELIC_BENCH.get(), za.co.neroland.neroruins.client.RelicBenchScreen::new);
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                    za.co.neroland.neroruins.terminal.LogTerminalBlockEntity,
                    za.co.neroland.neroruins.client.LogTerminalRenderer.State> terminal =
                    context -> new za.co.neroland.neroruins.client.LogTerminalRenderer();
            helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                    za.co.neroland.neroruins.registry.ModBlockEntities.LOG_TERMINAL.get()), terminal);
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                    za.co.neroland.neroruins.gate.PrecursorGateBlockEntity,
                    za.co.neroland.neroruins.client.PrecursorGateRenderer.State> gate =
                    context -> new za.co.neroland.neroruins.client.PrecursorGateRenderer();
            helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                    za.co.neroland.neroruins.registry.ModBlockEntities.PRECURSOR_GATE.get()), gate);
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper ->
                za.co.neroland.neroruins.client.GuardianRenderers.registerAll(
                        new za.co.neroland.neroruins.client.GuardianRenderers.Sink() {
                    @Override
                    public <E extends net.minecraft.world.entity.Entity> void register(
                            net.minecraft.world.entity.EntityType<? extends E> type,
                            net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                                provider);
                    }
                }));
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen
                    & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
            net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper,
            net.minecraft.world.inventory.MenuType<? extends M> type,
            net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?}
}
