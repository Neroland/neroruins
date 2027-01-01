package za.co.neroland.neroruins.progression;

import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.deed.Deeds;

import za.co.neroland.neroruins.NeroRuinsCommon;

/**
 * What NeroRuins tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 * Galleries and demo exhibits report nothing.
 */
public final class RuinDeeds {

    /** Beat the Warden of a sealed site; timed from the opening of the site. */
    public static final Identifier SITE_CLEARED = id("site_cleared");
    /** The same for a site of {@link #DEEP_TIER} or higher, reported besides {@link #SITE_CLEARED}. */
    public static final Identifier DEEP_SITE_CLEARED = id("deep_site_cleared");
    /** Took the contents of a puzzle vault. */
    public static final Identifier VAULT_CLAIMED = id("vault_claimed");
    /** Solved the puzzle of a lock. */
    public static final Identifier PUZZLE_SOLVED = id("puzzle_solved");
    /** Entered a ruin that was not in the player's Expedition Record yet. */
    public static final Identifier RUIN_DISCOVERED = id("ruin_discovered");

    public static final List<Identifier> ALL =
            List.of(SITE_CLEARED, DEEP_SITE_CLEARED, VAULT_CLAIMED, PUZZLE_SOLVED, RUIN_DISCOVERED);

    static final int DEEP_TIER = 3;

    private RuinDeeds() {
    }

    /** {@code player} was inside when the Warden fell, {@code ticks} after the site opened. */
    public static void siteCleared(ServerPlayer player, int tier, int ticks) {
        Deeds.reportTimed(player, SITE_CLEARED, ticks);
        if (tier >= DEEP_TIER) Deeds.reportTimed(player, DEEP_SITE_CLEARED, ticks);
    }

    public static void vaultClaimed(ServerPlayer player) {
        Deeds.report(player, VAULT_CLAIMED);
    }

    public static void puzzleSolved(ServerPlayer player) {
        Deeds.report(player, PUZZLE_SOLVED);
    }

    public static void ruinDiscovered(ServerPlayer player) {
        Deeds.report(player, RUIN_DISCOVERED);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, path);
    }
}
