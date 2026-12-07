package za.co.neroland.neroruins.recovery;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RecoveryRulesTest {
    @Test
    void restrictsRecoveryToMartianSampleVaults() {
        String table = "neroruins:chests/survey_lab_sample_vault";
        assertTrue(RecoveryRules.isSite("nerospace:mars", "neroruins:survey_lab", table));
        assertFalse(RecoveryRules.isSite("nerospace:luna", "neroruins:survey_lab", table));
        assertFalse(RecoveryRules.isSite("nerospace:mars", "", table));
        assertFalse(RecoveryRules.isSite("nerospace:mars", "neroruins:survey_lab_outpost", table));
        assertFalse(RecoveryRules.isSite("nerospace:mars", "neroruins:survey_lab", "neroruins:chests/survey_lab_relic_vault"));
    }

    @Test
    void commissioningRequiresPriorClaimSignalAndAir() {
        var offline = RecoveryRules.Stage.OFFLINE;
        assertEquals(RecoveryRules.Action.OPEN_VAULT, RecoveryRules.action(offline, false, true, true, true));
        assertEquals(RecoveryRules.Action.NO_SIGNAL, RecoveryRules.action(offline, true, false, true, true));
        assertEquals(RecoveryRules.Action.NO_AIR, RecoveryRules.action(offline, true, true, false, true));
        assertEquals(RecoveryRules.Action.COMMISSION, RecoveryRules.action(offline, true, true, true, true));
    }

    @Test
    void decoderAndResupplyNeedStableLifeSupport() {
        var online = RecoveryRules.Stage.ONLINE;
        var analysed = RecoveryRules.Stage.ANALYSED;
        assertEquals(RecoveryRules.Action.DECODE, RecoveryRules.action(online, false, true, true, true));
        assertEquals(RecoveryRules.Action.RESUPPLY, RecoveryRules.action(analysed, false, true, true, true));
        for (var stage : new RecoveryRules.Stage[]{online, analysed}) {
            assertEquals(RecoveryRules.Action.NO_SIGNAL, RecoveryRules.action(stage, false, false, true, true));
            assertEquals(RecoveryRules.Action.NO_AIR, RecoveryRules.action(stage, false, true, false, true));
            assertEquals(RecoveryRules.Action.BOOTING, RecoveryRules.action(stage, false, true, true, false));
        }
    }

    @Test
    void savedStageIsBoundedAndDefaultsToOffline() {
        assertEquals(RecoveryRules.Stage.OFFLINE, RecoveryRules.readStage(-1));
        assertEquals(RecoveryRules.Stage.OFFLINE, RecoveryRules.readStage(0));
        assertEquals(RecoveryRules.Stage.ONLINE, RecoveryRules.readStage(1));
        assertEquals(RecoveryRules.Stage.ANALYSED, RecoveryRules.readStage(2));
        assertEquals(RecoveryRules.Stage.OFFLINE, RecoveryRules.readStage(Integer.MAX_VALUE));
    }

    @Test
    void bootsInFourStepsAndRecoversCleanlyAfterAnOutage() {
        int light = 0;
        assertEquals(0, RecoveryRules.light(light, false, true));
        for (int expected = 1; expected <= 4; expected++) {
            light = RecoveryRules.light(light, true, true);
            assertEquals(expected, light);
        }
        assertEquals(4, RecoveryRules.light(light, true, true));
        assertEquals(0, RecoveryRules.light(light, true, false));
        assertEquals(1, RecoveryRules.light(0, true, true));
    }
}
