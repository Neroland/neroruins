package za.co.neroland.neroruins.trail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

class TrailRulesTest {

    @Test
    void theTrailRunsInItsFixedOrderAndEveryStopIsANerospaceWorld() {
        assertEquals(List.of("luna", "mars", "cindara", "nyxara", "europa", "titan", "pluto"),
                java.util.Arrays.stream(TrailWorld.values()).map(TrailWorld::id).toList());
        assertEquals(Optional.of(TrailWorld.MARS), TrailWorld.LUNA.next());
        assertEquals(Optional.empty(), TrailWorld.PLUTO.next());
        assertEquals(Optional.empty(), TrailWorld.LUNA.previous());
        assertEquals(Optional.of(TrailWorld.TITAN), TrailWorld.PLUTO.previous());
        Set<String> sites = new HashSet<>();
        for (TrailWorld world : TrailWorld.values()) {
            assertEquals("nerospace:" + world.id(), world.dimension());
            assertEquals("trail/" + world.id(), world.gatePath());
            assertEquals(Optional.of(world), TrailWorld.byId(world.id()));
            assertEquals(Optional.of(world), TrailWorld.byDimension(world.dimension()));
            assertTrue(world.site().startsWith("neroruins:"), world.site());
            assertTrue(world.vaultTable().startsWith("neroruins:chests/"), world.vaultTable());
            assertTrue(sites.add(world.site() + "|" + world.vaultTable()), "two stops share a vault");
        }
        assertEquals(Optional.empty(), TrailWorld.byId("earth"));
        assertEquals(Optional.empty(), TrailWorld.byId(null));
        assertEquals(Optional.empty(), TrailWorld.byDimension("minecraft:overworld"));
    }

    @Test
    void onlyTheHeadlineVaultInItsOwnWorldHoldsTheStarlog() {
        TrailWorld mars = TrailWorld.MARS;
        assertEquals(Optional.of(mars), TrailRules.siteAt(mars.dimension(), mars.site(), mars.vaultTable()));
        assertEquals(Optional.empty(), TrailRules.siteAt("nerospace:luna", mars.site(), mars.vaultTable()),
                "the same ruin in another world is not the stop");
        assertEquals(Optional.empty(), TrailRules.siteAt(mars.dimension(), "", mars.vaultTable()),
                "a gallery copy has no structure and is never a trail vault");
        assertEquals(Optional.empty(), TrailRules.siteAt(mars.dimension(), mars.site(), "neroruins:chests/crash_site_salvage"));
        TrailWorld pluto = TrailWorld.PLUTO;
        assertTrue(TrailRules.finale(pluto.dimension(), pluto.site(), pluto.vaultTable()));
        assertFalse(TrailRules.finale(mars.dimension(), mars.site(), mars.vaultTable()));
    }

    @Test
    void shardsAssembleIntoTheEarliestUndecodedStarlog() {
        assertFalse(TrailRules.canAssemble(3));
        assertTrue(TrailRules.canAssemble(TrailRules.SHARDS_PER_STARLOG));
        assertEquals(Optional.of(TrailWorld.LUNA), TrailRules.earliestUndecoded(world -> false));
        Set<TrailWorld> decoded = EnumSet.of(TrailWorld.LUNA, TrailWorld.MARS, TrailWorld.NYXARA);
        assertEquals(Optional.of(TrailWorld.CINDARA), TrailRules.earliestUndecoded(decoded::contains),
                "a gap earlier in the trail is filled first");
        assertTrue(TrailRules.allDecoded(world -> true));
        assertFalse(TrailRules.allDecoded(decoded::contains));
    }

    @Test
    void relicsFollowTheWorldAndTheFinaleAlwaysPays() {
        assertEquals(TrailRules.REBREATHER, TrailRules.relicFor(TrailWorld.LUNA));
        assertEquals(TrailRules.GRAVITY_ANCHOR, TrailRules.relicFor(TrailWorld.MARS));
        assertEquals(TrailRules.ORIGIN_LODESTAR, TrailRules.relicFor(TrailWorld.PLUTO));
        for (long seed = 0; seed < 50; seed++) {
            assertTrue(TrailRules.relicDrops(TrailWorld.PLUTO, 0.0, seed));
            assertFalse(TrailRules.relicDrops(TrailWorld.LUNA, 0.0, seed), "chance 0 never drops");
            assertTrue(TrailRules.relicDrops(TrailWorld.LUNA, 1.0, seed), "chance 1 always drops");
        }
    }

    @Test
    void theRollIsDeterministicUniformEnoughAndInRange() {
        assertEquals(TrailRules.roll(42L), TrailRules.roll(42L));
        int below = 0;
        for (long seed = 0; seed < 10_000; seed++) {
            double roll = TrailRules.roll(seed * 0x9E3779B97F4A7C15L);
            assertTrue(roll >= 0.0 && roll < 1.0);
            if (roll < 0.35) below++;
        }
        assertTrue(below > 3_200 && below < 3_800, "about 35% of seeds fall below 0.35, got " + below);
    }
}
