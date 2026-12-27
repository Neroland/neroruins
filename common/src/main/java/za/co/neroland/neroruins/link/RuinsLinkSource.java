package za.co.neroland.neroruins.link;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.progression.ProgressionGates;

import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.data.PlayerArchive;
import za.co.neroland.neroruins.lifecycle.ServerState;
import za.co.neroland.neroruins.run.RunLedger;
import za.co.neroland.neroruins.run.RunRules;
import za.co.neroland.neroruins.run.SiteRun;
import za.co.neroland.neroruins.run.Traveller;
import za.co.neroland.neroruins.run.Twist;

/**
 * Where the link module reads one player's own records. Every method takes the requesting player's UUID and
 * answers for that player only; there is no way to list another player's data through it. The server
 * implementation reads the saved data already in memory and answers "nothing" between worlds.
 */
interface RuinsLinkSource {

    /** The player's archived log ids and when each was first read (epoch millis). */
    Map<String, Long> archive(UUID player);

    /** The player's Expedition Record. Positions are dropped by {@link RuinsLinkJson}, never sent. */
    List<ExpeditionRecord.Discovery> discoveries(UUID player);

    /** The vaults the player has claimed and when (epoch millis). Positions are dropped, never sent. */
    Map<ClaimLedger.Location, Long> claims(UUID player);

    /** The player's held vault rewards. Positions and items are dropped, never sent. */
    Map<ClaimLedger.Location, ClaimLedger.Reservation> heldRewards(UUID player);

    /** Whether the player has opened {@code gate} (a NeroRuins record gate). */
    boolean gateOpen(UUID player, Identifier gate);

    /** The player's sealed site record and, while they are in an open site, how that site stands. */
    Runs runs(UUID player);

    /** One player's sealed site record. It holds no run id, seed or gate, so nothing here can send one. */
    record Runs(int bestTier, int clears, int waitingStacks, Optional<Inside> inside) {
        static final Runs NONE = new Runs(0, 0, 0, Optional.empty());
    }

    /** The open site the player is in. The party is a size, never a list. */
    record Inside(int tier, Set<Twist> twists, int ticksLeft, boolean wardenBeaten, int partySize) { }

    RuinsLinkSource SERVER = new RuinsLinkSource() {
        @Override
        public Map<String, Long> archive(UUID player) {
            MinecraftServer server = ServerState.currentServer();
            return server == null ? Map.of() : PlayerArchive.get(server).export(player);
        }

        @Override
        public List<ExpeditionRecord.Discovery> discoveries(UUID player) {
            MinecraftServer server = ServerState.currentServer();
            return server == null ? List.of() : ExpeditionRecord.get(server).export(player);
        }

        @Override
        public Map<ClaimLedger.Location, Long> claims(UUID player) {
            MinecraftServer server = ServerState.currentServer();
            return server == null ? Map.of() : ClaimLedger.get(server).export(player);
        }

        @Override
        public Map<ClaimLedger.Location, ClaimLedger.Reservation> heldRewards(UUID player) {
            MinecraftServer server = ServerState.currentServer();
            return server == null ? Map.of() : ClaimLedger.get(server).exportReservations(player);
        }

        @Override
        public boolean gateOpen(UUID player, Identifier gate) {
            MinecraftServer server = ServerState.currentServer();
            return server != null && ProgressionGates.isOpen(server, player, gate);
        }

        @Override
        public Runs runs(UUID player) {
            MinecraftServer server = ServerState.currentServer();
            if (server == null) return Runs.NONE;
            RunLedger ledger = RunLedger.get(server);
            Traveller own = ledger.traveller(player);
            if (own == null) return Runs.NONE;
            SiteRun run = ledger.run(own.run());
            Optional<Inside> inside = run == null || !run.isOpen() ? Optional.empty()
                    : Optional.of(new Inside(run.tier, run.plan().twists(),
                            RunRules.ticksLeft(run.openTicks(), NeroRuinsConfig.RUN_TIME_LIMIT.get(), run.closing()),
                            run.won(), run.partySize()));
            return new Runs(own.bestTier(), own.clears(), own.heldStacks(), inside);
        }
    };
}
