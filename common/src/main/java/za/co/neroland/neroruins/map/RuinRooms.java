package za.co.neroland.neroruins.map;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import za.co.neroland.neroruins.data.ExpeditionRecord;
import za.co.neroland.neroruins.worldgen.structure.ComplexHub;

/**
 * Where the rooms layer reads a ruin's pieces: the structure start the server already holds for a <b>loaded</b>
 * chunk, found through the structure reference in the hub's own chunk. Chunks are read with {@code getChunkNow}
 * only, so nothing is ever loaded or generated to answer a map query; a ruin whose chunks are not loaded and that is
 * not in the cache has no rooms yet.
 *
 * <p>The answer is kept in a small in-memory cache keyed by world and hub position (world data, no player), so the
 * rooms stay on the map after the player walks away. The cache is cleared when the server stops and is never saved.
 * Server thread only, like every map query.
 */
final class RuinRooms {

    /** Ruins whose rooms are remembered between queries. */
    static final int CACHE_SIZE = 256;

    private static final Map<String, List<RoomPlans.Room>> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<RoomPlans.Room>> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    private RuinRooms() {
    }

    /** The rooms of the ruin whose hub is at {@code hub}, or an empty list when the server does not hold them now. */
    static synchronized List<RoomPlans.Room> of(ServerLevel level, ExpeditionRecord.Hub hub) {
        String key = level.dimension().identifier() + "|" + hub.x() + "|" + hub.y() + "|" + hub.z();
        List<RoomPlans.Room> cached = CACHE.get(key);
        if (cached != null) return cached;
        List<RoomPlans.Room> loaded = loaded(level, hub);
        if (loaded == null) return List.of();
        CACHE.put(key, loaded);
        return loaded;
    }

    /** Forgets every remembered ruin; called when the server stops. */
    static synchronized void clear() {
        CACHE.clear();
    }

    /** {@code null} when the hub's chunk or its structure start's chunk is not loaded. */
    private static List<RoomPlans.Room> loaded(ServerLevel level, ExpeditionRecord.Hub hub) {
        LevelChunk centre = level.getChunkSource().getChunkNow(hub.x() >> 4, hub.z() >> 4);
        if (centre == null) return null;
        for (Map.Entry<Structure, LongSet> entry : centre.getAllReferences().entrySet()) {
            if (!(entry.getKey() instanceof ComplexHub)) continue;
            for (long packed : entry.getValue()) {
                // ChunkPos packing: x in the low 32 bits, z in the high 32.
                LevelChunk origin = level.getChunkSource().getChunkNow((int) packed, (int) (packed >>> 32));
                if (origin == null) continue;
                StructureStart start = origin.getStartForStructure(entry.getKey());
                //? if >=26.4 {
                /*if (start == null || start.getPieces().isEmpty()) continue;
                *///?} else {
                if (start == null || !start.isValid()) continue;
                //?}
                BlockPos centrePos = start.getBoundingBox().getCenter();
                if (centrePos.getX() != hub.x() || centrePos.getY() != hub.y() || centrePos.getZ() != hub.z()) continue;
                return rooms(start.getPieces());
            }
        }
        return null;
    }

    private static List<RoomPlans.Room> rooms(List<StructurePiece> pieces) {
        List<RoomPlans.Room> rooms = new ArrayList<>(Math.min(pieces.size(), RoomPlans.MAX_ROOMS_PER_RUIN * 2));
        for (int i = 0; i < pieces.size(); i++) {
            BoundingBox box = pieces.get(i).getBoundingBox();
            rooms.add(new RoomPlans.Room(i, box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
        }
        return List.copyOf(rooms);
    }
}
