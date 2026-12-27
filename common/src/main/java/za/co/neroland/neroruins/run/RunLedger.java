package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.data.RuinPlayerData;
import za.co.neroland.neroruins.data.VerifiedBackup;

/** Every sealed site that is open or being built or taken down, and one {@link Traveller} row per player who went in. */
public final class RunLedger extends SavedData {
    private static final String RECOVERY_NAME = "neroruins:runs";
    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "runs");
    private static final long DAY = 86_400_000L;

    private static final SavedDataType<RunLedger> TYPE = SavedDataCompat.type(ID, RunLedger::new, codec());

    private final List<SiteRun> runs = new ArrayList<>();
    private final Map<UUID, Traveller> travellers = new LinkedHashMap<>();
    private int nextId = 1;

    static Codec<RunLedger> codec() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("next_id").forGetter(ledger -> ledger.nextId),
                SiteRun.CODEC.listOf().fieldOf("runs").forGetter(ledger -> List.copyOf(ledger.runs)),
                Traveller.CODEC.listOf().fieldOf("travellers").forGetter(ledger -> List.copyOf(ledger.travellers.values()))
        ).apply(instance, RunLedger::restore));
    }

    private static RunLedger restore(int nextId, List<SiteRun> runs, List<Traveller> travellers) {
        RunLedger ledger = new RunLedger();
        ledger.nextId = Math.max(1, nextId);
        ledger.runs.addAll(runs);
        for (Traveller row : travellers) ledger.travellers.put(row.player, row);
        return ledger;
    }

    public static RunLedger get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, RunLedger::new, RECOVERY_NAME);
    }

    // --- runs ---------------------------------------------------------------

    public Collection<SiteRun> runs() {
        return Collections.unmodifiableList(runs);
    }

    @Nullable
    public SiteRun run(int id) {
        for (SiteRun run : runs) if (run.id == id) return run;
        return null;
    }

    @Nullable
    SiteRun atPlot(int plot) {
        for (SiteRun run : runs) if (run.plot == plot) return run;
        return null;
    }

    /** A new run on the lowest plot nothing stands on. */
    SiteRun begin(int tier, long seed, SiteRun.Gate gate) {
        int plot = 0;
        while (atPlot(plot) != null) plot++;
        SiteRun run = new SiteRun(nextId++, plot, tier, seed, gate);
        runs.add(run);
        setDirty();
        return run;
    }

    /** Forgets a run whose plot is empty again. Whoever is still down as inside is not any more. */
    void end(SiteRun run) {
        runs.remove(run);
        setDirty();
    }

    // --- travellers ---------------------------------------------------------

    @Nullable
    public Traveller traveller(UUID player) {
        return travellers.get(player);
    }

    Traveller travellerOrNew(UUID player) {
        setDirty();
        return travellers.computeIfAbsent(player, Traveller::new);
    }

    /** Keeps items for a player who is not there to take them: every one of them, however many there are. */
    void hold(UUID player, List<CompoundTag> items) {
        Traveller row = travellerOrNew(player);
        items.forEach(item -> row.held.add(item.copy()));
    }

    /** Hands over everything held for a player and forgets it here. */
    List<CompoundTag> takeHeld(UUID player) {
        Traveller row = travellers.get(player);
        if (row == null || row.held.isEmpty()) return List.of();
        List<CompoundTag> items = List.copyOf(row.held);
        row.held.clear();
        setDirty();
        return items;
    }

    // --- player data --------------------------------------------------------

    public void erase(UUID player) {
        boolean changed = travellers.remove(player) != null;
        for (SiteRun run : runs) {
            int at = run.members.indexOf(player);
            if (at < 0) continue;
            run.members.set(at, SiteRun.NOBODY);
            changed = true;
        }
        if (changed) setDirty();
    }

    /** The player's own row, or null when there is none. Held items are listed as they are saved. */
    @Nullable
    public JsonObject export(UUID player) {
        Traveller row = travellers.get(player);
        if (row == null) return null;
        JsonObject json = new JsonObject();
        json.addProperty("best_tier", row.bestTier);
        json.addProperty("clears", row.clears);
        json.addProperty("last_run", row.lastRun);
        json.addProperty("inside", run(row.run) != null);
        json.addProperty("died_inside", row.died);
        if (row.anchor != null) {
            JsonObject anchor = new JsonObject();
            anchor.addProperty("dimension", row.anchor.dimension());
            anchor.addProperty("x", row.anchor.x());
            anchor.addProperty("y", row.anchor.y());
            anchor.addProperty("z", row.anchor.z());
            json.add("way_back", anchor);
        }
        JsonArray held = new JsonArray();
        row.held.forEach(item -> held.add(item.toString()));
        json.add("held_items", held);
        return json;
    }

    /**
     * Drops rows of players whose last run is older than {@code days}; zero keeps them until erasure. A player whose
     * site is still open is kept. One who logged out inside and stayed away that long comes back at the world spawn.
     */
    int purgeExpired(long now, int days) {
        if (days <= 0) return 0;
        int before = travellers.size();
        travellers.values().removeIf(row -> run(row.run) == null && now - row.lastRun > days * DAY);
        int removed = before - travellers.size();
        if (removed > 0) setDirty();
        return removed;
    }

    public static void applyRetention(MinecraftServer server, long now, int days) {
        RunLedger ledger = get(server);
        if (ledger.purgeExpired(now, days) > 0) VerifiedBackup.refresh(server.overworld(), TYPE, ledger, RECOVERY_NAME);
    }

    public static RuinPlayerData.Store erasureStore() {
        return new RuinPlayerData.Store() {
            @Override
            public void erase(MinecraftServer server, UUID player) {
                SiteRuns.bringHome(server, player);
                RunLedger.get(server).erase(player);
            }

            @Override
            public void backupNow(MinecraftServer server, UUID player) {
                VerifiedBackup.refresh(server.overworld(), TYPE, RunLedger.get(server), RECOVERY_NAME);
            }
        };
    }
}
