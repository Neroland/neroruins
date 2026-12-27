package za.co.neroland.neroruins.run;

import java.util.List;

/** SplitMix64, so one key opens the same site on every Minecraft line and every Java version. */
final class SiteRandom {
    private long state;

    SiteRandom(long seed) {
        state = seed;
    }

    long nextLong() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    int nextInt(int bound) {
        return (int) Math.floorMod(nextLong(), (long) bound);
    }

    <T> void shuffle(List<T> values) {
        for (int i = values.size() - 1; i > 0; i--) {
            int other = nextInt(i + 1);
            T swap = values.get(i);
            values.set(i, values.get(other));
            values.set(other, swap);
        }
    }
}
