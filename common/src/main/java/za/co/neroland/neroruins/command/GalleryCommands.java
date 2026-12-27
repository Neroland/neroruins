package za.co.neroland.neroruins.command;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
//? if <26.4 {
/*import net.minecraft.commands.SharedSuggestionProvider;
*///?}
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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.gate.PrecursorGateBlockEntity;
import za.co.neroland.neroruins.gate.PrecursorGates;
import za.co.neroland.neroruins.guardian.WardenSentinel;
import za.co.neroland.neroruins.lattice.GlyphStoneBlock;
import za.co.neroland.neroruins.lore.LogCatalog;
import za.co.neroland.neroruins.puzzle.BallastPlateBlock;
import za.co.neroland.neroruins.puzzle.BallastPuzzle;
import za.co.neroland.neroruins.puzzle.PuzzleSeedProcessor;
import za.co.neroland.neroruins.puzzle.SealedDoorBlock;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.registry.ModEntities;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.relic.RelicFamily;
import za.co.neroland.neroruins.relic.RolledRelicItem;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;
import za.co.neroland.neroruins.worldgen.palette.HostPaletteProcessor;
import za.co.neroland.nerolandcore.command.CommandArguments;

/**
 * {@code /neroruins gallery [family]} and {@code /neroruins gallery clear [family]} (operator, creative, player
 * only): builds a labelled showcase next to the player of everything NeroRuins adds — every block floating for
 * inspection, the eight Ballast Plate targets, the Sentinel marks, a Precursor Gate that leads
 * nowhere with a Warden Sentinel beside it, every item in frames (including the nine relics
 * and a readable data shard, the three Precursor relics and one Starlog per trail world), and structure templates placed with the generation processors, so each hub holds a
 * working sealed vault and puzzle. Built in a world with a host palette ({@code neroruins:host_palette}), the
 * templates take that world's stone, ice or regolith, as they do when they generate there. With no family it places the bunker and puzzle-room templates; naming a family
 * ({@link GalleryLayout#FAMILIES}, or {@code precursor_trail} for the Mars rover wreck and the Pluto Origin Vault)
 * places that family's templates instead. {@code clear} with the same argument
 * empties the same footprint (blocks and non-player entities) so a rebuild never stacks. Showcase vaults are
 * detached from the world's per-structure counts.
 */
public final class GalleryCommands {
    private static final int FLOAT_ABOVE = 3;

