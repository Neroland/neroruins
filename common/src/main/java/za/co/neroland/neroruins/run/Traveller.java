package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.CompoundTag;
import za.co.neroland.neroruins.data.CodecChecks;

/**
 * What a sealed site keeps about one player: where to put them back, what they left behind and still have to get, and
 * their best tier. The way back is written before the player is moved in and is only cleared once they are out.
 */
public final class Traveller {
    /** Not in a site. */
    static final int NO_RUN = -1;

    /** Where the player stood in front of the gate. */
    public record Anchor(String dimension, double x, double y, double z, float yaw, float pitch) {
        private static final Codec<Anchor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("dimension").forGetter(Anchor::dimension),
                Codec.DOUBLE.fieldOf("x").forGetter(Anchor::x),
                Codec.DOUBLE.fieldOf("y").forGetter(Anchor::y),
                Codec.DOUBLE.fieldOf("z").forGetter(Anchor::z),
                Codec.FLOAT.fieldOf("yaw").forGetter(Anchor::yaw),
                Codec.FLOAT.fieldOf("pitch").forGetter(Anchor::pitch)).apply(instance, Anchor::new));
    }

    static final Codec<Traveller> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SiteRun.PLAYER.fieldOf("player").forGetter(row -> row.player),
            Anchor.CODEC.listOf().fieldOf("anchor").forGetter(row -> row.anchor == null ? List.of() : List.of(row.anchor)),
            CodecChecks.optionalField(Codec.INT, "run", NO_RUN).forGetter(row -> row.run),
            CodecChecks.optionalField(Codec.BOOL, "died", false).forGetter(row -> row.died),
            CodecChecks.optionalField(Codec.INT, "best_tier", 0).forGetter(row -> row.bestTier),
            CodecChecks.optionalField(Codec.INT, "clears", 0).forGetter(row -> row.clears),
            Codec.LONG.fieldOf("last_run").forGetter(row -> row.lastRun),
            CodecChecks.optionalField(CompoundTag.CODEC.listOf(), "held", List.of()).forGetter(row -> row.held)
    ).apply(instance, Traveller::restore));

    final UUID player;
    /** Null while the player is not in a site. */
    Anchor anchor;
    int run = NO_RUN;
    /** Died in a site and has not been brought back to the gate yet. */
    boolean died;
    int bestTier;
    int clears;
    /** Wall-clock time of the last run, for retention. */
    long lastRun;
    /** Encoded item stacks that were left in a site that has closed. */
    final List<CompoundTag> held = new ArrayList<>();

    Traveller(UUID player) {
        this.player = player;
    }

    private static Traveller restore(UUID player, List<Anchor> anchor, int run, boolean died, int bestTier, int clears,
            long lastRun, List<CompoundTag> held) {
        Traveller row = new Traveller(player);
        row.anchor = anchor.isEmpty() ? null : anchor.get(0);
        row.run = run;
        row.died = died;
        row.bestTier = Math.max(0, Math.min(SitePlan.MAX_TIER, bestTier));
        row.clears = Math.max(0, clears);
        row.lastRun = lastRun;
        row.held.addAll(held);
        return row;
    }

    public int bestTier() {
        return bestTier;
    }

    public int clears() {
        return clears;
    }

    public int run() {
        return run;
    }

    public int heldStacks() {
        return held.size();
    }
}
