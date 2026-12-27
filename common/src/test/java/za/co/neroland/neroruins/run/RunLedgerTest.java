package za.co.neroland.neroruins.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.JsonOps;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

/** What the sealed-site store keeps, hands back, exports and forgets. */
class RunLedgerTest {
    private static final long DAY = 86_400_000L;
    private static final SiteRun.Gate GATE = new SiteRun.Gate("minecraft:overworld", 10, 64, -20);

    private final UUID player = UUID.randomUUID();
    private final UUID friend = UUID.randomUUID();

    private static RunLedger reload(RunLedger ledger) {
        return RunLedger.codec().parse(NbtOps.INSTANCE,
                RunLedger.codec().encodeStart(NbtOps.INSTANCE, ledger).result().orElseThrow()).result().orElseThrow();
    }

    private static CompoundTag item(String id) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        return tag;
    }

    private RunLedger withRun() {
        RunLedger ledger = new RunLedger();
        SiteRun run = ledger.begin(3, 42L, GATE);
        run.members.add(player);
        run.members.add(friend);
        for (UUID each : List.of(player, friend)) {
            Traveller row = ledger.travellerOrNew(each);
            row.run = run.id;
            row.anchor = new Traveller.Anchor("minecraft:overworld", 1.5, 64, 2.5, 90, 10);
            row.bestTier = 2;
            row.clears = 5;
            row.lastRun = 100 * DAY;
        }
        return ledger;
    }

    @Test
    void theWayBackAndTheRunSurviveASave() {
        RunLedger ledger = reload(withRun());
        SiteRun run = ledger.runs().iterator().next();
        assertEquals(3, run.tier);
        assertEquals(42L, run.seed);
        assertEquals(GATE, run.gate);
        assertTrue(run.isMember(player));
        Traveller row = ledger.traveller(player);
        assertEquals(new Traveller.Anchor("minecraft:overworld", 1.5, 64, 2.5, 90, 10), row.anchor);
        assertEquals(run.id, row.run());
        assertEquals(2, row.bestTier());
        assertEquals(5, row.clears());
    }

    @Test
    void aFreedPlotIsUsedAgainButARunNumberIsNot() {
        RunLedger ledger = new RunLedger();
        SiteRun first = ledger.begin(1, 1, GATE);
        SiteRun second = ledger.begin(1, 2, GATE);
        assertEquals(0, first.plot);
        assertEquals(1, second.plot);
        ledger.end(first);
        SiteRun third = reload(ledger).begin(1, 3, GATE);
        assertEquals(0, third.plot);
        assertEquals(second.id + 1, third.id);
    }

    @Test
    void everyHeldItemIsHandedBackOnce() {
        RunLedger ledger = new RunLedger();
        List<CompoundTag> items = new ArrayList<>();
        for (int i = 0; i < 700; i++) items.add(item("minecraft:item_" + i));
        ledger.hold(player, items);
        ledger = reload(ledger);
        assertEquals(700, ledger.traveller(player).heldStacks());
        assertEquals(items, ledger.takeHeld(player));
        assertTrue(ledger.takeHeld(player).isEmpty());
        assertTrue(ledger.takeHeld(friend).isEmpty());
    }

    @Test
    void erasingAPlayerLeavesTheOthersAndTheRun() {
        RunLedger ledger = withRun();
        ledger.hold(player, List.of(item("minecraft:stone")));
        ledger.erase(player);
        String saved = RunLedger.codec().encodeStart(JsonOps.INSTANCE, ledger).result().orElseThrow().toString();
        assertFalse(saved.contains(player.toString()));
        assertTrue(saved.contains(friend.toString()));
        SiteRun run = ledger.runs().iterator().next();
        assertFalse(run.isMember(player));
        assertTrue(run.isMember(friend));
        assertEquals(1, run.members.indexOf(friend), "the others keep their place, which marks their dropped items");
        assertNull(ledger.export(player));
    }

    @Test
    void anExportHoldsOnlyThePlayersOwnRow() {
        RunLedger ledger = withRun();
        ledger.hold(player, List.of(item("minecraft:stone")));
        var json = ledger.export(player);
        assertNotNull(json);
        assertEquals(2, json.get("best_tier").getAsInt());
        assertTrue(json.get("inside").getAsBoolean());
        assertEquals("minecraft:overworld", json.getAsJsonObject("way_back").get("dimension").getAsString());
        assertEquals(1, json.getAsJsonArray("held_items").size());
        assertFalse(json.toString().contains(friend.toString()));
    }

    @Test
    void retentionDropsOldRowsUnlessTheirSiteIsOpen() {
        RunLedger ledger = withRun();
        assertEquals(0, ledger.purgeExpired(1_000 * DAY, 0));
        assertEquals(0, ledger.purgeExpired(1_000 * DAY, 365), "their site is still open");
        ledger.end(ledger.runs().iterator().next());
        assertEquals(0, ledger.purgeExpired(465 * DAY, 365));
        assertEquals(2, ledger.purgeExpired(465 * DAY + 1, 365));
        assertNull(ledger.traveller(player));
    }
}
