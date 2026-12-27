package za.co.neroland.neroruins.run;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import za.co.neroland.neroruins.gate.ExpeditionKeyItem;
import za.co.neroland.neroruins.gate.PrecursorGateCoreBlock;
import za.co.neroland.neroruins.gate.PrecursorGates;
import za.co.neroland.neroruins.guardian.RuinSpawnerBlockEntity;
import za.co.neroland.neroruins.guardian.WardenSentinel;
import za.co.neroland.neroruins.puzzle.PuzzleUnlock;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.registry.ModEntities;
import za.co.neroland.neroruins.relic.RolledRelicItem;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;

/**
 * DEV ONLY: plays sealed sites from the key to the way out in a real game, with the player in survival: a beaten site,
 * a death, a fall, saving and leaving in the middle of a run, and taking the site down again. It fails on the first thing
 * that is not as it should be and takes pictures on the way. Run it with {@code ./gradlew :fabric:26.4.1:playSites}; it
 * does nothing unless that task sets {@code neroruins.sites.play}, and it is never part of the release jar.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SealedSiteClientGameTest implements FabricClientGameTest {
    private static final String LOG = "[sites] ";
    private static final BlockPos CORE = new BlockPos(0, -60, 0);
    /** Three different sites, with every kind of room between them. */
    private static final long[] SEEDS = {3L, 11L, 29L};

    private final Set<RoomKind> seen = new HashSet<>();
    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext game) {
        if (!Boolean.getBoolean("neroruins.sites.play")) return;
        this.context = game;
        game.getInput().resizeWindow(960, 540);
        world = game.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
            settings.setAllowCommands(true);
        }).create();
        game.waitTicks(40);
        act(this::prepare);

        if (part("1")) clear(1, SEEDS[0], true);
        if (part("4")) clear(4, SEEDS[1], true);
        if (part("5")) clear(5, SEEDS[2], true);
        if (part("death")) dieAndComeBack();
        if (part("left")) leaveThingsBehind();
        if (part("restart")) leaveTheGameInside();

        world.close();
        System.out.println(LOG + "finished");
    }

    /** With {@code -Psites=1,death} only those parts are played. */
    private static boolean part(String name) {
        String only = System.getProperty("neroruins.sites.only", "");
        return only.isBlank() || List.of(only.split(",")).contains(name);
    }

    // --- whole runs ---------------------------------------------------------

    private void clear(int tier, long seed, boolean pictures) {
        int clears = server(server -> row(server) == null ? 0 : row(server).clears());
        open(tier, seed);
        if (pictures) {
            act(server -> stand(server.overworld(), player(server), 0.5, -60, 7.5, 180.0F, -8.0F));
            game().waitTicks(30);
            picture("gate_tier_" + tier);
        }
        walkIn();
        SitePlan plan = server(server -> run(server).plan());
        throughTheDoor(plan);
        System.out.println(LOG + "tier " + tier + ": " + plan.rooms().stream().map(room -> room.kind().name()).toList()
                + " " + plan.twists());
        for (int i = 0; i < plan.rooms().size(); i++) {
            int index = i;
            SitePlan.Room room = plan.rooms().get(i);
            check(server(server -> reached(server.getLevel(SiteRuns.SITE), run(server), index)),
                    "room " + index + " " + room.kind() + " can be walked to");
            if (room.kind() != RoomKind.BOSS) {
                room(index, room, pictures && !plan.twists().contains(Twist.DARKNESS));
            }
        }
        boss(plan, tier, pictures);
        check(server(server -> row(server).clears()) == clears + 1, "the clear is counted once");
        check(server(server -> row(server).bestTier()) >= tier, "the best tier is kept");
        walkOut(plan);
        wait("the site is taken down", 3_000, server -> RunLedger.get(server).runs().isEmpty());
        act(server -> check(empty(server.getLevel(SiteRuns.SITE)), "nothing is left of the site"));
        check(!server(server -> server.overworld().getBlockState(CORE).getValue(PrecursorGateCoreBlock.OPEN)),
                "the gate has shut");
    }

    private void open(int tier, long seed) {
        act(server -> {
            ServerPlayer player = player(server);
            stand(server.overworld(), player, 0.5, -60, 5.5, 180.0F, 0.0F);
            player.setItemInHand(InteractionHand.MAIN_HAND, ExpeditionKeyItem.create(tier, seed));
            player.gameMode.useItemOn(player, server.overworld(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(CORE), Direction.SOUTH, CORE, false));
            check(player.getMainHandItem().isEmpty(), "the key is used up");
            check(run(server) != null, "the key opened a site");
        });
        wait("the gate opens", 600,
                server -> server.overworld().getBlockState(CORE).getValue(PrecursorGateCoreBlock.OPEN));
    }

    /** Through the veil with the forward key, as a player does it. */
    private void walkIn() {
        act(server -> stand(server.overworld(), player(server), 0.5, -60, 3.5, 180.0F, 0.0F));
        game().waitTicks(10);
        // The core and the ring's lower edge are a block high.
        act(server -> stand(server.overworld(), player(server), 0.5, -59, 1.0, 180.0F, 0.0F));
        game().getInput().holdKey(options -> options.keyUp);
        wait("the player goes in", 200, server -> SiteRuns.isSite(player(server).level()));
        game().getInput().releaseKey(options -> options.keyUp);
        game().waitFor(mc -> mc.level != null && mc.level.dimension() == SiteRuns.SITE, 200);
        game().waitTicks(60);
        act(server -> check(player(server).blockPosition().closerThan(SitePlacer.arrival(run(server)), 3.0),
                "the player stands in the entry"));
    }

    /** Out of the entry with the forward key: a door that is open lets a player through. */
    private void throughTheDoor(SitePlan plan) {
        SitePlan.Door door = plan.doorsFrom(0).get(0);
        SitePlan.Room next = plan.rooms().get(door.to());
        SitePlan.Room entry = plan.rooms().get(0);
        // The side of the wall the entry is on.
        int side = door.alongX() ? Integer.signum(entry.minZ() + 8 - door.z()) : Integer.signum(entry.minX() + 8 - door.x());
        act(server -> {
            BlockPos at = SitePlacer.origin(run(server)).offset(door.x(), 1, door.z());
            Direction in = door.alongX() ? side > 0 ? Direction.NORTH : Direction.SOUTH
                    : side > 0 ? Direction.WEST : Direction.EAST;
            BlockPos from = at.relative(in.getOpposite(), 2);
            stand(server.getLevel(SiteRuns.SITE), player(server), from.getX() + 0.5, from.getY(), from.getZ() + 0.5,
                    in.toYRot(), 0.0F);
        });
        game().waitTicks(10);
        game().getInput().holdKey(options -> options.keyUp);
        wait("the player walks through the door", 100, server ->
                SitePlacer.box(run(server), next).deflate(1.0, 0.0, 1.0).contains(player(server).position()));
        game().getInput().releaseKey(options -> options.keyUp);
    }

    private void room(int index, SitePlan.Room room, boolean pictures) {
        act(server -> into(server, room));
        game().waitTicks(25);
        if (pictures && seen.add(room.kind())) {
            // From one side across the room.
            BlockPos corner = server(server -> SitePlacer.corner(run(server), room));
            act(server -> stand(server.getLevel(SiteRuns.SITE), player(server), corner.getX() + 8.5, corner.getY() + 1,
                    corner.getZ() + 1.5, 0.0F, 5.0F));
            game().waitTicks(20);
            picture("room_" + room.kind().name().toLowerCase(Locale.ROOT));
        }
        switch (room.kind().role()) {
            case GUARD -> {
                check(server(server -> !SitePlacer.doorsOpen(server.getLevel(SiteRuns.SITE), run(server), index))
                        || server(server -> run(server).plan().doorsFrom(index).isEmpty()), "a guard room starts shut");
                wait("the guard room is beaten", 1_500, server -> {
                    into(server, room);
                    kill(server, room);
                    return SiteRun.has(run(server).open, index);
                });
            }
            case LOCK -> {
                check(server(server -> run(server).plan().doorsFrom(index).isEmpty()
                        || !SitePlacer.doorsOpen(server.getLevel(SiteRuns.SITE), run(server), index)),
                        room.kind() + " starts shut");
                act(server -> PuzzleUnlock.open(server.getLevel(SiteRuns.SITE),
                        SitePlacer.corner(run(server), room).offset(8, 1, 8), player(server)));
                wait("the doors after " + room.kind() + " open", 100, server -> SiteRun.has(run(server).open, index));
            }
            case SIDE -> {
                if (room.kind() == RoomKind.RELIC) {
                    // The socket that takes an archive tablet opens the shrine.
                    act(server -> PuzzleUnlock.open(server.getLevel(SiteRuns.SITE),
                            SitePlacer.corner(run(server), room).offset(8, 2, 8), player(server)));
                }
                loot(room);
            }
            default -> { }
        }
    }

    /** Opens the room's cache by hand and checks that something came out of it. */
    private void loot(SitePlan.Room room) {
        List<BlockPos> caches = server(server -> SitePlacer.blockEntities(server.getLevel(SiteRuns.SITE), run(server), room)
                .stream().filter(VaultCacheBlockEntity.class::isInstance).map(BlockEntity::getBlockPos).toList());
        check(!caches.isEmpty(), room.kind() + " has a cache");
        BlockPos cache = caches.get(caches.size() - 1);
        // Pockets full of earlier finds would leave the rewards waiting in the cache.
        act(server -> player(server).getInventory().clearContent());
        act(server -> {
            ServerPlayer player = player(server);
            ServerLevel site = server.getLevel(SiteRuns.SITE);
            BlockState state = site.getBlockState(cache);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos at = cache.relative(side);
                if (site.getBlockState(at).getCollisionShape(site, at).isEmpty()) {
                    stand(site, player, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, side.getOpposite().toYRot(), 20.0F);
                    break;
                }
            }
            player.gameMode.useItemOn(player, site, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(cache), Direction.UP, cache, false));
            check(!state.isAir(), "the cache still stands");
        });
        game().waitTicks(10);
        check(game().computeOnClient(mc -> mc.gui.screen() != null), "the cache of " + room.kind() + " opens");
        act(server -> player(server).containerMenu.clickMenuButton(player(server), 0));
        game().waitTicks(10);
        // A screen is laid out for the window, so the window takes the picture's size.
        game().getInput().resizeWindow(1920, 1080);
        game().waitTicks(5);
        picture("cache_" + room.kind().name().toLowerCase(Locale.ROOT));
        game().getInput().resizeWindow(960, 540);
        act(server -> player(server).closeContainer());
        game().waitTicks(10);
        check(server(server -> items(player(server))) > 0, "the cache of " + room.kind() + " gave something");
    }

    private void boss(SitePlan plan, int tier, boolean pictures) {
        SitePlan.Room room = plan.rooms().get(plan.bossIndex());
        act(server -> check(!exitGate(server).getValue(PrecursorGateCoreBlock.OPEN), "the way out behind the Warden is shut"));
        act(server -> into(server, room));
        wait("the Warden wakes", 200, server -> warden(server) != null);
        for (double left : new double[] {0.95, 0.6, 0.25}) {
            act(server -> {
                WardenSentinel warden = warden(server);
                warden.setHealth((float) (warden.getMaxHealth() * left));
                BlockPos corner = SitePlacer.corner(run(server), room);
                stand(server.getLevel(SiteRuns.SITE), player(server), corner.getX() + 16.5, corner.getY() + 1,
                        corner.getZ() + 6.5, 0.0F, 0.0F);
            });
            // The Warden hits hard enough to kill a player without armour in a few blows.
            for (int i = 0; i < 10; i++) {
                game().waitTicks(10);
                act(server -> harden(player(server)));
            }
            if (pictures && tier == 1) {
                // On the open floor in the middle, clear of pillars and the cache.
                act(server -> {
                    BlockPos corner = SitePlacer.corner(run(server), room);
                    WardenSentinel warden = warden(server);
                    warden.snapTo(corner.getX() + 16.5, corner.getY() + 1, corner.getZ() + 16.5, 180.0F, 0.0F);
                    warden.setYBodyRot(180.0F);
                    warden.setYHeadRot(180.0F);
                    stand(server.getLevel(SiteRuns.SITE), player(server), corner.getX() + 15.0, corner.getY() + 1,
                            corner.getZ() + 10.5, -14.0F, -8.0F);
                });
                game().waitTicks(4);
                picture("warden_" + (int) (left * 100));
            }
        }
        act(server -> {
            WardenSentinel warden = warden(server);
            warden.setHealth(1.0F);
            warden.hurtServer(server.getLevel(SiteRuns.SITE), server.getLevel(SiteRuns.SITE).damageSources()
                    .playerAttack(player(server)), 1_000.0F);
        });
        wait("the site is won", 100, server -> run(server).won());
        act(server -> {
            check(exitGate(server).getValue(PrecursorGateCoreBlock.OPEN), "the way out opens");
            check(player(server).getInventory().contains(stack -> stack.getItem() instanceof RolledRelicItem),
                    "the Warden leaves a relic");
        });
        loot(room);
        if (pictures && tier == 1) {
            act(server -> {
                BlockPos corner = SitePlacer.corner(run(server), room);
                stand(server.getLevel(SiteRuns.SITE), player(server), corner.getX() + 16.5, corner.getY() + 1,
                        corner.getZ() + 23.5, 0.0F, -5.0F);
            });
            game().waitTicks(30);
            picture("way_out");
        }
    }

    private void walkOut(SitePlan plan) {
        act(server -> {
            BlockPos corner = SitePlacer.corner(run(server), plan.rooms().get(plan.bossIndex()));
            stand(server.getLevel(SiteRuns.SITE), player(server), corner.getX() + 16.5, corner.getY() + 1,
                    corner.getZ() + 29.5, 0.0F, 0.0F);
        });
        wait("the player goes home", 200, server -> !SiteRuns.isSite(player(server).level()));
        atTheGate();
    }

    private void atTheGate() {
        act(server -> {
            check(player(server).level() == server.overworld(), "the player is back in the world they came from");
            check(player(server).blockPosition().closerThan(CORE, 6.0), "the player stands at the gate, not "
                    + player(server).blockPosition().toShortString());
        });
        game().waitFor(mc -> mc.level != null && mc.level.dimension() != SiteRuns.SITE, 200);
        game().waitTicks(20);
    }

    // --- things that go wrong ----------------------------------------------

    private void dieAndComeBack() {
        open(2, 77L);
        walkIn();
        act(server -> {
            ServerPlayer player = player(server);
            BlockPos entry = SitePlacer.arrival(run(server));
            stand(server.getLevel(SiteRuns.SITE), player, entry.getX() + 0.5, 20, entry.getZ() + 0.5, 0.0F, 0.0F);
        });
        wait("a fall ends in the entry", 200, server ->
                player(server).blockPosition().closerThan(SitePlacer.arrival(run(server)), 3.0));
        act(server -> {
            ServerPlayer player = player(server);
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIAMOND, 17));
            player.getInventory().add(new ItemStack(Items.IRON_SWORD));
            player.removeAllEffects();
            player.setHealth(1.0F);
            player.hurtServer((ServerLevel) player.level(), player.level().damageSources().generic(), 1_000.0F);
        });
        game().waitTicks(20);
        act(server -> {
            check(player(server).isDeadOrDying(), "the player died");
            check(row(server).died, "the death is written down");
        });
        game().runOnClient(mc -> {
            mc.player.respawn();
            mc.setScreenAndShow(null);
        });
        wait("the player is back at the gate", 400, server -> player(server).isAlive() && !row(server).died);
        atTheGate();
        check(server(server -> items(player(server))) == 0, "the items stayed in the site");
        // Nobody goes back: the site closes by itself and what lay in it is handed over.
        act(server -> run(server).emptyTicks = 1_000_000);
        wait("the items come back", 3_000, server -> count(player(server), Items.DIAMOND) == 17
                && count(player(server), Items.IRON_SWORD) == 1);
        act(server -> check(row(server).heldStacks() == 0, "nothing is kept twice"));
        wait("the site is taken down", 3_000, server -> RunLedger.get(server).runs().isEmpty());
    }

    /** The Warden falls while the player lies dead, and the site closes on things that hold items and on a pet. */
    private void leaveThingsBehind() {
        open(2, 78L);
        walkIn();
        act(server -> {
            ServerPlayer player = player(server);
            player.getInventory().clearContent();
            BlockPos at = SitePlacer.arrival(run(server));
            summon(server, "chest_minecart", at, "{Items:[{Slot:0b,id:\"minecraft:emerald\",count:5}]}");
            summon(server, "item_frame", at.east(), "{Facing:1b,Item:{id:\"minecraft:clock\",count:1}}");
            summon(server, "armor_stand", at.west(), "{equipment:{head:{id:\"minecraft:golden_helmet\",count:1}}}");
            summon(server, "trident", at, "{pickup:1b,item:{id:\"minecraft:trident\",count:1}}");
            summon(server, "wolf", at, "{Owner:\"" + player.getUUID() + "\",Sitting:1b}");
        });
        game().waitTicks(20);
        act(server -> {
            ServerPlayer player = player(server);
            player.setHealth(1.0F);
            player.hurtServer((ServerLevel) player.level(), player.level().damageSources().generic(), 1_000.0F);
            WardenSentinel warden = ModEntities.WARDEN_SENTINEL.get().create(player.level(), EntitySpawnReason.COMMAND);
            warden.snapTo(player.position());
            WardenSentinel.defeatListener.accept((ServerLevel) player.level(), warden);
            check(run(server).won, "the site is won");
            check(row(server).heldStacks() >= 1, "the reward waits for the dead player");
        });
        game().waitTicks(20);
        game().runOnClient(mc -> {
            mc.player.respawn();
            mc.setScreenAndShow(null);
        });
        wait("the reward is handed over at the gate", 400, server -> player(server).isAlive() && relics(player(server)) == 1);
        act(server -> run(server).emptyTicks = 1_000_000);
        wait("what was left behind comes back", 3_000, server -> count(player(server), Items.EMERALD) == 5
                && count(player(server), Items.CLOCK) == 1 && count(player(server), Items.GOLDEN_HELMET) == 1
                && count(player(server), Items.TRIDENT) == 1);
        act(server -> check(server.overworld().getEntitiesOfClass(Wolf.class, new AABB(CORE).inflate(8.0)).size() == 1,
                "the pet is at the gate"));
        wait("the site is taken down", 3_000, server -> RunLedger.get(server).runs().isEmpty());
    }

    private static void summon(MinecraftServer server, String entity, BlockPos at, String data) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute in neroruins:sealed_site run"
                + " summon " + entity + " " + at.getX() + " " + at.getY() + " " + at.getZ() + " " + data);
    }

    private static int relics(ServerPlayer player) {
        int relics = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof RolledRelicItem) relics++;
        }
        return relics;
    }

    private void leaveTheGameInside() {
        open(3, 5L);
        walkIn();
        SitePlan plan = server(server -> run(server).plan());
        TestWorldSave save = world.getWorldSave();
        world.close();
        world = save.open();
        game().waitTicks(60);
        act(server -> {
            check(SiteRuns.isSite(player(server).level()), "the player is still in the site");
            check(run(server).isOpen() && run(server).plan().equals(plan), "the site is still the same one");
        });
        game().runOnClient(mc -> mc.player.connection.sendCommand("neroruins return"));
        wait("the command leads out", 200, server -> !SiteRuns.isSite(player(server).level()));
        atTheGate();
        // Closed while someone is inside, as at the end of the time.
        walkIn();
        act(server -> run(server).ticks = 10_000_000);
        wait("the end of the time leads out", 200, server -> !SiteRuns.isSite(player(server).level()));
        atTheGate();
        wait("the site is taken down", 3_000, server -> RunLedger.get(server).runs().isEmpty());
    }

    // --- helpers ------------------------------------------------------------

    private void prepare(MinecraftServer server) {
        ServerLevel level = server.overworld();
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer player = player(server);
        player.setGameMode(GameType.SURVIVAL);
        for (BlockPos at : BlockPos.betweenClosed(-12, -61, -12, 12, -61, 12)) {
            level.setBlockAndUpdate(at, Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
        for (BlockPos at : BlockPos.betweenClosed(-12, -60, -12, 12, -50, 12)) {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int u = -GateRing.HALF_WIDTH; u <= GateRing.HALF_WIDTH; u++) {
            for (int y = 0; y <= GateRing.HEIGHT; y++) {
                if (GateRing.isRing(u, y)) {
                    level.setBlockAndUpdate(CORE.offset(u, y, 0), ModBlocks.PRECURSOR_GATE_FRAME.get().defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(CORE, ModBlocks.PRECURSOR_GATE_CORE.get().defaultBlockState()
                .setValue(PrecursorGateCoreBlock.FACING, Direction.SOUTH));
        check(PrecursorGates.faults(level, CORE, Direction.SOUTH) == 0, "the ring is whole");
    }

    /** Strong enough to live through the test, still hurt and still moved by the twists. */
    private static void harden(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
    }

    private static void into(MinecraftServer server, SitePlan.Room room) {
        ServerPlayer player = player(server);
        SiteRun run = run(server);
        AABB box = SitePlacer.box(run, room).deflate(1.0);
        harden(player);
        if (box.contains(player.position())) return;
        ServerLevel site = server.getLevel(SiteRuns.SITE);
        BlockPos corner = SitePlacer.corner(run, room);
        for (BlockPos at : BlockPos.betweenClosed(corner.offset(2, 1, 2),
                corner.offset(room.width() - 3, 1, room.width() - 3))) {
            if (free(site, at) && !free(site, at.below())) {
                stand(site, player, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
                return;
            }
        }
        throw new AssertionError(LOG + "no place to stand in " + room.kind());
    }

    private static void kill(MinecraftServer server, SitePlan.Room room) {
        ServerLevel site = server.getLevel(SiteRuns.SITE);
        for (Monster monster : site.getEntitiesOfClass(Monster.class, SitePlacer.box(run(server), room), Entity::isAlive)) {
            monster.hurtServer(site, site.damageSources().playerAttack(player(server)), 1_000.0F);
        }
    }

    /** Whether the inside of a room can be walked to from the entry through doors that are open. */
    private static boolean reached(ServerLevel site, SiteRun run, int index) {
        AABB goal = SitePlacer.box(run, run.plan().rooms().get(index)).deflate(2.0, 0.0, 2.0);
        Deque<BlockPos> open = new ArrayDeque<>(List.of(SitePlacer.arrival(run)));
        Set<BlockPos> done = new HashSet<>(open);
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            if (goal.contains(Vec3.atCenterOf(at))) return true;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int y = -1; y <= 1; y++) {
                    BlockPos next = at.relative(side).above(y);
                    if (free(site, next) && !site.getBlockState(next.below()).getCollisionShape(site, next.below()).isEmpty()
                            && done.add(next)) {
                        open.add(next);
                    }
                }
            }
        }
        // What the floor looks like from above: walked, standable, blocked.
        BlockPos origin = SitePlacer.origin(run);
        for (int z = 0; z <= SitePlan.GRID * SitePlan.PITCH; z++) {
            StringBuilder line = new StringBuilder(LOG);
            for (int x = 0; x <= SitePlan.GRID * SitePlan.PITCH; x++) {
                BlockPos at = origin.offset(x, 1, z);
                line.append(done.contains(at) ? 'o' : free(site, at) ? '.' : '#');
            }
            System.out.println(line);
        }
        return false;
    }

    private static boolean free(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty();
    }

    private static boolean empty(ServerLevel site) {
        for (int x = 0; x <= SitePlan.GRID; x++) {
            for (int z = 0; z <= SitePlan.GRID; z++) {
                var chunk = site.getChunk(x, z);
                for (var section : chunk.getSections()) if (!section.hasOnlyAir()) return false;
                if (!chunk.getBlockEntities().isEmpty()) return false;
            }
        }
        return true;
    }

    private static BlockState exitGate(MinecraftServer server) {
        SiteRun run = run(server);
        return server.getLevel(SiteRuns.SITE).getBlockState(
                SitePlacer.corner(run, run.plan().rooms().get(run.plan().bossIndex())).offset(16, 0, 29));
    }

    private static WardenSentinel warden(MinecraftServer server) {
        return server.getLevel(SiteRuns.SITE).getEntitiesOfClass(WardenSentinel.class,
                SitePlacer.plotBox(run(server)), Entity::isAlive).stream().findFirst().orElse(null);
    }

    private static SiteRun run(MinecraftServer server) {
        return RunLedger.get(server).runs().stream().findFirst().orElse(null);
    }

    private static Traveller row(MinecraftServer server) {
        return RunLedger.get(server).traveller(player(server).getUUID());
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void stand(ServerLevel level, ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        player.teleportTo(level, x, y, z, Set.of(), yaw, pitch, true);
    }

    private static int items(ServerPlayer player) {
        int items = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) items += player.getInventory().getItem(i).getCount();
        return items;
    }

    private static int count(ServerPlayer player, net.minecraft.world.item.Item item) {
        return player.getInventory().countItem(item);
    }

    private ClientGameTestContext game() {
        return context;
    }

    private void wait(String what, int ticks, Predicate<MinecraftServer> done) {
        for (int i = 0; i < ticks; i += 5) {
            if (server(done::test)) {
                System.out.println(LOG + what + " (" + i + " ticks)");
                return;
            }
            context.waitTicks(5);
        }
        act(server -> {
            SiteRun run = run(server);
            ServerLevel site = server.getLevel(SiteRuns.SITE);
            System.out.println(LOG + "player " + player(server).position() + " health " + player(server).getHealth()
                    + " difficulty " + site.getDifficulty());
            if (run == null) return;
            System.out.println(LOG + run.phase + " awake " + Integer.toBinaryString(run.awake) + " open "
                    + Integer.toBinaryString(run.open));
            for (SitePlan.Room room : run.plan().rooms()) {
                for (BlockEntity found : SitePlacer.blockEntities(site, run, room)) {
                    if (found instanceof RuinSpawnerBlockEntity spawner) {
                        System.out.println(LOG + room.kind() + " spawner " + found.getBlockState() + " left " + spawner.budget());
                    }
                }
                for (Monster monster : site.getEntitiesOfClass(Monster.class, SitePlacer.box(run, room))) {
                    System.out.println(LOG + room.kind() + " " + monster);
                }
            }
        });
        check(false, what);
    }

    private static void check(boolean held, String what) {
        if (!held) throw new AssertionError(LOG + "not true: " + what);
    }

    private <T> T server(Function<MinecraftServer, T> work) {
        return world.getServer().computeOnServer(work::apply);
    }

    private void act(java.util.function.Consumer<MinecraftServer> work) {
        server(server -> {
            work.accept(server);
            return true;
        });
    }

    private void picture(String name) {
        boolean bare = context.computeOnClient(mc -> mc.gui.screen() == null);
        if (bare) context.runOnClient(mc -> mc.gui.hud.toggle());
        context.waitTicks(2);
        context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1920, 1080)
                .withDestinationDir(Path.of(System.getProperty("neroruins.sites.outDir"))));
        if (bare) context.runOnClient(mc -> mc.gui.hud.toggle());
    }
}
