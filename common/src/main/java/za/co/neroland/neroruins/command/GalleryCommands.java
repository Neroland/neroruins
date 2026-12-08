package za.co.neroland.neroruins.command;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.lattice.GlyphStoneBlock;
import za.co.neroland.neroruins.lore.LogCatalog;
import za.co.neroland.neroruins.recovery.FrontierRecovery;
import za.co.neroland.neroruins.puzzle.BallastPlateBlock;
import za.co.neroland.neroruins.puzzle.BallastPuzzle;
import za.co.neroland.neroruins.puzzle.PuzzleSeedProcessor;
import za.co.neroland.neroruins.puzzle.SealedDoorBlock;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.registry.ModEntities;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity.GalleryRole;

/**
 * {@code /neroruins gallery [family]} and {@code /neroruins gallery clear [family]} (operator, creative, player
 * only): builds a labelled showcase next to the player of everything NeroRuins adds — every block floating for
 * inspection, the eight Ballast Plate targets, the Sentinel marks, every item in frames (including the nine relics
 * and a readable data shard), and structure templates placed with the generation processors, so each hub holds a
 * working sealed vault and puzzle. With no family it places the bunker and puzzle-room templates; naming a family
 * ({@link GalleryLayout#FAMILIES}) places that family's templates instead. {@code clear} with the same argument
 * empties the same footprint (blocks and non-player entities) so a rebuild never stacks. Showcase vaults are
 * detached from the world's per-structure counts.
 */
public final class GalleryCommands {
    private static final int FLOAT_ABOVE = 3;
    private static final String RECOVERY_OWNER = "neroruins.recovery_origin.";
    private static final String RECOVERY_MARKER = "neroruins.gallery_recovery_target";

