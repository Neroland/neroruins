package za.co.neroland.neroruins.run;

import java.util.function.BiPredicate;

/**
 * The shape of a Precursor Gate, in the plane it stands in: {@code u} runs along the gate, {@code y} up, both from the
 * core. A ring of five by five with the core in the middle of the bottom edge and an opening of three by three.
 */
public final class GateRing {
    public static final int HALF_WIDTH = 2;
    public static final int HEIGHT = 4;
    /** Frames beside the core. */
    public static final int FRAMES = 15;

    private GateRing() { }

    public static boolean isRing(int u, int y) {
        return Math.abs(u) <= HALF_WIDTH && y >= 0 && y <= HEIGHT && !isOpening(u, y) && !(u == 0 && y == 0);
    }

    public static boolean isOpening(int u, int y) {
        return Math.abs(u) < HALF_WIDTH && y > 0 && y < HEIGHT;
    }

    /** How many frames are missing, or blocks are in the way of the opening. */
    public static int faults(BiPredicate<Integer, Integer> frame, BiPredicate<Integer, Integer> clear) {
        int faults = 0;
        for (int u = -HALF_WIDTH; u <= HALF_WIDTH; u++) {
            for (int y = 0; y <= HEIGHT; y++) {
                if (isRing(u, y) && !frame.test(u, y) || isOpening(u, y) && !clear.test(u, y)) faults++;
            }
        }
        return faults;
    }
}
