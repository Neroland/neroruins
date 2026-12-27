package za.co.neroland.neroruins.forge;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import za.co.neroland.neroruins.client.LogTerminalScreen;
import za.co.neroland.neroruins.registry.ModMenuTypes;

public final class ForgeClientSetup {
    private ForgeClientSetup() { }
    //? if >=1.21.6 {
    public static void init(net.minecraftforge.eventbus.api.bus.BusGroup bus) {
        FMLClientSetupEvent.getBus(bus).addListener(ForgeClientSetup::setup);
        // 26.4: no RegisterRenderers event; renderers go into the client registries in setup().
        //? if >=26.4 {
        //?} else if >=1.21.9 {
        /*net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClientSetup::registerRenderers);
        *///?} else {
        /*net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers.getBus(bus).addListener(ForgeClientSetup::registerRenderers);
        *///?}
    }
    //?} else {
    /*public static void init(net.minecraftforge.eventbus.api.IEventBus bus) {
        bus.addListener(ForgeClientSetup::setup);
        bus.addListener(ForgeClientSetup::registerRenderers);
    }
    *///?}
    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            //? if >=26.4 {
            screen(ModMenuTypes.LOG_TERMINAL.get(), LogTerminalScreen::new);
            screen(ModMenuTypes.VAULT_CACHE.get(), za.co.neroland.neroruins.client.VaultCacheScreen::new);
            screen(ModMenuTypes.GLYPH_LOCK.get(), za.co.neroland.neroruins.client.GlyphLockScreen::new);
            screen(ModMenuTypes.RELIC_BENCH.get(), za.co.neroland.neroruins.client.RelicBenchScreen::new);
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                    za.co.neroland.neroruins.terminal.LogTerminalBlockEntity,
                    za.co.neroland.neroruins.client.LogTerminalRenderer.State> terminal =
                    context -> new za.co.neroland.neroruins.client.LogTerminalRenderer();
            registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                            za.co.neroland.neroruins.registry.ModBlockEntities.LOG_TERMINAL.get()), terminal);
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<
                    za.co.neroland.neroruins.gate.PrecursorGateBlockEntity,
                    za.co.neroland.neroruins.client.PrecursorGateRenderer.State> gate =
                    context -> new za.co.neroland.neroruins.client.PrecursorGateRenderer();
            registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(
                            za.co.neroland.neroruins.registry.ModBlockEntities.PRECURSOR_GATE.get()), gate);
            za.co.neroland.neroruins.client.GuardianRenderers.registerAll(
                    new za.co.neroland.neroruins.client.GuardianRenderers.Sink() {
                @Override
                public <E extends net.minecraft.world.entity.Entity> void register(
                        net.minecraft.world.entity.EntityType<? extends E> type,
                        net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
                    registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                            net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
                }
            });
            //?} else {
            /*MenuScreens.register(ModMenuTypes.LOG_TERMINAL.get(), LogTerminalScreen::new);
            MenuScreens.register(ModMenuTypes.VAULT_CACHE.get(), za.co.neroland.neroruins.client.VaultCacheScreen::new);
            MenuScreens.register(ModMenuTypes.GLYPH_LOCK.get(), za.co.neroland.neroruins.client.GlyphLockScreen::new);
            MenuScreens.register(ModMenuTypes.RELIC_BENCH.get(), za.co.neroland.neroruins.client.RelicBenchScreen::new);
            *///?}
        });
    }

    //? if >=26.4 {
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.minecraft.world.inventory.MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> ctor) {
        registerClient(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), ctor);
    }

    // 26.4 keeps screens/renderers in client registries. Forge 26.4 freezes them before mods load and fires no
    // register event for them, so each registry is opened just long enough to add this mod's entries.
    @SuppressWarnings("unchecked")
    private static <T> void registerClient(net.minecraft.core.Registry<T> registry,
            net.minecraft.resources.Identifier id, T value) {
        net.minecraft.core.MappedRegistry<T> mapped = (net.minecraft.core.MappedRegistry<T>) registry;
        synchronized (mapped) {
            mapped.unfreeze();
            try {
                net.minecraft.core.Registry.register(mapped, id, value);
            } finally {
                mapped.freeze();
            }
        }
    }
    //?}

    //? if <26.4 {
    /*private static void registerRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(za.co.neroland.neroruins.registry.ModBlockEntities.LOG_TERMINAL.get(),
                context -> new za.co.neroland.neroruins.client.LogTerminalRenderer());
        event.registerBlockEntityRenderer(za.co.neroland.neroruins.registry.ModBlockEntities.PRECURSOR_GATE.get(),
                context -> new za.co.neroland.neroruins.client.PrecursorGateRenderer());
        za.co.neroland.neroruins.client.GuardianRenderers.registerAll(new za.co.neroland.neroruins.client.GuardianRenderers.Sink() {
            @Override
            public <E extends net.minecraft.world.entity.Entity> void register(net.minecraft.world.entity.EntityType<? extends E> type,
                    net.minecraft.client.renderer.entity.EntityRendererProvider<E> provider) {
                event.registerEntityRenderer(type, provider);
            }
        });
    }
    *///?}
}
