package za.co.neroland.neroruins.fabric;

import net.fabricmc.api.ClientModInitializer;

import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.client.CodexClient;

/** Fabric client entry point for NeroRuins. */
public final class NeroRuinsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeroRuinsCommon.LOGGER.info("[NeroRuins] Fabric client bootstrap");
        CodexClient.init();
        //? if >=26.4 {
        // 26.4 keeps menu screens, block-entity renderers and entity renderers in client registries.
        screen(za.co.neroland.neroruins.registry.ModMenuTypes.LOG_TERMINAL.get(),
                za.co.neroland.neroruins.client.LogTerminalScreen::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                za.co.neroland.neroruins.terminal.LogTerminalBlockEntity,
                za.co.neroland.neroruins.client.LogTerminalRenderer.State> terminal =
                context -> new za.co.neroland.neroruins.client.LogTerminalRenderer();
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                        za.co.neroland.neroruins.registry.ModBlockEntities.LOG_TERMINAL.get()),
                terminal);
        net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                za.co.neroland.neroruins.gate.PrecursorGateBlockEntity, za.co.neroland.neroruins.client.PrecursorGateRenderer.State> gate =
                context -> new za.co.neroland.neroruins.client.PrecursorGateRenderer();
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                        za.co.neroland.neroruins.registry.ModBlockEntities.PRECURSOR_GATE.get()), gate);
        screen(za.co.neroland.neroruins.registry.ModMenuTypes.VAULT_CACHE.get(),
                za.co.neroland.neroruins.client.VaultCacheScreen::new);
        screen(za.co.neroland.neroruins.registry.ModMenuTypes.GLYPH_LOCK.get(),
                za.co.neroland.neroruins.client.GlyphLockScreen::new);
        screen(za.co.neroland.neroruins.registry.ModMenuTypes.RELIC_BENCH.get(),
                za.co.neroland.neroruins.client.RelicBenchScreen::new);
        za.co.neroland.neroruins.client.GuardianRenderers.registerAll(
                new za.co.neroland.neroruins.client.GuardianRenderers.Sink() {
            @Override
            public <E extends net.minecraft.world.entity.Entity> void register(
                    net.minecraft.world.entity.EntityType<? extends E> type,
                    net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
                net.minecraft.core.Registry.register(
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
            }
        });
        //?} else {
        /*net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.neroruins.registry.ModMenuTypes.LOG_TERMINAL.get(),
                za.co.neroland.neroruins.client.LogTerminalScreen::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                za.co.neroland.neroruins.registry.ModBlockEntities.LOG_TERMINAL.get(),
                context -> new za.co.neroland.neroruins.client.LogTerminalRenderer());
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                za.co.neroland.neroruins.registry.ModBlockEntities.PRECURSOR_GATE.get(),
                context -> new za.co.neroland.neroruins.client.PrecursorGateRenderer());
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.neroruins.registry.ModMenuTypes.VAULT_CACHE.get(),
                za.co.neroland.neroruins.client.VaultCacheScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.neroruins.registry.ModMenuTypes.GLYPH_LOCK.get(),
                za.co.neroland.neroruins.client.GlyphLockScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(
                za.co.neroland.neroruins.registry.ModMenuTypes.RELIC_BENCH.get(),
                za.co.neroland.neroruins.client.RelicBenchScreen::new);
        za.co.neroland.neroruins.client.GuardianRenderers.registerAll(new za.co.neroland.neroruins.client.GuardianRenderers.Sink() {
            @Override
            public <E extends net.minecraft.world.entity.Entity> void register(net.minecraft.world.entity.EntityType<? extends E> type,
                    net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
                net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type, provider);
            }
        });
        *///?}
        FabricRuinsNetwork.registerClient();
    }

    //? if >=26.4 {
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen
                    & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void screen(
            net.minecraft.world.inventory.MenuType<? extends M> type,
            net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?}
}
