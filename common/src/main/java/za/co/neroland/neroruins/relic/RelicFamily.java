package za.co.neroland.neroruins.relic;

/** The three rolled relics and the bonuses each one favours. Pure; {@link #id} is the item's registry path. */
public enum RelicFamily {
    LATTICE_SIGIL("lattice_sigil", RelicBonus.SPEED, RelicBonus.LUCK),
    RESONANT_IDOL("resonant_idol", RelicBonus.HEALTH, RelicBonus.ARMOR, RelicBonus.TOUGHNESS, RelicBonus.KNOCKBACK),
    WARDENS_SPLINTER("wardens_splinter", RelicBonus.DAMAGE, RelicBonus.ATTACK_SPEED);

    private static final int FAVOURED = 12;
    private static final int OTHER = 2;

    private final String id;
    private final java.util.Set<RelicBonus> favoured;

    RelicFamily(String id, RelicBonus... favoured) {
        this.id = id;
        this.favoured = java.util.Set.of(favoured);
    }

    public String id() { return id; }

    public boolean favours(RelicBonus bonus) { return favoured.contains(bonus); }

    /** Relative chance of {@code bonus} on this family; never zero, so every family can roll every bonus. */
    public int weight(RelicBonus bonus) {
        // Shared out over the favoured bonuses, so a family with many of them is no more set in its ways.
        return favours(bonus) ? Math.max(OTHER * 2, FAVOURED * 2 / favoured.size()) : OTHER;
    }
}
