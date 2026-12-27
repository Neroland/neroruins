package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.guardian.RuinSpawnerBlockEntity;
import za.co.neroland.neroruins.puzzle.PuzzleSeedProcessor;
import za.co.neroland.neroruins.puzzle.SealedDoorBlock;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;

/** Puts a planned site into its plot, one room at a time, and takes it out again. */
final class SitePlacer {
    /** Blocks from one plot to the next, far beyond any view distance. */
    static final int PLOT_SPACING = 1_024;
    static final int FLOOR_Y = 64;
    private static final int ROOM_HEIGHT = 9;
    private static final int BOSS_HEIGHT = 12;
    /** Silent: no neighbour updates, no drops. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private SitePlacer() { }

    static BlockPos origin(SiteRun run) {
        return new BlockPos(run.plot * PLOT_SPACING, FLOOR_Y, 0);
    }

    static int plotAt(int x) {
        return Math.floorDiv(x, PLOT_SPACING);
    }

    static BlockPos corner(SiteRun run, SitePlan.Room room) {
        return origin(run).offset(room.minX(), 0, room.minZ());
    }

    /** Every block of a room, walls included. */
    static AABB box(SiteRun run, SitePlan.Room room) {
        BlockPos corner = corner(run, room);
        int height = room.kind() == RoomKind.BOSS ? BOSS_HEIGHT : ROOM_HEIGHT;
        return new AABB(corner.getX(), corner.getY(), corner.getZ(), corner.getX() + room.width(),
                corner.getY() + height, corner.getZ() + room.width());
    }

    /** The plot, with room below and above for anything that got out of a room. */
    static AABB plotBox(SiteRun run) {
        BlockPos origin = origin(run);
        int side = SitePlan.GRID * SitePlan.PITCH + 1;
        return new AABB(origin.getX() - 16, 0, origin.getZ() - 16, origin.getX() + side + 16, 256,
                origin.getZ() + side + 16);
    }

    /** Where someone who comes in stands: in front of the entry's gate, looking away from it. */
    static BlockPos arrival(SiteRun run) {
        return corner(run, run.plan().rooms().get(0)).offset(8, 1, 5);
    }

    // --- chunks -------------------------------------------------------------

    static Set<Long> chunks(SiteRun run) {
        Set<Long> chunks = new LinkedHashSet<>();
        for (SitePlan.Room room : run.plan().rooms()) {
            BlockPos corner = corner(run, room);
            for (int x = corner.getX() >> 4; x <= corner.getX() + room.width() - 1 >> 4; x++) {
                for (int z = corner.getZ() >> 4; z <= corner.getZ() + room.width() - 1 >> 4; z++) {
                    chunks.add(BlockPos.asLong(x, 0, z));
                }
            }
        }
        return chunks;
    }

    /** Keeps the site's chunks loaded while it is built or taken down, or lets them go. */
    static void force(ServerLevel level, SiteRun run, boolean forced) {
        for (long chunk : chunks(run)) level.setChunkForced(BlockPos.getX(chunk), BlockPos.getZ(chunk), forced);
    }

    static boolean loaded(ServerLevel level, SiteRun run, boolean entitiesToo) {
        for (long chunk : chunks(run)) {
            int x = BlockPos.getX(chunk);
            int z = BlockPos.getZ(chunk);
            if (level.getChunkSource().getChunkNow(x, z) == null) return false;
            if (entitiesToo && !level.areEntitiesLoaded(ChunkPos.pack(x, z))) return false;
        }
        return true;
    }

