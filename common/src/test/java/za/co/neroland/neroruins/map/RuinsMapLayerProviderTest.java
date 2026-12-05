package za.co.neroland.neroruins.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.expedition.Bearing;
import za.co.neroland.neroruins.expedition.RelicPassives;

/**
 * The ruins layer shows only the viewer's own discovered hubs: Core's conformance fixture with two viewers, a
 * third player's records, an absent dimension and far bounds, plus the claimed state and the omissions.
 * The link module sends no positions (see link/RuinsLinkTest), so there is no map-versus-link parity test.
 */
class RuinsMapLayerProviderTest {
    private static final String OVERWORLD_ID = "minecraft:overworld";
    private static final ResourceKey<Level> OVERWORLD = dim("minecraft", "overworld");
    private static final ResourceKey<Level> MOON = dim("maptest", "moon");

    private static final UUID ENTITLED = UUID.randomUUID();
    private static final UUID STRANGER = UUID.randomUUID();
    private static final UUID THIRD = UUID.randomUUID();

    private static ResourceKey<Level> dim(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static ExpeditionRecord.Discovery hub(String dimension, int x, int z) {
        return new ExpeditionRecord.Discovery("neroruins:bunker_earth", "bunker", "outpost", dimension,
                Optional.of(new ExpeditionRecord.Hub(x, 60, z)), 1L);
    }

    private static ExpeditionRecord.Discovery hubless() {
        return new ExpeditionRecord.Discovery("neroruins:survey_lab_earth", "survey_lab", "complex", OVERWORLD_ID,
                Optional.empty(), 2L);
    }

    /** Fake per-player stores; only ever read by the viewer's own id. */
    private static final class Store implements RuinsMapSource {
        final Map<UUID, List<ExpeditionRecord.Discovery>> discoveries = new HashMap<>();
        final Map<UUID, List<ClaimLedger.Location>> claims = new HashMap<>();
        /** A compass target's true position per holder; the source reduces it to point and band. */
        final Map<UUID, long[]> compassTargets = new HashMap<>();
        String compassDimension = OVERWORLD_ID;
        /** Room geometry per hub, as the server would hold it for loaded chunks. */
        final Map<ExpeditionRecord.Hub, List<RoomPlans.Room>> rooms = new HashMap<>();
        final List<ExpeditionRecord.Hub> roomsAsked = new java.util.ArrayList<>();

        @Override
        public List<RoomPlans.Room> rooms(MapViewer viewer, ResourceKey<Level> dimension, ExpeditionRecord.Hub hub) {
            roomsAsked.add(hub);
            return rooms.getOrDefault(hub, List.of());
        }

        @Override
        public Optional<RelicPassives.CompassReading> compass(MapViewer viewer) {
            long[] target = compassTargets.get(viewer.id());
            if (target == null || !viewer.online() || viewer.position().isEmpty()) return Optional.empty();
            long dx = target[0] - viewer.position().get().getX();
            long dz = target[1] - viewer.position().get().getZ();
            return Optional.of(new RelicPassives.CompassReading(compassDimension, Bearing.point(dx, dz),
                    Bearing.band(dx, dz)));
        }

        @Override
        public List<ExpeditionRecord.Discovery> discoveries(MapViewer viewer) {
            return discoveries.getOrDefault(viewer.id(), List.of());
        }

        @Override
        public Collection<ClaimLedger.Location> claims(MapViewer viewer) {
            return claims.getOrDefault(viewer.id(), List.of());
        }
    }

    private static Store seeded() {
        Store store = new Store();
        store.discoveries.put(ENTITLED, List.of(hub(OVERWORLD_ID, 40, 40), hub(OVERWORLD_ID, 100, -50), hubless(),
                hub("maptest:other", 10, 10)));
        store.claims.put(ENTITLED, List.of(new ClaimLedger.Location(OVERWORLD_ID, 110, 50, -45)));
        store.discoveries.put(STRANGER, List.of(hub(OVERWORLD_ID, -3000, 3000)));
        store.discoveries.put(THIRD, List.of(hub(OVERWORLD_ID, 60, 60)));
        // The third player claimed a vault at the entitled viewer's first ruin: that must not mark it claimed.
        store.claims.put(THIRD, List.of(new ClaimLedger.Location(OVERWORLD_ID, 41, 50, 41)));
        // Two floors at the entitled viewer's first ruin, one room at the third player's ruin.
        store.rooms.put(new ExpeditionRecord.Hub(40, 60, 40), List.of(
                new RoomPlans.Room(0, 30, 50, 30, 50, 59, 50),
                new RoomPlans.Room(1, 30, 60, 30, 50, 69, 50),
                new RoomPlans.Room(2, 40, 60, 40, 40, 60, 40)));
        store.rooms.put(new ExpeditionRecord.Hub(60, 60, 60), List.of(new RoomPlans.Room(0, 55, 55, 55, 65, 65, 65)));
        return store;
    }

    private static MapViewer online(UUID id, int x, int z) {
        return MapViewer.forTest(id, null, OVERWORLD, new BlockPos(x, 64, z));
    }

    @Test
    void passesCoreConformance() {
        Store store = seeded();
        store.compassTargets.put(ENTITLED, new long[] {300, -310});
        store.compassTargets.put(THIRD, new long[] {-300, 310});
        MapLayerConformance.create(new RuinsMapLayerProvider(store))
                .viewers(online(ENTITLED, 0, 0), online(STRANGER, 4, 0))
                .dimensions(OVERWORLD, MOON)
                .bounds(MapBounds.around(0, 0, 512))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .forbiddenIds(THIRD)
                .forbiddenText("Trudy")
                .expectEntitledSees(RuinsMapLayers.RUINS, 2)
                .expectEntitledSees(RuinsMapLayers.ROOMS, 2)
                .expectEntitledSees(RuinsMapLayers.EXPEDITION_TARGET, 1)
                .verify();
    }

    private static MapQueryResult query(Store store, MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds) {
        MapLayerRegistry.register(new RuinsMapLayerProvider(store));
        return MapLayerRegistry.query("neroruins", viewer, dimension, bounds);
    }

    @Test
    void showsOnlyPositionedHubsInThisWorldWithTheClaimedState() {
        MapQueryResult result = query(seeded(), online(ENTITLED, 0, 0), OVERWORLD, MapBounds.around(0, 0, 512));
        assertEquals(2, result.markers().size(), "hub-less and other-world discoveries are omitted");
        MapMarker first = result.markers().get(0);
        MapMarker second = result.markers().get(1);
        assertEquals(40, first.x(), "nearest first");
        assertTrue(first.icon() == null || RuinsMapLayers.ICON_RUIN.equals(first.icon()));
        assertEquals(1, first.details().size(), "another player's claim does not mark this ruin claimed");
        assertEquals(RuinsMapLayers.ICON_CLAIMED, second.icon(), "the viewer's own claim marks the ruin claimed");
        assertEquals("family.neroruins.bunker", first.label().text());
    }

    @Test
    void roomsOfTheViewersOwnRuinsCarryTheirHeightBands() {
        Store store = seeded();
        MapQueryResult result = query(store, online(ENTITLED, 0, 0), OVERWORLD, MapBounds.around(0, 0, 512));
        List<MapArea> rooms = result.areas().stream().filter(a -> RuinsMapLayers.ROOMS.equals(a.layer())).toList();
        assertEquals(2, rooms.size(), "the single-block piece is left out; the third player's ruin is not asked");
        for (MapArea room : rooms) {
            assertTrue(room.hasHeight());
            assertTrue(room.id().startsWith("room/40_60_40/"));
        }
        assertEquals(50, rooms.get(0).minY());
        assertEquals(59, rooms.get(0).maxY());
        assertEquals(60, rooms.get(1).minY());
        assertEquals(69, rooms.get(1).maxY());
        assertTrue(store.roomsAsked.stream().allMatch(hub -> hub.x() != 60), "never another player's ruin");
    }

    @Test
    void noRoomsForAStrangerOrWithoutGeometry() {
        Store store = seeded();
        MapQueryResult stranger = query(store, online(STRANGER, 0, 0), OVERWORLD, MapBounds.around(0, 0, 512));
        assertTrue(stranger.areas().isEmpty());
        store.rooms.clear();
        MapQueryResult bare = query(store, online(ENTITLED, 0, 0), OVERWORLD, MapBounds.around(0, 0, 512));
        assertTrue(bare.areas().isEmpty(), "a ruin whose pieces the server does not hold draws no rooms");
        assertEquals(2, bare.markers().stream().filter(m -> RuinsMapLayers.RUINS.equals(m.layer())).count());
    }

    @Test
    void aClaimWithoutADiscoveredHubDrawsNothing() {
        Store store = new Store();
        store.claims.put(ENTITLED, List.of(new ClaimLedger.Location(OVERWORLD_ID, 5, 50, 5)));
        store.discoveries.put(ENTITLED, List.of(hubless()));
        assertTrue(query(store, online(ENTITLED, 0, 0), OVERWORLD, MapBounds.around(0, 0, 512)).markers().isEmpty());
    }

    @Test
    void boundsOnlyNarrowAndAnOfflineViewerStillSeesTheirOwnRecord() {
        Store store = seeded();
        assertTrue(query(store, online(ENTITLED, 0, 0), OVERWORLD, MapBounds.around(20_000, 20_000, 256))
                .markers().isEmpty());
        MapViewer offline = MapViewer.forTest(ENTITLED, null, null, null);
        assertEquals(2, query(store, offline, OVERWORLD, MapBounds.around(0, 0, 512)).markers().size());
    }

    private static List<MapMarker> targetMarkers(MapQueryResult result) {
        return result.markers().stream().filter(m -> RuinsMapLayers.EXPEDITION_TARGET.equals(m.layer())).toList();
    }

    @Test
    void twoTargetsInTheSameSectorAndBandDrawTheSameMarker() {
        Store a = new Store();
        a.compassTargets.put(ENTITLED, new long[] {300, -310});
        Store b = new Store();
        b.compassTargets.put(ENTITLED, new long[] {520, -480});
        MapBounds bounds = MapBounds.around(0, 0, 512);
        List<MapMarker> first = targetMarkers(query(a, online(ENTITLED, 0, 0), OVERWORLD, bounds));
        List<MapMarker> second = targetMarkers(query(b, online(ENTITLED, 0, 0), OVERWORLD, bounds));
        assertEquals(1, first.size());
        assertEquals(first, second, "only the compass point and band reach the map");
        MapMarker marker = first.get(0);
        assertEquals(68, marker.x(), "96 blocks along the north-east sector centre");
        assertEquals(-68, marker.z());
    }

    @Test
    void aCloseTargetIsStillDrawnAtTheFixedDistance() {
        Store store = new Store();
        store.compassTargets.put(ENTITLED, new long[] {0, -10});
        MapMarker marker = targetMarkers(query(store, online(ENTITLED, 0, 0), OVERWORLD,
                MapBounds.around(0, 0, 512))).get(0);
        assertEquals(0, marker.x());
        assertEquals(-RuinsMapLayerProvider.TARGET_MARKER_DISTANCE, marker.z(), "never pinned closer than 96");
    }

    @Test
    void theTargetMarkerNeedsAnOnlineHolderInTheCompassWorld() {
        Store store = new Store();
        store.compassTargets.put(ENTITLED, new long[] {500, 500});
        MapBounds bounds = MapBounds.around(0, 0, 512);
        assertTrue(targetMarkers(query(store, MapViewer.forTest(ENTITLED, null, null, null), OVERWORLD, bounds))
                .isEmpty(), "offline viewers get no bearing");
        assertTrue(targetMarkers(query(store, online(STRANGER, 0, 0), OVERWORLD, bounds)).isEmpty(),
                "another player's compass is never shown");
        assertTrue(targetMarkers(query(store, online(ENTITLED, 0, 0), MOON, bounds)).isEmpty(),
                "not in another world");
        store.compassDimension = "maptest:moon";
        assertTrue(targetMarkers(query(store, online(ENTITLED, 0, 0), OVERWORLD, bounds)).isEmpty(),
                "a target in another world draws nothing here");
    }

    @Test
    void sectorOffsets() {
        assertArrayEquals(new int[] {0, -96}, RuinsMapLayerProvider.targetOffset("n"));
        assertArrayEquals(new int[] {96, 0}, RuinsMapLayerProvider.targetOffset("e"));
        assertArrayEquals(new int[] {-68, 68}, RuinsMapLayerProvider.targetOffset("sw"));
        assertArrayEquals(new int[] {0, 0}, RuinsMapLayerProvider.targetOffset("here"));
        assertEquals(null, RuinsMapLayerProvider.targetOffset("up"));
    }
}
