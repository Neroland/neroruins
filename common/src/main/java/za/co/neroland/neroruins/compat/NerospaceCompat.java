package za.co.neroland.neroruins.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.compat.nerospace.NerospaceBridge;
import za.co.neroland.neroruins.platform.Services;

/**
 * The one door to Nerospace. Nerospace is optional: {@link #init()} asks once, during common init, whether it is
 * loaded, and only then does anything here touch {@link NerospaceBridge} (the only class that imports
 * {@code za.co.neroland.nerospace.api}). Without Nerospace every call is a safe no-op: no oxygen source is
 * registered, no world is airless and gravity is normal, so the Precursor Trail still works, degraded.
 *
 * <p>A {@link LinkageError} (a Nerospace too old to have the 2.13.0 API) switches the bridge off for the rest of
 * the session. Nothing here is player-keyed: oxygen source ids name a block or an entity id, never a player.
 */
public final class NerospaceCompat {
    public static final String MOD_ID = "nerospace";

    private static volatile boolean available;

    private NerospaceCompat() { }

    /** Resolves Nerospace's presence once. Called from {@code NeroRuinsCommon.init()}. */
    public static void init() {
        available = Services.PLATFORM.isModLoaded(MOD_ID);
        if (available) {
            NeroRuinsCommon.LOGGER.info("[NeroRuins] Nerospace present: Precursor Trail oxygen sources enabled");
        }
    }

    /** Whether Nerospace is loaded and its API answered so far. */
    public static boolean available() {
        return available;
    }

    /** Whether Nerospace says this dimension is an airless world. False without Nerospace. */
    public static boolean airless(ServerLevel level) {
        if (!available || level == null) return false;
        try {
            return NerospaceBridge.airless(level);
        } catch (RuntimeException | LinkageError failure) {
            disable(failure);
            return false;
        }
    }

    /** Nerospace's surface gravity factor for this dimension (1.0 = Earth). 1.0 without Nerospace. */
    public static double gravity(ServerLevel level) {
        if (!available || level == null) return 1.0;
        try {
            return NerospaceBridge.gravity(level);
        } catch (RuntimeException | LinkageError failure) {
            disable(failure);
            return 1.0;
        }
    }

    /**
     * Registers or refreshes a bounded, expiring oxygen source. Returns false without Nerospace, when the centre's
     * chunk is not loaded, or when the value did not change.
     */
    public static boolean contribute(ServerLevel level, Identifier source, BlockPos center, int radius, int strength,
            long durationTicks) {
        if (!available || level == null) return false;
        try {
            return NerospaceBridge.contribute(level, source, center, radius, strength, durationTicks);
        } catch (RuntimeException | LinkageError failure) {
            disable(failure);
            return false;
        }
    }

    /** Withdraws an oxygen source at once. Safe to call when none is registered or Nerospace is absent. */
    public static void remove(ServerLevel level, Identifier source) {
        if (!available || level == null) return;
        try {
            NerospaceBridge.remove(level, source);
        } catch (RuntimeException | LinkageError failure) {
            disable(failure);
        }
    }

    private static void disable(Throwable failure) {
        available = false;
        NeroRuinsCommon.LOGGER.warn("[NeroRuins] Nerospace API unavailable ({}); Precursor Trail oxygen is off",
                failure.getClass().getSimpleName());
    }
}
