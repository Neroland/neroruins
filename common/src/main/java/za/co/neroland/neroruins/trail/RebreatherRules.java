package za.co.neroland.neroruins.trail;

/**
 * The Precursor Rebreather's lifecycle: a tiny, short-lived oxygen source on the holder, refreshed every second
 * while they hold it and are alive, and withdrawn the moment they stop (put away, died, left, changed world).
 * Every source also expires on its own within {@link #DURATION_TICKS}, so nothing outlives a crash. Pure Java.
 */
public final class RebreatherRules {
    public static final int REFRESH_TICKS = 20;
    public static final long DURATION_TICKS = 60;
    /** Strength 7 on Nerospace's 0-15 scale: breathable (6) at the holder, not a field for a whole base. */
    public static final int STRENGTH = 7;

    /** What to do with a holder's source this refresh. */
    public record Plan(boolean removeOld, boolean refresh) {
        public static final Plan NONE = new Plan(false, false);
    }

    private RebreatherRules() { }

    /**
     * @param holding      holding a Rebreather in either hand
     * @param alive        alive and not a spectator
     * @param active       a source is currently registered for this holder
     * @param sameWorld    the registered source is in the holder's current world
     */
    public static Plan plan(boolean holding, boolean alive, boolean active, boolean sameWorld) {
        boolean keep = holding && alive;
        if (!keep) return active ? new Plan(true, false) : Plan.NONE;
        return new Plan(active && !sameWorld, true);
    }

    /** The source radius, clamped to 1 to 3 blocks (the holder's own head room, never a base). */
    public static int radius(int configured) {
        return Math.max(1, Math.min(3, configured));
    }
}
