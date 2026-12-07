package za.co.neroland.neroruins.worldgen.structure;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import za.co.neroland.neroruins.registry.ModWorldgen;

/** A Jigsaw wreck gated with the Survey Lab family, but not counted as a survey hub. */
public final class FrontierRover extends Structure {
    //? if >=1.20.5 {
    private static final Codec<JigsawStructure> LAYOUT_CODEC = JigsawStructure.CODEC.codec();
    //?} else if >=1.20.3 {
    /*private static final Codec<JigsawStructure> LAYOUT_CODEC = JigsawStructure.CODEC;
    *///?} else {
    /*private static final Codec<LegacyHubLayout> LAYOUT_CODEC = LegacyHubLayout.CODEC;
    *///?}

    public static final MapCodec<FrontierRover> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            LAYOUT_CODEC.fieldOf("layout").forGetter(rover -> rover.layout)
    ).apply(instance, FrontierRover::new));

    //? if >=1.20.3 {
    private final JigsawStructure layout;

    private FrontierRover(StructureSettings settings, JigsawStructure layout) {
    //?} else {
    /*private final LegacyHubLayout layout;

    private FrontierRover(StructureSettings settings, LegacyHubLayout layout) {
    *///?}
        super(settings);
        this.layout = layout;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return FamilyToggles.enabled("survey_lab") ? layout.findGenerationPoint(context) : Optional.empty();
    }

    @Override
    public StructureType<?> type() { return ModWorldgen.FRONTIER_ROVER.get(); }
}
