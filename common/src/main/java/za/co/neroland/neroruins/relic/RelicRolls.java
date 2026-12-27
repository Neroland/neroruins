package za.co.neroland.neroruins.relic;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * What a rolled relic carries: its tier (1 to 5) and one to three different bonuses, each at level 1 to 3. Pure and
 * deterministic: the same seed always gives the same rolls.
 *
 * <p>Saved as {@code <tier>/<bonus>:<level>[,<bonus>:<level>...]}, for example {@code 3/speed:2,luck:1}. Reading is
 * strict: anything that is not exactly what {@link #format} writes is refused, never repaired.
 */
public record RelicRolls(int tier, List<Roll> rolls) {
    public static final int MIN_TIER = 1;
    public static final int MAX_TIER = 5;
    public static final int MAX_ROLLS = 3;
    /** Longest accepted text; a real one is far shorter. */
    private static final int MAX_LENGTH = 64;

    // By tier: how many bonuses, and their level range.
    private static final int[] MIN_COUNT = {1, 1, 2, 2, 3};
    private static final int[] MAX_COUNT = {1, 2, 2, 3, 3};
    private static final int[] MIN_LEVEL = {1, 1, 1, 1, 2};
    private static final int[] MAX_LEVEL = {1, 2, 2, 3, 3};

    /** One bonus at one level. */
    public record Roll(RelicBonus bonus, int level) {
        public Roll {
            if (bonus == null || level < 1 || level > RelicBonus.MAX_LEVEL) {
                throw new IllegalArgumentException("bad relic roll");
            }
        }

        public double amount() { return bonus.amount(level); }
        public String amountText() { return bonus.amountText(level); }
    }

    public RelicRolls {
        if (tier < MIN_TIER || tier > MAX_TIER) throw new IllegalArgumentException("relic tier " + tier);
        rolls = List.copyOf(rolls);
        if (rolls.isEmpty() || rolls.size() > MAX_ROLLS) throw new IllegalArgumentException("relic roll count");
        Set<RelicBonus> seen = EnumSet.noneOf(RelicBonus.class);
        for (Roll roll : rolls) if (!seen.add(roll.bonus())) throw new IllegalArgumentException("repeated relic bonus");
    }

    /** The saved form. */
    public String format() {
        StringBuilder text = new StringBuilder().append(tier).append('/');
        for (int i = 0; i < rolls.size(); i++) {
            if (i > 0) text.append(',');
            text.append(rolls.get(i).bonus().id()).append(':').append(rolls.get(i).level());
        }
        return text.toString();
    }

    /** Reads {@link #format}'s text, or empty for anything else. */
    public static Optional<RelicRolls> parse(String text) {
        if (text == null || text.length() < 3 || text.length() > MAX_LENGTH || text.charAt(1) != '/') return Optional.empty();
        int tier = text.charAt(0) - '0';
        if (tier < MIN_TIER || tier > MAX_TIER) return Optional.empty();
        String[] parts = text.substring(2).split(",", -1);
        if (parts.length > MAX_ROLLS) return Optional.empty();
        List<Roll> rolls = new ArrayList<>(parts.length);
        Set<RelicBonus> seen = EnumSet.noneOf(RelicBonus.class);
        for (String part : parts) {
            int colon = part.length() - 2;
            if (colon < 1 || part.charAt(colon) != ':') return Optional.empty();
            Optional<RelicBonus> bonus = RelicBonus.byId(part.substring(0, colon));
            int level = part.charAt(colon + 1) - '0';
            if (bonus.isEmpty() || level < 1 || level > RelicBonus.MAX_LEVEL || !seen.add(bonus.get())) return Optional.empty();
            rolls.add(new Roll(bonus.get(), level));
        }
        return Optional.of(new RelicRolls(tier, rolls));
    }

    /** A fresh roll with every bonus equally likely. */
    public static RelicRolls roll(long seed, int tier) { return roll(seed, tier, null); }

    /** A fresh roll that favours {@code family}'s bonuses; the number and levels rise with {@code tier} (clamped). */
    public static RelicRolls roll(long seed, int tier, RelicFamily family) {
        int t = clampTier(tier);
        Random random = random(seed);
        int count = between(random, MIN_COUNT[t - 1], MAX_COUNT[t - 1]);
        List<Roll> rolls = new ArrayList<>(count);
        for (int i = 0; i < count; i++) rolls.add(pick(random, t, family, rolls, null));
        return new RelicRolls(t, rolls);
    }

    /**
     * Rerolls the bonus at {@code index} by the rules of the relic's own tier. The new bonus always differs from the
     * old one (another bonus, or the same one at another level) and never repeats one the relic already has; the
     * other bonuses and the tier stay as they are.
     */
    public static RelicRolls reroll(RelicRolls rolls, int index, long seed, RelicFamily family) {
        if (index < 0 || index >= rolls.rolls().size()) throw new IndexOutOfBoundsException(index);
        List<Roll> next = new ArrayList<>(rolls.rolls());
        Roll old = next.remove(index);
        next.add(index, pick(random(seed), rolls.tier(), family, next, old));
        return new RelicRolls(rolls.tier(), next);
    }

    public static int clampTier(int tier) { return Math.max(MIN_TIER, Math.min(MAX_TIER, tier)); }

    /** Any (bonus, level) the tier allows, except a bonus in {@code taken} and exactly {@code not}. */
    private static Roll pick(Random random, int tier, RelicFamily family, List<Roll> taken, Roll not) {
        List<Roll> options = new ArrayList<>();
        int total = 0;
        for (RelicBonus bonus : RelicBonus.values()) {
            if (taken.stream().anyMatch(roll -> roll.bonus() == bonus)) continue;
            for (int level = MIN_LEVEL[tier - 1]; level <= MAX_LEVEL[tier - 1]; level++) {
                Roll option = new Roll(bonus, level);
                if (option.equals(not)) continue;
                options.add(option);
                total += weight(family, bonus);
            }
        }
        int at = random.nextInt(total);
        for (Roll option : options) {
            at -= weight(family, option.bonus());
            if (at < 0) return option;
        }
        throw new IllegalStateException("no relic roll"); // unreachable: the weights add up to total
    }

    private static int weight(RelicFamily family, RelicBonus bonus) { return family == null ? 1 : family.weight(bonus); }

    private static int between(Random random, int min, int max) { return min + random.nextInt(max - min + 1); }

    /** Mixes the seed first: neighbouring seeds would otherwise start java.util.Random almost alike. */
    static Random random(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return new Random(z ^ (z >>> 31));
    }
}
