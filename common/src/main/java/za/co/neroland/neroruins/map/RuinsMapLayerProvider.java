package za.co.neroland.neroruins.map;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapAreaStyle;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapDimensionBadge;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.expedition.RuinLocator;
import za.co.neroland.neroruins.trail.TrailWorld;

/**
 * {@code neroruins:expedition_target} ({@link MapScope#OWNER}): see {@link #queryTarget}.
 *
 * <p>{@code neroruins:ruins} ({@link MapScope#DISCOVERED}): one marker per ruin hub in the viewer's own Expedition
 * Record that still carries a position. Hub-less discoveries (position recording off, or dropped by retention)
 * are omitted, never estimated. A hub within {@link RuinLocator#SAME_SITE_BLOCKS} of a vault the viewer claimed
 * is drawn in its claimed state; claims alone never produce a marker, and other claimers never appear.
 *
 * <p>{@code neroruins:rooms} ({@link MapScope#DISCOVERED}): for each of those same positioned hubs, one rectangle per
 * room (structure piece) with the piece's height band ({@link MapArea#withHeight}). The Expedition Record notes a
 * ruin as a whole, not room by room, so every room of a ruin the viewer has entered is drawn. Room geometry comes
 * from structure data the server already holds for loaded chunks (see {@link RuinRooms}); nothing is loaded to
 * answer. Rooms are emitted nearest to the viewer first, at most {@link RoomPlans#LAYER_CAP} per query.
 *
 * <p>Precursor Trail charts (where a decoded Starlog says the next world's headline ruin lies) are drawn on
 * {@code neroruins:ruins} too, from the viewer's own record only, labelled as charted rather than visited. Each trail
 * world whose Starlog the viewer has decoded, or where they hold a chart, gets a positionless dimension badge.
 *
 * <p>Labels are lang keys (ruin family, size class), never a player's name. Markers are emitted nearest to the
 * viewer first, so a capped result is stable between refreshes.
 */
final class RuinsMapLayerProvider implements MapLayerProvider {

