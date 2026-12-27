package za.co.neroland.neroruins.run;

import java.util.Locale;

/** The rooms a sealed site is assembled from. Each has a template {@code neroruins:sealed_site_<name>}. */
public enum RoomKind {
    /** Holds the gate back; its door is open from the start. */
    ENTRY(Role.ENTRY),
    /** Opens when its Sentinels are beaten. */
    GUARD_A(Role.GUARD), GUARD_B(Role.GUARD), GUARD_C(Role.GUARD),
    /** Opens when its puzzle is solved. */
    GLYPH(Role.LOCK), CONDUIT(Role.LOCK), RESONANCE(Role.LOCK), BALLAST(Role.LOCK), KEYCARD(Role.LOCK),
    /** Off the way to the Warden, with a cache of its own. */
    RELIC(Role.SIDE), TREASURE(Role.SIDE), TIMED(Role.SIDE),
    /** Two cells by two, with the Warden Sentinel, the last cache and the way out. */
    BOSS(Role.BOSS);

    public enum Role { ENTRY, GUARD, LOCK, SIDE, BOSS }

    private final Role role;

    RoomKind(Role role) {
        this.role = role;
    }

    public Role role() {
        return role;
    }

    /** How many grid cells the room covers each way. */
    public int cells() {
        return this == BOSS ? 2 : 1;
    }

    /** The two rooms with a gate keep their heading: the way back is always in the same place. */
    public boolean turns() {
        return role != Role.ENTRY && role != Role.BOSS;
    }

    public String template() {
        return "sealed_site_" + name().toLowerCase(Locale.ROOT);
    }
}
