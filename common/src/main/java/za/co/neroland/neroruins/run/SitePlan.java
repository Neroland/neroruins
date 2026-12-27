package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The layout of one sealed site: which rooms stand where and which doorways join them. Pure and decided by the key's
 * seed and tier alone. Room 0 is the entry and the last room of the way through is the Warden's.
 *
 * <p>Rooms stand on a grid of {@link #PITCH}-block cells and share their walls. A site never has the same
 * puzzle twice and never asks for something from behind a closed door: every doorway is opened from the room nearer the entry.</p>
 */
public record SitePlan(int tier, List<Room> rooms, List<Door> doors, Set<Twist> twists) {
    public static final int MIN_TIER = 1;
    public static final int MAX_TIER = 5;
    /** Blocks from one cell to the next; a room is one block wider, because neighbours share a wall. */
    public static final int PITCH = 16;
    /** Cells each way in one plot. */
    public static final int GRID = 12;
    private static final int ATTEMPTS = 64;

    /**
     * @param cellX  west-most cell
     * @param cellZ  north-most cell
     * @param turns  clockwise quarter turns of the template
     */
    public record Room(RoomKind kind, int cellX, int cellZ, int turns) {
        public int minX() {
            return cellX * PITCH;
        }

        public int minZ() {
            return cellZ * PITCH;
        }

        /** Blocks each way, walls included. */
        public int width() {
            return kind.cells() * PITCH + 1;
        }

        boolean covers(int x, int z) {
            return x >= cellX && x < cellX + kind.cells() && z >= cellZ && z < cellZ + kind.cells();
        }
    }

    /**
     * A doorway, three wide, in the wall two rooms share.
     *
     * @param from      room that opens it, the one nearer the entry
     * @param x         middle of the doorway, in blocks from the plot's corner
     * @param alongX    whether the wall runs along x, so the doorway is walked through north or south
     */
    public record Door(int from, int to, int x, int z, boolean alongX) { }

    public SitePlan {
        rooms = List.copyOf(rooms);
        doors = List.copyOf(doors);
        twists = Set.copyOf(twists);
    }

    public int bossIndex() {
        for (int i = 0; i < rooms.size(); i++) if (rooms.get(i).kind() == RoomKind.BOSS) return i;
        throw new IllegalStateException("A site without a boss room");
    }

    public List<Door> doorsFrom(int room) {
        return doors.stream().filter(door -> door.from() == room).toList();
    }

    /** Rooms between the entry and the Warden. */
    public static int roomsOnTheWay(int tier) {
        return 3 + tier;
    }

    public static int sideRooms(int tier) {
        return tier >= 4 ? 3 : tier >= 2 ? 2 : 1;
    }

    public static SitePlan create(long seed, int tier) {
        int level = Math.max(MIN_TIER, Math.min(MAX_TIER, tier));
        SiteRandom random = new SiteRandom(seed ^ (level * 0x5851F42D4C957F2DL));
        Set<Twist> twists = Twist.pick(random, level);
        List<RoomKind> way = way(random, level);
        List<RoomKind> side = side(random, level, twists.contains(Twist.TIMED_VAULT));
        for (int i = 0; i < ATTEMPTS; i++) {
            SitePlan plan = wander(random, level, way, side, twists);
            if (plan != null) return plan;
        }
        return straight(random, level, way, side, twists);
    }

    /** Guard rooms and puzzles in turn, no puzzle twice, guard rooms only again once all three were used. */
    private static List<RoomKind> way(SiteRandom random, int tier) {
        List<RoomKind> guards = kinds(RoomKind.Role.GUARD);
        List<RoomKind> locks = kinds(RoomKind.Role.LOCK);
        random.shuffle(guards);
        random.shuffle(locks);
        List<RoomKind> way = new ArrayList<>();
        boolean guard = random.nextInt(2) == 0;
        int guardsUsed = 0;
        for (int i = 0; i < roomsOnTheWay(tier); i++) {
            way.add(guard ? guards.get(guardsUsed++ % guards.size()) : locks.remove(0));
            guard = !guard;
        }
        return way;
    }

    /** The side rooms; the timed one only when the twist asks for it, else a high tier gets a second treasure room. */
    private static List<RoomKind> side(SiteRandom random, int tier, boolean timed) {
        List<RoomKind> side = new ArrayList<>();
        if (timed) side.add(RoomKind.TIMED);
        List<RoomKind> others = new ArrayList<>(List.of(RoomKind.RELIC, RoomKind.TREASURE));
        random.shuffle(others);
        while (side.size() < sideRooms(tier) && !others.isEmpty()) side.add(others.remove(0));
        while (side.size() < sideRooms(tier)) side.add(RoomKind.TREASURE);
        return side;
    }

    private static List<RoomKind> kinds(RoomKind.Role role) {
        List<RoomKind> kinds = new ArrayList<>();
        for (RoomKind kind : RoomKind.values()) if (kind.role() == role) kinds.add(kind);
        return kinds;
    }

    /** A walk that never crosses itself, or null when this one ran into a corner. */
    private static SitePlan wander(SiteRandom random, int tier, List<RoomKind> way, List<RoomKind> side,
            Set<Twist> twists) {
        Builder site = new Builder(random);
        site.add(RoomKind.ENTRY, 3 + random.nextInt(GRID - 6), 3 + random.nextInt(GRID - 6));
        for (RoomKind kind : way) if (!site.grow(site.rooms.size() - 1, kind)) return null;
        int last = site.rooms.size() - 1;
        if (!site.grow(last, RoomKind.BOSS)) return null;
        for (RoomKind kind : side) {
            List<Integer> parents = new ArrayList<>();
            for (int i = 1; i <= last; i++) parents.add(i);
            random.shuffle(parents);
            boolean placed = false;
            for (int parent : parents) {
                if (site.grow(parent, kind)) {
                    placed = true;
                    break;
                }
            }
            if (!placed) return null;
        }
        return site.build(tier, twists);
    }

    /** The layout that always fits: everything in one row, the side rooms next to it. */
    static SitePlan straight(SiteRandom random, int tier, List<RoomKind> way, List<RoomKind> side, Set<Twist> twists) {
        Builder site = new Builder(random);
        site.add(RoomKind.ENTRY, 0, 0);
        int x = 1;
        for (RoomKind kind : way) site.join(site.rooms.size() - 1, kind, x++, 0);
        site.join(site.rooms.size() - 1, RoomKind.BOSS, x, 0);
        for (int i = 0; i < side.size(); i++) site.join(i + 1, side.get(i), i + 1, 1);
        return site.build(tier, twists);
    }

    static SitePlan straight(long seed, int tier) {
        SiteRandom random = new SiteRandom(seed);
        Set<Twist> twists = Twist.pick(random, tier);
        return straight(random, tier, way(random, tier), side(random, tier, twists.contains(Twist.TIMED_VAULT)), twists);
    }

    private static final class Builder {
        private final SiteRandom random;
        private final List<Room> rooms = new ArrayList<>();
        private final List<Door> doors = new ArrayList<>();

        private Builder(SiteRandom random) {
            this.random = random;
        }

        private void add(RoomKind kind, int x, int z) {
            rooms.add(new Room(kind, x, z, kind.turns() ? random.nextInt(4) : 0));
        }

        private boolean free(RoomKind kind, int x, int z) {
            if (x < 0 || z < 0 || x + kind.cells() > GRID || z + kind.cells() > GRID) return false;
            for (Room room : rooms) {
                for (int dx = 0; dx < kind.cells(); dx++) {
                    for (int dz = 0; dz < kind.cells(); dz++) if (room.covers(x + dx, z + dz)) return false;
                }
            }
            return true;
        }

        /** Puts a room beside a parent of one cell, in the first free place of a shuffled list. */
        private boolean grow(int parent, RoomKind kind) {
            Room at = rooms.get(parent);
            int size = kind.cells();
            List<int[]> places = new ArrayList<>();
            for (int slide = 0; slide < size; slide++) {
                places.add(new int[] {at.cellX() + 1, at.cellZ() - slide});
                places.add(new int[] {at.cellX() - size, at.cellZ() - slide});
                places.add(new int[] {at.cellX() - slide, at.cellZ() + 1});
                places.add(new int[] {at.cellX() - slide, at.cellZ() - size});
            }
            random.shuffle(places);
            for (int[] place : places) {
                if (free(kind, place[0], place[1])) {
                    join(parent, kind, place[0], place[1]);
                    return true;
                }
            }
            return false;
        }

        private void join(int parent, RoomKind kind, int x, int z) {
            Room from = rooms.get(parent);
            add(kind, x, z);
            int middleX = from.minX() + PITCH / 2;
            int middleZ = from.minZ() + PITCH / 2;
            boolean alongX = x <= from.cellX() && from.cellX() < x + kind.cells();
            int doorX = alongX ? middleX : x > from.cellX() ? from.minX() + PITCH : from.minX();
            int doorZ = alongX ? z > from.cellZ() ? from.minZ() + PITCH : from.minZ() : middleZ;
            doors.add(new Door(parent, rooms.size() - 1, doorX, doorZ, alongX));
        }

        private SitePlan build(int tier, Set<Twist> twists) {
            return new SitePlan(tier, rooms, doors, twists);
        }
    }
}
