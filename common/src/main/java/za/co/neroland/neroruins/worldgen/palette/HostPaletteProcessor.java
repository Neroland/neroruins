package za.co.neroland.neroruins.worldgen.palette;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
//? if <26.2 {
/*import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import za.co.neroland.neroruins.registry.ModProcessors;
*///?}

/**
 * {@code neroruins:host_palette}: swaps a ruin's generic shell blocks (polished andesite, smooth stone, deepslate
 * tiles, gravel and the like) for the stone, ice or regolith of the world it generates in, as the host palettes in
 * the data packs say ({@link HostPaletteRules}). NeroRuins' own blocks are never touched. Without a palette for the
 * dimension, or when a palette's block is not registered, every block stays as authored.
 */
//? if >=26.2 {
public final class HostPaletteProcessor implements StructureProcessor {
//?} else {
/*public final class HostPaletteProcessor extends StructureProcessor {
*///?}
    public static final HostPaletteProcessor INSTANCE = new HostPaletteProcessor();
    public static final MapCodec<HostPaletteProcessor> CODEC = MapCodec.unit(INSTANCE);

    private HostPaletteProcessor() { }

    //? if >=26.2 {
    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos target, BlockPos reference,
            BlockPos templateRelative, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        return HostPalettes.apply(level, current);
    }

    @Override
    public MapCodec<HostPaletteProcessor> codec() { return CODEC; }
    //?} else {
    /*@Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos target, BlockPos reference,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current,
            StructurePlaceSettings settings) {
        return HostPalettes.apply(level, current);
    }

    @Override
    protected StructureProcessorType<?> getType() { return ModProcessors.HOST_PALETTE.get(); }
    *///?}
}
