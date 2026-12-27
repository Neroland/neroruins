package za.co.neroland.neroruins.guardian;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.registry.ModEntities;

/**
 * The Warden Sentinel: the boss of a sealed site. It fights in three phases inside an arena, every heavy
 * attack is announced before it lands, and it goes home and heals when nobody is left to fight. All
 * decisions are made on the server; the client gets the phase and the current attack for its animations.
 *
 * <p>The numbers and choices live in {@link WardenRules}. No player is ever saved on the entity.
 */
public class WardenSentinel extends Monster {
    public static final int NONE = WardenRules.NONE;
    public static final int SWEEP = WardenRules.SWEEP;
    public static final int VOLLEY = WardenRules.VOLLEY;
    public static final int SLAM = WardenRules.SLAM;
    public static final int SUMMON = WardenRules.SUMMON;
    public static final int STRIKE = WardenRules.STRIKE;

    /** Called once on the server when a Warden is defeated. */
    public static BiConsumer<ServerLevel, WardenSentinel> defeatListener = (level, warden) -> { };

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(WardenSentinel.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(WardenSentinel.class, EntityDataSerializers.INT);

    /** Marks summoned Sentinels, so ones left behind by a restart are cleared when the Warden loads. */
    static final String SUMMONED_TAG = "neroruins_warden_summon";

    /** A floor spot an arc is about to hit. */
    private static final class Mark {
        private final Vec3 at;
        private int left = WardenRules.STRIKE_DELAY;

        private Mark(Vec3 at) { this.at = at; }
    }

    private final ServerBossEvent bar;
    private final Set<UUID> summons = new HashSet<>();
    private final List<Mark> marks = new ArrayList<>();
    private final int[] cooldowns = new int[WardenRules.ATTACKS];
    private @Nullable BlockPos arenaCentre;
    private int arenaRadius = WardenRules.DEFAULT_RADIUS;
    private int tier = 1;
    private boolean scaled;
    private boolean ready;
    private boolean defeated;
    private boolean goingHome;
    private int breather;
    private int stagger;
    private int emptyTicks;
    private int attackTicks;

    @SuppressWarnings("this-escape") // vanilla's own boss wiring
    public WardenSentinel(EntityType<? extends WardenSentinel> type, Level level) {
        super(type, level);
        this.xpReward = WardenRules.EXPERIENCE;
        //? if >=26.1 {
        this.bar = new ServerBossEvent(UUID.randomUUID(), this.getDisplayName(), BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.NOTCHED_6);
        //?} else {
        /*this.bar = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.NOTCHED_6);
        *///?}
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, WardenRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, WardenRules.BASE_DAMAGE)
                .add(Attributes.ARMOR, WardenRules.BASE_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, WardenRules.BASE_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, WardenRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.FOLLOW_RANGE, WardenRules.FOLLOW_RANGE);
    }

    // --- set-up and state ---------------------------------------------------

    /** Sets where the Warden belongs. Without this it guards the spot it first stood on. */
    public void arena(BlockPos centre, int radius) {
        this.arenaCentre = centre.immutable();
        this.arenaRadius = Math.max(4, radius);
    }

    /** Sets health and damage for a tier (1 to 5) and a number of players, and heals to full. */
    public void scaleFor(int newTier, int players) {
        this.tier = WardenRules.clampTier(newTier);
        this.scaled = true;
        base(this.getAttribute(Attributes.MAX_HEALTH),
                WardenRules.health(this.tier, players, NeroRuinsConfig.WARDEN_HEALTH.get()));
        base(this.getAttribute(Attributes.ATTACK_DAMAGE), WardenRules.damage(this.tier));
        this.setHealth(this.getMaxHealth());
    }

    private static void base(@Nullable AttributeInstance attribute, double value) {
        if (attribute != null) attribute.setBaseValue(value);
    }

    /** The arena centre, or {@code null} before the first tick when none was set. */
    public @Nullable BlockPos arenaCentre() { return this.arenaCentre; }

    public int arenaRadius() { return this.arenaRadius; }

    public int tier() { return this.tier; }

    /** 1 to 3, synced. */
    public int phase() { return this.entityData.get(DATA_PHASE); }

    /** The attack under way ({@link #NONE} to {@link #STRIKE}), synced. */
    public int attack() { return this.entityData.get(DATA_ATTACK); }

    /** Ticks since {@link #attack()} last changed, counted on each side. */
    public int attackTicks() { return this.attackTicks; }

