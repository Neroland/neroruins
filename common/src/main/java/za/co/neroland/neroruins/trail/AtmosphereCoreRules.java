package za.co.neroland.neroruins.trail;

/**
 * The Atmosphere Core's state machine. A core is {@link State#DORMANT} until either its ruin's puzzle is solved
 * (the sealed vault beside it opens, {@link State#PRIMED}, for good) or it holds enough energy for the next
 * refresh ({@link State#POWERED}, which spends that energy). A breathing core refreshes a bounded, expiring oxygen
 * source around the ruin; a dormant one withdraws it. Pure Java.
 */
public final class AtmosphereCoreRules {
    /** Ticks between refreshes. */
    public static final int REFRESH_TICKS = 40;
    /** How long one refresh keeps the air, so a stopped core's air runs out on its own within seconds. */
    public static final long SOURCE_DURATION_TICKS = 100;
    /** Oxygen strength on Nerospace's 0-15 scale; 8 is comfortably above its breathable threshold of 6. */
    public static final int STRENGTH = 8;
    /** Energy buffer size and the most it takes per insert. */
    public static final int CAPACITY = 20_000;
    public static final int MAX_INSERT = 1_000;

    public enum State { DORMANT, PRIMED, POWERED }

    private AtmosphereCoreRules() { }

    /** The core's state for the coming refresh. */
    public static State state(boolean primed, long stored, long costPerRefresh) {
        if (primed) return State.PRIMED;
        return costPerRefresh > 0 && stored >= costPerRefresh ? State.POWERED : State.DORMANT;
    }

    /** Whether a core in this state makes air. */
    public static boolean breathing(State state) {
        return state != State.DORMANT;
    }

    /** Energy one refresh spends: only a powered (not primed) core pays. */
    public static long cost(State state, long costPerRefresh) {
        return state == State.POWERED ? costPerRefresh : 0;
    }

    /** Energy for one refresh at {@code perTick} energy per tick. */
    public static long costPerRefresh(int perTick) {
        return (long) Math.max(1, perTick) * REFRESH_TICKS;
    }

    /** Whether the core should hold an oxygen source: breathing, Nerospace present and the world airless. */
    public static boolean contributes(State state, boolean nerospace, boolean airless) {
        return breathing(state) && nerospace && airless;
    }

    /** The oxygen radius, clamped to Nerospace's bounds (1 to 64 blocks). */
    public static int radius(int configured) {
        return Math.max(1, Math.min(64, configured));
    }
}
