package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
//? if >=1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.data.ClaimLedger;
import za.co.neroland.neroruins.gate.ExpeditionKeyItem;
import za.co.neroland.neroruins.gate.PrecursorGateCoreBlock;
import za.co.neroland.neroruins.guardian.RuinSpawnerBlock;
import za.co.neroland.neroruins.guardian.RuinSpawnerBlockEntity;
import za.co.neroland.neroruins.guardian.WardenSentinel;
import za.co.neroland.neroruins.progression.RuinDeeds;
import za.co.neroland.neroruins.progression.RuinMilestones;
import za.co.neroland.neroruins.puzzle.PuzzleUnlock;
import za.co.neroland.neroruins.registry.ModEntities;
import za.co.neroland.neroruins.relic.RolledRelicItem;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;
import za.co.neroland.neroruins.vault.VaultRewardService;

/**
 * Runs the sealed sites behind Precursor Gates, driven by the server tick. The server decides everything; the state
 * that has to outlive a restart is in {@link RunLedger}.
 *
 * <p>The order that keeps players and items safe: the way back is saved before a player is moved in; anyone found in
 * the sealed-site world without an open site of their own is put back; and a site is only taken down after everyone
 * is out and everything lying about has been stored for its owner. Nothing here is logged about a player.</p>
 */
