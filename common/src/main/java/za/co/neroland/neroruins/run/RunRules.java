package za.co.neroland.neroruins.run;

/** The numbers of a run: how strong its guardians are, how long things take and what comes out. */
public final class RunRules {
    public static final int TICKS_PER_MINUTE = 1_200;
    /** Time to open the last cache and leave once the Warden is down. */
    public static final int CLOSING_TICKS = 10 * TICKS_PER_MINUTE;
    /** How long a beaten site waits once everyone has left. */
    public static final int EMPTY_AFTER_WIN_TICKS = 600;
    /** The timed room's cache, from the first step into the room. */
    public static final int TIMED_CACHE_TICKS = 75 * 20;
    /** Chance that the Warden leaves a key to a harder site. */
    public static final double KEY_CHANCE = 0.6;
    /** Minutes left at which everyone inside is told. */
    private static final int[] WARNINGS = {10, 5, 1};

    private RunRules() { }

    /** The Sentinel tier (1 to 3) that guards a site of this tier (1 to 5). */
    public static int guardianTier(int tier) {
        return Math.min(3, (tier + 1) / 2);
    }

    /** Sentinels one spawner sends out. */
    public static int guardians(int tier, boolean more) {
        int guardians = 2 + (tier + 1) / 2;
        return more ? guardians * 3 / 2 : guardians;
    }

    public static double healthScale(int tier) {
        return 1.0 + 0.2 * (tier - 1);
    }

    public static double damageScale(int tier) {
        return 1.0 + 0.15 * (tier - 1);
    }

    /** Whether the site has to close now. */
    public static boolean over(int openTicks, int limitMinutes, int closing, int emptyTicks, int emptyMinutes, boolean won) {
        if (openTicks >= limitMinutes * TICKS_PER_MINUTE || closing == 0) return true;
        return emptyTicks >= (won ? EMPTY_AFTER_WIN_TICKS : emptyMinutes * TICKS_PER_MINUTE);
    }

    /** Ticks until the site closes on whoever is inside. */
    public static int ticksLeft(int openTicks, int limitMinutes, int closing) {
        int left = Math.max(0, limitMinutes * TICKS_PER_MINUTE - openTicks);
        return closing < 0 ? left : Math.min(left, closing);
    }

    /** Minutes left when this is the tick to say so, else 0. */
    public static int warning(int ticksLeft) {
        for (int minutes : WARNINGS) if (ticksLeft == minutes * TICKS_PER_MINUTE) return minutes;
        return 0;
    }

    /** The tier of the key a beaten site can leave. */
    public static int nextTier(int tier) {
        return Math.min(SitePlan.MAX_TIER, tier + 1);
    }
}
