package za.co.neroland.neroruins.registry;

import net.minecraft.core.registries.Registries;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.platform.Services;
import za.co.neroland.neroruins.puzzle.PuzzleSeedProcessor;
import za.co.neroland.neroruins.worldgen.palette.HostPaletteProcessor;

//? if >=26.2 {
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
//?} else {
/*import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
*///?}

public final class ModProcessors {
    //? if >=26.2 {
    private static final RegistrationProvider<MapCodec<? extends StructureProcessor>> PROCESSORS =
            Services.REGISTRATION.provider(Registries.STRUCTURE_PROCESSOR, NeroRuinsCommon.MOD_ID);
    public static final RegistrationProvider.RegistryEntry<MapCodec<PuzzleSeedProcessor>> PUZZLE_SEED =
            PROCESSORS.register("puzzle_seed", key -> PuzzleSeedProcessor.CODEC);
    public static final RegistrationProvider.RegistryEntry<MapCodec<HostPaletteProcessor>> HOST_PALETTE =
            PROCESSORS.register("host_palette", key -> HostPaletteProcessor.CODEC);
    //?} else {
    /*private static final RegistrationProvider<StructureProcessorType<?>> PROCESSORS =
            Services.REGISTRATION.provider(Registries.STRUCTURE_PROCESSOR, NeroRuinsCommon.MOD_ID);
    public static final RegistrationProvider.RegistryEntry<StructureProcessorType<PuzzleSeedProcessor>> PUZZLE_SEED =
            //? if >=1.20.5 {
            PROCESSORS.register("puzzle_seed", key -> () -> PuzzleSeedProcessor.CODEC);
            //?} else {
            /^PROCESSORS.register("puzzle_seed", key -> () -> PuzzleSeedProcessor.CODEC.codec());
            ^///?}
    public static final RegistrationProvider.RegistryEntry<StructureProcessorType<HostPaletteProcessor>> HOST_PALETTE =
            //? if >=1.20.5 {
            PROCESSORS.register("host_palette", key -> () -> HostPaletteProcessor.CODEC);
            //?} else {
            /^PROCESSORS.register("host_palette", key -> () -> HostPaletteProcessor.CODEC.codec());
            ^///?}
    *///?}

    private ModProcessors() { }

    public static void init() { }
}