public final class SiteRuns {
    public static final ResourceKey<Level> SITE = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "sealed_site"));
    /** On an item a player dropped by dying, followed by their place in the party. */
    private static final String OWNER_TAG = "neroruins_site_owner_";
    private static final String SCALED_TAG = "neroruins_site_scaled";
    private static final int CHECK_INTERVAL = 10;
    private static final int EFFECT_TICKS = 80;
    private static final int STEP_COOLDOWN = 40;
    private static final double DROP_REACH = 3.0;

    /** When a player last went through a gate, so nobody is sent straight back. Memory only. */
    private static final Map<UUID, Integer> STEPPED = new HashMap<>();
    private static int ticks;

    public enum Opened {
        OPENED("opened"), DISABLED("disabled"), PEACEFUL("peaceful"), TOO_MANY("too_many"), IN_USE("in_use"),
        ALREADY_OPEN("already_open"), INCOMPLETE("incomplete");

        private final String key;

        Opened(String key) {
            this.key = key;
        }

        public Component message() {
            return Component.translatable("message.neroruins.gate." + key);
        }
    }

    private SiteRuns() { }

    public static void init() {
        WardenSentinel.defeatListener = SiteRuns::wardenDown;
    }

    public static void serverStopped() {
        STEPPED.clear();
        ticks = 0;
    }

    public static boolean isSite(Level level) {
        return level.dimension() == SITE;
    }

    // --- opening ------------------------------------------------------------

    /** Opens a site behind the gate whose core stands at {@code core}. The caller has checked the ring. */
    public static Opened open(ServerPlayer player, ServerLevel level, BlockPos core, int tier, long seed) {
        MinecraftServer server = level.getServer();
        if (!NeroRuinsConfig.RUNS_ENABLED.get() || server.getLevel(SITE) == null || isSite(level)) return Opened.DISABLED;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return Opened.PEACEFUL;
        RunLedger ledger = RunLedger.get(server);
        if (at(level, core) != null) return Opened.IN_USE;
        int busy = 0;
        for (SiteRun run : ledger.runs()) {
            busy++;
            if (run.phase != SiteRun.Phase.CLEARING && !run.members.isEmpty()
                    && run.members.get(0).equals(player.getUUID())) {
                return Opened.ALREADY_OPEN;
            }
        }
        if (busy >= NeroRuinsConfig.RUNS_MAX_ACTIVE.get()) return Opened.TOO_MANY;
        SiteRun run = ledger.begin(tier, seed, new SiteRun.Gate(name(level), core.getX(), core.getY(), core.getZ()));
        run.members.add(player.getUUID());
        level.playSound(null, core, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        return Opened.OPENED;
    }

    /** The site behind a gate, while it is being built or is open. */
    @Nullable
    public static SiteRun at(ServerLevel level, BlockPos core) {
        for (SiteRun run : RunLedger.get(level.getServer()).runs()) {
            SiteRun.Gate gate = run.gate;
            if (run.phase != SiteRun.Phase.CLEARING && gate.x() == core.getX() && gate.y() == core.getY()
                    && gate.z() == core.getZ() && gate.dimension().equals(name(level))) {
                return run;
            }
        }
        return null;
    }

    private static String name(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    // --- going in and out ---------------------------------------------------

    /** A player walked through an open gate, from either side. */
    public static void step(ServerPlayer player, ServerLevel level, BlockPos core, Direction front) {
        if (player.isSpectator() || !player.isAlive()) return;
        Integer last = STEPPED.get(player.getUUID());
        if (last != null && ticks - last < STEP_COOLDOWN) return;
        STEPPED.put(player.getUUID(), ticks);
        if (isSite(level)) {
            home(player);
            return;
        }
        SiteRun run = at(level, core);
        if (run != null && run.phase == SiteRun.Phase.ACTIVE) enter(player, level, run, core, front);
    }

    private static void enter(ServerPlayer player, ServerLevel level, SiteRun run, BlockPos core, Direction front) {
        ServerLevel site = level.getServer().getLevel(SITE);
        if (site == null) return;
        if (!run.isMember(player.getUUID())) {
            if (run.partySize() >= NeroRuinsConfig.RUN_PARTY_SIZE.get()) {
                tell(player, Component.translatable("message.neroruins.gate.full"));
                return;
            }
            run.members.add(player.getUUID());
        }
        // The way back is stored before anything moves.
        RunLedger ledger = RunLedger.get(level.getServer());
        Traveller row = ledger.travellerOrNew(player.getUUID());
        boolean first = row.run != run.id;
        row.anchor = anchor(player, level, core, front);
        row.run = run.id;
        row.died = false;
        row.lastRun = System.currentTimeMillis();
        ledger.setDirty();

        BlockPos to = SitePlacer.arrival(run);
        move(player, site, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 180.0F, 0.0F);
        if (!first) return;
        player.sendSystemMessage(Component.translatable("message.neroruins.site.entered", run.tier)
                .withStyle(ChatFormatting.AQUA));
        for (Twist twist : run.plan().twists()) {
            player.sendSystemMessage(Component.translatable("message.neroruins.site.twist",
                    Component.translatable(twist.translationKey()),
                    Component.translatable(twist.translationKey() + ".tooltip")).withStyle(ChatFormatting.GRAY));
        }
    }

    /** A place to stand on the side of the gate the player came from, or else where they are. */
    private static Traveller.Anchor anchor(ServerPlayer player, ServerLevel level, BlockPos core, Direction front) {
        Vec3 look = player.getLookAngle();
        Direction out = look.x * front.getStepX() + look.z * front.getStepZ() > 0 ? front.getOpposite() : front;
        float yaw = out.toYRot();
        for (Direction side : new Direction[] {out, out.getOpposite()}) {
            for (int distance : new int[] {2, 1, 3}) {
                for (int y = 1; y >= -4; y--) {
                    BlockPos at = core.relative(side, distance).above(y);
                    if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)
                            && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                            && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                            && level.getFluidState(at).isEmpty()) {
                        return new Traveller.Anchor(name(level), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0.0F);
                    }
                }
            }
        }
        return new Traveller.Anchor(name(level), player.getX(), player.getY(), player.getZ(), yaw, 0.0F);
    }

    /** Puts a player back where they came from, or at the world's spawn when that is gone. */
    static void home(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        RunLedger ledger = RunLedger.get(server);
        Traveller row = ledger.traveller(player.getUUID());
        Traveller.Anchor anchor = row == null ? null : row.anchor;
        STEPPED.put(player.getUUID(), ticks);
        ServerLevel level = anchor == null ? null : level(server, anchor.dimension());
        if (level != null) {
            move(player, level, anchor.x(), anchor.y(), anchor.z(), anchor.yaw(), anchor.pitch());
        } else {
            toSpawn(player, server);
        }
        if (row != null) {
            // Only once the player is out.
            row.anchor = null;
            row.run = Traveller.NO_RUN;
            row.died = false;
            ledger.setDirty();
        }
    }

    /** Before a player's data is erased: afterwards nobody would know where to put them. */
    static void bringHome(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null && player.isAlive() && isSite(player.level())) home(player);
    }

    /** {@code /neroruins return}. Returns whether the player was in a site. */
    public static boolean leave(ServerPlayer player) {
        if (!isSite(player.level()) || !player.isAlive()) return false;
        home(player);
        return true;
    }

    @Nullable
    private static ServerLevel level(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private static void toSpawn(ServerPlayer player, MinecraftServer server) {
        //? if >=1.21.9 {
        var respawn = server.overworld().getRespawnData();
        ServerLevel level = server.getLevel(respawn.globalPos().dimension());
        if (level == null) level = server.overworld();
        BlockPos spawn = respawn.globalPos().pos();
        float yaw = respawn.yaw();
        //?} else {
        /*ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        float yaw = level.getSharedSpawnAngle();
        *///?}
        move(player, level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, yaw, 0.0F);
    }

    private static void move(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        player.stopRiding();
        //? if >=1.21.2 {
        player.teleportTo(level, x, y, z, java.util.Set.of(), yaw, pitch, true);
        //?} else {
        /*player.teleportTo(level, x, y, z, java.util.Set.of(), yaw, pitch);
        *///?}
        player.resetFallDistance();
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 0.7F);
    }

    // --- the tick -----------------------------------------------------------

    public static void tick(MinecraftServer server) {
        ticks++;
        ServerLevel site = server.getLevel(SITE);
        RunLedger ledger = RunLedger.get(server);
        watchTravellers(server, ledger);
        if (site == null) return;
        watchPlayers(site, ledger);
        for (SiteRun run : List.copyOf(ledger.runs())) {
            try {
                switch (run.phase) {
                    case BUILDING -> build(site, ledger, run);
                    case ACTIVE -> play(site, ledger, run);
                    case CLEARING -> clear(site, ledger, run);
                }
                ledger.setDirty();
            } catch (RuntimeException failure) {
                if (ticks % 200 == 0) {
                    NeroRuinsCommon.LOGGER.warn("[NeroRuins] A sealed site could not be updated ({})",
                            failure.getClass().getName());
                }
            }
        }
    }

    /** Whoever left a site another way: by dying, by a command or by a portal of another mod. */
    private static void watchTravellers(MinecraftServer server, RunLedger ledger) {
        boolean deliver = ticks % (CHECK_INTERVAL * 4) == 0;
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            Traveller row = ledger.traveller(player.getUUID());
            if (row == null || !player.isAlive() || isSite(player.level())) continue;
            if (row.died) {
                home(player);
                tell(player, Component.translatable("message.neroruins.site.died"));
            } else if (row.anchor != null) {
                row.anchor = null;
                row.run = Traveller.NO_RUN;
                ledger.setDirty();
            }
            if (deliver && row.heldStacks() > 0) deliver(player, ledger);
        }
    }

    private static void deliver(ServerPlayer player, RunLedger ledger) {
        if (!(player.level() instanceof ServerLevel level)) return;
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (CompoundTag item : ledger.takeHeld(player.getUUID())) {
            // An item of a mod that is gone cannot be given back; the others still are.
            ItemStack.CODEC.parse(ops, item).result().ifPresent(stack -> give(player, stack));
        }
        tell(player, Component.translatable("message.neroruins.site.returned"));
    }

    /** Hands a stack over. Returns what did not fit and was dropped at the player's feet, or null. */
    @Nullable
    private static ItemEntity give(ServerPlayer player, ItemStack stack) {
        if (player.getInventory().add(stack) && stack.isEmpty()) return null;
        //? if >=26.3 {
        return player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        //?} else {
        /*return player.drop(stack, false);
        *///?}
    }

    /** A reward for the Warden. Whoever lies dead gets it once they are back at the gate. */
    private static void award(RunLedger ledger, SiteRun run, ServerPlayer player, ItemStack stack) {
        if (player.isAlive()) {
            ItemEntity dropped = give(player, stack);
            if (dropped != null) keepFor(run, player.getUUID(), dropped);
            return;
        }
        var level = player.level();
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        ItemStack.CODEC.encodeStart(ops, stack).result().ifPresent(tag -> {
            if (tag instanceof CompoundTag compound) ledger.hold(player.getUUID(), List.of(compound));
        });
    }

    /** Marks an item in a site as this member's: it does not vanish and is kept for them when the site closes. */
    private static void keepFor(SiteRun run, UUID member, ItemEntity item) {
        int place = run.members.indexOf(member);
        if (place < 0) return;
        item.setUnlimitedLifetime();
        item.addTag(OWNER_TAG + place);
    }

    /** Everyone in the sealed-site world: marks deaths, catches falls and sends home whoever has no open site. */
    private static void watchPlayers(ServerLevel site, RunLedger ledger) {
        for (ServerPlayer player : List.copyOf(site.players())) {
            Traveller row = ledger.traveller(player.getUUID());
            SiteRun run = row == null ? null : ledger.run(row.run);
            if (player.isDeadOrDying()) {
                if (row != null && run != null && !row.died) {
                    row.died = true;
                    ledger.setDirty();
                    markDrops(site, player, run);
                }
                continue;
            }
            if (row != null && row.died) {
                // Came back to life inside, so the next death counts again.
                row.died = false;
                ledger.setDirty();
            }
            boolean belongs = run != null && run.phase == SiteRun.Phase.ACTIVE
                    && SitePlacer.plotAt(player.getBlockX() + 16) == run.plot;
            if (!belongs) {
                if ((row != null && row.anchor != null) || !(player.isCreative() || player.isSpectator())) home(player);
            } else if (player.getY() < SitePlacer.FLOOR_Y - 8) {
                BlockPos to = SitePlacer.arrival(run);
                move(player, site, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 180.0F, 0.0F);
            }
        }
    }

    /** What a player just dropped by dying stays theirs: it does not vanish and is kept for them when the site closes. */
    private static void markDrops(ServerLevel site, ServerPlayer player, SiteRun run) {
        AABB near = player.getBoundingBox().inflate(DROP_REACH);
        for (ItemEntity item : site.getEntitiesOfClass(ItemEntity.class, near, item -> item.tickCount <= 1)) {
            keepFor(run, player.getUUID(), item);
        }
    }

    // --- building -----------------------------------------------------------

    private static void build(ServerLevel site, RunLedger ledger, SiteRun run) {
        List<SitePlan.Room> rooms = run.plan().rooms();
        SitePlacer.force(site, run, true);
        if (!SitePlacer.loaded(site, run, false)) return;
        if (run.step < rooms.size()) {
            if (!SitePlacer.place(site, run, run.step)) {
                NeroRuinsCommon.LOGGER.warn("[NeroRuins] The template {} is missing; the sealed site was not built",
                        rooms.get(run.step).kind().template());
                close(site, run);
                return;
            }
            run.step++;
            return;
        }
        SitePlacer.finish(site, run);
        SitePlacer.force(site, run, false);
        run.step = 0;
        run.phase = SiteRun.Phase.ACTIVE;
        run.open = 1;
        ledger.setDirty();
    }

    // --- an open site -------------------------------------------------------

    private static void play(ServerLevel site, RunLedger ledger, SiteRun run) {
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer player : site.players()) {
            if (player.isAlive() && SitePlacer.plotAt(player.getBlockX() + 16) == run.plot) inside.add(player);
        }
        run.ticks++;
        if (run.closing > 0) run.closing--;
        run.emptyTicks = inside.isEmpty() ? run.emptyTicks + 1 : 0;
        int limit = NeroRuinsConfig.RUN_TIME_LIMIT.get();
        if (RunRules.over(run.ticks, limit, run.closing, run.emptyTicks, NeroRuinsConfig.RUN_EMPTY_MINUTES.get(), run.won)) {
            for (ServerPlayer player : inside) {
                home(player);
                tell(player, Component.translatable("message.neroruins.site.closed"));
            }
            close(site, run);
            return;
        }
        int warning = RunRules.warning(RunRules.ticksLeft(run.ticks, limit, run.closing));
        if (warning > 0) {
            inside.forEach(player -> tell(player, Component.translatable("message.neroruins.site.minutes", warning)));
        }
        timer(site, run, inside);
        if (inside.isEmpty() || ticks % CHECK_INTERVAL != 0) return;
        if (ticks % (CHECK_INTERVAL * 2) == 0) inside.forEach(player -> twists(player, run));
        List<SitePlan.Room> rooms = run.plan().rooms();
        for (int i = 0; i < rooms.size(); i++) room(site, run, i, rooms.get(i), inside);
    }

    private static void twists(ServerPlayer player, SiteRun run) {
        if (player.isCreative() || player.isSpectator()) return;
        if (run.plan().twists().contains(Twist.LOW_GRAVITY)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, EFFECT_TICKS, 0, true, false, true));
            //? if >=1.21.5 {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, EFFECT_TICKS, 1, true, false, true));
            //?} else {
            /*player.addEffect(new MobEffectInstance(MobEffects.JUMP, EFFECT_TICKS, 1, true, false, true));
            *///?}
        }
        if (run.plan().twists().contains(Twist.DARKNESS)) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, EFFECT_TICKS, 0, true, false, true));
        }
    }

    private static void room(ServerLevel site, SiteRun run, int index, SitePlan.Room room, List<ServerPlayer> inside) {
        AABB box = SitePlacer.box(run, room);
        AABB floor = box.deflate(1.0, 0.0, 1.0);
        List<ServerPlayer> here = inside.stream().filter(player -> !player.isSpectator() && floor.contains(player.position()))
                .toList();
        if (!SiteRun.has(run.awake, index)) {
            if (here.isEmpty()) return;
            run.awake |= 1 << index;
            wake(site, run, room);
        }
        if (here.isEmpty()) return;
        scale(site, run, box);
        if (room.kind() == RoomKind.BOSS) {
            boss(site, run, room, box, here);
            return;
        }
        if (SiteRun.has(run.open, index) || room.kind().role() == RoomKind.Role.SIDE) return;
        if (room.kind().role() == RoomKind.Role.GUARD && beaten(site, run, room, box)) {
            SitePlacer.openDoors(site, run, index);
            BlockPos middle = BlockPos.containing(box.getCenter());
            site.playSound(null, middle, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
            here.forEach(player -> tell(player, Component.translatable("message.neroruins.site.room_cleared")));
        } else if (room.kind() == RoomKind.BALLAST) {
            BlockPos lock = SitePlacer.corner(run, room).offset(8, 1, 8);
            if (VaultRewardService.puzzleSolved(site, lock)) PuzzleUnlock.open(site, lock, here.get(0), here);
        }
        if (SitePlacer.doorsOpen(site, run, index)) run.open |= 1 << index;
    }

    private static void wake(ServerLevel site, SiteRun run, SitePlan.Room room) {
        boolean more = run.plan().twists().contains(Twist.MORE_SENTINELS);
        for (BlockEntity found : SitePlacer.blockEntities(site, run, room)) {
            if (found instanceof RuinSpawnerBlockEntity spawner) {
                spawner.prepare(RunRules.guardianTier(run.tier), RunRules.guardians(run.tier, more),
                        SitePlacer.box(run, room));
            }
        }
        if (room.kind() == RoomKind.TIMED && run.timer < 0) run.timer = RunRules.TIMED_CACHE_TICKS;
    }

    /** Whether every Sentinel of a guard room has come out and been beaten. */
    private static boolean beaten(ServerLevel site, SiteRun run, SitePlan.Room room, AABB box) {
        if (site.getDifficulty() != Difficulty.PEACEFUL) {
            for (BlockEntity found : SitePlacer.blockEntities(site, run, room)) {
                if (found instanceof RuinSpawnerBlockEntity && !found.getBlockState().getValue(RuinSpawnerBlock.DORMANT)) {
                    return false;
                }
            }
        }
        return site.getEntitiesOfClass(Monster.class, box, Entity::isAlive).isEmpty();
    }

    private static void scale(ServerLevel site, SiteRun run, AABB box) {
        if (run.tier <= 1) return;
        for (Monster monster : site.getEntitiesOfClass(Monster.class, box,
                found -> !(found instanceof WardenSentinel) && !found.entityTags().contains(SCALED_TAG))) {
            monster.addTag(SCALED_TAG);
            multiply(monster.getAttribute(Attributes.MAX_HEALTH), RunRules.healthScale(run.tier));
            multiply(monster.getAttribute(Attributes.ATTACK_DAMAGE), RunRules.damageScale(run.tier));
            monster.setHealth(monster.getMaxHealth());
        }
    }

    private static void multiply(@Nullable AttributeInstance attribute, double by) {
        if (attribute != null) attribute.setBaseValue(attribute.getBaseValue() * by);
    }

    /** The timed room's cache counts down from the first step into the room and then falls apart. */
    private static void timer(ServerLevel site, SiteRun run, List<ServerPlayer> inside) {
        if (run.timer <= 0) return;
        run.timer--;
        SitePlan.Room room = null;
        for (SitePlan.Room each : run.plan().rooms()) if (each.kind() == RoomKind.TIMED) room = each;
        if (room == null) return;
        if (run.timer > 0) {
            if (run.timer % 20 != 0) return;
            AABB box = SitePlacer.box(run, room);
            for (ServerPlayer player : inside) {
                if (box.contains(player.position())) {
                    actionBar(player, Component.translatable("message.neroruins.site.timer", run.timer / 20));
                }
            }
            return;
        }
        for (BlockEntity found : SitePlacer.blockEntities(site, run, room)) {
            if (!(found instanceof VaultCacheBlockEntity)) continue;
            BlockPos at = found.getBlockPos();
            site.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            site.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 30, 0.4, 0.4,
                    0.4, 0.02);
            site.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
    }

    // --- the Warden ---------------------------------------------------------

    private static void boss(ServerLevel site, SiteRun run, SitePlan.Room room, AABB box, List<ServerPlayer> here) {
        if (run.won || site.getDifficulty() == Difficulty.PEACEFUL) return;
        if (!site.getEntitiesOfClass(WardenSentinel.class, box.inflate(2.0)).isEmpty()) return;
        if (!SitePlacer.loaded(site, run, room)) return;
        WardenSentinel warden = ModEntities.WARDEN_SENTINEL.get().create(site, EntitySpawnReason.EVENT);
        if (warden == null) return;
        BlockPos centre = SitePlacer.corner(run, room).offset(16, 1, 16);
        warden.snapTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, 180.0F, 0.0F);
        warden.arena(centre, 15);
        warden.scaleFor(run.tier, here.size());
        site.addFreshEntity(warden);
        site.playSound(null, centre, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    private static void wardenDown(ServerLevel level, WardenSentinel warden) {
        if (!isSite(level)) return;
        RunLedger ledger = RunLedger.get(level.getServer());
        SiteRun run = ledger.atPlot(SitePlacer.plotAt(warden.getBlockX() + 16));
        if (run == null || run.phase != SiteRun.Phase.ACTIVE || run.won) return;
        run.won = true;
        run.open |= 1 << run.plan().bossIndex();
        run.closing = RunRules.CLOSING_TICKS;
        SitePlan.Room room = run.plan().rooms().get(run.plan().bossIndex());
        for (BlockEntity found : SitePlacer.blockEntities(level, run, room)) {
            if (found instanceof VaultCacheBlockEntity cache) {
                cache.unseal();
            } else if (found.getBlockState().getBlock() instanceof PrecursorGateCoreBlock) {
                level.setBlock(found.getBlockPos(), found.getBlockState().setValue(PrecursorGateCoreBlock.OPEN, true),
                        Block.UPDATE_ALL);
            }
        }
        List<ServerPlayer> winners = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (run.isMember(player.getUUID()) && SitePlacer.plotAt(player.getBlockX() + 16) == run.plot) winners.add(player);
        }
        for (ServerPlayer player : winners) reward(ledger, run, player, level.getRandom().nextLong());
        if (!winners.isEmpty() && level.getRandom().nextDouble() < RunRules.KEY_CHANCE) {
            ServerPlayer lucky = winners.get(level.getRandom().nextInt(winners.size()));
            award(ledger, run, lucky, ExpeditionKeyItem.create(RunRules.nextTier(run.tier), level.getRandom().nextLong()));
            winners.forEach(player -> tell(player, Component.translatable("message.neroruins.site.key",
                    RunRules.nextTier(run.tier))));
        }
        ledger.setDirty();
    }

    private static void reward(RunLedger ledger, SiteRun run, ServerPlayer player, long seed) {
        Traveller row = ledger.travellerOrNew(player.getUUID());
        row.clears++;
        row.bestTier = Math.max(row.bestTier, run.tier);
        if (NeroRuinsConfig.ROLLED_RELICS_ENABLED.get()) {
            award(ledger, run, player, RolledRelicItem.create(seed, run.tier));
        }
        RuinMilestones.siteCleared(player, run.tier);
        RuinDeeds.siteCleared(player, run.tier, run.ticks);
        player.sendSystemMessage(Component.translatable("message.neroruins.site.won").withStyle(ChatFormatting.AQUA));
    }

    // --- taking a site down -------------------------------------------------

    private static void close(ServerLevel site, SiteRun run) {
        run.phase = SiteRun.Phase.CLEARING;
        run.step = 0;
        SitePlacer.force(site, run, true);
    }

    private static void clear(ServerLevel site, RunLedger ledger, SiteRun run) {
        SitePlacer.force(site, run, true);
        if (!SitePlacer.loaded(site, run, true)) return;
        List<SitePlan.Room> rooms = run.plan().rooms();
        if (run.step == 0) {
            // Whatever players set down in rooms they were in breaks into items, which the next step stores.
            for (int i = 0; i < rooms.size(); i++) {
                if (SiteRun.has(run.awake, i)) breakForeign(site, run, rooms.get(i));
            }
            for (Entity entity : site.getEntitiesOfClass(Entity.class, SitePlacer.plotBox(run), Entity::isAlive)) {
                empty(site, run, entity);
            }
        } else if (run.step == 1) {
            storeItems(site, ledger, run);
            for (Entity entity : site.getEntitiesOfClass(Entity.class, SitePlacer.plotBox(run),
                    found -> !(found instanceof Player))) {
                entity.discard();
            }
        } else if (run.step - 2 < rooms.size()) {
            SitePlacer.clear(site, run, rooms.get(run.step - 2));
        } else {
            AABB plot = SitePlacer.plotBox(run);
            ClaimLedger.get(site.getServer()).forgetWithin(SITE.identifier().toString(), (int) plot.minX, (int) plot.minZ,
                    (int) plot.maxX, (int) plot.maxZ).forEach(ledger::hold);
            SitePlacer.force(site, run, false);
            ledger.end(run);
            return;
        }
        run.step++;
    }

    private static void breakForeign(ServerLevel site, SiteRun run, SitePlan.Room room) {
        for (BlockEntity found : SitePlacer.blockEntities(site, run, room)) {
            BlockState state = found.getBlockState();
            if (!BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(NeroRuinsCommon.MOD_ID)
                    && !unopened(site, found)) {
                site.destroyBlock(found.getBlockPos(), true);
            }
        }
    }

    /** Pets and other tame company go out to the gate; whatever holds items lets go of them. */
    private static void empty(ServerLevel site, SiteRun run, Entity entity) {
        if (entity instanceof Mob && (!(entity instanceof Enemy) || entity instanceof OwnableEntity)) {
            ServerLevel outside = level(site.getServer(), run.gate.dimension());
            if (outside == null) return;
            double x = run.gate.x() + 0.5;
            double y = run.gate.y() + 1.0;
            double z = run.gate.z() + 0.5;
            //? if >=1.21.2 {
            entity.teleportTo(outside, x, y, z, java.util.Set.of(), entity.getYRot(), entity.getXRot(), true);
            //?} else {
            /*entity.teleportTo(outside, x, y, z, java.util.Set.of(), entity.getYRot(), entity.getXRot());
            *///?}
        } else if (entity instanceof Container || entity instanceof ItemFrame || entity instanceof ArmorStand) {
            entity.hurtServer(site, site.damageSources().explosion(null, null), 100.0F);
        } else if (entity instanceof AbstractArrow thrown && thrown.pickup == AbstractArrow.Pickup.ALLOWED) {
            //? if >=1.20.5 {
            ItemStack stack = thrown.getPickupItemStackOrigin().copy();
            //?} else {
            /*CompoundTag saved = thrown.saveWithoutId(new CompoundTag());
            ItemStack stack = ItemStack.of(saved.getCompound(saved.contains("item") ? "item" : "Trident"));
            *///?}
            // Tridents, not every arrow that missed.
            if (!stack.isDamageableItem()) return;
            ItemEntity item = new ItemEntity(site, thrown.getX(), thrown.getY(), thrown.getZ(), stack);
            if (thrown.getOwner() instanceof Player thrower) keepFor(run, thrower.getUUID(), item);
            site.addFreshEntity(item);
        }
    }

    /** A chest of the site's own that nobody has looked into: its loot is not anybody's yet. */
    private static boolean unopened(ServerLevel site, BlockEntity found) {
        //? if >=1.20.5 {
        return found.saveWithoutMetadata(site.registryAccess()).contains("LootTable");
        //?} else {
        /*return found.saveWithoutMetadata().contains("LootTable");
        *///?}
    }

    /** Keeps everything lying in the site: a dead player's drops for them, the rest for whoever opened the gate. */
    private static void storeItems(ServerLevel site, RunLedger ledger, SiteRun run) {
        var ops = site.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Map<UUID, List<CompoundTag>> kept = new HashMap<>();
        for (ItemEntity item : site.getEntitiesOfClass(ItemEntity.class, SitePlacer.plotBox(run), Entity::isAlive)) {
            Optional<Tag> tag = ItemStack.CODEC.encodeStart(ops, item.getItem()).result();
            UUID owner = owner(run, item);
            if (owner == null || tag.isEmpty() || !(tag.get() instanceof CompoundTag compound)) continue;
            kept.computeIfAbsent(owner, id -> new ArrayList<>()).add(compound);
        }
        kept.forEach(ledger::hold);
    }

    @Nullable
    private static UUID owner(SiteRun run, ItemEntity item) {
        for (int i = 0; i < run.members.size(); i++) {
            // A place whose player's data was erased owns nothing any more.
            if (item.entityTags().contains(OWNER_TAG + i)) {
                return run.members.get(i).equals(SiteRun.NOBODY) ? null : run.members.get(i);
            }
        }
        for (UUID member : run.members) if (!member.equals(SiteRun.NOBODY)) return member;
        return null;
    }

    // --- words --------------------------------------------------------------

    static void tell(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
    }

    private static void actionBar(ServerPlayer player, Component message) {
        player.connection.send(new ClientboundSetActionBarTextPacket(message));
    }
}
