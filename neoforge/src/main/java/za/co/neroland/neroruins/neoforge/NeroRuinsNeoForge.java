package za.co.neroland.neroruins.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.command.CodexCommands;
import za.co.neroland.neroruins.client.CodexClient;
import za.co.neroland.neroruins.platform.Services;
import za.co.neroland.neroruins.lifecycle.ServerState;
import za.co.neroland.neroruins.progression.QuestHooks;

/** NeoForge entry point for NeroRuins. */
@Mod(NeroRuinsCommon.MOD_ID)
public final class NeroRuinsNeoForge {

    public NeroRuinsNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        NeroRuinsCommon.LOGGER.info("[NeroRuins] NeoForge bootstrap");
        NeroRuinsCommon.init();
        if (Services.PLATFORM.isClient()) {
            CodexClient.init();
            NeoForgeClientSetup.init(modEventBus);
        }
        Services.REGISTRATION.attach(modEventBus);
        NeoForgeRuinsNetwork.register(modEventBus);
        // The Atmosphere Core takes power on Neroland Core's shared energy capability.
        //? if >=1.20.3 {
        modEventBus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup.ENERGY,
                        za.co.neroland.neroruins.registry.ModBlockEntities.ATMOSPHERE_CORE.get(),
                        (core, side) -> core.getEnergy()));
        //?} else {
        /*NeoForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.block.entity.BlockEntity.class,
                NeroRuinsNeoForge::attachCoreEnergy);
        *///?}

        // Server lifecycle + player join, forwarded to the loader-agnostic seams in common.
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> CodexCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> ServerState.serverStarted(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ServerState.serverStopped());
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) ->
                za.co.neroland.neroruins.expedition.ExpeditionTracker.tick(event.getServer()));
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ServerTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                za.co.neroland.neroruins.expedition.ExpeditionTracker.tick(event.getServer());
            }
        });
        *///?}
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                QuestHooks.onJoin(player);
            }
        });
    }

    //? if <1.20.3 {
    /*// NeoForge 20.2 predates RegisterCapabilitiesEvent: attach the core's energy per block entity instead.
    private static void attachCoreEnergy(
            net.neoforged.neoforge.event.AttachCapabilitiesEvent<net.minecraft.world.level.block.entity.BlockEntity> event) {
        if (!(event.getObject() instanceof za.co.neroland.neroruins.trail.AtmosphereCoreBlockEntity core)) return;
        CoreEnergy provider = new CoreEnergy(core);
        event.addCapability(new net.minecraft.resources.ResourceLocation(NeroRuinsCommon.MOD_ID, "atmosphere_core_energy"),
                provider);
        event.addListener(provider::invalidate);
    }

    private static final class CoreEnergy implements net.neoforged.neoforge.common.capabilities.ICapabilityProvider {
        private final net.neoforged.neoforge.common.util.LazyOptional<za.co.neroland.nerolandcore.energy.NeroEnergyStorage> energy;

        CoreEnergy(za.co.neroland.neroruins.trail.AtmosphereCoreBlockEntity core) {
            this.energy = net.neoforged.neoforge.common.util.LazyOptional.of(core::getEnergy);
        }

        @Override
        public <T> net.neoforged.neoforge.common.util.LazyOptional<T> getCapability(
                net.neoforged.neoforge.common.capabilities.Capability<T> cap, net.minecraft.core.Direction side) {
            return cap == za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup.ENERGY ? energy.cast()
                    : net.neoforged.neoforge.common.util.LazyOptional.empty();
        }

        void invalidate() {
            energy.invalidate();
        }
    }
    *///?}
}
