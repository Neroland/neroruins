package za.co.neroland.neroruins.compat.nerospace;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import za.co.neroland.nerospace.api.NerospaceOxygen;
import za.co.neroland.nerospace.api.NerospacePlanets;

/**
 * The only class that imports Nerospace, and only its public {@code za.co.neroland.nerospace.api} (2.13.0+).
 * Reached solely through {@link za.co.neroland.neroruins.compat.NerospaceCompat}, which first checks that
 * Nerospace is loaded, so this class is never loaded without it. No reflection.
 */
public final class NerospaceBridge {
    private NerospaceBridge() { }

    public static boolean airless(ServerLevel level) {
        return NerospacePlanets.byDimension(level.dimension())
                .map(planet -> NerospacePlanets.traits(planet).airless())
                .orElse(false);
    }

    public static double gravity(ServerLevel level) {
        return NerospacePlanets.byDimension(level.dimension())
                .map(planet -> NerospacePlanets.traits(planet).defaultGravity())
                .orElse(1.0);
    }

    public static boolean contribute(ServerLevel level, Identifier source, BlockPos center, int radius, int strength,
            long durationTicks) {
        int r = Math.max(1, Math.min(NerospaceOxygen.MAX_RADIUS, radius));
        int s = Math.max(1, Math.min(NerospaceOxygen.MAX_STRENGTH, strength));
        long d = Math.max(1L, Math.min(NerospaceOxygen.MAX_DURATION_TICKS, durationTicks));
        return NerospaceOxygen.contribute(level, source, center, r, s, d);
    }

    public static void remove(ServerLevel level, Identifier source) {
        NerospaceOxygen.remove(level, source);
    }
}
