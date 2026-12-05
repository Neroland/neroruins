package za.co.neroland.neroruins.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The fragment rules against NeroMaps' published "Chart fragments" contract. The limits and patterns below are copied
 * from that contract on purpose (NeroRuins never imports NeroMaps), so a change on either side shows up here.
 */
class ChartFragmentRulesTest {

    // --- the contract, as published -------------------------------------------------------------------------
    private static final Pattern SET = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern DIMENSION = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern KEY = Pattern.compile("[a-z0-9_.-]+");
    private static final int MAX_SET = 64;
    private static final int MIN_COUNT = 2;
    private static final int MAX_COUNT = 9;
    private static final int MAX_DIMENSION = 64;
    private static final int MAX_KEY = 128;
    private static final int SIDE = 32;
    private static final int MAX_CHUNK = 1_875_000;
    private static final int MAX_BLOCK = 30_000_000;

    private static final String OVERWORLD = "minecraft:overworld";
    private static final long VAULT = 0x0000_1234_5678_9ABCL;

    private static ChartFragmentRules.Candidate ruin(String family, String size, int x, int z) {
        return new ChartFragmentRules.Candidate("neroruins:" + family + "_" + size, family, size, x, z);
    }

    private static void assertOnContract(ChartFragmentRules.Fragment fragment) {
        assertTrue(fragment.set().length() <= MAX_SET && SET.matcher(fragment.set()).matches(), fragment.set());
        assertTrue(fragment.count() >= MIN_COUNT && fragment.count() <= MAX_COUNT);
        assertTrue(fragment.index() >= 1 && fragment.index() <= fragment.count());
        ChartFragmentRules.Chart chart = fragment.chart();
        assertTrue(chart.dimension().length() <= MAX_DIMENSION && DIMENSION.matcher(chart.dimension()).matches());
        assertTrue(Math.abs((long) chart.originX()) <= MAX_CHUNK && Math.abs((long) chart.originZ()) <= MAX_CHUNK);
        ChartFragmentRules.Mark mark = chart.mark();
        assertTrue(Math.abs((long) mark.x()) <= MAX_BLOCK && Math.abs((long) mark.z()) <= MAX_BLOCK);
        long dx = Math.floorDiv(mark.x(), 16) - (long) chart.originX();
        long dz = Math.floorDiv(mark.z(), 16) - (long) chart.originZ();
        assertTrue(dx >= 0 && dz >= 0 && dx < SIDE && dz < SIDE, "the mark lies inside the square");
        String key = mark.labelKey();
        assertTrue(key.length() <= MAX_KEY && key.indexOf('.') > 0 && KEY.matcher(key).matches(), key);
    }

    @Test
    void buildsDataOnTheContract() {
        ChartFragmentRules.Fragment fragment = ChartFragmentRules.build(OVERWORLD,
                ruin("survey_lab", "complex", 1000, -2000), VAULT).orElseThrow();
        assertOnContract(fragment);
        assertEquals(3, fragment.count());
        assertTrue(fragment.set().startsWith("neroruins:survey_lab_"));
        assertEquals(ChartFragmentRules.LABEL_KEY, fragment.chart().mark().labelKey());
        assertEquals(1000 / 16 - 16, fragment.chart().originX(), "the target sits in the middle of the square");
    }

    @Test
    void staysOnTheContractAtTheWorldEdgeAndWithALongFamily() {
        String family = "a".repeat(64);
        ChartFragmentRules.Fragment far = ChartFragmentRules.build("somemod:" + "d".repeat(50),
                ruin(family, "citadel", -29_999_990, 29_999_990), VAULT).orElseThrow();
        assertOnContract(far);
        assertFalse(ChartFragmentRules.build("Bad Dimension", ruin("bunker", "outpost", 0, 0), VAULT).isPresent());
        assertFalse(ChartFragmentRules.build("x:" + "d".repeat(70), ruin("bunker", "outpost", 0, 0), VAULT)
                .isPresent());
        assertFalse(ChartFragmentRules.build(OVERWORLD, ruin("bunker", "outpost", 40_000_000, 0), VAULT).isPresent());
    }

