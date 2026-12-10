package za.co.neroland.neroruins.worldgen.palette;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import za.co.neroland.neroruins.NeroRuinsCommon;

/**
 * Loads host palettes ({@link HostPaletteRules}) from the server's current data packs and applies them to structure
 * blocks. Palettes are read once per resource manager (so {@code /reload} picks up changes), resolved against the
 * block registry once per dimension, and then cost one map lookup per placed block. A dimension without a palette,
 * a level that is not a server world, or any failure leaves every block unchanged.
 */
public final class HostPalettes {
    private static final Map<ResourceManager, Map<String, Map<String, List<String>>>> FILES = new WeakHashMap<>();
    private static final Map<ResourceManager, Map<String, Map<Block, Block>>> RESOLVED = new WeakHashMap<>();

    /** The last resource manager's resolved swaps, read without a lock on the hot path of world generation. */
    private record Hot(ResourceManager manager, Map<String, Map<Block, Block>> byDimension) { }

    private static volatile Hot hot;

    private HostPalettes() { }

    /** {@code current} with its block swapped for the host world's, keeping every block state property both share. */
    public static StructureTemplate.StructureBlockInfo apply(LevelReader level, StructureTemplate.StructureBlockInfo current) {
        if (current == null || !(level instanceof WorldGenLevel generating)) return current;
        Map<Block, Block> swaps;
        try {
            ServerLevel server = generating.getLevel();
            swaps = forDimension(server.getServer(), server.dimension().identifier().toString());
        } catch (RuntimeException failure) {
            return current;
        }
        if (swaps.isEmpty()) return current;
        Block target = swaps.get(current.state().getBlock());
        if (target == null) return current;
        return new StructureTemplate.StructureBlockInfo(current.pos(), carry(current.state(), target.defaultBlockState()),
                current.nbt());
    }

    /** The resolved swaps for one dimension; empty when it has no palette. */
    public static Map<Block, Block> forDimension(MinecraftServer server, String dimension) {
        if (server == null) return Map.of();
        ResourceManager manager = server.getResourceManager();
        Hot current = hot;
        if (current != null && current.manager() == manager) {
            Map<Block, Block> cached = current.byDimension().get(dimension);
            if (cached != null) return cached;
        }
        synchronized (RESOLVED) {
            Map<String, Map<Block, Block>> byDimension =
                    RESOLVED.computeIfAbsent(manager, ignored -> new ConcurrentHashMap<>());
            hot = new Hot(manager, byDimension);
            Map<Block, Block> cached = byDimension.get(dimension);
            if (cached != null) return cached;
            Map<String, List<String>> blocks = files(manager).get(dimension);
            Map<Block, Block> swaps = blocks == null ? Map.of() : resolve(blocks);
            byDimension.put(dimension, swaps);
            return swaps;
        }
    }

    private static Map<Block, Block> resolve(Map<String, List<String>> blocks) {
        Map<String, String> ids = HostPaletteRules.resolveAll(blocks, HostPalettes::registered);
        Map<Block, Block> swaps = new IdentityHashMap<>();
        ids.forEach((source, target) -> swaps.put(BuiltInRegistries.BLOCK.getValue(Identifier.tryParse(source)),
                BuiltInRegistries.BLOCK.getValue(Identifier.tryParse(target))));
        return swaps;
    }

    private static boolean registered(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed != null && BuiltInRegistries.BLOCK.containsKey(parsed);
    }

    private static Map<String, Map<String, List<String>>> files(ResourceManager manager) {
        return FILES.computeIfAbsent(manager, HostPalettes::load);
    }

    private static Map<String, Map<String, List<String>>> load(ResourceManager manager) {
        List<HostPaletteRules.Palette> palettes = new ArrayList<>();
        try {
            Map<Identifier, Resource> found = manager.listResources(HostPaletteRules.DIRECTORY,
                    id -> id.getPath().endsWith(HostPaletteRules.SUFFIX));
            List<Identifier> sorted = found.keySet().stream().sorted(Comparator.comparing(Identifier::toString)).toList();
            for (Identifier file : sorted) {
                try (Reader reader = found.get(file).openAsReader()) {
                    HostPaletteRules.Parsed parsed = HostPaletteRules.parse(reader);
                    if (parsed.palette().isEmpty()) {
                        NeroRuinsCommon.LOGGER.warn("[NeroRuins] Host palette {} is invalid and was ignored", file);
                        continue;
                    }
                    if (parsed.skipped() > 0) {
                        NeroRuinsCommon.LOGGER.warn("[NeroRuins] Host palette {} skipped {} invalid entries", file,
                                parsed.skipped());
                    }
                    palettes.add(parsed.palette().get());
                } catch (java.io.IOException exception) {
                    NeroRuinsCommon.LOGGER.warn("[NeroRuins] Host palette {} could not be read", file);
                }
            }
        } catch (RuntimeException failure) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] Host palettes could not be listed ({})", failure.getClass().getName());
        }
        return HostPaletteRules.merge(palettes);
    }

    /** {@code to} with every property {@code from} also has copied over, so a stair keeps its facing and half. */
    static BlockState carry(BlockState from, BlockState to) {
        BlockState result = to;
        for (Property<?> property : from.getProperties()) result = carryOne(from, result, property);
        return result;
    }

    private static <T extends Comparable<T>> BlockState carryOne(BlockState from, BlockState to, Property<T> property) {
        return to.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
    }
}
