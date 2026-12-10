package za.co.neroland.neroruins.trail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroruins.trail.AtmosphereCoreRules.State;

class AtmosphereCoreRulesTest {

    @Test
    void solvingThePuzzlePrimesTheCoreForGoodAndCostsNothing() {
        assertEquals(State.PRIMED, AtmosphereCoreRules.state(true, 0, 800));
        assertEquals(0, AtmosphereCoreRules.cost(State.PRIMED, 800));
        assertTrue(AtmosphereCoreRules.breathing(State.PRIMED));
    }

    @Test
    void energyRunsAnUnprimedCoreOneRefreshAtATime() {
        long cost = AtmosphereCoreRules.costPerRefresh(20);
        assertEquals(20L * AtmosphereCoreRules.REFRESH_TICKS, cost);
        assertEquals(State.POWERED, AtmosphereCoreRules.state(false, cost, cost));
        assertEquals(cost, AtmosphereCoreRules.cost(State.POWERED, cost));
        assertEquals(State.DORMANT, AtmosphereCoreRules.state(false, cost - 1, cost));
        assertEquals(0, AtmosphereCoreRules.cost(State.DORMANT, cost));
        assertFalse(AtmosphereCoreRules.breathing(State.DORMANT));
        assertEquals(AtmosphereCoreRules.REFRESH_TICKS, AtmosphereCoreRules.costPerRefresh(0), "never free");
    }

    @Test
    void airIsMadeOnlyWithNerospaceOnAnAirlessWorld() {
        assertTrue(AtmosphereCoreRules.contributes(State.PRIMED, true, true));
        assertFalse(AtmosphereCoreRules.contributes(State.PRIMED, false, true), "decorative without Nerospace");
        assertFalse(AtmosphereCoreRules.contributes(State.PRIMED, true, false), "no source where air already is");
        assertFalse(AtmosphereCoreRules.contributes(State.DORMANT, true, true));
    }

    @Test
    void theSourceStaysInsideNerospaceBounds() {
        assertEquals(1, AtmosphereCoreRules.radius(-5));
        assertEquals(64, AtmosphereCoreRules.radius(500));
        assertEquals(24, AtmosphereCoreRules.radius(24));
        assertTrue(AtmosphereCoreRules.STRENGTH >= 6 && AtmosphereCoreRules.STRENGTH <= 15);
        assertTrue(AtmosphereCoreRules.SOURCE_DURATION_TICKS > AtmosphereCoreRules.REFRESH_TICKS,
                "a refresh lands before the air runs out");
        assertTrue(AtmosphereCoreRules.SOURCE_DURATION_TICKS <= 72_000);
    }
}
