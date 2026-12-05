package za.co.neroland.neroruins.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.neroruins.data.ExpeditionRecord;

class RoomPlansTest {

    @Test
    void cornersAreNormalised() {
        RoomPlans.Room room = new RoomPlans.Room(3, 10, 70, 10, 0, 60, 0);
        assertEquals(0, room.minX());
        assertEquals(60, room.minY());
        assertEquals(10, room.maxZ());
    }

    @Test
    void fillerPiecesAreLeftOut() {
        assertFalse(RoomPlans.keep(new RoomPlans.Room(0, 0, 0, 0, 0, 5, 5)), "one block wide");
        assertFalse(RoomPlans.keep(new RoomPlans.Room(0, 0, 0, 0, 5, 0, 5)), "one block tall");
        assertTrue(RoomPlans.keep(new RoomPlans.Room(0, 0, 0, 0, 1, 1, 1)));
    }

    @Test
    void idsFitCoresPatternEvenAtTheWorldEdge() {
        String id = RoomPlans.id(new ExpeditionRecord.Hub(-30_000_000, -2048, -30_000_000),
                new RoomPlans.Room(RoomPlans.MAX_ROOMS_PER_RUIN, 0, 0, 0, 1, 1, 1));
        assertTrue(id.matches(MapMarker.ID_PATTERN), id);
    }

    @Test
    void distanceIsToTheNearestEdge() {
        RoomPlans.Room room = new RoomPlans.Room(0, 0, 0, 0, 10, 10, 10);
        assertEquals(0, RoomPlans.distanceSq(room, 5, 5));
        assertEquals(25, RoomPlans.distanceSq(room, 15, 5));
        assertEquals(2, RoomPlans.distanceSq(room, -1, 11));
    }

    @Test
    void drawableIsNearestFirstAndCapped() {
        List<RoomPlans.Room> rooms = new ArrayList<>();
        for (int i = 0; i < RoomPlans.MAX_ROOMS_PER_RUIN + 20; i++) {
            int x = i * 4;
            rooms.add(new RoomPlans.Room(i, x, 0, 0, x + 2, 4, 2));
        }
        rooms.add(new RoomPlans.Room(999, 0, 0, 0, 0, 0, 0));
        List<RoomPlans.Room> drawable = RoomPlans.drawable(rooms, 1000, 0);
        assertEquals(RoomPlans.MAX_ROOMS_PER_RUIN, drawable.size());
        assertEquals(RoomPlans.MAX_ROOMS_PER_RUIN + 19, drawable.get(0).index(), "the room nearest the point first");
        assertTrue(drawable.stream().noneMatch(room -> room.index() == 999));
    }
}
