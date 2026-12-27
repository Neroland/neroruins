package za.co.neroland.neroruins.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SitePlanTest {
    private static final int SEEDS = 2_000;

    @Test
    void everySeedAndTierGivesASoundSite() {
        for (int tier = SitePlan.MIN_TIER; tier <= SitePlan.MAX_TIER; tier++) {
            for (long seed = 0; seed < SEEDS; seed++) check(SitePlan.create(seed * 7_919L, tier), tier);
        }
    }

    @Test
    void theFallbackIsSoundToo() {
        for (int tier = SitePlan.MIN_TIER; tier <= SitePlan.MAX_TIER; tier++) {
            for (long seed = 0; seed < 100; seed++) check(SitePlan.straight(seed, tier), tier);
        }
    }

    @Test
    void oneKeyAlwaysOpensTheSameSite() {
        assertEquals(SitePlan.create(42L, 3), SitePlan.create(42L, 3));
        assertNotEquals(SitePlan.create(42L, 3), SitePlan.create(43L, 3));
        Set<SitePlan> different = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) different.add(SitePlan.create(seed, 1));
        assertTrue(different.size() > 190, "only " + different.size() + " different sites in 200");
    }

    @Test
    void tiersOutOfRangeAreHeldToTheRange() {
        assertEquals(SitePlan.create(5L, SitePlan.MAX_TIER), SitePlan.create(5L, 99));
        assertEquals(SitePlan.create(5L, SitePlan.MIN_TIER), SitePlan.create(5L, -3));
    }

    private static void check(SitePlan plan, int tier) {
        assertEquals(tier, plan.tier());
        assertEquals(tier >= Twist.TWO_FROM_TIER ? 2 : 1, plan.twists().size());
        assertEquals(RoomKind.ENTRY, plan.rooms().get(0).kind());
        int side = 0;
        int locks = 0;
        Set<RoomKind> lockKinds = new HashSet<>();
        Set<Long> cells = new HashSet<>();
        for (SitePlan.Room room : plan.rooms()) {
            if (room.kind().role() == RoomKind.Role.SIDE) side++;
            if (room.kind().role() == RoomKind.Role.LOCK) {
                locks++;
                lockKinds.add(room.kind());
            }
            if (!room.kind().turns()) assertEquals(0, room.turns());
            for (int x = 0; x < room.kind().cells(); x++) {
                for (int z = 0; z < room.kind().cells(); z++) {
                    int cellX = room.cellX() + x;
                    int cellZ = room.cellZ() + z;
                    assertTrue(cellX >= 0 && cellZ >= 0 && cellX < SitePlan.GRID && cellZ < SitePlan.GRID);
                    assertTrue(cells.add(cellX * 100L + cellZ), "two rooms in one place");
                }
            }
        }
        assertEquals(locks, lockKinds.size(), "a puzzle twice");
        assertEquals(SitePlan.sideRooms(tier), side);
        assertEquals(1 + SitePlan.roomsOnTheWay(tier) + 1 + side, plan.rooms().size());
        assertEquals(plan.twists().contains(Twist.TIMED_VAULT),
                plan.rooms().stream().anyMatch(room -> room.kind() == RoomKind.TIMED));

        // Every room but the entry has exactly one doorway in, from a room that was reached before it.
        assertEquals(plan.rooms().size() - 1, plan.doors().size());
        Set<Integer> reached = new HashSet<>(Set.of(0));
        for (SitePlan.Door door : plan.doors()) {
            assertTrue(reached.contains(door.from()));
            assertTrue(reached.add(door.to()));
            SitePlan.Room from = plan.rooms().get(door.from());
            SitePlan.Room to = plan.rooms().get(door.to());
            assertFalse(from.kind().role() == RoomKind.Role.SIDE || from.kind() == RoomKind.BOSS);
            for (SitePlan.Room room : new SitePlan.Room[] {from, to}) onWall(room, door);
        }
        assertEquals(plan.rooms().size(), reached.size());
        assertNotNull(plan.rooms().get(plan.bossIndex()));
    }

    /** The doorway's middle lies in the room's wall, at the middle of one 16-block section. */
    private static void onWall(SitePlan.Room room, SitePlan.Door door) {
        int across = door.alongX() ? door.z() - room.minZ() : door.x() - room.minX();
        int along = door.alongX() ? door.x() - room.minX() : door.z() - room.minZ();
        assertTrue(across == 0 || across == room.width() - 1, room + " " + door);
        assertTrue(along > 0 && along < room.width() && along % SitePlan.PITCH == SitePlan.PITCH / 2, room + " " + door);
    }
}
