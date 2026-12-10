package za.co.neroland.neroruins.trail;

/** The pure ordering of trail-chart candidates: a started site beats a projected one, then nearest wins. */
public final class TrailChartRules {
    /** Added to a projected (not yet generated) site's rank so any started site wins. */
    static final long PROJECTED_PENALTY = 1L << 60;

    private TrailChartRules() { }

    /** Lower is better. Squared horizontal distance, offset for a site that has not generated yet. */
    public static long rank(boolean started, long dx, long dz) {
        long distance = Math.min(dx * dx + dz * dz, PROJECTED_PENALTY - 1);
        return started ? distance : PROJECTED_PENALTY + distance;
    }
}
