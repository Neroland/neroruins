package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One sealed site while it exists: where its gate stands, how far it has been built or taken down, which rooms are
 * open and who is in the party. The layout itself is not saved, because the key's seed and tier decide it.
 */
public final class SiteRun {
    /** Takes a member's place in the list once their data is erased, so the others keep their numbers. */
    static final UUID NOBODY = new UUID(0L, 0L);

    public enum Phase { BUILDING, ACTIVE, CLEARING }

    /** The core of the gate that was opened. */
    public record Gate(String dimension, int x, int y, int z) {
        static final Codec<Gate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("dimension").forGetter(Gate::dimension),
                Codec.INT.fieldOf("x").forGetter(Gate::x),
                Codec.INT.fieldOf("y").forGetter(Gate::y),
                Codec.INT.fieldOf("z").forGetter(Gate::z)).apply(instance, Gate::new));
    }

    private record Progress(int step, int ticks, int emptyTicks, int closing, int timer, int awake, int open, boolean won) {
        private static final Codec<Progress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("step").forGetter(Progress::step),
                Codec.INT.fieldOf("ticks").forGetter(Progress::ticks),
                Codec.INT.fieldOf("empty_ticks").forGetter(Progress::emptyTicks),
                Codec.INT.fieldOf("closing").forGetter(Progress::closing),
                Codec.INT.fieldOf("timer").forGetter(Progress::timer),
                Codec.INT.fieldOf("awake").forGetter(Progress::awake),
                Codec.INT.fieldOf("open").forGetter(Progress::open),
                Codec.BOOL.fieldOf("won").forGetter(Progress::won)).apply(instance, Progress::new));
    }

    private static final Codec<Phase> PHASE = Codec.STRING.comapFlatMap(name -> {
        for (Phase phase : Phase.values()) if (phase.name().equals(name)) return DataResult.success(phase);
        return DataResult.error(() -> "Unknown run phase");
    }, Phase::name);

    static final Codec<UUID> PLAYER = Codec.STRING.comapFlatMap(text -> {
        try {
            return DataResult.success(UUID.fromString(text));
        } catch (IllegalArgumentException invalid) {
            return DataResult.error(() -> "Invalid player id");
        }
    }, UUID::toString);

    static final Codec<SiteRun> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("id").forGetter(run -> run.id),
            Codec.INT.fieldOf("plot").forGetter(run -> run.plot),
            Codec.INT.fieldOf("tier").forGetter(run -> run.tier),
            Codec.LONG.fieldOf("seed").forGetter(run -> run.seed),
            Gate.CODEC.fieldOf("gate").forGetter(run -> run.gate),
            PHASE.fieldOf("phase").forGetter(run -> run.phase),
            Progress.CODEC.fieldOf("progress").forGetter(SiteRun::progress),
            PLAYER.listOf().fieldOf("members").forGetter(run -> run.members)
    ).apply(instance, SiteRun::restore));

    public final int id;
    public final int plot;
    public final int tier;
    public final long seed;
    public final Gate gate;
    /** In the order they came in; the first opened the gate. */
    final List<UUID> members = new ArrayList<>();
    Phase phase = Phase.BUILDING;
    /** The next step of building or clearing. */
    int step;
    /** Ticks the site has been open. */
    int ticks;
    /** Ticks in a row with nobody inside. */
    int emptyTicks;
    /** Ticks left once the Warden is down; -1 before that. */
    int closing = -1;
    /** Ticks left on the timed room's cache; -1 before anyone walked in, 0 once it is gone. */
    int timer = -1;
    /** Rooms somebody has walked into, one bit each. */
    int awake;
    /** Rooms whose doors onwards are open, one bit each. */
    int open;
    /** Whether the Warden was beaten. */
    boolean won;
    private SitePlan plan;

    SiteRun(int id, int plot, int tier, long seed, Gate gate) {
        this.id = id;
        this.plot = plot;
        this.tier = Math.max(SitePlan.MIN_TIER, Math.min(SitePlan.MAX_TIER, tier));
        this.seed = seed;
        this.gate = gate;
    }

    private static SiteRun restore(int id, int plot, int tier, long seed, Gate gate, Phase phase, Progress progress,
            List<UUID> members) {
        SiteRun run = new SiteRun(id, plot, tier, seed, gate);
        run.phase = phase;
        run.step = Math.max(0, progress.step);
        run.ticks = progress.ticks;
        run.emptyTicks = progress.emptyTicks;
        run.closing = progress.closing;
        run.timer = progress.timer;
        run.awake = progress.awake;
        run.open = progress.open;
        run.won = progress.won;
        run.members.addAll(members);
        return run;
    }

    private Progress progress() {
        return new Progress(step, ticks, emptyTicks, closing, timer, awake, open, won);
    }

    public SitePlan plan() {
        if (plan == null) plan = SitePlan.create(seed, tier);
        return plan;
    }

    public Phase phase() {
        return phase;
    }

    public boolean isBuilding() {
        return phase == Phase.BUILDING;
    }

    public boolean isOpen() {
        return phase == Phase.ACTIVE;
    }

    /** Ticks left once the Warden is down, or -1. */
    public int closing() {
        return closing;
    }

    public boolean won() {
        return won;
    }

    public int openTicks() {
        return ticks;
    }

    public boolean isMember(UUID player) {
        return members.contains(player);
    }

    /** The party's size, erased members included, since their place was used. */
    public int partySize() {
        return members.size();
    }

    static boolean has(int bits, int room) {
        return (bits & 1 << room) != 0;
    }

    /** Rooms on the way to the Warden that are open, for a progress count without any place. */
    public int roomsOpened() {
        return Integer.bitCount(open);
    }
}
