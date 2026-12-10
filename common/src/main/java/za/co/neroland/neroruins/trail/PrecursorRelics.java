package za.co.neroland.neroruins.trail;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.compat.NerospaceCompat;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.registry.ModItems;

/**
 * The Precursor relics' held effects, run once a second from the server tick (like the other relic passives, they
 * work from either hand).
 *
 * <ul>
 *   <li><b>Precursor Rebreather</b>: with Nerospace, a tiny oxygen source at the holder (radius
 *       {@code relics.rebreatherRadius}, 1 to 3 blocks), refreshed each second and withdrawn the moment they stop
 *       holding it, die, leave or change world ({@link RebreatherRules}). Without Nerospace it does nothing.</li>
 *   <li><b>Gravity Anchor</b>: knockback resistance, and on a low-gravity world (Nerospace) a pull back toward
 *       normal gravity. Transient attribute modifiers, removed when it is put away; never saved on the player.</li>
 *   <li><b>Origin Lodestar</b>: the Precursors' homing stone; its holder falls gently.</li>
 * </ul>
 *
 * <p>The only state is in memory: which entity holds a Rebreather source, under an id made from the entity's
 * session number (never a UUID or a name). It is cleared when the server stops.
 */
public final class PrecursorRelics {
    public static final int INTERVAL = RebreatherRules.REFRESH_TICKS;
    private static final int EFFECT_TICKS = 60;
    static final Identifier ANCHOR_KNOCKBACK = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID,
            "gravity_anchor_knockback");
    static final Identifier ANCHOR_GRAVITY = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID,
            "gravity_anchor_gravity");

    private record Source(ResourceKey<Level> dimension, Identifier id) { }

    private static final Map<Integer, Source> REBREATHERS = new ConcurrentHashMap<>();

    private PrecursorRelics() { }

    public static void tick(MinecraftServer server) {
        Map<Integer, ServerPlayer> online = new java.util.HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) online.put(player.getId(), player);
        for (Iterator<Map.Entry<Integer, Source>> it = REBREATHERS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Source> entry = it.next();
            if (!online.containsKey(entry.getKey())) {
                withdraw(server, entry.getValue());
                it.remove();
            }
        }
        boolean trail = NeroRuinsConfig.TRAIL_ENABLED.get();
        for (ServerPlayer player : online.values()) {
            try {
                boolean alive = player.isAlive() && !player.isSpectator();
                rebreather(server, player, trail && alive && holding(player, ModItems.PRECURSOR_REBREATHER.get()));
                anchor(player, trail && alive && holding(player, ModItems.GRAVITY_ANCHOR.get()));
                if (trail && alive && holding(player, ModItems.ORIGIN_LODESTAR.get())) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, EFFECT_TICKS, 0, true, false, true));
                }
            } catch (RuntimeException | LinkageError failure) {
                NeroRuinsCommon.LOGGER.warn("[NeroRuins] Precursor relic tick failed ({})", failure.getClass().getName());
            }
        }
    }

    /**
     * Forgets the Rebreather holders (server stopped). The worlds are already saved by then, so nothing is
     * withdrawn here: every source expires on its own within {@link RebreatherRules#DURATION_TICKS}.
     */
    public static void serverStopped() {
        REBREATHERS.clear();
    }

    private static boolean holding(ServerPlayer player, Item item) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(item)) return true;
        }
        return false;
    }

    private static void rebreather(MinecraftServer server, ServerPlayer player, boolean holding) {
        Source active = REBREATHERS.get(player.getId());
        ServerLevel level = (ServerLevel) player.level();
        boolean sameWorld = active != null && active.dimension().equals(level.dimension());
        RebreatherRules.Plan plan = RebreatherRules.plan(holding && NerospaceCompat.available(), true,
                active != null, sameWorld);
        if (plan.removeOld() && active != null) {
            withdraw(server, active);
            REBREATHERS.remove(player.getId());
        }
        if (!plan.refresh()) return;
        Identifier id = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "rebreather/" + player.getId());
        BlockPos at = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        NerospaceCompat.contribute(level, id, at, RebreatherRules.radius(NeroRuinsConfig.REBREATHER_RADIUS.get()),
                RebreatherRules.STRENGTH, RebreatherRules.DURATION_TICKS);
        REBREATHERS.put(player.getId(), new Source(level.dimension(), id));
    }

    private static void withdraw(MinecraftServer server, Source source) {
        ServerLevel level = server.getLevel(source.dimension());
        if (level != null) NerospaceCompat.remove(level, source.id());
    }

    private static void anchor(ServerPlayer player, boolean holding) {
        AttributeInstance knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            remove(knockback, ANCHOR_KNOCKBACK);
            double amount = NeroRuinsConfig.ANCHOR_KNOCKBACK.get();
            if (holding && amount > 0) knockback.addTransientModifier(modifier(ANCHOR_KNOCKBACK, amount, false));
        }
        //? if >=1.20.5 {
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity != null) {
            remove(gravity, ANCHOR_GRAVITY);
            double boost = NeroRuinsConfig.ANCHOR_GRAVITY.get();
            if (holding && boost > 0 && NerospaceCompat.gravity((ServerLevel) player.level()) < 1.0) {
                gravity.addTransientModifier(modifier(ANCHOR_GRAVITY, boost, true));
            }
        }
        //?}
    }

    private static AttributeModifier modifier(Identifier id, double amount, boolean multiplyBase) {
        //? if >=1.21 {
        return new AttributeModifier(id, amount, multiplyBase ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                : AttributeModifier.Operation.ADD_VALUE);
        //?} else if >=1.20.5 {
        /*return new AttributeModifier(uuid(id), id.toString(), amount, multiplyBase
                ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE);
        *///?} else {
        /*return new AttributeModifier(uuid(id), id.toString(), amount, multiplyBase
                ? AttributeModifier.Operation.MULTIPLY_BASE : AttributeModifier.Operation.ADDITION);
        *///?}
    }

    private static void remove(AttributeInstance instance, Identifier id) {
        //? if >=1.21 {
        instance.removeModifier(id);
        //?} else {
        /*instance.removeModifier(uuid(id));
        *///?}
    }

    //? if <1.21 {
    /*private static java.util.UUID uuid(Identifier id) {
        return java.util.UUID.nameUUIDFromBytes(id.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    *///?}
}
