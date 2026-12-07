package za.co.neroland.neroruins.recovery;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EchoSequenceTest {
    @Test
    void routeFollowsTheReachableFloorAroundACorner() {
        var first = new EchoSequence.Tile(1, 0);
        var second = new EchoSequence.Tile(1, 1);
        var third = new EchoSequence.Tile(2, 1);
        var walkable = Set.of(first, second, third, new EchoSequence.Tile(0, -4));

        assertEquals(List.of(first, second, third), EchoSequence.route(walkable::contains));
    }

    @Test
    void doesNotStartInAnEnclosedOrTwoStepRoom() {
        assertTrue(EchoSequence.route(tile -> false).isEmpty());
        assertTrue(EchoSequence.route(tile -> tile.z() == 0 && tile.x() > 0 && tile.x() <= 2).isEmpty());
    }

    @Test
    void evenAnOpenRoomOnlyReadsTilesWithinSevenSteps() {
        var route = EchoSequence.route(tile -> {
            assertTrue(Math.abs(tile.x()) + Math.abs(tile.z()) <= EchoSequence.MAX_STEPS);
            return true;
        });

        assertEquals(EchoSequence.MAX_STEPS, route.size());
        for (int i = 1; i < route.size(); i++) {
            assertEquals(1, Math.abs(route.get(i).x() - route.get(i - 1).x())
                    + Math.abs(route.get(i).z() - route.get(i - 1).z()));
        }
    }

    @Test
    void replayStartsAtTheConsoleAndPausesAtTheSampleBeforeSignalCuts() {
        int waypoints = 6;
        assertEquals(0, EchoSequence.recordingStep(0, waypoints));
        assertEquals(0, EchoSequence.recordingStep(EchoSequence.STATION_TICKS, waypoints));
        assertTrue(EchoSequence.recordingStep(300, waypoints) > 0);
        assertEquals(5, EchoSequence.recordingStep(EchoSequence.AT_VENT_TICKS, waypoints));
        assertEquals(5, EchoSequence.recordingStep(EchoSequence.RECORDING_TICKS, waypoints));
    }

    @Test
    void crouchMustBeContinuousAndTheExtractionMeterIsCapped() {
        assertEquals(8, EchoSequence.nextExtraction(0, true, 8));
        assertEquals(0, EchoSequence.nextExtraction(8, false, 8));
        assertEquals(40, EchoSequence.nextExtraction(39, true, 8));
    }
}
