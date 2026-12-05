package za.co.neroland.neroruins.loot;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The pure rules behind the chart fragments a vault may hold when NeroMaps is installed: whether one drops, which
 * ruin it charts and what the fragment's data says. The data follows NeroMaps' public "Chart fragments" contract
 * (item component, or item NBT before 1.20.5, {@code neromaps:chart_fragment}):
 *
 * <ul>
 *   <li>{@code set}: {@code neroruins:<family>_<id>}, where {@code id} is derived from the target ruin's world and
 *       chunk only, so every fragment of one ruin carries the same set and chart;</li>
 *   <li>{@code count}: {@value #COUNT}; {@code index}: 1..{@value #COUNT}, fixed by the vault's position and the set,
 *       so one vault always gives the same piece and different vaults spread over all three;</li>
 *   <li>{@code chart}: the target's world, the 32 x 32-chunk square around it with no coverage (the fragment shows a
 *       place, not terrain), and one mark at the target labelled with {@value #LABEL_KEY}.</li>
 * </ul>
 *
 * <p>The target is another NeroRuins complex this world has already generated, of the same size class as the vault's
 * ruin or the next one up, never the vault's own ruin. Nothing here reads or names a player: no UUID, no name, no
 * expedition record, no player-built place.
 */
public final class ChartFragmentRules {

    /** The map mod whose fragments these are; nothing is added unless it is loaded. */
    public static final String MAP_MOD = "neromaps";
    /** The fragment item, looked up by id in the item registry. */
    public static final String ITEM_ID = "neromaps:chart_fragment";
    /** The item component (1.20.5 and later) or item NBT key (before) carrying the fragment data. */
    public static final String DATA_KEY = "neromaps:chart_fragment";
    /** The mark's label, a key in NeroRuins' own {@code en_us.json}. */
    public static final String LABEL_KEY = "chart.neroruins.ruin";

    /** Pieces per set. */
    public static final int COUNT = 3;
    /** Chunks along one side of a chart's square. */
    public static final int SIDE = 32;
    /** Furthest chunk coordinate a chart's origin may have. */
    public static final int MAX_CHUNK = 1_875_000;
    /** Furthest block coordinate of a mark. */
    public static final int MAX_BLOCK = 30_000_000;
    /** Longest set id and dimension id. */
    public static final int MAX_SET = 64;
    public static final int MAX_DIMENSION = 64;
    /** A known ruin this close to the vault is taken to be the vault's own ruin and never charted. */
    public static final int SOURCE_EXCLUSION_BLOCKS = 160;

    private static final String SET_PREFIX = "neroruins:";
    private static final int ID_HEX = 12;
    private static final Pattern DIMENSION = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern FAMILY = Pattern.compile("[a-z0-9_]{1,64}");

    /** A ruin this world has already generated: its structure id, family, size class and block position. */
    public record Candidate(String structure, String family, String sizeClass, int x, int z) {
        public Candidate {
            Objects.requireNonNull(structure, "structure");
            Objects.requireNonNull(family, "family");
            Objects.requireNonNull(sizeClass, "sizeClass");
        }
    }

    /** The chart's one mark: a block position (no height) and a NeroRuins translation key. */
    public record Mark(int x, int z, String labelKey) { }

    /** The chart a set makes: a world, the square's north-west chunk and the mark. No coverage. */
    public record Chart(String dimension, int originX, int originZ, Mark mark) { }

    /** One fragment's data. */
    public record Fragment(String set, int index, int count, Chart chart) { }

    private ChartFragmentRules() {
    }

    /** A size class's tier: outpost 0, complex 1, citadel 2; -1 for anything else. */
    public static int tier(String sizeClass) {
        if (sizeClass == null) return -1;
        return switch (sizeClass) {
            case "outpost" -> 0;
            case "complex" -> 1;
            case "citadel" -> 2;
            default -> -1;
        };
    }

    /** Whether a ruin of {@code targetTier} may be charted from a vault in a ruin of {@code sourceTier}. */
    public static boolean eligibleTier(int sourceTier, int targetTier) {
        return sourceTier >= 0 && targetTier >= 0 && (targetTier == sourceTier || targetTier == sourceTier + 1);
    }

    /**
     * Whether a fragment drops for this claim: a deterministic draw from the claim's loot seed against
     * {@code chance}. Zero (or less) never drops, one (or more) always does.
     */
    public static boolean rolls(double chance, long seed) {
        if (!(chance > 0.0)) return false;
        if (chance >= 1.0) return true;
        double draw = (mix(seed ^ 0x6A09E667F3BCC909L) >>> 11) * 0x1.0p-53;
        return draw < chance;
    }

    /**
     * The ruin a vault's fragment charts: among the known ruins of an eligible tier with a valid family, not within
     * {@link #SOURCE_EXCLUSION_BLOCKS} of the vault, the nearest to the vault (ties by structure id, then x, then z).
     */
    public static Optional<Candidate> pick(int sourceTier, int vaultX, int vaultZ, List<Candidate> known) {
        if (known == null || known.isEmpty()) return Optional.empty();
        long exclusion = (long) SOURCE_EXCLUSION_BLOCKS * SOURCE_EXCLUSION_BLOCKS;
        return known.stream()
                .filter(Objects::nonNull)
                .filter(candidate -> eligibleTier(sourceTier, tier(candidate.sizeClass())))
                .filter(candidate -> FAMILY.matcher(candidate.family()).matches())
                .filter(candidate -> distanceSq(candidate, vaultX, vaultZ) > exclusion)
                .min(Comparator.<Candidate>comparingLong(candidate -> distanceSq(candidate, vaultX, vaultZ))
                        .thenComparing(Candidate::structure)
                        .thenComparingInt(Candidate::x)
                        .thenComparingInt(Candidate::z));
    }

    /**
     * The fragment for {@code target} in {@code dimension}, handed out by the vault at {@code vaultPos} (a packed
     * block position); empty when the data would fall outside the contract (an invalid world id, a target past the
     * world border).
     */
    public static Optional<Fragment> build(String dimension, Candidate target, long vaultPos) {
        if (dimension == null || dimension.length() > MAX_DIMENSION || !DIMENSION.matcher(dimension).matches()
                || target == null || !FAMILY.matcher(target.family()).matches()) {
            return Optional.empty();
        }
        if (Math.abs((long) target.x()) > MAX_BLOCK || Math.abs((long) target.z()) > MAX_BLOCK) return Optional.empty();
        int chunkX = Math.floorDiv(target.x(), 16);
        int chunkZ = Math.floorDiv(target.z(), 16);
        int originX = origin(chunkX);
        int originZ = origin(chunkZ);
        if (chunkX - originX < 0 || chunkX - originX >= SIDE || chunkZ - originZ < 0 || chunkZ - originZ >= SIDE) {
            return Optional.empty();
        }
        String set = setId(dimension, target);
        Chart chart = new Chart(dimension, originX, originZ, new Mark(target.x(), target.z(), LABEL_KEY));
        return Optional.of(new Fragment(set, index(vaultPos, set), COUNT, chart));
    }

    /** The square's origin chunk: the target in the middle, pulled in at the world's edge to stay in range. */
    static int origin(int chunk) {
        return Math.max(-MAX_CHUNK, Math.min(MAX_CHUNK - (SIDE - 1), chunk - SIDE / 2));
    }

    /**
     * {@code neroruins:<family>_<id>}: {@code id} is twelve hex digits from the target's world, structure and chunk,
     * the family cut short if needed to keep the whole id within {@link #MAX_SET} characters.
     */
    static String setId(String dimension, Candidate target) {
        long hash = mix(dimension.hashCode() * 0x9E3779B97F4A7C15L
                ^ target.structure().hashCode() * 0xC2B2AE3D27D4EB4FL
                ^ ((long) Math.floorDiv(target.x(), 16) << 32)
                ^ (Math.floorDiv(target.z(), 16) & 0xFFFFFFFFL));
        String id = String.format(Locale.ROOT, "%012x", hash & 0xFFFF_FFFF_FFFFL);
        int room = MAX_SET - SET_PREFIX.length() - 1 - ID_HEX;
        String family = target.family().length() > room ? target.family().substring(0, room) : target.family();
        return SET_PREFIX + family + "_" + id;
    }

    /** The piece a vault gives for a set: 1..{@link #COUNT}, from the vault's position and the set id only. */
    static int index(long vaultPos, String set) {
        return 1 + (int) Math.floorMod(mix(vaultPos ^ (set.hashCode() * 0xD6E8FEB86659FD93L)), (long) COUNT);
    }

    private static long distanceSq(Candidate candidate, int x, int z) {
        long dx = (long) candidate.x() - x;
        long dz = (long) candidate.z() - z;
        return dx * dx + dz * dz;
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
