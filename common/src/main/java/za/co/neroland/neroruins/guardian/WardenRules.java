package za.co.neroland.neroruins.guardian;

/**
 * The Warden Sentinel's numbers and decisions: phases, scaling, which attack comes next and how long each
 * takes. Kept free of Minecraft types so the rules are unit-tested directly.
 */
public final class WardenRules {
    public static final double BASE_HEALTH = 200.0;
    public static final double BASE_DAMAGE = 9.0;
    public static final double BASE_ARMOR = 8.0;
    public static final double BASE_SPEED = 0.26;
    public static final double KNOCKBACK_RESISTANCE = 0.9;
    public static final double FOLLOW_RANGE = 40.0;
    public static final int EXPERIENCE = 50;

    /** Attack ids, synced to the client; {@link #ATTACKS} is one past the last. */
    public static final int NONE = 0;
    public static final int SWEEP = 1;
    public static final int VOLLEY = 2;
    public static final int SLAM = 3;
    public static final int SUMMON = 4;
    public static final int STRIKE = 5;
    public static final int ATTACKS = 6;

    public static final int MAX_TIER = 5;
    public static final int MAX_PLAYERS = 8;

    /** Horizontal reach of the sweep, centre to centre, and the slice in front it covers (cosine of the half angle). */
    public static final double SWEEP_REACH = 3.6;
    public static final double SWEEP_ARC_COS = 0.35;
    public static final double VOLLEY_RANGE = 28.0;
    public static final int VOLLEY_SHOTS = 3;
    /** Ticks between volley shots: just past vanilla's ten-tick damage cooldown, so every shot can land. */
    public static final int VOLLEY_SPACING = 11;
    public static final double SLAM_RADIUS = 5.0;
    public static final double SLAM_LIFT = 0.7;
    public static final int MAX_SUMMONS = 4;
    public static final double STRIKE_RADIUS = 1.5;
    /** Ticks a marked floor spot glows before the arc comes down. */
    public static final int STRIKE_DELAY = 30;

    /** Damage of each attack as a share of the attack-damage attribute. */
    public static final float VOLLEY_SHARE = 0.5F;
    public static final float SLAM_SHARE = 1.2F;
    public static final float STRIKE_SHARE = 1.0F;

    public static final int STAGGER_TICKS = 30;
    /** Ticks without a fighting player in the arena before the fight resets. */
    public static final int RESET_TICKS = 100;
    /** Players this far past the arena's edge still count as fighting. */
    public static final int ARENA_MARGIN = 4;
    public static final int DEFAULT_RADIUS = 16;
    public static final double BAR_RANGE = 40.0;

    private WardenRules() { }

    /** The phase (1 to 3) for this share of health left: 2 at two thirds, 3 at one third. */
    public static int phaseFor(double healthFraction) {
        if (healthFraction <= 1.0 / 3.0) return 3;
        return healthFraction <= 2.0 / 3.0 ? 2 : 1;
    }

    /** One step at a time and never back, so a huge hit still shows every phase change. */
    public static int nextPhase(int current, double healthFraction) {
        return phaseFor(healthFraction) > current ? current + 1 : current;
    }

    public static int clampTier(int tier) { return Math.max(1, Math.min(MAX_TIER, tier)); }

    public static int clampPlayers(int players) { return Math.max(1, Math.min(MAX_PLAYERS, players)); }

    public static double health(int tier, int players, double multiplier) {
        return BASE_HEALTH * (1.0 + 0.2 * (clampTier(tier) - 1)) * (1.0 + 0.25 * (clampPlayers(players) - 1)) * multiplier;
    }

    public static double damage(int tier) { return BASE_DAMAGE * (1.0 + 0.15 * (clampTier(tier) - 1)); }

    /** The Sentinel mark (1 to 3) summoned at a tier: 1-2 MK1, 3-4 MK2, 5 MK3. */
    public static int summonMark(int tier) { return (clampTier(tier) + 1) / 2; }

