package za.co.neroland.neroruins.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.neroruins.data.ExpeditionRecord;

/**
 * The pure rules of the {@code neroruins:rooms} layer: what a room is, which rooms are drawn, their ids and their
 * order. A room is one structure piece of a ruin complex, kept as its block bounding box (corners inclusive); the box's
 * {@code minY..maxY} becomes the area's height band, so a map can show the ruin floor by floor.
 *
 * <p>Nothing here names a player. A room id is built from the hub's block position (the same position the
 * {@code neroruins:ruins} marker already uses) and the piece's index in its structure.
 */
public final class RoomPlans {

    /** Per-query cap of the rooms layer (Core's hard cap is 512; NeroMaps looks at the 256 nearest rooms). */
    public static final int LAYER_CAP = 256;
    /** Most rooms drawn for one ruin. */
    public static final int MAX_ROOMS_PER_RUIN = 128;
    /** How far from its hub a ruin's rooms may reach, for the cheap "near the query" check before any lookup. */
    public static final int RUIN_REACH_BLOCKS = 256;
    /** Smallest horizontal side and height of a piece that is drawn as a room. */
    public static final int MIN_SIDE = 2;

    /** One room: a piece's index in its structure and its bounding box, corners inclusive. */
    public record Room(int index, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public Room {
            if (index < 0) throw new IllegalArgumentException("Negative room index");
            int lowX = Math.min(minX, maxX);
            int highX = Math.max(minX, maxX);
            int lowY = Math.min(minY, maxY);
            int highY = Math.max(minY, maxY);
            int lowZ = Math.min(minZ, maxZ);
            int highZ = Math.max(minZ, maxZ);
            minX = lowX;
            maxX = highX;
            minY = lowY;
            maxY = highY;
            minZ = lowZ;
            maxZ = highZ;
        }
    }

    private RoomPlans() {
    }

    /**
     * Whether a piece is worth drawing: at least {@link #MIN_SIDE} blocks across on both horizontal axes and tall,
     * and no wider than a map area may be. Jigsaw filler (single-block features, empty elements) is left out.
     */
    public static boolean keep(Room room) {
        long spanX = (long) room.maxX() - room.minX() + 1;
        long spanZ = (long) room.maxZ() - room.minZ() + 1;
        long spanY = (long) room.maxY() - room.minY() + 1;
        return spanX >= MIN_SIDE && spanZ >= MIN_SIDE && spanY >= MIN_SIDE
                && spanX <= MapBounds.MAX_SPAN
                && spanZ <= MapBounds.MAX_SPAN;
    }

    /** The area id: stable between refreshes, free of identity, within Core's 64-character id pattern. */
    public static String id(ExpeditionRecord.Hub hub, Room room) {
        return "room/" + hub.x() + "_" + hub.y() + "_" + hub.z() + "/" + room.index();
    }

    /** Squared horizontal distance from a point to the nearest point of the room (0 inside it). */
    public static long distanceSq(Room room, int x, int z) {
        long dx = x < room.minX() ? (long) room.minX() - x : x > room.maxX() ? (long) x - room.maxX() : 0;
        long dz = z < room.minZ() ? (long) room.minZ() - z : z > room.maxZ() ? (long) z - room.maxZ() : 0;
        return dx * dx + dz * dz;
    }

    /** The drawable rooms of one ruin, at most {@link #MAX_ROOMS_PER_RUIN}, nearest to the point first. */
    public static List<Room> drawable(List<Room> rooms, int x, int z) {
        List<Room> kept = new ArrayList<>();
        for (Room room : rooms) {
            if (room != null && keep(room)) kept.add(room);
        }
        kept.sort(Comparator.<Room>comparingLong(room -> distanceSq(room, x, z)).thenComparingInt(Room::index));
        return kept.size() <= MAX_ROOMS_PER_RUIN ? kept : List.copyOf(kept.subList(0, MAX_ROOMS_PER_RUIN));
    }
}
