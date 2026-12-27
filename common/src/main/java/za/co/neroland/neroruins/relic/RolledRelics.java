package za.co.neroland.neroruins.relic;

import java.util.Optional;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.config.NeroRuinsConfig;

/**
 * The bonuses of a held {@link RolledRelicItem}: transient attribute modifiers with one fixed id per bonus. Only one
 * relic counts, the main hand first. Runs every tick so a bonus ends the moment the relic leaves the hand; it keeps no
 * state of its own (the player's modifiers are compared with what is held, and changed only when they differ) and
 * nothing is ever saved on the player.
 */
public final class RolledRelics {
    private static final Identifier[] IDS = new Identifier[RelicBonus.values().length];
    static {
        for (RelicBonus bonus : RelicBonus.values()) {
            IDS[bonus.ordinal()] = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "rolled_relic_" + bonus.id());
        }
    }

    private RolledRelics() { }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            try {
                tick(player);
            } catch (RuntimeException | LinkageError failure) {
                NeroRuinsCommon.LOGGER.warn("[NeroRuins] Rolled relic tick failed ({})", failure.getClass().getName());
            }
        }
    }

    public static void tick(ServerPlayer player) {
        Optional<RelicRolls> held = NeroRuinsConfig.ROLLED_RELICS_ENABLED.get() && player.isAlive() && !player.isSpectator()
                ? held(player) : Optional.empty();
        for (RelicBonus bonus : RelicBonus.values()) {
            double wanted = 0;
            if (held.isPresent()) {
                for (RelicRolls.Roll roll : held.get().rolls()) if (roll.bonus() == bonus) wanted = roll.amount();
            }
            apply(player, bonus, wanted);
        }
    }

    /** The rolls that count: the main hand's relic, else the off hand's. A blank relic counts for nothing. */
    private static Optional<RelicRolls> held(ServerPlayer player) {
        Optional<RelicRolls> main = RolledRelicItem.rolls(player.getMainHandItem());
        return main.isPresent() ? main : RolledRelicItem.rolls(player.getOffhandItem());
    }

    private static void apply(ServerPlayer player, RelicBonus bonus, double wanted) {
        AttributeInstance attribute = attribute(player, bonus);
        if (attribute == null) return;
        AttributeModifier current = current(attribute, IDS[bonus.ordinal()]);
        if (current == null ? wanted == 0 : amount(current) == wanted) return;
        if (current != null) remove(attribute, IDS[bonus.ordinal()]);
        if (wanted != 0) attribute.addTransientModifier(modifier(IDS[bonus.ordinal()], wanted, bonus.multipliesBase()));
        if (bonus == RelicBonus.HEALTH && player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static AttributeInstance attribute(ServerPlayer player, RelicBonus bonus) {
        return switch (bonus) {
            case SPEED -> player.getAttribute(Attributes.MOVEMENT_SPEED);
            case ARMOR -> player.getAttribute(Attributes.ARMOR);
            case TOUGHNESS -> player.getAttribute(Attributes.ARMOR_TOUGHNESS);
            case HEALTH -> player.getAttribute(Attributes.MAX_HEALTH);
            case DAMAGE -> player.getAttribute(Attributes.ATTACK_DAMAGE);
            case ATTACK_SPEED -> player.getAttribute(Attributes.ATTACK_SPEED);
            case LUCK -> player.getAttribute(Attributes.LUCK);
            case KNOCKBACK -> player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        };
    }

    private static double amount(AttributeModifier modifier) {
        //? if >=1.20.5 {
        return modifier.amount();
        //?} else {
        /*return modifier.getAmount();
        *///?}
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

    private static AttributeModifier current(AttributeInstance attribute, Identifier id) {
        //? if >=1.21 {
        return attribute.getModifier(id);
        //?} else {
        /*return attribute.getModifier(uuid(id));
        *///?}
    }

    private static void remove(AttributeInstance attribute, Identifier id) {
        //? if >=1.21 {
        attribute.removeModifier(id);
        //?} else {
        /*attribute.removeModifier(uuid(id));
        *///?}
    }

    //? if <1.21 {
    /*private static final java.util.Map<Identifier, java.util.UUID> UUIDS = new java.util.concurrent.ConcurrentHashMap<>();

    private static java.util.UUID uuid(Identifier id) {
        return UUIDS.computeIfAbsent(id, key -> java.util.UUID.nameUUIDFromBytes(
                key.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
    *///?}
}
