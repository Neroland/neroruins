package za.co.neroland.neroruins.trail;

import java.util.Optional;

/**
 * The seven stops of the Precursor Trail, in trail order. Each names the world (a Nerospace dimension), the
 * headline ruin whose vault holds that world's Starlog, and that vault's loot table. Pure data: no Minecraft
 * types, so the trail rules test on a plain JVM.
 */
public enum TrailWorld {
    LUNA("luna", "neroruins:halcyon_ark_luna", "neroruins:chests/halcyon_ark_vault"),
    MARS("mars", "neroruins:rover_wreck", "neroruins:chests/rover_wreck"),
    CINDARA("cindara", "neroruins:crash_site_meridian", "neroruins:chests/crash_site_keystone"),
    NYXARA("nyxara", "neroruins:lattice_temple", "neroruins:chests/lattice_temple_sanctum"),
    EUROPA("europa", "neroruins:colony_field_citadel", "neroruins:chests/colony_field_reliquary"),
    TITAN("titan", "neroruins:survey_lab_complex", "neroruins:chests/survey_lab_vault"),
    PLUTO("pluto", "neroruins:origin_vault", "neroruins:chests/origin_vault");

    private final String id;
    private final String site;
    private final String vaultTable;

    TrailWorld(String id, String site, String vaultTable) {
        this.id = id;
        this.site = site;
        this.vaultTable = vaultTable;
    }

    /** The short world id, e.g. {@code luna}; also the Starlog's data value and the gate's last path part. */
    public String id() { return id; }

    /** The Nerospace dimension id, e.g. {@code nerospace:luna}. */
    public String dimension() { return "nerospace:" + id; }

    /** The headline ruin (structure id) whose vault holds this world's Starlog. */
    public String site() { return site; }

    /** The loot table of the vault that holds the Starlog. */
    public String vaultTable() { return vaultTable; }

    /** The record gate path opened when this world's Starlog is decoded: {@code trail/<id>}. */
    public String gatePath() { return "trail/" + id; }

    /** The next stop, or empty after Pluto. */
    public Optional<TrailWorld> next() {
        int index = ordinal() + 1;
        return index < values().length ? Optional.of(values()[index]) : Optional.empty();
    }

    /** The previous stop, or empty for Luna. */
    public Optional<TrailWorld> previous() {
        return ordinal() == 0 ? Optional.empty() : Optional.of(values()[ordinal() - 1]);
    }

    public static Optional<TrailWorld> byId(String id) {
        if (id == null) return Optional.empty();
        for (TrailWorld world : values()) {
            if (world.id.equals(id)) return Optional.of(world);
        }
        return Optional.empty();
    }

    public static Optional<TrailWorld> byDimension(String dimension) {
        if (dimension == null) return Optional.empty();
        for (TrailWorld world : values()) {
            if (world.dimension().equals(dimension)) return Optional.of(world);
        }
        return Optional.empty();
    }
}
