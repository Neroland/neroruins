package za.co.neroland.neroruins.trail;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrailChartRulesTest {

    @Test
    void aStartedSiteAlwaysBeatsAProjectedOneThenNearestWins() {
        assertTrue(TrailChartRules.rank(true, 100_000, 100_000) < TrailChartRules.rank(false, 0, 0));
        assertTrue(TrailChartRules.rank(true, 10, 0) < TrailChartRules.rank(true, 20, 0));
        assertTrue(TrailChartRules.rank(false, 10, 0) < TrailChartRules.rank(false, 0, 20));
    }

    @Test
    void farSitesNeverOverflowIntoTheOtherClass() {
        long far = 30_000_000L;
        assertTrue(TrailChartRules.rank(true, far, far) < TrailChartRules.rank(false, 0, 0));
        assertTrue(TrailChartRules.rank(false, far, far) > 0);
    }
}
