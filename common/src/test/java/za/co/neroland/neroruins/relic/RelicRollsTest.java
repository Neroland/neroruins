package za.co.neroland.neroruins.relic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

class RelicRollsTest {
    private static final int SEEDS = 2000;

    @Test
    void idsAreStable() {
        List<String> ids = new ArrayList<>();
        for (RelicBonus bonus : RelicBonus.values()) ids.add(bonus.id());
        assertEquals(List.of("speed", "armor", "toughness", "health", "damage", "attack_speed", "luck", "knockback"), ids);
        assertEquals(List.of("lattice_sigil", "resonant_idol", "wardens_splinter"),
                java.util.Arrays.stream(RelicFamily.values()).map(RelicFamily::id).toList());
    }

    @Test
    void amountsReadAsPlayersExpect() {
        assertEquals("+6%", RelicBonus.SPEED.amountText(2));
        assertEquals(0.06, RelicBonus.SPEED.amount(2));
        assertEquals("+1.5", RelicBonus.TOUGHNESS.amountText(3));
        assertEquals("+1", RelicBonus.DAMAGE.amountText(2));
        assertEquals("+6", RelicBonus.HEALTH.amountText(3));
        assertEquals("+15%", RelicBonus.KNOCKBACK.amountText(3));
        assertEquals(0.15, RelicBonus.KNOCKBACK.amount(3));
        assertThrows(IllegalArgumentException.class, () -> RelicBonus.LUCK.amount(4));
    }

    @Test
    void everyRollSurvivesSavingAndObeysItsTier() {
        for (RelicFamily family : new RelicFamily[] {null, RelicFamily.LATTICE_SIGIL, RelicFamily.RESONANT_IDOL,
                RelicFamily.WARDENS_SPLINTER}) {
            for (int tier = 1; tier <= 5; tier++) {
                for (long seed = 0; seed < SEEDS; seed++) {
                    RelicRolls rolls = RelicRolls.roll(seed, tier, family);
                    assertEquals(rolls, RelicRolls.roll(seed, tier, family));
                    assertEquals(Optional.of(rolls), RelicRolls.parse(rolls.format()));
                    assertEquals(tier, rolls.tier());
                    if (tier == 1) {
                        assertEquals(1, rolls.rolls().size());
                        assertEquals(1, rolls.rolls().get(0).level());
                    }
                }
            }
        }
    }

    @Test
    void valueRisesWithTheTier() {
        double last = 0;
        for (int tier = 1; tier <= 5; tier++) {
            int levels = 0;
            for (long seed = 0; seed < SEEDS; seed++) {
                for (RelicRolls.Roll roll : RelicRolls.roll(seed, tier).rolls()) levels += roll.level();
            }
            double average = (double) levels / SEEDS;
            assertTrue(average > last + 0.4, "tier " + tier + ": " + average + " after " + last);
            last = average;
        }
        assertEquals(1, RelicRolls.roll(7, -3).tier());
        assertEquals(5, RelicRolls.roll(7, 99).tier());
    }

    @Test
    void familiesFavourTheirBonusesButCanRollAny() {
        for (RelicFamily family : RelicFamily.values()) {
            int favoured = 0;
            Set<RelicBonus> seen = EnumSet.noneOf(RelicBonus.class);
            for (long seed = 0; seed < SEEDS; seed++) {
                RelicBonus bonus = RelicRolls.roll(seed, 1, family).rolls().get(0).bonus();
                seen.add(bonus);
                if (family.favours(bonus)) favoured++;
            }
            assertTrue(favoured > SEEDS * 6 / 10, family + ": " + favoured);
            assertEquals(EnumSet.allOf(RelicBonus.class), seen);
        }
    }

    @Test
    void aRerollChangesOnlyThatBonusAndAlwaysChangesIt() {
        for (int tier = 1; tier <= 5; tier++) {
            for (long seed = 0; seed < SEEDS; seed++) {
                RelicRolls before = RelicRolls.roll(seed, tier);
                for (int index = 0; index < before.rolls().size(); index++) {
                    RelicRolls after = RelicRolls.reroll(before, index, ~seed, RelicFamily.LATTICE_SIGIL);
                    assertEquals(before.tier(), after.tier());
                    assertEquals(before.rolls().size(), after.rolls().size());
                    for (int i = 0; i < before.rolls().size(); i++) {
                        if (i == index) assertNotEquals(before.rolls().get(i), after.rolls().get(i));
                        else assertEquals(before.rolls().get(i), after.rolls().get(i));
                    }
                }
            }
        }
        RelicRolls one = RelicRolls.roll(1, 1);
        assertThrows(IndexOutOfBoundsException.class, () -> RelicRolls.reroll(one, 1, 0, null));
    }

    @Test
    void readingFailsClosed() {
        assertEquals("3/speed:2,luck:1", RelicRolls.parse("3/speed:2,luck:1").orElseThrow().format());
        for (String bad : new String[] {null, "", "3/", "3", "speed:2", "0/speed:1", "6/speed:1", "3/speed:0", "3/speed:4",
                "3/speed:2,speed:1", "3/speed", "3/speed:", "3/:2", "3/speed:2,", "3/ speed:2", "3/Speed:2", "3/speed:02",
                "3/flight:1", "33/speed:1", "3/speed:1,luck:1,armor:1,damage:1", "3/speed:2;luck:1", "3/speed:\u0662"}) {
            assertEquals(Optional.empty(), RelicRolls.parse(bad), String.valueOf(bad));
        }
    }

    @Test
    void everythingHasEnglish() throws Exception {
        JsonObject lang = null;
        for (Path dir = Path.of("").toAbsolutePath(); dir != null && lang == null; dir = dir.getParent()) {
            Path file = dir.resolve("common/src/main/resources/assets/neroruins/lang/en_us.json");
            if (Files.isRegularFile(file)) lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        }
        for (RelicBonus bonus : RelicBonus.values()) assertTrue(lang.has(bonus.nameKey()), bonus.id());
        for (RelicFamily family : RelicFamily.values()) {
            assertTrue(lang.has("item.neroruins." + family.id()));
            assertTrue(lang.has("item.neroruins." + family.id() + ".tooltip"));
        }
    }
}
