package za.co.neroland.neroruins.map;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.expedition.RelicPassives;

/**
 * Where the provider reads one viewer's own records. It is only ever asked about the viewer's own UUID and has
 * no way to list another player's data. The server implementation reads the saved data already in memory.
 */
interface RuinsMapSource {

    /** The viewer's own discoveries. */
    List<ExpeditionRecord.Discovery> discoveries(MapViewer viewer);

    /** Locations of vaults the viewer has claimed. */
    Collection<ClaimLedger.Location> claims(MapViewer viewer);

    /**
     * The viewer's live Surveyor's Compass reading from their current position: online viewers holding the
     * compass only, otherwise empty. Point and band only, never the target's position.
     */
    Optional<RelicPassives.CompassReading> compass(MapViewer viewer);

    /**
     * The rooms of the ruin whose hub is at {@code hub} in {@code dimension}. Asked only for hubs from the viewer's
     * own {@link #discoveries}; answered from structure data the server already holds, never by loading a chunk.
     */
    List<RoomPlans.Room> rooms(MapViewer viewer, ResourceKey<Level> dimension, ExpeditionRecord.Hub hub);

    /**
     * The viewer's own Precursor Trail charts (where a decoded Starlog says the next world's ruin lies). Empty when
     * position recording is off. Default: none.
     */
    default List<ExpeditionRecord.Chart> charts(MapViewer viewer) {
        return List.of();
    }

    /** Whether the viewer has decoded this trail world's Starlog (their own record gate). Default: no. */
    default boolean decoded(MapViewer viewer, za.co.neroland.neroruins.trail.TrailWorld world) {
        return false;
    }

    RuinsMapSource SERVER = new RuinsMapSource() {
        @Override
        public List<ExpeditionRecord.Chart> charts(MapViewer viewer) {
            MinecraftServer server = viewer.server();
            if (server == null || !NeroRuinsConfig.RECORD_POSITIONS.get()) return List.of();
            return ExpeditionRecord.get(server).exportCharts(viewer.id());
        }

        @Override
        public boolean decoded(MapViewer viewer, za.co.neroland.neroruins.trail.TrailWorld world) {
            MinecraftServer server = viewer.server();
            if (server == null) return false;
            try {
                return za.co.neroland.nerolandcore.progression.ProgressionGates.isOpen(server, viewer.id(),
                        za.co.neroland.neroruins.progression.RuinMilestones.trailGate(world));
            } catch (RuntimeException | LinkageError failure) {
                return false;
            }
        }

        @Override
        public Optional<RelicPassives.CompassReading> compass(MapViewer viewer) {
            if (!viewer.online() || viewer.position().isEmpty()) return Optional.empty();
            var pos = viewer.position().get();
            return RelicPassives.compassReading(viewer.id(), pos.getX(), pos.getZ());
        }

        @Override
        public List<ExpeditionRecord.Discovery> discoveries(MapViewer viewer) {
            MinecraftServer server = viewer.server();
            // A server that has turned position recording off shows no positions at all, even before the
            // hourly sweep has dropped the ones already stored.
            if (server == null || !NeroRuinsConfig.RECORD_POSITIONS.get()) return List.of();
            return ExpeditionRecord.get(server).export(viewer.id());
        }

        @Override
        public List<RoomPlans.Room> rooms(MapViewer viewer, ResourceKey<Level> dimension, ExpeditionRecord.Hub hub) {
            MinecraftServer server = viewer.server();
            if (server == null) return List.of();
            ServerLevel level = server.getLevel(dimension);
            return level == null ? List.of() : RuinRooms.of(level, hub);
        }

        @Override
        public Collection<ClaimLedger.Location> claims(MapViewer viewer) {
            MinecraftServer server = viewer.server();
            if (server == null) return List.of();
            return ClaimLedger.get(server).export(viewer.id()).keySet();
        }
    };
}