    @Test
    void theSetAndChartComeFromTheTargetAloneAndTheIndexFromTheVault() {
        ChartFragmentRules.Candidate target = ruin("bunker", "complex", 512, 512);
        ChartFragmentRules.Fragment a = ChartFragmentRules.build(OVERWORLD, target, VAULT).orElseThrow();
        ChartFragmentRules.Fragment again = ChartFragmentRules.build(OVERWORLD, target, VAULT).orElseThrow();
        assertEquals(a, again, "the same vault always gives the same piece");
        Set<Integer> indices = new HashSet<>();
        for (long vault = 0; vault < 64; vault++) {
            ChartFragmentRules.Fragment piece = ChartFragmentRules.build(OVERWORLD, target, vault * 977).orElseThrow();
            assertEquals(a.set(), piece.set());
            assertEquals(a.chart(), piece.chart(), "every piece of a set carries the same chart");
            indices.add(piece.index());
        }
        assertEquals(Set.of(1, 2, 3), indices, "different vaults spread over every piece");
        ChartFragmentRules.Fragment other = ChartFragmentRules.build(OVERWORLD, ruin("bunker", "complex", 4096, 512),
                VAULT).orElseThrow();
        assertFalse(a.set().equals(other.set()), "another ruin is another set");
    }

    @Test
    void picksTheNearestKnownRuinOfTheSameOrNextTierButNeverTheVaultsOwn() {
        List<ChartFragmentRules.Candidate> known = List.of(
                ruin("bunker", "outpost", 50, 50),          // the vault's own ruin
                ruin("bunker", "citadel", 400, 0),          // two tiers up
                ruin("crash_site", "complex", 900, 0),
                ruin("survey_lab", "outpost", 700, 0),
                ruin("lattice_temple", "complex", -2000, 0));
        Optional<ChartFragmentRules.Candidate> pick = ChartFragmentRules.pick(0, 0, 0, known);
        assertEquals("survey_lab", pick.orElseThrow().family());
        assertEquals("bunker", ChartFragmentRules.pick(1, 0, 0, known).orElseThrow().family(), "complex -> citadel");
        assertTrue(ChartFragmentRules.pick(2, 0, 0, List.of(ruin("bunker", "complex", 900, 0))).isEmpty(),
                "never a lower tier");
        assertTrue(ChartFragmentRules.pick(0, 0, 0, List.of()).isEmpty(), "no known target, no fragment");
        assertTrue(ChartFragmentRules.pick(-1, 0, 0, known).isEmpty());
    }

    @Test
    void tiersAndChances() {
        assertEquals(0, ChartFragmentRules.tier("outpost"));
        assertEquals(2, ChartFragmentRules.tier("citadel"));
        assertEquals(-1, ChartFragmentRules.tier("palace"));
        assertFalse(ChartFragmentRules.rolls(0.0, 42));
        assertTrue(ChartFragmentRules.rolls(1.0, 42));
        int hits = 0;
        for (long seed = 1; seed <= 4000; seed++) {
            if (ChartFragmentRules.rolls(0.25, seed * 0x9E3779B97F4A7C15L)) hits++;
        }
        assertTrue(hits > 800 && hits < 1200, "about a quarter: " + hits);
        assertEquals(ChartFragmentRules.rolls(0.25, 7), ChartFragmentRules.rolls(0.25, 7));
    }

    @Test
    void theIdsNameNoPlayer() {
        assertEquals("neromaps:chart_fragment", ChartFragmentRules.ITEM_ID);
        assertEquals("neromaps:chart_fragment", ChartFragmentRules.DATA_KEY);
        assertTrue(ChartFragmentRules.LABEL_KEY.startsWith("chart.neroruins."));
    }
}
