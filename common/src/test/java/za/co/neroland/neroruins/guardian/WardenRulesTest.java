package za.co.neroland.neroruins.guardian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WardenRulesTest {
    private static final int[] READY = new int[WardenRules.ATTACKS];

    @Test
    void phasesFollowHealthAndOnlyAdvanceOneStep() {
        assertEquals(1, WardenRules.phaseFor(1.0));
        assertEquals(1, WardenRules.phaseFor(0.67));
        assertEquals(2, WardenRules.phaseFor(0.66));
        assertEquals(3, WardenRules.phaseFor(0.33));
        assertEquals(2, WardenRules.nextPhase(1, 0.1), "one phase at a time");
        assertEquals(3, WardenRules.nextPhase(2, 0.1));
        assertEquals(3, WardenRules.nextPhase(3, 1.0), "healing never goes back a phase");
    }

    @Test
    void scalingByTierPlayersAndConfig() {
        assertEquals(200.0, WardenRules.health(1, 1, 1.0), 1e-9);
        assertEquals(200.0 * 1.8 * 1.5, WardenRules.health(5, 3, 1.0), 1e-9);
        assertEquals(100.0, WardenRules.health(0, 0, 0.5), 1e-9, "out of range clamps");
        assertEquals(9.0, WardenRules.damage(1), 1e-9);
        assertEquals(9.0 * 1.6, WardenRules.damage(9), 1e-9);
    }

    @Test
    void summonsMatchTierAndNeverPassTheCap() {
        int[] marks = {1, 1, 2, 2, 3};
        for (int tier = 1; tier <= 5; tier++) assertEquals(marks[tier - 1], WardenRules.summonMark(tier));
        assertEquals(2, WardenRules.summonCount(1, 0));
        assertEquals(3, WardenRules.summonCount(2, 0));
        assertEquals(4, WardenRules.summonCount(8, 0));
        assertEquals(1, WardenRules.summonCount(4, 3));
        assertEquals(0, WardenRules.summonCount(1, 4));
    }

    @Test
    void attacksUnlockByPhase() {
        for (int roll = 0; roll < 100; roll++) {
            int first = WardenRules.choose(1, 2.0, true, 4, READY, roll);
            assertTrue(first == WardenRules.SWEEP || first == WardenRules.VOLLEY);
            assertTrue(WardenRules.choose(2, 2.0, true, 4, READY, roll) != WardenRules.STRIKE);
        }
        boolean[] seen = new boolean[WardenRules.ATTACKS];
        for (int roll = 0; roll < 100; roll++) seen[WardenRules.choose(3, 2.0, true, 4, READY, roll)] = true;
        assertFalse(seen[WardenRules.NONE]);
        for (int attack = WardenRules.SWEEP; attack < WardenRules.ATTACKS; attack++) assertTrue(seen[attack], "attack " + attack);
    }

    @Test
    void attacksNeedReachSightRoomAndCooldown() {
        assertEquals(WardenRules.NONE, WardenRules.choose(1, 10.0, false, 4, READY, 3), "out of reach and out of sight");
        assertEquals(WardenRules.VOLLEY, WardenRules.choose(1, 10.0, true, 4, READY, 3));
        assertEquals(0, WardenRules.weight(WardenRules.SLAM, 2, 5.1, true, 4));
        assertEquals(0, WardenRules.weight(WardenRules.SUMMON, 3, 5.0, true, 0));
        int[] busy = new int[WardenRules.ATTACKS];
        busy[WardenRules.VOLLEY] = 5;
        for (int roll = 0; roll < 20; roll++) {
            assertEquals(WardenRules.SWEEP, WardenRules.choose(1, 2.0, true, 4, busy, roll));
        }
    }

    @Test
    void timingsLeaveRoomToReact() {
        for (int attack = WardenRules.SWEEP; attack < WardenRules.ATTACKS; attack++) {
            assertTrue(WardenRules.duration(attack) > WardenRules.windUp(attack));
            assertTrue(WardenRules.cooldown(attack, 3) < WardenRules.cooldown(attack, 1));
        }
        int shots = 0;
        for (int tick = 1; tick <= WardenRules.duration(WardenRules.VOLLEY); tick++) {
            if (WardenRules.volleyFires(tick)) {
                shots++;
                assertTrue(tick >= 20);
            }
        }
        assertEquals(WardenRules.VOLLEY_SHOTS, shots);
        assertTrue(WardenRules.breather(3) > 0);
    }

    @Test
    void onlyPlayerDamageCounts() {
        assertTrue(WardenRules.acceptsDamage(true, false, false));
        assertFalse(WardenRules.acceptsDamage(false, false, false));
        assertFalse(WardenRules.acceptsDamage(true, false, true), "staggered");
        assertTrue(WardenRules.acceptsDamage(false, true, true), "void and /kill");
    }
}