    /** How far from the viewer the expedition marker is drawn, whatever the real distance. */
    static final int TARGET_MARKER_DISTANCE = 96;
    /** Room fill and outline (ARGB): a muted ruin amber. */
    static final int ROOM_FILL = 0x40C89A5A;
    static final int ROOM_BORDER = 0xFFC89A5A;
    private static final String[] POINTS = { "n", "ne", "e", "se", "s", "sw", "w", "nw" };

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(RuinsMapLayers.RUINS, "map.layer.neroruins.ruins", RuinsMapLayers.ICON_RUIN,
                    MapScope.DISCOVERED),
            MapLayerInfo.of(RuinsMapLayers.ROOMS, "map.layer.neroruins.rooms", RuinsMapLayers.ICON_RUIN,
                    MapScope.DISCOVERED).withCap(RoomPlans.LAYER_CAP),
            MapLayerInfo.of(RuinsMapLayers.EXPEDITION_TARGET, "map.layer.neroruins.expedition_target",
                    RuinsMapLayers.ICON_EXPEDITION_TARGET, MapScope.OWNER).withDefaults(true, true).withCap(1));

    private final RuinsMapSource source;

    RuinsMapLayerProvider(RuinsMapSource source) {
        this.source = source;
    }

    @Override
    public String modId() {
        return NeroRuinsCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (viewer == null || dimension == null || bounds == null) return;
        queryTarget(viewer, dimension, bounds, sink);
        queryRuins(viewer, dimension, bounds, sink);
        queryCharts(viewer, dimension, bounds, sink);
        queryRooms(viewer, dimension, bounds, sink);
    }

    /**
     * The expedition marker: online viewer, holding the compass, in the compass target's world and in the queried
     * one. Drawn {@link #TARGET_MARKER_DISTANCE} blocks away along the centre of the compass point's 45-degree
     * sector, so it reveals only the point and the band, exactly like the compass's own reading.
     */
    private void queryTarget(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (sink.isFull(RuinsMapLayers.EXPEDITION_TARGET) || !viewer.online()) return;
        if (viewer.dimension().isEmpty() || !viewer.dimension().get().equals(dimension)) return;
        if (viewer.position().isEmpty()) return;
        var reading = source.compass(viewer);
        if (reading.isEmpty() || !reading.get().dimension().equals(dimension.identifier().toString())) return;
        BlockPos at = viewer.position().get();
        int[] offset = targetOffset(reading.get().point());
        if (offset == null) return;
        int x = at.getX() + offset[0];
        int z = at.getZ() + offset[1];
        if (!bounds.contains(x, z)) return;
        sink.marker(MapMarker.builder("expedition_target", RuinsMapLayers.EXPEDITION_TARGET, dimension,
                        x, at.getY(), z)
                .label(MapLabel.translatable("map.neroruins.expedition_target"))
                .detail(MapLabel.translatable("bearing.neroruins." + reading.get().point()))
                .detail(MapLabel.translatable("bearing.neroruins.band." + reading.get().band()))
                .build());
    }

    /**
     * The marker offset for a compass point: {@link #TARGET_MARKER_DISTANCE} blocks along the sector centre
     * (north is negative Z), {@code {0, 0}} for {@code here}, or {@code null} for an unknown point.
     */
    static int[] targetOffset(String point) {
        if ("here".equals(point)) return new int[] {0, 0};
        for (int sector = 0; sector < POINTS.length; sector++) {
            if (!POINTS[sector].equals(point)) continue;
            double radians = Math.toRadians(sector * 45.0);
            return new int[] {(int) Math.round(Math.sin(radians) * TARGET_MARKER_DISTANCE),
                    (int) Math.round(-Math.cos(radians) * TARGET_MARKER_DISTANCE)};
        }
        return null;
    }

    private void queryRuins(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (sink.isFull(RuinsMapLayers.RUINS)) return;
        String dim = dimension.identifier().toString();
        List<ExpeditionRecord.Discovery> hubs = new ArrayList<>();
        for (ExpeditionRecord.Discovery discovery : source.discoveries(viewer)) {
            if (!discovery.dimension().equals(dim) || discovery.hub().isEmpty()) continue;
            ExpeditionRecord.Hub hub = discovery.hub().get();
            if (!bounds.contains(hub.x(), hub.z())) continue;
            hubs.add(discovery);
        }
        if (hubs.isEmpty()) return;
        Collection<ClaimLedger.Location> claims = source.claims(viewer);
        int originX = viewer.position().map(BlockPos::getX).orElse(bounds.centreX());
        int originZ = viewer.position().map(BlockPos::getZ).orElse(bounds.centreZ());
        hubs.sort(Comparator.comparingLong(d -> distanceSq(d.hub().get(), originX, originZ)));
        for (ExpeditionRecord.Discovery discovery : hubs) {
            if (sink.isFull(RuinsMapLayers.RUINS)) return;
            ExpeditionRecord.Hub hub = discovery.hub().get();
            boolean claimed = claimedAt(claims, dim, hub);
            MapMarker.Builder marker = MapMarker.builder(markerId(hub), RuinsMapLayers.RUINS, dimension,
                    hub.x(), hub.y(), hub.z())
                    .label(MapLabel.translatable("family.neroruins." + discovery.family()))
                    .detail(MapLabel.translatable("size.neroruins." + discovery.sizeClass()));
            if (claimed) {
                marker.icon(RuinsMapLayers.ICON_CLAIMED).detail(MapLabel.translatable("map.neroruins.ruin.claimed"));
            }
            sink.marker(marker.build());
        }
    }

    private record PlacedRoom(ExpeditionRecord.Hub hub, String family, RoomPlans.Room room, long distance) { }

    private void queryRooms(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (sink.isFull(RuinsMapLayers.ROOMS)) return;
        String dim = dimension.identifier().toString();
        int originX = viewer.position().map(BlockPos::getX).orElse(bounds.centreX());
        int originZ = viewer.position().map(BlockPos::getZ).orElse(bounds.centreZ());
        List<PlacedRoom> rooms = new ArrayList<>();
        for (ExpeditionRecord.Discovery discovery : source.discoveries(viewer)) {
            if (!discovery.dimension().equals(dim) || discovery.hub().isEmpty()) continue;
            ExpeditionRecord.Hub hub = discovery.hub().get();
            if (!bounds.intersects(MapBounds.around(hub.x(), hub.z(), RoomPlans.RUIN_REACH_BLOCKS))) continue;
            for (RoomPlans.Room room : RoomPlans.drawable(source.rooms(viewer, dimension, hub), originX, originZ)) {
                rooms.add(new PlacedRoom(hub, discovery.family(), room, RoomPlans.distanceSq(room, originX, originZ)));
            }
        }
        if (rooms.isEmpty()) return;
        rooms.sort(Comparator.comparingLong(PlacedRoom::distance)
                .thenComparing(placed -> RoomPlans.id(placed.hub(), placed.room())));
        for (PlacedRoom placed : rooms) {
            if (sink.isFull(RuinsMapLayers.ROOMS)) return;
            RoomPlans.Room room = placed.room();
            MapAreaStyle style = new MapAreaStyle(ROOM_FILL, ROOM_BORDER,
                    MapLabel.translatable("family.neroruins." + placed.family()));
            sink.area(new MapArea.Rect(RoomPlans.id(placed.hub(), room), RuinsMapLayers.ROOMS, dimension, style,
                    room.minX(), room.minZ(), room.maxX(), room.maxZ()).withHeight(room.minY(), room.maxY()));
        }
    }

    /** Stable within the layer and free of identity: the hub's own block position. */
    static String markerId(ExpeditionRecord.Hub hub) {
        return "ruin/" + hub.x() + "_" + hub.y() + "_" + hub.z();
    }

    /** Whether one of the viewer's own claims lies at this ruin (same world, within the same-site distance). */
    static boolean claimedAt(Collection<ClaimLedger.Location> claims, String dimension, ExpeditionRecord.Hub hub) {
        long limit = (long) RuinLocator.SAME_SITE_BLOCKS * RuinLocator.SAME_SITE_BLOCKS;
        for (ClaimLedger.Location claim : claims) {
            if (!claim.dimension().equals(dimension)) continue;
            long dx = (long) claim.x() - hub.x();
            long dz = (long) claim.z() - hub.z();
            if (dx * dx + dz * dz <= limit) return true;
        }
        return false;
    }

    /** The viewer's own trail charts in this world, after their visited ruins (the same layer and cap). */
    private void queryCharts(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (sink.isFull(RuinsMapLayers.RUINS)) return;
        String dim = dimension.identifier().toString();
        for (ExpeditionRecord.Chart chart : source.charts(viewer)) {
            if (sink.isFull(RuinsMapLayers.RUINS)) return;
            if (!chart.dimension().equals(dim) || !bounds.contains(chart.hub().x(), chart.hub().z())) continue;
            ExpeditionRecord.Hub hub = chart.hub();
            sink.marker(MapMarker.builder("chart/" + hub.x() + "_" + hub.y() + "_" + hub.z(), RuinsMapLayers.RUINS,
                            dimension, hub.x(), hub.y(), hub.z())
                    .label(MapLabel.translatable("map.neroruins.trail.chart"))
                    .detail(MapLabel.translatable("map.neroruins.trail.chart.detail"))
                    .build());
        }
    }

    /**
     * One badge per trail world the viewer has decoded (or holds a chart for), from their own records only. Badges
     * carry no position.
     */
    @Override
    public List<MapDimensionBadge> dimensionBadges(MapViewer viewer) {
        if (viewer == null) return List.of();
        List<MapDimensionBadge> badges = new ArrayList<>();
        java.util.Set<String> charted = new java.util.HashSet<>();
        for (ExpeditionRecord.Chart chart : source.charts(viewer)) charted.add(chart.dimension());
        for (TrailWorld world : TrailWorld.values()) {
            if (badges.size() >= MapDimensionBadge.MAX_PER_PROVIDER) break;
            boolean decoded = source.decoded(viewer, world);
            if (!decoded && !charted.contains(world.dimension())) continue;
            net.minecraft.resources.Identifier dimensionId = net.minecraft.resources.Identifier.tryParse(world.dimension());
            if (dimensionId == null) continue;
            badges.add(new MapDimensionBadge(RuinsMapLayers.id("trail/" + world.id()),
                    ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimensionId),
                    RuinsMapLayers.ICON_RUIN, MapLabel.translatable(decoded ? "map.neroruins.trail.decoded"
                            : "map.neroruins.trail.charted")));
        }
        return badges;
    }

    private static long distanceSq(ExpeditionRecord.Hub hub, int x, int z) {
        long dx = (long) hub.x() - x;
        long dz = (long) hub.z() - z;
        return dx * dx + dz * dz;
    }
}
