package za.co.neroland.neroruins.demo;

//? if >=26.3 {
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.command.GalleryCommands;
import za.co.neroland.neroruins.gate.PrecursorGates;
import za.co.neroland.neroruins.guardian.RuinSpawnerBlock;
import za.co.neroland.neroruins.guardian.Sentinel;
import za.co.neroland.neroruins.lattice.GlyphStoneBlock;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.registry.ModEntities;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.terminal.LogTerminalBlock;
import za.co.neroland.neroruins.terminal.LogTerminalBlockEntity;
import za.co.neroland.neroruins.trail.AtmosphereCoreBlock;
import za.co.neroland.neroruins.trail.AtmosphereCoreBlockEntity;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;

// NeroRuins' exhibit in a Neroland Core Nero Mods Demo world: six stops facing the path through the middle of the
// plot. North: a Lattice Temple spire with a running Atmosphere Core, the three Sentinels in a glass cell, and Log
// Terminals under the nine relics. South: the Glyph Lock and conduit puzzle rooms, cut open at the front and top,
// and between them an open Precursor Gate that leads nowhere, with a Warden Sentinel that cannot move or be hurt.
// The spire, the antenna and the rooms are the templates ruins generate from. Fixed offsets only. The vaults are
// exhibit copies: they pay out to everyone and store nothing about a visitor.
public final class NeroRuinsDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(33, 33);

    // The north stops face south across the path, the south stops face north.
    private static final int NORTH_FRONT = 12;
    private static final int SOUTH_FRONT = 19;

    private static final int ROOM_WIDTH = 11;
    private static final int ROOM_DEPTH = 13;
    private static final int ROOM_ROOF = 5;

    private static final List<String> LOGS = List.of("neroruins:earth.1", "neroruins:mars.1", "neroruins:lattice.1");

    public static void register() {
        try {
            DemoRegistry.register(new NeroRuinsDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroRuinsCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.neroruins.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "textures/item/directors_seal.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.neroruins.guide.1"),
                Component.translatable("demo.neroruins.guide.2"),
                Component.translatable("demo.neroruins.guide.3"),
                Component.translatable("demo.neroruins.guide.4"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        spire(ctx, 2);
        guardians(ctx, 13);
        logs(ctx, 22);
        puzzleRoom(ctx, "puzzle_glyph", 3);
        sign(ctx, "glyphs", 8, 5, SOUTH_FRONT);
        gate(ctx, 14);
        puzzleRoom(ctx, "puzzle_conduit", 19);
        sign(ctx, "conduits", 24, 5, SOUTH_FRONT);
    }

    // The spire faces north as generated, so it is turned round. Its loot chest gives way to a primed Atmosphere Core,
    // and the doorway is widened to show it.
    private static void spire(DemoBuildContext ctx, int x) {
        int north = NORTH_FRONT - 8;
        piece(ctx, "lattice_temple_spire_0", x, north, 9, 9, Rotation.CLOCKWISE_180);
        for (int dx = 3; dx <= 5; dx++) {
            for (int y = 1; y <= 3; y++) {
                ctx.set(ctx.at(x + dx, y, NORTH_FRONT - 2), Blocks.AIR.defaultBlockState());
            }
        }
        BlockPos core = ctx.at(x + 4, 1, NORTH_FRONT - 4);
        // Taken out first, so replacing the chest does not spill its loot on the floor.
        ctx.level().removeBlockEntity(core);
        ctx.set(core, ModBlocks.ATMOSPHERE_CORE.get().defaultBlockState().setValue(AtmosphereCoreBlock.ACTIVE, true));
        if (ctx.level().getBlockEntity(core) instanceof AtmosphereCoreBlockEntity atmosphere) {
            atmosphere.prime();
        }
        // The glyph posts that stand before a temple entrance.
        for (int dx = 0; dx <= 8; dx += 8) {
            ctx.set(ctx.at(x + dx, 1, NORTH_FRONT), ModBlocks.LATTICEWORK.get().defaultBlockState());
            ctx.set(ctx.at(x + dx, 2, NORTH_FRONT), ModBlocks.GLYPH_STONE.get().defaultBlockState()
                    .setValue(GlyphStoneBlock.GLYPH, 6));
            ctx.set(ctx.at(x + dx, 3, NORTH_FRONT), ModBlocks.LATTICEWORK.get().defaultBlockState());
            ctx.set(ctx.at(x + dx, 4, NORTH_FRONT), ModBlocks.RESONANCE_CRYSTAL_BLOCK.get().defaultBlockState());
        }
        sign(ctx, "spire", x + 4, 5, NORTH_FRONT);
    }

    // A closed cell, glass on three sides and above: the Sentinels walk and look about, but glass blocks their sight,
    // so they never pick a target, and nothing they do reaches the path. The Ruin Spawner in the floor is dormant.
    private static void guardians(DemoBuildContext ctx, int x) {
        int north = NORTH_FRONT - 6;
        BlockState wall = ModBlocks.LATTICEWORK.get().defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();
        for (int dx = 0; dx <= 6; dx++) {
            for (int dz = 0; dz <= 6; dz++) {
                boolean sideX = dx == 0 || dx == 6;
                boolean sideZ = dz == 0 || dz == 6;
                ctx.set(ctx.at(x + dx, 0, north + dz), sideX || sideZ ? wall
                        : ModBlocks.LATTICE_FLOOR.get().defaultBlockState());
                for (int y = 1; y <= 3; y++) {
                    if (sideX || sideZ) {
                        ctx.set(ctx.at(x + dx, y, north + dz), sideX && sideZ || dz == 0 ? wall : glass);
                    }
                }
                ctx.set(ctx.at(x + dx, 4, north + dz), sideX || sideZ ? wall : glass);
            }
        }
        ctx.set(ctx.at(x + 3, 0, north + 3), ModBlocks.RUIN_SPAWNER.get().defaultBlockState()
                .setValue(RuinSpawnerBlock.DORMANT, true));
        for (int i = 0; i < ModEntities.SENTINELS.size(); i++) {
            Sentinel sentinel = ModEntities.SENTINELS.get(i).get().create(ctx.level(), EntitySpawnReason.COMMAND);
            if (sentinel == null) {
                continue;
            }
            BlockPos at = ctx.at(x + 1 + i * 2, 1, north + (i == 1 ? 2 : 4));
            sentinel.snapTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
            sentinel.setPersistenceRequired();
            ctx.level().addFreshEntity(sentinel);
        }
        sign(ctx, "guardians", x + 3, 5, NORTH_FRONT);
    }

    // A Survey field wall: three Log Terminals to read, the nine relics in frames, a bunker's antenna behind.
    private static void logs(DemoBuildContext ctx, int x) {
        BlockState hull = ModBlocks.SURVEY_HULL.get().defaultBlockState();
        BlockState rusted = ModBlocks.RUSTED_SURVEY_HULL.get().defaultBlockState();
        for (int dx = 0; dx <= 8; dx++) {
            for (int z = NORTH_FRONT - 8; z <= NORTH_FRONT; z++) {
                ctx.set(ctx.at(x + dx, 0, z), hull);
            }
        }
        piece(ctx, "bunker_antenna_dish", x + 2, NORTH_FRONT - 8, 5, 5, Rotation.NONE);
        int wall = NORTH_FRONT - 3;
        for (int dx = 0; dx <= 8; dx++) {
            ctx.set(ctx.at(x + dx, 1, wall), rusted);
            ctx.set(ctx.at(x + dx, 2, wall), hull);
            ctx.set(ctx.at(x + dx, 3, wall), dx % 4 == 0 ? hull : rusted);
        }
        for (int i = 0; i < LOGS.size(); i++) {
            BlockPos at = ctx.at(x + 1 + i * 3, 1, wall);
            ctx.set(at, ModBlocks.LOG_TERMINAL.get().defaultBlockState()
                    .setValue(LogTerminalBlock.FACING, Direction.SOUTH));
            if (ctx.level().getBlockEntity(at) instanceof LogTerminalBlockEntity terminal) {
                terminal.showLog(LOGS.get(i));
            }
        }
        for (int i = 0; i < ModItems.RELICS.size() && i <= 8; i++) {
            ItemFrame frame = new ItemFrame(ctx.level(), ctx.at(x + i, 2, wall + 1), Direction.SOUTH);
            frame.setItem(new ItemStack(ModItems.RELICS.get(i).get()), false);
            ctx.level().addFreshEntity(frame);
        }
        sign(ctx, "logs", x + 4, 4, wall + 1);
    }

    // A puzzle room as it generates (entrance to the north), without its roof and front wall. The side walls step up
    // from the front, so the puzzle shows from the path.
    private static void puzzleRoom(DemoBuildContext ctx, String template, int x) {
        piece(ctx, template, x, SOUTH_FRONT, ROOM_WIDTH, ROOM_DEPTH, Rotation.NONE);
        for (int dx = 0; dx < ROOM_WIDTH; dx++) {
            for (int dz = 0; dz < ROOM_DEPTH; dz++) {
                ctx.set(ctx.at(x + dx, ROOM_ROOF, SOUTH_FRONT + dz), Blocks.AIR.defaultBlockState());
                boolean side = dx == 0 || dx == ROOM_WIDTH - 1;
                for (int y = 1; y < ROOM_ROOF; y++) {
                    BlockPos at = ctx.at(x + dx, y, SOUTH_FRONT + dz);
                    if (side ? y > 1 + dz / 2 : dz == 0) {
                        ctx.set(at, Blocks.AIR.defaultBlockState());
                    } else if (ctx.level().getBlockEntity(at) instanceof VaultCacheBlockEntity cache) {
                        cache.exhibitOnly();
                    }
                }
            }
        }
    }

    // The gate fills the gap between the two rooms, its core set into the floor; no key opens a site at it.
    private static void gate(DemoBuildContext ctx, int x) {
        int z = SOUTH_FRONT + 6;
        for (int dx = 0; dx <= 4; dx++) {
            for (int dz = 0; dz <= 8; dz++) {
                ctx.set(ctx.at(x + dx, 0, SOUTH_FRONT + dz), dx % 4 == 0 || dz % 8 == 0
                        ? ModBlocks.LATTICEWORK.get().defaultBlockState() : ModBlocks.LATTICE_FLOOR.get().defaultBlockState());
            }
        }
        PrecursorGates.buildExhibit(ctx.level(), ctx.at(x + 2, 0, z), Direction.NORTH, ctx::set);
        GalleryCommands.poseWarden(ctx.level(), ctx.at(x + 1, 1, SOUTH_FRONT + 3), 180.0F);
        sign(ctx, "gate", x + 2, 6, SOUTH_FRONT);
    }

    // One ruin template with the processors generation uses; x and z are its north-west corner after turning.
    private static void piece(DemoBuildContext ctx, String template, int x, int z, int sizeX, int sizeZ,
            Rotation rotation) {
        Identifier id = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, template);
        boolean turned = rotation == Rotation.CLOCKWISE_180;
        BlockPos at = ctx.at(turned ? x + sizeX - 1 : x, 0, turned ? z + sizeZ - 1 : z);
        ctx.level().getStructureTemplateManager().get(id).ifPresent(found -> found.placeInWorld(ctx.level(), at, at,
                GalleryCommands.pieceSettings().setRotation(rotation), RandomSource.create(0L), Block.UPDATE_CLIENTS));
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.neroruins." + stop + ".title"),
                Component.translatable("demo.neroruins." + stop + ".try")));
    }
}
//?}
