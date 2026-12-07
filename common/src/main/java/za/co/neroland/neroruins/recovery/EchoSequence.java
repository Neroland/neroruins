package za.co.neroland.neroruins.recovery;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Deterministic, loader-independent route and timeline for the Sample Vault recording. */
final class EchoSequence {
    static final int RECORDING_TICKS = 600;
    static final int STATION_TICKS = 160;
    static final int AT_VENT_TICKS = 540;
    static final int MAX_STEPS = 7;
    static final int MIN_STEPS = 3;
    static final int EXTRACTION_TICKS = 40;

    private EchoSequence() { }

    record Tile(int x, int z) {
        Tile plus(Tile delta) { return new Tile(x + delta.x, z + delta.z); }
    }

    private static final Tile ORIGIN = new Tile(0, 0);
    private static final List<Tile> DIRECTIONS = List.of(
            new Tile(0, -1), new Tile(1, 0), new Tile(0, 1), new Tile(-1, 0));

    /** Pick a shortest walkable route to a far tile; never read more than MAX_STEPS away. */
    static List<Tile> route(Predicate<Tile> walkable) {
        var queue = new ArrayDeque<Tile>();
        Map<Tile, Tile> parent = new HashMap<>();
        parent.put(ORIGIN, ORIGIN);
        queue.add(ORIGIN);
        Tile furthest = ORIGIN;
        while (!queue.isEmpty()) {
            Tile tile = queue.remove();
            furthest = tile;
            if (length(parent, tile) == MAX_STEPS) break;
            for (Tile direction : DIRECTIONS) {
                Tile next = tile.plus(direction);
                if (parent.containsKey(next) || !walkable.test(next)) continue;
                parent.put(next, tile);
                queue.add(next);
            }
        }
        if (length(parent, furthest) < MIN_STEPS) return List.of();
        var result = new ArrayList<Tile>();
        for (Tile cursor = furthest; !cursor.equals(ORIGIN); cursor = parent.get(cursor)) result.add(cursor);
        Collections.reverse(result);
        return List.copyOf(result);
    }

    private static int length(Map<Tile, Tile> parent, Tile end) {
        int count = 0;
        for (Tile cursor = end; !cursor.equals(ORIGIN); cursor = parent.get(cursor)) count++;
        return count;
    }

    /** The recording starts beside the panel and walks the route in real time. */
    static double recordingStep(int ticks, int waypoints) {
        double progress = (ticks - STATION_TICKS) / (double) (AT_VENT_TICKS - STATION_TICKS);
        return Math.max(0, Math.min(waypoints - 1.0, progress * (waypoints - 1)));
    }

    static int nextExtraction(int previous, boolean crouchingAtSample, int elapsed) {
        return crouchingAtSample ? Math.min(EXTRACTION_TICKS, previous + elapsed) : 0;
    }
}
