package za.co.neroland.neroruins.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RunRulesTest {
    private static final int MINUTE = RunRules.TICKS_PER_MINUTE;

    @Test
    void harderSitesAreGuardedBetter() {
        for (int tier = 2; tier <= SitePlan.MAX_TIER; tier++) {
            assertTrue(RunRules.guardianTier(tier) >= RunRules.guardianTier(tier - 1));
            assertTrue(RunRules.guardians(tier, false) >= RunRules.guardians(tier - 1, false));
            assertTrue(RunRules.guardians(tier, true) > RunRules.guardians(tier, false));
            assertTrue(RunRules.healthScale(tier) > RunRules.healthScale(tier - 1));
            assertTrue(RunRules.damageScale(tier) > RunRules.damageScale(tier - 1));
        }
        assertEquals(1.0, RunRules.healthScale(1));
        assertEquals(3, RunRules.guardianTier(SitePlan.MAX_TIER));
        assertEquals(SitePlan.MAX_TIER, RunRules.nextTier(SitePlan.MAX_TIER));
    }

    @Test
    void aSiteClosesOnTimeAfterAWinOrWhenLeftEmpty() {
        assertFalse(RunRules.over(60 * MINUTE - 1, 60, -1, 0, 5, false));
        assertTrue(RunRules.over(60 * MINUTE, 60, -1, 0, 5, false));
        assertTrue(RunRules.over(10, 60, 0, 0, 5, true));
        assertFalse(RunRules.over(10, 60, -1, 5 * MINUTE - 1, 5, false));
        assertTrue(RunRules.over(10, 60, -1, 5 * MINUTE, 5, false));
        assertTrue(RunRules.over(10, 60, 100, RunRules.EMPTY_AFTER_WIN_TICKS, 5, true));
    }

    @Test
    void theTimeLeftIsTheShorterOfTheTwoClocks() {
        assertEquals(59 * MINUTE, RunRules.ticksLeft(MINUTE, 60, -1));
        assertEquals(200, RunRules.ticksLeft(MINUTE, 60, 200));
        assertEquals(0, RunRules.ticksLeft(61 * MINUTE, 60, 200));
        assertEquals(10, RunRules.warning(10 * MINUTE));
        assertEquals(0, RunRules.warning(10 * MINUTE + 1));
    }
}
