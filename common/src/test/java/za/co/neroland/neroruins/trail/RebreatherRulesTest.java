package za.co.neroland.neroruins.trail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroruins.trail.RebreatherRules.Plan;

class RebreatherRulesTest {

    @Test
    void holdingAliveRefreshesAndMovingWorldsDropsTheOldSource() {
        assertEquals(new Plan(false, true), RebreatherRules.plan(true, true, false, false));
        assertEquals(new Plan(false, true), RebreatherRules.plan(true, true, true, true));
        assertEquals(new Plan(true, true), RebreatherRules.plan(true, true, true, false));
    }

    @Test
    void puttingItAwayOrDyingWithdrawsAtOnce() {
        assertEquals(new Plan(true, false), RebreatherRules.plan(false, true, true, true));
        assertEquals(new Plan(true, false), RebreatherRules.plan(true, false, true, true));
        assertEquals(Plan.NONE, RebreatherRules.plan(false, true, false, false));
    }

    @Test
    void theSourceIsSmallAndShortLived() {
        assertEquals(1, RebreatherRules.radius(0));
        assertEquals(3, RebreatherRules.radius(99));
        assertTrue(RebreatherRules.DURATION_TICKS > RebreatherRules.REFRESH_TICKS);
        assertTrue(RebreatherRules.DURATION_TICKS <= 100, "an orphaned source runs out within seconds");
        assertTrue(RebreatherRules.STRENGTH >= 6 && RebreatherRules.STRENGTH < AtmosphereCoreRules.STRENGTH);
    }
}
