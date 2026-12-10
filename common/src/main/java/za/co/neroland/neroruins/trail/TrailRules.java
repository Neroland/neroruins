package za.co.neroland.neroruins.trail;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * The Precursor Trail's pure rules: which vault holds a Starlog, which world a set of shards assembles into, which
 * Precursor relic a trail vault may add, and the deterministic relic roll. Plain Java, tested without a game.
 */
public final class TrailRules {
    /** Starlog Shards needed for one Starlog. */
    public static final int SHARDS_PER_STARLOG = 4;
    public static final String REBREATHER = "precursor_rebreather";
    public static final String GRAVITY_ANCHOR = "gravity_anchor";
    public static final String ORIGIN_LODESTAR = "origin_lodestar";

    private TrailRules() { }

    /**
     * The trail stop whose Starlog this vault holds: the vault must be in that world, belong to that world's
     * headline ruin and roll that ruin's Starlog table. Anything else (another world, a gallery copy with no
     * structure, a different vault of the same ruin) is not a trail vault.
     */
    public static Optional<TrailWorld> siteAt(String dimension, String structure, String table) {
        return TrailWorld.byDimension(dimension)
                .filter(world -> world.site().equals(structure) && world.vaultTable().equals(table));
    }

    /** Whether this vault is the finale: the Precursor Origin Vault on Pluto. */
    public static boolean finale(String dimension, String structure, String table) {
        return siteAt(dimension, structure, table).filter(world -> world == TrailWorld.PLUTO).isPresent();
    }

    /** Whether a stack of shards is enough to assemble one Starlog. */
    public static boolean canAssemble(int shards) {
        return shards >= SHARDS_PER_STARLOG;
    }

    /**
     * The world four shards assemble into: the earliest stop, in trail order, whose Starlog the player has not yet
     * decoded. Empty once every Starlog is decoded.
     */
    public static Optional<TrailWorld> earliestUndecoded(Predicate<TrailWorld> decoded) {
        for (TrailWorld world : TrailWorld.values()) {
            if (!decoded.test(world)) return Optional.of(world);
        }
        return Optional.empty();
    }

    /** Whether every Starlog has been decoded. */
    public static boolean allDecoded(Predicate<TrailWorld> decoded) {
        return earliestUndecoded(decoded).isEmpty();
    }

    /**
     * The Precursor relic a trail vault may add: the Rebreather on the airless stops, the Gravity Anchor on the
     * rest, and the Origin Lodestar (always) in the finale.
     */
    public static String relicFor(TrailWorld world) {
        return switch (world) {
            case LUNA, EUROPA, TITAN -> REBREATHER;
            case MARS, CINDARA, NYXARA -> GRAVITY_ANCHOR;
            case PLUTO -> ORIGIN_LODESTAR;
        };
    }

    /** Whether the finale always holds its relic (it does) and the other stops roll for theirs. */
    public static boolean relicAlways(TrailWorld world) {
        return world == TrailWorld.PLUTO;
    }

    /**
     * A deterministic roll in {@code [0, 1)} from a vault's loot seed, so a reserved roll and its retry agree.
     * Mixed with a constant so it does not correlate with the loot table's own draw.
     */
    public static double roll(long seed) {
        long z = seed + 0x6A09E667F3BCC909L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) * 0x1.0p-53;
    }

    /** Whether a non-finale trail vault adds its Precursor relic for this seed. */
    public static boolean relicDrops(TrailWorld world, double chance, long seed) {
        if (relicAlways(world)) return true;
        return chance > 0.0 && roll(seed) < chance;
    }
}
