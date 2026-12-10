package za.co.neroland.neroruins.worldgen.palette;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class HostPaletteRulesTest {
    /** Every Nerospace world, the station included, has a palette. */
    private static final Set<String> NEROSPACE_WORLDS = Set.of("luna", "mars", "cindara", "glacira", "greenxertz",
            "nyxara", "mercury", "venus", "jupiter", "saturn", "uranus", "neptune", "pluto", "europa", "titan",
            "ganymede", "callisto", "station");

    private static HostPaletteRules.Parsed parse(String json) {
        return HostPaletteRules.parse(new StringReader(json));
    }

    @Test
    void readsSingleAndListTargets() {
        var parsed = parse("{\"dimension\":\"nerospace:mars\",\"blocks\":{"
                + "\"minecraft:polished_andesite\":\"nerospace:martian_sandstone\","
                + "\"minecraft:gravel\":[\"nerospace:red_sand\",\"minecraft:red_sand\"]}}");
        assertEquals(0, parsed.skipped());
        var palette = parsed.palette().orElseThrow();
        assertEquals("nerospace:mars", palette.dimension());
        assertEquals(List.of("nerospace:martian_sandstone"), palette.blocks().get("minecraft:polished_andesite"));
        assertEquals(List.of("nerospace:red_sand", "minecraft:red_sand"), palette.blocks().get("minecraft:gravel"));
    }

    @Test
    void entriesThatBreakTheRulesAreSkippedNotFatal() {
        var parsed = parse("{\"dimension\":\"nerospace:luna\",\"blocks\":{"
                + "\"neroruins:survey_hull\":\"nerospace:regolith\","          // a ruin's own block
                + "\"minecraft:smooth_stone\":\"neroruins:reinforced_survey_hull\"," // into a ruin block
                + "\"minecraft:polished_deepslate\":\"minecraft:air\","        // opens a wall
                + "\"minecraft:deepslate_tile_stairs\":\"nerospace:anorthosite\"," // stair to full block
                + "\"minecraft:jigsaw\":\"nerospace:anorthosite\","
                + "\"Not An Id\":\"nerospace:anorthosite\","
                + "\"minecraft:gravel\":42,"
                + "\"minecraft:podzol\":[],"
                + "\"minecraft:coarse_dirt\":\"minecraft:coarse_dirt\","
                + "\"minecraft:polished_andesite\":\"nerospace:polished_lunar_basalt\"}}");
        assertEquals(9, parsed.skipped());
        assertEquals(Map.of("minecraft:polished_andesite", List.of("nerospace:polished_lunar_basalt")),
                parsed.palette().orElseThrow().blocks());
    }

    @Test
    void aFileWithoutAValidDimensionOrBlocksIsIgnored() {
        assertTrue(parse("{\"blocks\":{}}").palette().isEmpty());
        assertTrue(parse("{\"dimension\":\"Mars\",\"blocks\":{}}").palette().isEmpty());
        assertTrue(parse("{\"dimension\":\"nerospace:mars\",\"blocks\":[]}").palette().isEmpty());
        assertTrue(parse("not json {").palette().isEmpty());
        assertTrue(parse("[]").palette().isEmpty());
    }

    @Test
    void shapesMustMatch() {
        assertTrue(HostPaletteRules.allowed("minecraft:deepslate_tile_stairs", "nerospace:tholin_brick_stairs"));
        assertTrue(HostPaletteRules.allowed("minecraft:smooth_stone_slab", "nerospace:tholin_brick_slab"));
        assertTrue(HostPaletteRules.allowed("minecraft:andesite_wall", "nerospace:tholin_brick_wall"));
        assertFalse(HostPaletteRules.allowed("minecraft:smooth_stone_slab", "nerospace:tholin_bricks"));
        assertFalse(HostPaletteRules.allowed("minecraft:polished_andesite", "nerospace:tholin_brick_slab"));
    }

    @Test
    void theFirstRegisteredTargetWinsAndAnUnknownOneLeavesTheBlock() {
        List<String> candidates = List.of("nerospace:red_sand", "minecraft:red_sand");
        assertEquals(Optional.of("minecraft:red_sand"),
                HostPaletteRules.resolve(candidates, id -> id.startsWith("minecraft:")));
        assertEquals(Optional.of("nerospace:red_sand"), HostPaletteRules.resolve(candidates, id -> true));
        assertEquals(Optional.empty(), HostPaletteRules.resolve(List.of("nerospace:red_sand"),
                id -> id.startsWith("minecraft:")));
    }

    @Test
    void withoutTheHostModNothingIsSwapped() {
        var palette = parse("{\"dimension\":\"nerospace:titan\",\"blocks\":{"
                + "\"minecraft:polished_andesite\":\"nerospace:titan_ice_bricks\","
                + "\"minecraft:polished_tuff\":\"nerospace:tholin_sandstone\","
                + "\"minecraft:gravel\":[\"nerospace:tholin_sandstone\",\"minecraft:sandstone\"]}}")
                .palette().orElseThrow();
        // Vanilla only, and a Minecraft line without polished tuff: only the vanilla fallback survives.
        var vanilla = HostPaletteRules.resolveAll(palette.blocks(),
                id -> id.startsWith("minecraft:") && !id.equals("minecraft:polished_tuff"));
        assertEquals(Map.of("minecraft:gravel", "minecraft:sandstone"), vanilla);
        var all = HostPaletteRules.resolveAll(palette.blocks(), id -> true);
        assertEquals("nerospace:titan_ice_bricks", all.get("minecraft:polished_andesite"));
        assertEquals("nerospace:tholin_sandstone", all.get("minecraft:gravel"));
    }

    @Test
    void laterFilesReplaceEntriesForTheSameDimension() {
        var first = parse("{\"dimension\":\"nerospace:mars\",\"blocks\":{"
                + "\"minecraft:polished_andesite\":\"nerospace:martian_sandstone\","
                + "\"minecraft:gravel\":\"minecraft:red_sand\"}}").palette().orElseThrow();
        var second = parse("{\"dimension\":\"nerospace:mars\",\"blocks\":{"
                + "\"minecraft:gravel\":\"minecraft:red_sandstone\"}}").palette().orElseThrow();
        var other = parse("{\"dimension\":\"nerospace:luna\",\"blocks\":{"
                + "\"minecraft:gravel\":\"nerospace:regolith\"}}").palette().orElseThrow();
        var merged = HostPaletteRules.merge(List.of(first, other, second));
        assertEquals(List.of("nerospace:martian_sandstone"), merged.get("nerospace:mars").get("minecraft:polished_andesite"));
        assertEquals(List.of("minecraft:red_sandstone"), merged.get("nerospace:mars").get("minecraft:gravel"));
        assertEquals(List.of("nerospace:regolith"), merged.get("nerospace:luna").get("minecraft:gravel"));
    }

    @Test
    void shippedPalettesCoverEveryNerospaceWorldAndOnlySwapVanillaShells() throws IOException {
        Path directory = projectRoot().resolve("common/src/main/resources/data/neroruins/" + HostPaletteRules.DIRECTORY);
        List<HostPaletteRules.Palette> palettes = new ArrayList<>();
        Set<String> dimensions = new TreeSet<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.sorted().toList()) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    var parsed = HostPaletteRules.parse(reader);
                    assertEquals(0, parsed.skipped(), file.getFileName() + " has invalid entries");
                    var palette = parsed.palette().orElseThrow(() -> new AssertionError(file + " is invalid"));
                    assertTrue(dimensions.add(palette.dimension()), "two palettes for " + palette.dimension());
                    assertEquals("nerospace:" + file.getFileName().toString().replace(".json", ""), palette.dimension());
                    assertFalse(palette.blocks().isEmpty());
                    palette.blocks().forEach((source, targets) -> {
                        assertTrue(source.startsWith("minecraft:"), source + " is not a vanilla shell block");
                        for (String target : targets) {
                            assertTrue(target.startsWith("minecraft:") || target.startsWith("nerospace:"), target);
                        }
                    });
                    palettes.add(palette);
                }
            }
        }
        Set<String> expected = new TreeSet<>();
        for (String world : NEROSPACE_WORLDS) expected.add("nerospace:" + world);
        assertEquals(expected, dimensions);

        // When the Nerospace sources sit beside this repository, every Nerospace block a palette names must exist.
        Path blockstates = projectRoot().resolveSibling("nerospace")
                .resolve("common/src/main/resources/assets/nerospace/blockstates");
        if (Files.isDirectory(blockstates)) {
            for (var palette : palettes) {
                palette.blocks().values().forEach(targets -> targets.stream().filter(t -> t.startsWith("nerospace:"))
                        .forEach(target -> assertTrue(Files.isRegularFile(
                                blockstates.resolve(target.substring("nerospace:".length()) + ".json")),
                                palette.dimension() + " names unknown block " + target)));
            }
        }
    }

    @Test
    void everyRuinProcessorListAppliesTheHostPaletteBeforeSeedingPuzzles() throws IOException {
        int lists = 0;
        for (String resources : List.of("resources", "resources-26.3")) {
            Path directory = projectRoot().resolve("common/src/main/" + resources + "/data/neroruins/worldgen/processor_list");
            try (Stream<Path> files = Files.list(directory)) {
                for (Path file : files.sorted().toList()) {
                    var processors = com.google.gson.JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                            .getAsJsonObject().getAsJsonArray("processors");
                    List<String> types = new ArrayList<>();
                    processors.forEach(processor -> types.add(processor.getAsJsonObject().get("processor_type").getAsString()));
                    int palette = types.indexOf("neroruins:host_palette");
                    assertTrue(palette >= 0, file + " does not apply the host palette");
                    assertEquals(palette + 1, types.indexOf("neroruins:puzzle_seed"),
                            file + " must apply the host palette after the weathering rules and right before puzzle_seed");
                    lists++;
                }
            }
        }
        assertTrue(lists >= 20);
    }

    /** The repository root, found by walking up from the node directory Gradle runs tests in. */
    private static Path projectRoot() {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isDirectory(dir.resolve("common/src/main/resources/data/neroruins"))) return dir;
        }
        throw new IllegalStateException("NeroRuins source resources not found above " + Path.of("").toAbsolutePath());
    }
}