    /** Sentinels to call in: two, one more per extra player, never more than {@link #MAX_SUMMONS} alive. */
    public static int summonCount(int players, int alive) {
        return Math.max(0, Math.min(MAX_SUMMONS - alive, 1 + Math.max(1, players)));
    }

    /** Ticks from the start of an attack until it lands (the wind-up a player can read). */
    public static int windUp(int attack) {
        return switch (attack) {
            case SWEEP, STRIKE -> 10;
            case VOLLEY, SUMMON -> 20;
            case SLAM -> 25;
            default -> 0;
        };
    }

    /** Whole length of an attack in ticks, recovery included. */
    public static int duration(int attack) {
        return switch (attack) {
            case SWEEP -> 18;
            case VOLLEY -> windUp(VOLLEY) + (VOLLEY_SHOTS - 1) * VOLLEY_SPACING + 8;
            case SLAM -> 37;
            case SUMMON -> 30;
            case STRIKE -> 22;
            default -> 0;
        };
    }

    /** Whether a volley shot leaves the cannon on this tick of the attack. */
    public static boolean volleyFires(int tick) {
        int since = tick - windUp(VOLLEY);
        return since >= 0 && since % VOLLEY_SPACING == 0 && since / VOLLEY_SPACING < VOLLEY_SHOTS;
    }

    /** Ticks before the same attack may be chosen again, counted from its end. Shorter in phase 3. */
    public static int cooldown(int attack, int phase) {
        int ticks = switch (attack) {
            case SWEEP -> 16;
            case VOLLEY -> 100;
            case SLAM -> 140;
            case SUMMON -> 400;
            case STRIKE -> 120;
            default -> 0;
        };
        return phase >= 3 ? ticks * 7 / 10 : ticks;
    }

    /** Pause between any two attacks. Never zero: the synced state has to pass through {@link #NONE}. */
    public static int breather(int phase) { return phase >= 3 ? 8 : 14; }

    /** Walking speed factor. */
    public static double speed(int phase) { return phase >= 3 ? 1.35 : 1.0; }

    /**
     * How likely an attack is right now; zero means not possible.
     *
     * @param distance   horizontal distance to the target
     * @param sight      whether the target can be seen
     * @param summonRoom how many more Sentinels may be alive
     */
    public static int weight(int attack, int phase, double distance, boolean sight, int summonRoom) {
        return switch (attack) {
            case SWEEP -> distance <= SWEEP_REACH ? 6 : 0;
            case VOLLEY -> !sight || distance > VOLLEY_RANGE ? 0 : distance >= GuardianRules.SHOT_MIN_RANGE ? 5 : 1;
            case SLAM -> phase >= 2 && distance <= SLAM_RADIUS ? 4 : 0;
            case SUMMON -> phase >= 2 && summonRoom > 0 ? 3 : 0;
            case STRIKE -> phase >= 3 ? 4 : 0;
            default -> 0;
        };
    }

    /**
     * Picks the next attack by weight among those off cooldown, or {@link #NONE}.
     *
     * @param cooldowns ticks left per attack id
     * @param roll      any non-negative random number
     */
    public static int choose(int phase, double distance, boolean sight, int summonRoom, int[] cooldowns, int roll) {
        int total = 0;
        for (int attack = SWEEP; attack < ATTACKS; attack++) {
            if (cooldowns[attack] <= 0) total += weight(attack, phase, distance, sight, summonRoom);
        }
        if (total == 0) return NONE;
        int left = roll % total;
        for (int attack = SWEEP; attack < ATTACKS; attack++) {
            if (cooldowns[attack] > 0) continue;
            left -= weight(attack, phase, distance, sight, summonRoom);
            if (left < 0) return attack;
        }
        return NONE;
    }

    /** Only damage a player stands behind counts; the void and {@code /kill} always do. */
    public static boolean acceptsDamage(boolean fromPlayer, boolean bypassesInvulnerability, boolean staggered) {
        return bypassesInvulnerability || fromPlayer && !staggered;
    }
}