    private GalleryCommands() { }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal("neroruins").then(
                LiteralArgumentBuilder.<CommandSourceStack>literal("gallery")
                        .requires(source -> source.getPlayer() != null && operator().test(source))
                        .executes(context -> safely(context.getSource(), "gallery",
                                () -> build(context.getSource(), Optional.empty())))
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal("recovery")
                                .executes(context -> safely(context.getSource(), "gallery recovery",
                                        () -> buildRecovery(context.getSource())))
                                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("clear")
                                        .executes(context -> safely(context.getSource(), "gallery recovery clear",
                                                () -> clearRecovery(context.getSource())))))
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal("clear")
                                .executes(context -> safely(context.getSource(), "gallery clear",
                                        () -> clear(context.getSource(), Optional.empty())))
                                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("recovery")
                                        .executes(context -> safely(context.getSource(), "gallery clear recovery",
                                                () -> clearRecovery(context.getSource()))))
                                .then(family().executes(context -> safely(context.getSource(), "gallery clear",
                                        () -> clear(context.getSource(), family(context))))))
                        .then(family().executes(context -> safely(context.getSource(), "gallery",
                                () -> build(context.getSource(), family(context)))))));
    }

    private static final SuggestionProvider<CommandSourceStack> FAMILY_SUGGESTIONS = (context, builder) ->
            SharedSuggestionProvider.suggest(GalleryLayout.familiesPresent(templatePaths(context.getSource().getLevel()))
                    .stream().filter(GalleryCommands::hasFamilyDependency),
                    builder);

    private static RequiredArgumentBuilder<CommandSourceStack, String> family() {
        return RequiredArgumentBuilder.<CommandSourceStack, String>argument("family", StringArgumentType.word())
                .suggests(FAMILY_SUGGESTIONS);
    }

    private static boolean hasFamilyDependency(String family) {
        return !"survey_lab".equals(family)
                || za.co.neroland.neroruins.platform.Services.PLATFORM.isModLoaded("nerospace");
    }

    private static Optional<String> family(CommandContext<CommandSourceStack> context) {
        return Optional.of(StringArgumentType.getString(context, "family"));
    }

    /** False (after telling the caller) when a named family has no templates in the loaded data. */
    private static boolean knownFamily(CommandSourceStack source, ServerLevel level, Optional<String> family) {
        if (family.isEmpty() || GalleryLayout.familiesPresent(templatePaths(level)).contains(family.get())) return true;
        source.sendFailure(Component.translatable("command.neroruins.gallery.unknown_family", family.get()));
        return false;
    }

    private static List<String> templatePaths(ServerLevel level) {
        return templateIds(level).stream().map(Identifier::getPath).toList();
    }

    private static List<Identifier> templateIds(ServerLevel level) {
        //? if >=26.3 {
        var manager = level.getStructureTemplateManager();
        //?} else {
        /*var manager = level.getStructureManager();
        *///?}
        return manager.listTemplates().filter(id -> NeroRuinsCommon.MOD_ID.equals(id.getNamespace()))
                .sorted(Comparator.comparing(Identifier::toString)).toList();
    }

    private static Predicate<CommandSourceStack> operator() {
        //? if >=1.21.11 {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
        //?} else {
        /*return source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS);
        *///?}
    }

    @FunctionalInterface
    private interface Body { int run(); }

    private static int safely(CommandSourceStack source, String name, Body body) {
        try {
            return body.run();
        } catch (RuntimeException failure) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] /neroruins {} failed ({})", name, failure.getClass().getName());
            source.sendFailure(Component.translatable("command.neroruins.gallery.failed"));
            return 0;
        }
    }

    private record Showcase(List<Block> blocks, List<ItemStack> items, List<Identifier> templateIds,
            List<StructureTemplate> templates, GalleryLayout.Plan plan) { }

    private static Showcase showcase(ServerLevel level, Optional<String> family) {
        List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (NeroRuinsCommon.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) blocks.add(block);
        }
        blocks.sort(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()));
        List<ItemStack> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!NeroRuinsCommon.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) continue;
            ItemStack stack = new ItemStack(item);
            if (item == ModItems.DATA_SHARD.get() && !LogCatalog.ids().isEmpty()) {
                za.co.neroland.neroruins.item.DataShardItem.setLogId(stack, LogCatalog.ids().get(0));
            }
            items.add(stack);
        }
        items.sort(Comparator.comparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
        //? if >=26.3 {
        var manager = level.getStructureTemplateManager();
        //?} else {
        /*var manager = level.getStructureManager();
        *///?}
        List<Identifier> ids = templateIds(level).stream()
                .filter(id -> GalleryLayout.shows(id.getPath(), family)).toList();
        List<StructureTemplate> templates = new ArrayList<>();
        List<GalleryLayout.Piece> pieces = new ArrayList<>();
        List<Identifier> placed = new ArrayList<>();
        for (Identifier id : ids) {
            var template = manager.get(id);
            if (template.isEmpty()) continue;
            var size = template.get().getSize();
            if (size.getX() < 1 || size.getY() < 1 || size.getZ() < 1) continue;
            templates.add(template.get());
            placed.add(id);
            pieces.add(new GalleryLayout.Piece(id.getPath(), size.getX(), size.getY(), size.getZ()));
        }
        int plates = BallastPuzzle.MAX - BallastPuzzle.MIN + 1;
        return new Showcase(blocks, items, placed, templates,
                GalleryLayout.plan(blocks.size(), plates, GlyphStoneBlock.GLYPHS, items.size(), pieces));
    }

    private static ServerPlayer creativePlayer(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !player.getAbilities().instabuild) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.creative_only"));
            return null;
        }
        return player;
    }

    private static int build(CommandSourceStack source, Optional<String> family) {
        ServerPlayer player = creativePlayer(source);
        if (player == null || !(player.level() instanceof ServerLevel level)) return 0;
        if (family.isPresent() && !hasFamilyDependency(family.get())) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.survey_needs_nerospace"));
            return 0;
        }
        if (!knownFamily(source, level, family)) return 0;
        BlockPos origin = player.blockPosition();
        Showcase showcase = showcase(level, family);
        GalleryLayout.Box box = showcase.plan().bounds();
        clearBox(level, origin, box);

        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                level.setBlock(origin.offset(x, 0, z), floor, Block.UPDATE_CLIENTS);
            }
        }

        // Every block, floating so all faces are visible.
        for (int i = 0; i < showcase.blocks().size(); i++) {
            BlockPos at = origin.offset(GalleryLayout.START_X + i * GalleryLayout.BLOCK_SPACING, FLOAT_ABOVE,
                    GalleryLayout.BLOCK_ROW_Z);
            BlockState state = showcase.blocks().get(i).defaultBlockState();
            level.setBlock(at, state, Block.UPDATE_CLIENTS);
            if (state.getBlock() instanceof SealedDoorBlock) {
                level.setBlock(at.above(), state.setValue(SealedDoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
            }
        }
        label(level, origin.offset(GalleryLayout.START_X, FLOAT_ABOVE + 1, GalleryLayout.BLOCK_ROW_Z),
                Component.translatable("command.neroruins.gallery.label.blocks"));

        // The eight Ballast Plate targets, as a puzzle solver would read them.
        for (int target = BallastPuzzle.MIN; target <= BallastPuzzle.MAX; target++) {
            BlockPos at = origin.offset(GalleryLayout.START_X + (target - 1) * GalleryLayout.PLATE_SPACING, 1,
                    GalleryLayout.PLATE_ROW_Z);
            level.setBlock(at, ModBlocks.BALLAST_PLATE.get().defaultBlockState().setValue(BallastPlateBlock.TARGET, target),
                    Block.UPDATE_CLIENTS);
            label(level, at.above(), Component.translatable("command.neroruins.gallery.label.plate", target));
        }
        label(level, origin.offset(GalleryLayout.START_X - 1, 3, GalleryLayout.PLATE_ROW_Z),
                Component.translatable("command.neroruins.gallery.label.plates"));

        // One of each Sentinel mark, inert, beside the plates.
        for (int i = 0; i < ModEntities.SENTINELS.size(); i++) {
            Entity entity = ModEntities.SENTINELS.get(i).get().create(level, EntitySpawnReason.COMMAND);
            if (!(entity instanceof Mob sentinel)) continue;
            BlockPos at = origin.offset(GalleryLayout.SENTINEL_START_X + i * GalleryLayout.PLATE_SPACING, 1,
                    GalleryLayout.PLATE_ROW_Z);
            sentinel.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
            sentinel.setNoAi(true);
            sentinel.setPersistenceRequired();
            level.addFreshEntity(sentinel);
        }
        label(level, origin.offset(GalleryLayout.SENTINEL_START_X, 4, GalleryLayout.PLATE_ROW_Z),
                Component.translatable("command.neroruins.gallery.label.sentinels"));

        // All sixteen Architect glyphs, the alphabet later puzzles draw their wall clues from.
        for (int glyph = 0; glyph < GlyphStoneBlock.GLYPHS; glyph++) {
            level.setBlock(origin.offset(GalleryLayout.START_X + glyph * GalleryLayout.GLYPH_SPACING, 2,
                    GalleryLayout.GLYPH_ROW_Z), ModBlocks.GLYPH_STONE.get().defaultBlockState()
                    .setValue(GlyphStoneBlock.GLYPH, glyph), Block.UPDATE_CLIENTS);
        }
        label(level, origin.offset(GalleryLayout.START_X - 1, 3, GalleryLayout.GLYPH_ROW_Z),
                Component.translatable("command.neroruins.gallery.label.glyphs"));

        // Every item in frames on a short wall.
        int columns = showcase.plan().frameColumns();
        for (int column = 0; column < columns; column++) {
            for (int row = 0; row < GalleryLayout.FRAME_ROWS; row++) {
                level.setBlock(origin.offset(GalleryLayout.START_X + column, 1 + row, GalleryLayout.ITEM_WALL_Z),
                        ModBlocks.SURVEY_HULL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (int i = 0; i < showcase.items().size(); i++) {
            BlockPos at = origin.offset(GalleryLayout.START_X + i / GalleryLayout.FRAME_ROWS,
                    GalleryLayout.FRAME_ROWS - i % GalleryLayout.FRAME_ROWS, GalleryLayout.ITEM_WALL_Z + 1);
            ItemFrame frame = new ItemFrame(level, at, Direction.SOUTH);
            frame.setItem(showcase.items().get(i).copy());
            level.addFreshEntity(frame);
        }
        label(level, origin.offset(GalleryLayout.START_X, GalleryLayout.FRAME_ROWS + 1, GalleryLayout.ITEM_WALL_Z + 1),
                Component.translatable("command.neroruins.gallery.label.items"));

        // Every structure piece, processed as generation does: jigsaw blocks resolved, puzzles seeded.
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .addProcessor(JigsawReplacementProcessor.INSTANCE).addProcessor(PuzzleSeedProcessor.INSTANCE);
        List<GalleryLayout.Placement> placements = showcase.plan().templates();
        for (int i = 0; i < placements.size(); i++) {
            GalleryLayout.Placement placement = placements.get(i);
            BlockPos at = origin.offset(placement.x(), placement.y(), placement.z());
            showcase.templates().get(i).placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
            GalleryLayout.Piece piece = placement.piece();
            for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(piece.sizeX() - 1, piece.sizeY() - 1, piece.sizeZ() - 1))) {
                if (level.getBlockEntity(pos) instanceof VaultCacheBlockEntity cache) cache.demonstrationOnly();
            }
            label(level, at.offset(piece.sizeX() / 2, piece.sizeY() + 1, -1),
                    Component.literal(showcase.templateIds().get(i).getPath()));
        }

        source.sendSuccess(() -> family.isEmpty()
                ? Component.translatable("command.neroruins.gallery.built", showcase.blocks().size(),
                        showcase.items().size(), placements.size())
                : Component.translatable("command.neroruins.gallery.built_family", showcase.blocks().size(),
                        showcase.items().size(), placements.size(), family.get()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int buildRecovery(CommandSourceStack source) {
        ServerPlayer player = creativePlayer(source);
        if (player == null || !(player.level() instanceof ServerLevel level)) return 0;
        if (!FrontierRecovery.nerospaceAvailable()) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.needs_nerospace"));
            return 0;
        }
        if (!FrontierRecovery.isMars(level)) {
            source.sendFailure(Component.translatable("message.neroruins.recovery.gallery_mars_only"));
            return 0;
        }
        Block floor = registeredBlock("nerospace", "station_floor");
        Block oxygen = registeredBlock("nerospace", "oxygen_generator");
        Block battery = registeredBlock("nerolandcore", "creative_battery");
        if (floor == Blocks.AIR || oxygen == Blocks.AIR || battery == Blocks.AIR) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.needs_equipment"));
            return 0;
        }
        var bounds = GalleryLayout.Recovery.BOUNDS;
        BlockPos origin = player.blockPosition();
        if (!level.isInWorldBounds(origin.offset(bounds.minX(), bounds.minY(), bounds.minZ()))
                || !level.isInWorldBounds(origin.offset(bounds.maxX(), bounds.maxY(), bounds.maxZ()))) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.bounds"));
            return 0;
        }
        for (BlockPos pos : BlockPos.betweenClosed(
                origin.offset(bounds.minX(), bounds.minY(), bounds.minZ()),
                origin.offset(bounds.maxX(), bounds.maxY(), bounds.maxZ()))) {
            if (!level.getBlockState(pos).isAir()) {
                source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.occupied",
                        pos.getX(), pos.getY(), pos.getZ()));
                return 0;
            }
        }
        var area = recoveryArea(origin);
        if (!level.getEntitiesOfClass(Entity.class, area, entity -> !entity.isRemoved()).isEmpty()) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.entities"));
            return 0;
        }
        var blocks = recoveryBlocks(origin, floor, oxygen, battery);
        var placed = new LinkedHashMap<BlockPos, BlockState>();
        BlockPos lab = recoveryPanel(origin, GalleryLayout.Recovery.LAB_X);
        BlockPos rover = recoveryPanel(origin, GalleryLayout.Recovery.ROVER_X);
        for (var entry : blocks.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            int flags = state.is(Blocks.LEVER) || state.is(battery) || state.is(oxygen)
                    ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS;
            if (!level.getBlockState(pos).isAir() || !level.setBlock(pos, state, flags)) {
                removeRecoveryBlocks(level, placed);
                source.sendFailure(Component.translatable("command.neroruins.gallery.failed"));
                return 0;
            }
            placed.put(pos, state);
        }
        if (!galleryPanel(level, lab, GalleryRole.LAB) || !galleryPanel(level, rover, GalleryRole.ROVER)) {
            removeRecoveryBlocks(level, placed);
            source.sendFailure(Component.translatable("command.neroruins.gallery.failed"));
            return 0;
        }
        BlockPos signal = lab.offset(GalleryLayout.Recovery.SIGNAL_X_OFFSET, 0, 0);
        BlockPos generator = recoveryGenerator(lab);
        recoveryLabel(level, origin, origin.offset(8, 4, 16), "gantry");
        recoveryLabel(level, origin, signal.above(2), "signal");
        recoveryLabel(level, origin, generator.south().above(2), "air");
        recoveryLabel(level, origin, generator.above(3), "generator");
        recoveryLabel(level, origin, lab.above(3), "lab");
        recoveryLabel(level, origin, rover.above(3), "rover").addTag(RECOVERY_MARKER);
        recoveryLabel(level, origin, recoveryDisplay(origin).above(2), "display");
        source.sendSuccess(() -> Component.translatable("command.neroruins.gallery.recovery.built"), false);
        return Command.SINGLE_SUCCESS;
    }

    private static AABB recoveryArea(BlockPos origin) {
        var bounds = GalleryLayout.Recovery.BOUNDS;
        return new AABB(origin.getX() + bounds.minX(), origin.getY() + bounds.minY(), origin.getZ() + bounds.minZ(),
                origin.getX() + bounds.maxX() + 1, origin.getY() + bounds.maxY() + 1, origin.getZ() + bounds.maxZ() + 1);
    }

    private static BlockPos recoveryPanel(BlockPos origin, int x) {
        return origin.offset(x, GalleryLayout.Recovery.Y, GalleryLayout.Recovery.Z);
    }

    private static BlockPos recoveryGenerator(BlockPos lab) {
        return lab.offset(GalleryLayout.Recovery.OXYGEN_X_OFFSET, 0, GalleryLayout.Recovery.OXYGEN_Z_OFFSET);
    }

    private static BlockPos recoveryDisplay(BlockPos origin) {
        return origin.offset(GalleryLayout.Recovery.DISPLAY_X, 1, GalleryLayout.Recovery.DISPLAY_Z);
    }

    /** One placement plan shared by build and clear. No empty-space position is ever written. */
    private static Map<BlockPos, BlockState> recoveryBlocks(BlockPos origin, Block floor, Block oxygen, Block battery) {
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        var bounds = GalleryLayout.Recovery.BOUNDS;
        BlockPos lab = recoveryPanel(origin, GalleryLayout.Recovery.LAB_X);
        BlockPos rover = recoveryPanel(origin, GalleryLayout.Recovery.ROVER_X);
        BlockState floorState = floor.defaultBlockState();
        BlockState hull = ModBlocks.SURVEY_HULL.get().defaultBlockState();
        BlockState rust = ModBlocks.RUSTED_SURVEY_HULL.get().defaultBlockState();
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                blocks.put(origin.offset(x, 0, z), x < 18 ? floorState : rust);
            }
        }
        // A two-tone strip leads from the station deck to the wreck without blocking the echo route.
        for (int x = 3; x <= 33; x++) {
            blocks.put(origin.offset(x, 0, 9), x < 18 ? hull : rust);
            if (x % 4 == 1) {
                blocks.put(origin.offset(x, 0, 8), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                blocks.put(origin.offset(x, 0, 10), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
            }
        }
        // Rear gantry leaves the lab open to the real NeroSpace oxygen field.
        for (int x = 3; x <= 15; x++) {
            blocks.put(origin.offset(x, 3, 16), hull);
            if (x == 3 || x == 15) {
                for (int y = 1; y <= 2; y++) blocks.put(origin.offset(x, y, 16), hull);
            } else if (x % 4 == 0) {
                blocks.put(origin.offset(x, 3, 16), Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        // Low open wreck gives the operator a clear approach to the Black Box.
        for (int dx : new int[] {-2, 2}) {
            for (int dz = -2; dz <= 3; dz++) {
                blocks.put(rover.offset(dx, 0, dz), rust);
                if (dz >= 0) blocks.put(rover.offset(dx, 1, dz), hull);
            }
            blocks.put(rover.offset(dx, 0, -3), hull);
        }
        blocks.put(rover.offset(0, 0, 3), rust);
        blocks.put(lab, ModBlocks.VAULT_CACHE.get().defaultBlockState());
        blocks.put(rover, ModBlocks.VAULT_CACHE.get().defaultBlockState());
        BlockPos signal = lab.offset(GalleryLayout.Recovery.SIGNAL_X_OFFSET, 0, 0);
        BlockPos generator = recoveryGenerator(lab);
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        blocks.put(signal, lever);
        blocks.put(generator.south(), lever);
        if (battery != Blocks.AIR) blocks.put(generator.east(), battery.defaultBlockState());
        if (oxygen != Blocks.AIR) blocks.put(generator, oxygen.defaultBlockState());
        blocks.put(recoveryDisplay(origin), ModBlocks.MARTIAN_TRACE_FOSSIL.get().defaultBlockState());
        return blocks;
    }

    private static ArmorStand recoveryLabel(ServerLevel level, BlockPos origin, BlockPos at, String key) {
        var marker = label(level, at, Component.translatable("command.neroruins.gallery.recovery." + key));
        marker.addTag(RECOVERY_OWNER + origin.asLong());
        return marker;
    }

    private static int removeRecoveryBlocks(ServerLevel level, Map<BlockPos, BlockState> blocks) {
        int removed = 0;
        var entries = new ArrayList<>(blocks.entrySet());
        // Remove attachments and machinery before the deck. Don't update unrelated neighboring shapes.
        for (int i = entries.size() - 1; i >= 0; i--) {
            var entry = entries.get(i);
            if (!entry.getValue().isAir() && level.getBlockState(entry.getKey()).is(entry.getValue().getBlock())
                    && level.setBlock(entry.getKey(), Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) removed++;
        }
        return removed;
    }

    private static Block registeredBlock(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(namespace, path)).orElse(Blocks.AIR);
    }

    private static boolean galleryPanel(ServerLevel level, BlockPos at, GalleryRole role) {
        if (!(level.getBlockEntity(at) instanceof VaultCacheBlockEntity cache)) return false;
        cache.setRecoveryGallery(role);
        return true;
    }

    /** A nearby gallery-only scanner target. The real Mars scan is unchanged outside the test range. */
    public static Optional<BlockPos> recoveryTarget(ServerLevel level, ServerPlayer player) {
        if (!player.getAbilities().instabuild || !FrontierRecovery.nerospaceAvailable()
                || !FrontierRecovery.isMars(level)) return Optional.empty();
        return level.getEntitiesOfClass(ArmorStand.class, player.getBoundingBox().inflate(36, 8, 36),
                GalleryCommands::isRecoveryMarker).stream().map(entity -> entity.blockPosition().below(3))
                .filter(pos -> level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null
                        && level.getBlockEntity(pos) instanceof VaultCacheBlockEntity cache
                        && cache.galleryRole() == GalleryRole.ROVER)
                .min(Comparator.comparingDouble(pos -> player.distanceToSqr(
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)));
    }

    private static boolean isRecoveryMarker(ArmorStand marker) {
        return hasRecoveryTag(marker, RECOVERY_MARKER);
    }

    private static boolean hasRecoveryTag(ArmorStand marker, String tag) {
        //? if >=26.3 {
        return marker.entityTags().contains(tag);
        //?} else {
        /*return marker.getTags().contains(tag);
        *///?}
    }

    private static int clearRecovery(CommandSourceStack source) {
        ServerPlayer player = creativePlayer(source);
        if (player == null || !(player.level() instanceof ServerLevel level)) return 0;
        BlockPos origin = player.blockPosition();
        if (!FrontierRecovery.isMars(level)) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.no_owned_range"));
            return 0;
        }
        var labels = level.getEntitiesOfClass(ArmorStand.class, recoveryArea(origin),
                marker -> hasRecoveryTag(marker, RECOVERY_OWNER + origin.asLong()));
        BlockPos lab = recoveryPanel(origin, GalleryLayout.Recovery.LAB_X);
        BlockPos rover = recoveryPanel(origin, GalleryLayout.Recovery.ROVER_X);
        if (labels.stream().noneMatch(marker -> isRecoveryMarker(marker)
                && marker.blockPosition().equals(rover.above(3)))
                || !(level.getBlockEntity(lab) instanceof VaultCacheBlockEntity labCache)
                || labCache.galleryRole() != GalleryRole.LAB
                || !(level.getBlockEntity(rover) instanceof VaultCacheBlockEntity roverCache)
                || roverCache.galleryRole() != GalleryRole.ROVER) {
            source.sendFailure(Component.translatable("command.neroruins.gallery.recovery.no_owned_range"));
            return 0;
        }
        int removed = removeRecoveryBlocks(level, recoveryBlocks(origin,
                registeredBlock("nerospace", "station_floor"), registeredBlock("nerospace", "oxygen_generator"),
                registeredBlock("nerolandcore", "creative_battery")));
        labels.forEach(Entity::discard);
        source.sendSuccess(() -> Component.translatable("command.neroruins.gallery.cleared", removed, labels.size()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int clear(CommandSourceStack source, Optional<String> family) {
        ServerPlayer player = creativePlayer(source);
        if (player == null || !(player.level() instanceof ServerLevel level)) return 0;
        if (!knownFamily(source, level, family)) return 0;
        int[] counts = clearBox(level, player.blockPosition(), showcase(level, family).plan().bounds());
        source.sendSuccess(() -> Component.translatable("command.neroruins.gallery.cleared", counts[0], counts[1]), false);
        return Command.SINGLE_SUCCESS;
    }

    /** Removes every entity but players, then every block, inside the gallery box. Returns {blocks, entities}. */
    private static int[] clearBox(ServerLevel level, BlockPos origin, GalleryLayout.Box box) {
        AABB area = new AABB(origin.getX() + box.minX(), origin.getY() + box.minY() - 1, origin.getZ() + box.minZ(),
                origin.getX() + box.maxX() + 1, origin.getY() + box.maxY() + 3, origin.getZ() + box.maxZ() + 1);
        int entities = 0;
        for (Entity entity : level.getEntitiesOfClass(Entity.class, area, entity -> !(entity instanceof Player))) {
            entity.discard();
            entities++;
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        int blocks = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(box.minX(), box.minY(), box.minZ()),
                origin.offset(box.maxX(), box.maxY(), box.maxZ()))) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, air, Block.UPDATE_CLIENTS);
                blocks++;
            }
        }
        return new int[] { blocks, entities };
    }

    private static ArmorStand label(ServerLevel level, BlockPos pos, Component name) {
        ArmorStand stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        // Invisible alone leaves a hitbox that catches clicks aimed down at the block under the label.
        var labelData = new net.minecraft.nbt.CompoundTag();
        labelData.putBoolean("Marker", true);
        //? if >=1.21.6 {
        stand.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                level.registryAccess(), labelData));
        //?} else {
        /*stand.load(labelData);
        *///?}
        stand.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        stand.setCustomName(name);
        stand.setCustomNameVisible(true);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        //? if >=26.3 {
        stand.setPermanentlyInvulnerable(true);
        //?} else {
        /*stand.setInvulnerable(true);
        *///?}
        level.addFreshEntity(stand);
        return stand;
    }
}
