package za.co.neroland.neroruins.forge;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
//? if <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
*///?}
import org.jetbrains.annotations.Nullable;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.ForgeEnergyLookup;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.trail.AtmosphereCoreBlockEntity;

/** Attaches the Atmosphere Core's energy buffer to Neroland Core's shared {@code nerolandcore:energy} capability. */
final class ForgeCoreEnergy {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "atmosphere_core_energy");

    private ForgeCoreEnergy() { }

    static void register() {
        //? if >=1.21.6 {
        AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgeCoreEnergy::onAttach);
        //?} else {
        /*MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.level.block.entity.BlockEntity.class,
                ForgeCoreEnergy::onAttach);
        *///?}
    }

    //? if >=1.21.6 {
    private static void onAttach(AttachCapabilitiesEvent.BlockEntities event) {
    //?} else {
    /*private static void onAttach(AttachCapabilitiesEvent<net.minecraft.world.level.block.entity.BlockEntity> event) {
    *///?}
        if (event.getObject() instanceof AtmosphereCoreBlockEntity core) {
            Provider provider = new Provider(core);
            event.addCapability(ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    private static final class Provider implements ICapabilityProvider {
        private final LazyOptional<NeroEnergyStorage> energy;

        Provider(AtmosphereCoreBlockEntity core) {
            this.energy = LazyOptional.of(core::getEnergy);
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return cap == ForgeEnergyLookup.ENERGY ? energy.cast() : LazyOptional.empty();
        }

        void invalidate() {
            energy.invalidate();
        }
    }
}