    /** Whether one room's chunks and what lives in them are loaded. */
    static boolean loaded(ServerLevel level, SiteRun run, SitePlan.Room room) {
        BlockPos corner = corner(run, room);
        for (int x = corner.getX() >> 4; x <= corner.getX() + room.width() - 1 >> 4; x++) {
            for (int z = corner.getZ() >> 4; z <= corner.getZ() + room.width() - 1 >> 4; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null
                        || !level.areEntitiesLoaded(ChunkPos.pack(x, z))) return false;
            }
        }
        return true;
    }

    // --- building -----------------------------------------------------------

    /** Places one room. Returns false when its template is missing. */
    static boolean place(ServerLevel level, SiteRun run, int index) {
        SitePlan.Room room = run.plan().rooms().get(index);
        //? if >=26.3 {
        var templates = level.getStructureTemplateManager();
        //?} else {
        /*var templates = level.getStructureManager();
        *///?}
        Optional<StructureTemplate> template = templates.get(Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, room.kind().template()));
        if (template.isEmpty()) return false;
        Rotation rotation = Rotation.values()[room.turns()];
        BlockPos at = template.get().getZeroPositionWithTransform(corner(run, room), Mirror.NONE, rotation);
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation)
                .addProcessor(PuzzleSeedProcessor.salted(run.seed + index));
        template.get().placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
        return true;
    }

    /** Cuts the doorways, hangs the doors and sets up what the templates leave open. */
    static void finish(ServerLevel level, SiteRun run) {
        for (SitePlan.Door door : run.plan().doors()) {
            boolean open = door.from() == 0;
            Direction across = door.alongX() ? Direction.EAST : Direction.SOUTH;
            Direction facing = door.alongX() ? Direction.NORTH : Direction.EAST;
            for (int slide = -1; slide <= 1; slide++) {
                BlockPos foot = origin(run).offset(door.x(), 1, door.z()).relative(across, slide);
                BlockState leaf = ModBlocks.SEALED_DOOR.get().defaultBlockState()
                        .setValue(SealedDoorBlock.FACING, facing).setValue(SealedDoorBlock.OPEN, open);
                level.setBlock(foot, leaf.setValue(SealedDoorBlock.HALF, DoubleBlockHalf.LOWER), QUIET);
                level.setBlock(foot.above(), leaf.setValue(SealedDoorBlock.HALF, DoubleBlockHalf.UPPER), QUIET);
            }
        }
        List<SitePlan.Room> rooms = run.plan().rooms();
        for (int i = 0; i < rooms.size(); i++) {
            for (BlockEntity found : blockEntities(level, run, rooms.get(i))) {
                if (found instanceof RuinSpawnerBlockEntity spawner) {
                    spawner.prepare(RunRules.guardianTier(run.tier), 0, box(run, rooms.get(i)));
                } else if (found instanceof VaultCacheBlockEntity cache) {
                    cache.prepare(table(cache.lootTable(), run.tier), run.seed ^ run.id * 0x9E3779B97F4A7C15L);
                }
            }
        }
    }

    /** The side and boss caches have one table per tier; the keycard's has one for all. */
    static String table(String authored, int tier) {
        return authored.endsWith("sealed_site_side") || authored.endsWith("sealed_site_boss")
                ? authored + "_t" + tier : authored;
    }

    static void openDoors(ServerLevel level, SiteRun run, int room) {
        for (SitePlan.Door door : run.plan().doorsFrom(room)) {
            Direction across = door.alongX() ? Direction.EAST : Direction.SOUTH;
            for (int slide = -1; slide <= 1; slide++) {
                BlockPos foot = origin(run).offset(door.x(), 1, door.z()).relative(across, slide);
                for (BlockPos at : new BlockPos[] {foot, foot.above()}) {
                    BlockState state = level.getBlockState(at);
                    if (state.getBlock() instanceof SealedDoorBlock && !state.getValue(SealedDoorBlock.OPEN)) {
                        level.setBlock(at, state.setValue(SealedDoorBlock.OPEN, true), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    /** Whether the doors out of a room are open. */
    static boolean doorsOpen(ServerLevel level, SiteRun run, int room) {
        for (SitePlan.Door door : run.plan().doorsFrom(room)) {
            BlockState state = level.getBlockState(origin(run).offset(door.x(), 1, door.z()));
            if (state.getBlock() instanceof SealedDoorBlock && !state.getValue(SealedDoorBlock.OPEN)) return false;
        }
        return true;
    }

    static List<BlockEntity> blockEntities(ServerLevel level, SiteRun run, SitePlan.Room room) {
        AABB box = box(run, room);
        List<BlockEntity> found = new ArrayList<>();
        for (int x = (int) box.minX >> 4; x <= (int) box.maxX - 1 >> 4; x++) {
            for (int z = (int) box.minZ >> 4; z <= (int) box.maxZ - 1 >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (box.contains(Vec3.atCenterOf(entity.getBlockPos()))) found.add(entity);
                }
            }
        }
        return found;
    }

    // --- clearing -----------------------------------------------------------

    static void clear(ServerLevel level, SiteRun run, SitePlan.Room room) {
        AABB box = box(run, room);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockEntity entity : blockEntities(level, run, room)) level.removeBlockEntity(entity.getBlockPos());
        for (BlockPos at : BlockPos.betweenClosed((int) box.minX, (int) box.minY, (int) box.minZ,
                (int) box.maxX - 1, (int) box.maxY - 1, (int) box.maxZ - 1)) {
            if (!level.getBlockState(at).isAir()) level.setBlock(at, air, QUIET);
        }
    }
}