    private GalleryCommands() { }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal("neroruins").then(
                LiteralArgumentBuilder.<CommandSourceStack>literal("gallery")
                        // Only a permission check here (26.4 refuses any other requirement); build and clear refuse a
                        // caller that is not a creative player themselves.
                        .requires(operator())
                        .executes(context -> safely(context.getSource(), "gallery",
                                () -> build(context.getSource(), Optional.empty())))
                        .then(LiteralArgumentBuilder.<CommandSourceStack>literal("clear")
                                .executes(context -> safely(context.getSource(), "gallery clear",
                                        () -> clear(context.getSource(), Optional.empty())))
                                .then(family().executes(context -> safely(context.getSource(), "gallery clear",
                                        () -> clear(context.getSource(), family(context))))))
                        .then(family().executes(context -> safely(context.getSource(), "gallery",
                                () -> build(context.getSource(), family(context)))))));
    }

    private static final SuggestionProvider<CommandSourceStack> FAMILY_SUGGESTIONS = (context, builder) ->
            //? if >=26.4 {
            net.minecraft.commands.suggestions.SuggestionContext.suggest(
                    GalleryLayout.familiesPresent(templatePaths(context.getSource().getLevel())), builder);
            //?} else {
            /*SharedSuggestionProvider.suggest(GalleryLayout.familiesPresent(templatePaths(context.getSource().getLevel())),
                    builder);
            *///?}

    private static RequiredArgumentBuilder<CommandSourceStack, String> family() {
        return RequiredArgumentBuilder.<CommandSourceStack, String>argument("family", CommandArguments.word())
                .suggests(CommandArguments.suggest(FAMILY_SUGGESTIONS));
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
        //? if >=26.4 {
        return Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(
                net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
        //?} else {
        /*return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
        *///?}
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
            if (item == ModItems.STARLOG.get()) {
                // One Starlog per trail world, in trail order, so every recorded world reads in the frames.
                for (za.co.neroland.neroruins.trail.TrailWorld world : za.co.neroland.neroruins.trail.TrailWorld.values()) {
                    items.add(za.co.neroland.neroruins.item.StarlogItem.of(world));
                }
                continue;
            }
            if (item instanceof RolledRelicItem) {
                items.add(rolledRelic(item));
                continue;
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

    /** A rolled relic with bonuses to read, the same one every time. */
    private static ItemStack rolledRelic(Item item) {
        for (RelicFamily family : RelicFamily.values()) {
            if (ModItems.rolledRelic(family).get() == item) {
                return RolledRelicItem.create(family, family.ordinal() + 1L, 3 + family.ordinal() % 3);
            }
        }
        return new ItemStack(item);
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
            showOnly(level, at);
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

        sealedSite(level, origin);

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

        // Every structure piece, processed as generation does: jigsaw blocks resolved, the host world's palette
        // applied (so a gallery built on another world shows that world's look), puzzles seeded.
        StructurePlaceSettings settings = pieceSettings();
        List<GalleryLayout.Placement> placements = showcase.plan().templates();
        for (int i = 0; i < placements.size(); i++) {
            GalleryLayout.Placement placement = placements.get(i);
            BlockPos at = origin.offset(placement.x(), placement.y(), placement.z());
            showcase.templates().get(i).placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
            GalleryLayout.Piece piece = placement.piece();
            for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(piece.sizeX() - 1, piece.sizeY() - 1, piece.sizeZ() - 1))) {
                if (level.getBlockEntity(pos) instanceof VaultCacheBlockEntity cache) cache.demonstrationOnly();
                showOnly(level, pos);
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

    /** A gate in the gallery is for show: it never opens a site. */
    private static void showOnly(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof PrecursorGateBlockEntity gate) gate.exhibitOnly();
    }

    /** The open gate, the Warden, the five keys, the rolled relics and the bench. Nothing here starts a run or a fight. */
    private static void sealedSite(ServerLevel level, BlockPos origin) {
        int z = GalleryLayout.SITE_ROW_Z;
        PrecursorGates.buildExhibit(level, origin.offset(GalleryLayout.GATE_X, 0, z), Direction.NORTH,
                (pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        label(level, origin.offset(GalleryLayout.GATE_X, 5, z), Component.translatable("command.neroruins.gallery.label.gate"));

        poseWarden(level, origin.offset(GalleryLayout.WARDEN_X, 1, z), 180.0F);
        label(level, origin.offset(GalleryLayout.WARDEN_X, 5, z), Component.translatable("command.neroruins.gallery.label.warden"));

        List<ItemStack> shown = new ArrayList<>();
        ModItems.EXPEDITION_KEYS.forEach(key -> shown.add(new ItemStack(key.get())));
        ModItems.ROLLED_RELICS.forEach(relic -> shown.add(rolledRelic(relic.get())));
        for (int i = 0; i < GalleryLayout.SITE_WALL_FRAMES; i++) {
            for (int y = 1; y <= 3; y++) {
                level.setBlock(origin.offset(GalleryLayout.SITE_WALL_X + i, y, z),
                        ModBlocks.LATTICEWORK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            ItemFrame frame = new ItemFrame(level, origin.offset(GalleryLayout.SITE_WALL_X + i, 2, z - 1), Direction.NORTH);
            frame.setItem(shown.get(i));
            level.addFreshEntity(frame);
        }
        label(level, origin.offset(GalleryLayout.SITE_WALL_X + 2, 4, z - 1),
                Component.translatable("command.neroruins.gallery.label.keys"));
        label(level, origin.offset(GalleryLayout.SITE_WALL_X + 6, 4, z - 1),
                Component.translatable("command.neroruins.gallery.label.rolled_relics"));
        level.setBlock(origin.offset(GalleryLayout.BENCH_X, 1, z), ModBlocks.RELIC_BENCH.get().defaultBlockState(),
                Block.UPDATE_CLIENTS);
    }

    /**
     * A Warden Sentinel standing still. Without AI it never looks for a target, shows no boss bar and takes no arena,
     * and it cannot be hurt, so nothing about a visitor is ever noted.
     */
    public static void poseWarden(ServerLevel level, BlockPos at, float yaw) {
        WardenSentinel warden = ModEntities.WARDEN_SENTINEL.get().create(level, EntitySpawnReason.COMMAND);
        if (warden == null) return;
        warden.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0.0F);
        warden.setYHeadRot(yaw);
        warden.setYBodyRot(yaw);
        warden.setNoAi(true);
        warden.setSilent(true);
        warden.setPersistenceRequired();
        //? if >=26.3 {
        warden.setPermanentlyInvulnerable(true);
        //?} else {
        /*warden.setInvulnerable(true);
        *///?}
        level.addFreshEntity(warden);
    }

    /** The processors generation runs over a template, in the same order. */
    public static StructurePlaceSettings pieceSettings() {
        return new StructurePlaceSettings()
                .addProcessor(JigsawReplacementProcessor.INSTANCE).addProcessor(HostPaletteProcessor.INSTANCE)
                .addProcessor(PuzzleSeedProcessor.INSTANCE);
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

    private static void label(ServerLevel level, BlockPos pos, Component name) {
        ArmorStand stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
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
    }
}