    private void setAttack(int attack) { this.entityData.set(DATA_ATTACK, attack); }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_ATTACK, WardenRules.NONE);
    }
    //?} else {
    /*@Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_ATTACK, WardenRules.NONE);
    }
    *///?}

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_ATTACK.equals(accessor)) this.attackTicks = 0;
    }

    @Override
    public void tick() {
        super.tick();
        this.attackTicks++;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new StaggerGoal(this));
        this.goalSelector.addGoal(1, new GoHomeGoal(this));
        this.goalSelector.addGoal(2, new AttackGoal(this));
        this.goalSelector.addGoal(3, new ChaseGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Sentinel.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // --- the fight ----------------------------------------------------------

    //? if >=1.21.2 {
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
    //?} else {
    /*@Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel level)) return;
    *///?}
        if (!this.ready) prepare(level);
        if (this.isPassenger()) this.stopRiding();
        for (int i = 0; i < this.cooldowns.length; i++) {
            if (this.cooldowns[i] > 0) this.cooldowns[i]--;
        }
        if (this.breather > 0) this.breather--;
        if (this.stagger > 0) staggerTick(level);
        if (harmless()) {
            this.marks.clear();
            if (this.getTarget() != null) this.setTarget(null);
        }
        LivingEntity target = this.getTarget();
        if (target != null && !inArena(target)) this.setTarget(null);

        advancePhase(level);
        tickMarks(level);
        if (this.tickCount % 5 == 0) updateBar(level);
        if (this.tickCount % 10 == 0) watchArena(level);
    }

    /** First tick in the world: anchor and scale a Warden nobody set up, and clear Sentinels a restart left behind. */
    private void prepare(ServerLevel level) {
        this.ready = true;
        if (this.arenaCentre == null) arena(this.blockPosition(), WardenRules.DEFAULT_RADIUS);
        if (!this.scaled) scaleFor(1, 1);
        double reach = this.arenaRadius + 8.0;
        for (Sentinel left : level.getEntitiesOfClass(Sentinel.class, new AABB(this.arenaCentre).inflate(reach))) {
            if (!this.summons.contains(left.getUUID()) && left.removeTag(SUMMONED_TAG)) left.discard();
        }
    }

    /** On Peaceful the Warden stays, so a run can be finished, but it hurts nobody. */
    private boolean harmless() { return this.level().getDifficulty() == Difficulty.PEACEFUL; }

    private Vec3 home() {
        return this.arenaCentre == null ? this.position() : Vec3.atBottomCenterOf(this.arenaCentre);
    }

    private boolean inArena(Entity entity) {
        double reach = this.arenaRadius + WardenRules.ARENA_MARGIN;
        return this.arenaCentre == null || entity.distanceToSqr(home()) <= reach * reach;
    }

    /** Players who are in the arena and really fighting: alive, in survival or adventure. */
    private List<ServerPlayer> fighters(ServerLevel level) {
        return level.getPlayers(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()
                && inArena(player));
    }

    private void advancePhase(ServerLevel level) {
        if (this.stagger > 0 || !this.isAlive()) return;
        int next = WardenRules.nextPhase(phase(), this.getHealth() / this.getMaxHealth());
        if (next == phase()) return;
        this.entityData.set(DATA_PHASE, next);
        this.stagger = WardenRules.STAGGER_TICKS;
        this.marks.clear();
        this.playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.5F);
        this.playSound(SoundEvents.RAVAGER_STUNNED, 1.6F, 0.6F);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(0.6), this.getZ(), 3, 0.6, 0.6, 0.6, 0.0);
    }

    private void staggerTick(ServerLevel level) {
        this.stagger--;
        if (this.stagger % 3 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.6), this.getZ(),
                    10, 0.7, 1.0, 0.7, 0.2);
        }
        if (this.stagger == 0) this.playSound(SoundEvents.RAVAGER_ROAR, 1.6F, 0.6F + 0.15F * phase());
    }

    private void updateBar(ServerLevel level) {
        this.bar.setProgress(Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth())));
        double range = WardenRules.BAR_RANGE * WardenRules.BAR_RANGE;
        for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
            if (player.level() != level || player.isRemoved() || this.distanceToSqr(player) > range) {
                this.bar.removePlayer(player);
            }
        }
        for (ServerPlayer player : level.getPlayers(player -> this.distanceToSqr(player) <= range)) {
            this.bar.addPlayer(player);
        }
    }

    /** Runs every ten ticks: back inside when dragged out, and a full reset when nobody is left to fight. */
    private void watchArena(ServerLevel level) {
        double out = this.arenaRadius;
        if (this.distanceToSqr(home()) > out * out) this.goingHome = true;
        if (!fighters(level).isEmpty()) {
            this.emptyTicks = 0;
            return;
        }
        this.emptyTicks += 10;
        if (this.emptyTicks < WardenRules.RESET_TICKS) return;
        this.emptyTicks = 0;
        if (this.getHealth() < this.getMaxHealth() || phase() > 1 || !this.summons.isEmpty()) reset(level);
        if (this.distanceToSqr(home()) > 4.0) this.goingHome = true;
    }

    private void reset(ServerLevel level) {
        dismissSummons(level);
        this.marks.clear();
        this.stagger = 0;
        this.breather = 0;
        Arrays.fill(this.cooldowns, 0);
        this.setTarget(null);
        this.entityData.set(DATA_PHASE, 1);
        this.setHealth(this.getMaxHealth());
        this.playSound(SoundEvents.BEACON_POWER_SELECT, 1.6F, 0.6F);
    }

    private int liveSummons(ServerLevel level) {
        this.summons.removeIf(id -> !(level.getEntity(id) instanceof Sentinel sentinel) || !sentinel.isAlive());
        return this.summons.size();
    }

    private void dismissSummons(ServerLevel level) {
        for (UUID id : List.copyOf(this.summons)) {
            Entity summoned = level.getEntity(id);
            if (summoned == null) continue;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, summoned.getX(), summoned.getY(0.5), summoned.getZ(),
                    12, 0.3, 0.6, 0.3, 0.1);
            summoned.discard();
        }
        this.summons.clear();
    }

    private float damage(float share) { return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * share; }

    /** Hurts someone the fight is about: players, what players own, and whoever the Warden is after. */
    private boolean strike(ServerLevel level, LivingEntity victim, float share) {
        return victim.hurtServer(level, this.damageSources().mobAttack(this), damage(share));
    }

    private List<LivingEntity> victims(ServerLevel level, Vec3 centre, double radius, double height) {
        AABB box = new AABB(centre.x - radius, centre.y - height, centre.z - radius,
                centre.x + radius, centre.y + height, centre.z + radius);
        return level.getEntitiesOfClass(LivingEntity.class, box, entity -> entity != this && entity.isAlive()
                && (entity instanceof Player || entity == this.getTarget() || ownedByPlayer(entity))
                && flat(entity.position().subtract(centre)).lengthSqr() <= radius * radius);
    }

    private static Vec3 flat(Vec3 vector) { return new Vec3(vector.x, 0.0, vector.z); }

    private double flatDistance(Entity other) { return flat(other.position().subtract(this.position())).length(); }

    // --- the attacks --------------------------------------------------------

    private void sweep(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.getYHeadRot());
        Vec3 centre = this.position();
        for (LivingEntity victim : victims(level, centre, WardenRules.SWEEP_REACH, this.getBbHeight())) {
            Vec3 towards = flat(victim.position().subtract(centre));
            boolean touching = towards.lengthSqr() < 1.5 * 1.5;
            if (touching || towards.normalize().dot(ahead) >= WardenRules.SWEEP_ARC_COS) {
                if (strike(level, victim, 1.0F)) {
                    Vec3 push = towards.normalize().scale(0.5);
                    victim.push(push.x, 0.1, push.z);
                }
            }
        }
        for (int i = -3; i <= 3; i++) {
            Vec3 at = this.position().add(Vec3.directionFromRotation(0.0F, this.getYHeadRot() + i * 20.0F).scale(2.8));
            level.sendParticles(ParticleTypes.CRIT, at.x, this.getY(0.45), at.z, 3, 0.1, 0.1, 0.1, 0.1);
        }
        this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.4F, 0.6F);
    }

    /** One hitscan arc at the target's body. It hurts only the target and never touches blocks. */
    private void shoot(ServerLevel level, @Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || !this.hasLineOfSight(target)) return;
        Vec3 from = this.getEyePosition();
        Vec3 step = target.getEyePosition().subtract(from);
        int points = Math.max(4, (int) (step.length() * 3));
        for (int i = 0; i <= points; i++) {
            Vec3 at = from.add(step.scale(i / (double) points));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        this.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.3F);
        strike(level, target, WardenRules.VOLLEY_SHARE);
    }

    private void ring(ServerLevel level, double radius) {
        int points = 40;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX() + Math.cos(angle) * radius,
                    this.getY() + 0.15, this.getZ() + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private void slam(ServerLevel level) {
        for (LivingEntity victim : victims(level, this.position(), WardenRules.SLAM_RADIUS, 2.5)) {
            if (strike(level, victim, WardenRules.SLAM_SHARE)) victim.push(0.0, WardenRules.SLAM_LIFT, 0.0);
        }
        for (double radius = 1.0; radius <= WardenRules.SLAM_RADIUS; radius++) ring(level, radius);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.3, this.getZ(), 6, 1.8, 0.1, 1.8, 0.0);
        this.playSound(SoundEvents.ANVIL_LAND, 1.4F, 0.4F);
        this.playSound(SoundEvents.RAVAGER_STEP, 1.6F, 0.5F);
    }

    private void summon(ServerLevel level) {
        int count = WardenRules.summonCount(fighters(level).size(), liveSummons(level));
        EntityType<Sentinel> type = ModEntities.SENTINELS.get(WardenRules.summonMark(this.tier) - 1).get();
        double turn = this.getRandom().nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < count; i++) {
            Sentinel sentinel = type.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (sentinel == null) continue;
            double angle = turn + Math.PI * 2.0 * i / count;
            Vec3 spot = this.position();
            for (double reach = 4.0; reach >= 2.0; reach--) {
                Vec3 floor = floorBelow(level, this.position().add(Math.cos(angle) * reach, 1.0, Math.sin(angle) * reach));
                if (floor != null && level.noCollision(sentinel.getType().getDimensions().makeBoundingBox(floor))) {
                    spot = floor;
                    break;
                }
            }
            sentinel.snapTo(spot.x, spot.y, spot.z, this.getYRot(), 0.0F);
            sentinel.addTag(SUMMONED_TAG);
            sentinel.setTarget(this.getTarget());
            if (!level.addFreshEntity(sentinel)) continue;
            this.summons.add(sentinel.getUUID());
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spot.x, spot.y + 1.0, spot.z, 20, 0.3, 0.8, 0.3, 0.03);
        }
        this.playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.4F, 0.6F);
    }

    /** Marks the floor under every fighter, and one more spot close to one of them. */
    private void markSpots(ServerLevel level) {
        List<ServerPlayer> fighters = fighters(level);
        for (ServerPlayer player : fighters) mark(level, player.position());
        if (!fighters.isEmpty()) {
            Vec3 near = fighters.get(this.getRandom().nextInt(fighters.size())).position();
            double angle = this.getRandom().nextDouble() * Math.PI * 2.0;
            mark(level, near.add(Math.cos(angle) * 3.0, 0.0, Math.sin(angle) * 3.0));
        }
        this.playSound(SoundEvents.CONDUIT_ATTACK_TARGET, 2.0F, 0.6F);
    }

    private void mark(ServerLevel level, Vec3 near) {
        Vec3 floor = floorBelow(level, near.add(0.0, 0.5, 0.0));
        if (floor != null) this.marks.add(new Mark(floor));
    }

    /** The top of the first solid block at most eight below a point, or {@code null}. */
    private static @Nullable Vec3 floorBelow(ServerLevel level, Vec3 from) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(from).mutable();
        for (int i = 0; i < 8; i++) {
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) return new Vec3(from.x, pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), from.z);
            pos.move(net.minecraft.core.Direction.DOWN);
        }
        return null;
    }

    private void tickMarks(ServerLevel level) {
        for (Iterator<Mark> iterator = this.marks.iterator(); iterator.hasNext();) {
            Mark mark = iterator.next();
            mark.left--;
            Vec3 at = mark.at;
            if (mark.left > 0) {
                if (mark.left % 2 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 2.0, at.z, 6, 0.1, 1.2, 0.1, 0.0);
                    double angle = mark.left * 0.7;
                    for (int i = 0; i < 4; i++) {
                        double around = angle + Math.PI * 0.5 * i;
                        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x + Math.cos(around) * WardenRules.STRIKE_RADIUS,
                                at.y + 0.1, at.z + Math.sin(around) * WardenRules.STRIKE_RADIUS, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
                continue;
            }
            iterator.remove();
            for (int i = 0; i <= 16; i++) {
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + i * 0.4, at.z, 1, 0.05, 0.05, 0.05, 0.02);
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.2, at.z, 25, 0.7, 0.2, 0.7, 0.2);
            level.playSound(null, BlockPos.containing(at), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1.0F, 0.8F);
            for (LivingEntity victim : victims(level, at, WardenRules.STRIKE_RADIUS, 2.5)) {
                strike(level, victim, WardenRules.STRIKE_SHARE);
            }
        }
    }

    // --- what can and cannot happen to it -----------------------------------

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) return super.hurt(source, amount);
    *///?}
        boolean fromPlayer = playerBehind(source.getEntity()) || playerBehind(source.getDirectEntity());
        if (!WardenRules.acceptsDamage(fromPlayer, source.is(DamageTypeTags.BYPASSES_INVULNERABILITY), this.stagger > 0)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    /** A player, or something a player owns or shot. */
    private static boolean playerBehind(@Nullable Entity entity) {
        return entity instanceof Player || entity != null && ownedByPlayer(entity);
    }

    private static boolean ownedByPlayer(Entity entity) {
        return entity instanceof OwnableEntity owned && owned.getOwner() instanceof Player
                || entity instanceof TraceableEntity traced && traced.getOwner() instanceof Player;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.defeated || !this.dead || !(this.level() instanceof ServerLevel level)) return;
        this.defeated = true;
        this.marks.clear();
        setAttack(WardenRules.NONE);
        dismissSummons(level);
        this.bar.removeAllPlayers();
        defeatListener.accept(level, this);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.bar.removeAllPlayers();
        if (this.level() instanceof ServerLevel level) dismissSummons(level);
        super.remove(reason);
    }

    /** Also reached when the chunk unloads, which never calls {@link #remove}. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bar.removePlayer(player);
    }

    /** Never despawns, and unlike other monsters it stays on Peaceful (see {@link #harmless()}). */
    @Override
    public void checkDespawn() { this.noActionTime = 0; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    @Override
    public boolean canAttack(LivingEntity target) { return !harmless() && inArena(target) && super.canAttack(target); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected boolean canRide(Entity vehicle) { return false; }

    //? if >=1.21 {
    @Override
    public boolean canUsePortal(boolean allowPassengers) { return false; }
    //?} else {
    /*@Override
    public boolean canChangeDimensions() { return false; }
    *///?}

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.BEACON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_DAMAGE; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }

    @Override
    public float getVoicePitch() { return 0.55F + this.getRandom().nextFloat() * 0.1F; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.2F, 0.6F);
    }

    // --- persistence --------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ValueOutput output = ValueOutput.of(tag, this.level().registryAccess());
    *///?}
        output.putInt("WardenPhase", phase());
        output.putInt("WardenTier", this.tier);
        output.putBoolean("WardenScaled", this.scaled);
        if (this.arenaCentre != null) {
            output.putInt("ArenaX", this.arenaCentre.getX());
            output.putInt("ArenaY", this.arenaCentre.getY());
            output.putInt("ArenaZ", this.arenaCentre.getZ());
            output.putInt("ArenaRadius", this.arenaRadius);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
    //?} else {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ValueInput input = ValueInput.of(tag, this.level().registryAccess());
    *///?}
        this.entityData.set(DATA_PHASE, Math.max(1, Math.min(3, input.getIntOr("WardenPhase", 1))));
        this.tier = WardenRules.clampTier(input.getIntOr("WardenTier", 1));
        this.scaled = input.getBooleanOr("WardenScaled", false);
        int radius = input.getIntOr("ArenaRadius", 0);
        if (radius > 0) {
            arena(new BlockPos(input.getIntOr("ArenaX", 0), input.getIntOr("ArenaY", 0), input.getIntOr("ArenaZ", 0)), radius);
        }
    }

    // --- goals --------------------------------------------------------------

    /** Holds everything still during the stagger of a phase change. */
    private static final class StaggerGoal extends Goal {
        private final WardenSentinel warden;

        private StaggerGoal(WardenSentinel warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() { return warden.stagger > 0; }

        @Override
        public void start() { warden.getNavigation().stop(); }
    }

    /** Walks back to the arena centre, and is simply put there when the way is blocked. */
    private static final class GoHomeGoal extends Goal {
        private static final int PATIENCE = 160;
        private final WardenSentinel warden;
        private int ticks;

        private GoHomeGoal(WardenSentinel warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() { return warden.goingHome; }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() { ticks = 0; }

        @Override
        public void tick() {
            Vec3 home = warden.home();
            if (warden.distanceToSqr(home) <= 4.0) {
                warden.goingHome = false;
                warden.getNavigation().stop();
                return;
            }
            if (++ticks > PATIENCE) {
                warden.teleportTo(home.x, home.y, home.z);
                warden.playSound(SoundEvents.BEACON_ACTIVATE, 1.4F, 0.6F);
                warden.goingHome = false;
                return;
            }
            if (ticks % 10 == 1) warden.getNavigation().moveTo(home.x, home.y, home.z, 1.4);
        }
    }

    /** Closes in on the target between attacks. */
    private static final class ChaseGoal extends Goal {
        private final WardenSentinel warden;
        private int ticks;

        private ChaseGoal(WardenSentinel warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = warden.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() { ticks = 0; }

        @Override
        public void tick() {
            LivingEntity target = warden.getTarget();
            if (target == null) return;
            warden.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (warden.flatDistance(target) < 2.4 && Math.abs(target.getY() - warden.getY()) < 2.0) {
                warden.getNavigation().stop();
            } else if (ticks++ % 10 == 0) {
                warden.getNavigation().moveTo(target, WardenRules.speed(warden.phase()));
            }
        }

        @Override
        public void stop() { warden.getNavigation().stop(); }
    }

    /** Picks an attack, winds it up standing still, and lets it land. */
    private static final class AttackGoal extends Goal {
        private final WardenSentinel warden;
        private int attack;
        private int ticks;

        private AttackGoal(WardenSentinel warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = warden.getTarget();
            if (warden.breather > 0 || target == null || !target.isAlive() || warden.harmless()
                    || !(warden.level() instanceof ServerLevel level)) {
                return false;
            }
            attack = WardenRules.choose(warden.phase(), warden.flatDistance(target),
                    warden.getSensing().hasLineOfSight(target), WardenRules.MAX_SUMMONS - warden.liveSummons(level),
                    warden.cooldowns, warden.getRandom().nextInt(1 << 16));
            return attack != WardenRules.NONE;
        }

        @Override
        public boolean canContinueToUse() { return ticks < WardenRules.duration(attack) && !warden.harmless(); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            ticks = 0;
            warden.getNavigation().stop();
            warden.setAttack(attack);
            switch (attack) {
                case WardenRules.SWEEP -> warden.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 0.5F);
                case WardenRules.VOLLEY -> warden.playSound(SoundEvents.BEACON_ACTIVATE, 1.6F, 1.2F);
                case WardenRules.SLAM -> warden.playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.5F);
                case WardenRules.SUMMON -> warden.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.4F, 0.6F);
                default -> warden.playSound(SoundEvents.CONDUIT_ACTIVATE, 1.6F, 0.7F);
            }
        }

        @Override
        public void tick() {
            if (!(warden.level() instanceof ServerLevel level)) return;
            LivingEntity target = warden.getTarget();
            ticks++;
            int windUp = WardenRules.windUp(attack);
            // The sweep commits to a side half way, so stepping around it works.
            boolean aims = attack == WardenRules.VOLLEY || attack == WardenRules.SWEEP && ticks <= windUp / 2;
            if (target != null && aims) warden.getLookControl().setLookAt(target, 30.0F, 30.0F);
            switch (attack) {
                case WardenRules.SWEEP -> {
                    if (ticks == windUp) warden.sweep(level);
                }
                case WardenRules.VOLLEY -> {
                    if (ticks < windUp && ticks % 2 == 0) charge(level);
                    if (WardenRules.volleyFires(ticks)) warden.shoot(level, target);
                }
                case WardenRules.SLAM -> {
                    if (ticks < windUp && ticks % 4 == 1) warden.ring(level, WardenRules.SLAM_RADIUS);
                    if (ticks == windUp) warden.slam(level);
                }
                case WardenRules.SUMMON -> {
                    if (ticks < windUp && ticks % 2 == 0) charge(level);
                    if (ticks == windUp) warden.summon(level);
                }
                case WardenRules.STRIKE -> {
                    if (ticks == windUp) warden.markSpots(level);
                }
                default -> { }
            }
        }

        private void charge(ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, warden.getX(), warden.getEyeY(), warden.getZ(),
                    5, 0.5, 0.4, 0.5, 0.08);
        }

        @Override
        public void stop() {
            warden.cooldowns[attack] = WardenRules.cooldown(attack, warden.phase());
            warden.breather = WardenRules.breather(warden.phase());
            warden.setAttack(WardenRules.NONE);
        }
    }
}
