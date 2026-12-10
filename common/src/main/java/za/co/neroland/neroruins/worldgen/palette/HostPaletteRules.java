package za.co.neroland.neroruins.worldgen.palette;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The pure rules behind {@code neroruins:host_palette}: the processor that gives a ruin its host world's stone, ice or
 * regolith. A host palette is datapack JSON at {@code data/<namespace>/neroruins/host_palettes/<name>.json}:
 *
 * <pre>{@code
 * { "dimension": "nerospace:mars",
 *   "blocks": { "minecraft:polished_andesite": "nerospace:martian_sandstone",
 *               "minecraft:gravel": ["nerospace:red_sand", "minecraft:red_sand"] } }
 * }</pre>
 *
 * <p>Each source block of a ruin template maps to one target id or a list of ids; the first one that is registered
 * wins, so a palette can name another mod's block with a vanilla fallback. A target that is not registered leaves the
 * block unchanged, so a palette never breaks a ruin when the host mod is absent or older.
 *
 * <p>What a palette may swap is limited on purpose: never a NeroRuins block (hulls, latticework, puzzles, vaults and
 * the unbreakable shells that seal gated rooms are the ruin itself), never a jigsaw or structure block, never into air,
 * and only between blocks of the same shape (a stair for a stair, a slab for a slab, a wall for a wall, a full block
 * for a full block). Broken entries are skipped, not fatal. Files are applied in id order; for the same dimension a
 * later file's entry replaces an earlier one for the same source.
 */
public final class HostPaletteRules {

    /** The folder, under every namespace, that holds host palettes. */
    public static final String DIRECTORY = "neroruins/host_palettes";
    public static final String SUFFIX = ".json";
    /** Most source blocks one palette file may map, and most candidates one source may list. */
    public static final int MAX_ENTRIES = 64;
    public static final int MAX_CANDIDATES = 4;

    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final String OWN_NAMESPACE = "neroruins:";
    private static final Set<String> NEVER = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air",
            "minecraft:jigsaw", "minecraft:structure_block", "minecraft:structure_void", "minecraft:barrier",
            "minecraft:bedrock");

    /** One parsed palette file: a dimension id and its source id to candidate target ids, in file order. */
    public record Palette(String dimension, Map<String, List<String>> blocks) {
        public Palette {
            blocks = Collections.unmodifiableMap(new LinkedHashMap<>(blocks));
        }
    }

    /** A parsed file and how many of its entries were skipped as invalid. */
    public record Parsed(Optional<Palette> palette, int skipped) { }

    private HostPaletteRules() { }

    /** Whether {@code id} is a well-formed {@code namespace:path} id. */
    public static boolean validId(String id) {
        return id != null && id.length() <= 128 && ID.matcher(id).matches();
    }

    /** {@code stairs}, {@code slab}, {@code wall} or {@code block}, read from the id, so a swap never changes shape. */
    public static String shape(String id) {
        if (id.endsWith("_stairs")) return "stairs";
        if (id.endsWith("_slab")) return "slab";
        if (id.endsWith("_wall")) return "wall";
        return "block";
    }

    /** Whether a palette may replace {@code source} with {@code target} at all. */
    public static boolean allowed(String source, String target) {
        return validId(source) && validId(target) && !source.equals(target)
                && !source.startsWith(OWN_NAMESPACE) && !target.startsWith(OWN_NAMESPACE)
                && !NEVER.contains(source) && !NEVER.contains(target)
                && shape(source).equals(shape(target));
    }

    /**
     * Reads one palette file. A file without a valid {@code dimension} or a {@code blocks} object yields no palette;
     * entries that break the rules are dropped and counted.
     */
    public static Parsed parse(Reader reader) {
        JsonElement root;
        try {
            root = JsonParser.parseReader(reader);
        } catch (RuntimeException malformed) {
            return new Parsed(Optional.empty(), 0);
        }
        if (root == null || !root.isJsonObject()) return new Parsed(Optional.empty(), 0);
        JsonObject object = root.getAsJsonObject();
        JsonElement dimension = object.get("dimension");
        JsonElement blocks = object.get("blocks");
        if (dimension == null || !dimension.isJsonPrimitive() || !validId(dimension.getAsString())
                || blocks == null || !blocks.isJsonObject()) {
            return new Parsed(Optional.empty(), 0);
        }
        Map<String, List<String>> entries = new LinkedHashMap<>();
        int skipped = 0;
        for (Map.Entry<String, JsonElement> entry : blocks.getAsJsonObject().entrySet()) {
            List<String> candidates = candidates(entry.getKey(), entry.getValue());
            if (candidates.isEmpty() || entries.size() >= MAX_ENTRIES) {
                skipped++;
                continue;
            }
            entries.put(entry.getKey(), candidates);
        }
        return new Parsed(Optional.of(new Palette(dimension.getAsString(), entries)), skipped);
    }

    private static List<String> candidates(String source, JsonElement value) {
        List<String> raw = new ArrayList<>();
        if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            raw.add(value.getAsString());
        } else if (value != null && value.isJsonArray()) {
            for (JsonElement element : value.getAsJsonArray()) {
                if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) return List.of();
                raw.add(element.getAsString());
            }
        }
        if (raw.isEmpty() || raw.size() > MAX_CANDIDATES) return List.of();
        for (String target : raw) {
            if (!allowed(source, target)) return List.of();
        }
        return List.copyOf(raw);
    }

    /**
     * Merges palettes given in file-id order into dimension id to (source id to candidates). For one dimension a later
     * palette's entry replaces an earlier one for the same source; other entries are kept.
     */
    public static Map<String, Map<String, List<String>>> merge(List<Palette> inFileOrder) {
        Map<String, Map<String, List<String>>> merged = new TreeMap<>();
        for (Palette palette : inFileOrder) {
            merged.computeIfAbsent(palette.dimension(), key -> new LinkedHashMap<>()).putAll(palette.blocks());
        }
        Map<String, Map<String, List<String>>> frozen = new TreeMap<>();
        merged.forEach((dimension, blocks) -> frozen.put(dimension, Collections.unmodifiableMap(blocks)));
        return Collections.unmodifiableMap(frozen);
    }

    /** The first registered candidate for one source, or empty: an unknown target leaves the block as it is. */
    public static Optional<String> resolve(List<String> candidates, Predicate<String> registered) {
        for (String candidate : candidates) {
            if (registered.test(candidate)) return Optional.of(candidate);
        }
        return Optional.empty();
    }

    /**
     * One dimension's mapping resolved against the registry: source id to target id, for sources that are registered
     * and have a registered target. Everything else drops out, so the processor's per-block work is one map lookup.
     */
    public static Map<String, String> resolveAll(Map<String, List<String>> blocks, Predicate<String> registered) {
        Map<String, String> resolved = new LinkedHashMap<>();
        blocks.forEach((source, candidates) -> {
            if (!registered.test(source)) return;
            resolve(candidates, registered).ifPresent(target -> resolved.put(source, target));
        });
        return Collections.unmodifiableMap(resolved);
    }
}
