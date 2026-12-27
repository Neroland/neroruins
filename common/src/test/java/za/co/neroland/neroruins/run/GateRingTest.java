package za.co.neroland.neroruins.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class GateRingTest {
    @Test
    void theRingIsFifteenFramesAroundNineCellsOfAir() {
        int frames = 0;
        int opening = 0;
        for (int u = -4; u <= 4; u++) {
            for (int y = -2; y <= 6; y++) {
                if (GateRing.isRing(u, y)) frames++;
                if (GateRing.isOpening(u, y)) opening++;
                assertFalse(GateRing.isRing(u, y) && GateRing.isOpening(u, y));
            }
        }
        assertEquals(GateRing.FRAMES, frames);
        assertEquals(9, opening);
        assertFalse(GateRing.isRing(0, 0), "the core stands there");
    }

    @Test
    void everyMissingFrameAndEveryBlockInTheWayCounts() {
        assertEquals(0, GateRing.faults((u, y) -> true, (u, y) -> true));
        assertEquals(2, GateRing.faults((u, y) -> u != 2 || y != 2, (u, y) -> u != 0 || y != 1));
        assertEquals(GateRing.FRAMES, GateRing.faults((u, y) -> false, (u, y) -> true));
    }
}
