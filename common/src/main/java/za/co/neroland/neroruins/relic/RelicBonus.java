package za.co.neroland.neroruins.relic;

import java.util.Optional;

/**
 * One bonus a rolled relic can carry. Pure: the ids are saved on items, so never rename one. Amounts are kept in
 * hundredths so a level's amount is exact; they are small on purpose, a relic never replaces proper gear.
 */
public enum RelicBonus {
    SPEED("speed", 3, true),
    ARMOR("armor", 100, false),
    TOUGHNESS("toughness", 50, false),
    HEALTH("health", 200, false),
    DAMAGE("damage", 50, false),
    ATTACK_SPEED("attack_speed", 4, true),
    LUCK("luck", 50, false),
    KNOCKBACK("knockback", 5, false);

    public static final int MAX_LEVEL = 3;

    private final String id;
    private final int hundredthsPerLevel;
    private final boolean share;

    RelicBonus(String id, int hundredthsPerLevel, boolean share) {
        this.id = id;
        this.hundredthsPerLevel = hundredthsPerLevel;
        this.share = share;
    }

    public String id() { return id; }

    /** Lang key of the bonus name. */
    public String nameKey() { return "relic.neroruins.bonus." + id; }

    /** True when the amount is a share of the player's base value, false when it is added to it. */
    public boolean multipliesBase() { return share; }

    /** The attribute amount at {@code level} (1 to {@link #MAX_LEVEL}). */
    public double amount(int level) { return hundredths(level) / 100.0; }

    /** The amount as players read it: "+6%" or "+1.5". Knockback resistance is a share of 1, so it is a percentage. */
    public String amountText(int level) {
        int hundredths = hundredths(level);
        if (share || this == KNOCKBACK) return "+" + hundredths + "%";
        int whole = hundredths / 100;
        int tenths = hundredths % 100 / 10;
        return tenths == 0 ? "+" + whole : "+" + whole + "." + tenths;
    }

    private int hundredths(int level) {
        if (level < 1 || level > MAX_LEVEL) throw new IllegalArgumentException("relic bonus level " + level);
        return hundredthsPerLevel * level;
    }

    public static Optional<RelicBonus> byId(String id) {
        for (RelicBonus bonus : values()) if (bonus.id.equals(id)) return Optional.of(bonus);
        return Optional.empty();
    }
}
