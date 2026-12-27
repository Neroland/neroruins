package za.co.neroland.neroruins.registry;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponentType;
//?}
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.item.DataShardItem;
import za.co.neroland.neroruins.item.RelicItem;
import za.co.neroland.neroruins.lore.LogCatalog;
import za.co.neroland.neroruins.platform.Services;

public final class ModItems {
    //? if >=1.20.5 {
    private static final RegistrationProvider<DataComponentType<?>> COMPONENTS =
            Services.REGISTRATION.provider(Registries.DATA_COMPONENT_TYPE, NeroRuinsCommon.MOD_ID);
    //?}
    private static final RegistrationProvider<Item> ITEMS =
            Services.REGISTRATION.provider(Registries.ITEM, NeroRuinsCommon.MOD_ID);

    //? if >=1.20.5 {
    public static final RegistrationProvider.RegistryEntry<DataComponentType<String>> LOG_ID =
            COMPONENTS.register("log_id", key -> DataComponentType.<String>builder().persistent(
                    Codec.STRING.flatXmap(ModItems::validateLogId, ModItems::validateLogId)).build());
    //?}

    //? if >=1.20.5 {
    // The world a Starlog belongs to: one of the seven Precursor Trail ids.
    public static final RegistrationProvider.RegistryEntry<DataComponentType<String>> STARLOG_WORLD =
            COMPONENTS.register("starlog_world", key -> DataComponentType.<String>builder().persistent(
                    Codec.STRING.flatXmap(ModItems::validateWorld, ModItems::validateWorld)).build());
    //?}

    //? if >=1.20.5 {
    // A rolled relic's tier and bonuses, in RelicRolls' text form.
    public static final RegistrationProvider.RegistryEntry<DataComponentType<String>> RELIC_ROLLS =
            COMPONENTS.register("relic_rolls", key -> DataComponentType.<String>builder().persistent(
                    Codec.STRING.flatXmap(ModItems::validateRolls, ModItems::validateRolls)).build());
    // The site an Expedition Key won in a sealed site leads to; a crafted key has none.
    public static final RegistrationProvider.RegistryEntry<DataComponentType<Long>> RUN_SEED =
            COMPONENTS.register("run_seed", key -> DataComponentType.<Long>builder().persistent(Codec.LONG).build());
    //?}

    private static DataResult<String> validateRolls(String rolls) {
        return za.co.neroland.neroruins.relic.RelicRolls.parse(rolls).isPresent()
                ? DataResult.success(rolls) : DataResult.error(() -> "Unreadable relic rolls");
    }

    private static DataResult<String> validateWorld(String id) {
        return za.co.neroland.neroruins.trail.TrailWorld.byId(id).isPresent()
                ? DataResult.success(id) : DataResult.error(() -> "Unknown Precursor Trail world");
    }

    private static DataResult<String> validateLogId(String id) {
        return LogCatalog.translationPrefix(id).isPresent()
                ? DataResult.success(id) : DataResult.error(() -> "Unknown data-log id");
    }
    public static final RegistrationProvider.RegistryEntry<Item> DATA_SHARD =
            ITEMS.register("data_shard", key -> new DataShardItem(PropertiesCompat.item(key).stacksTo(1)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> SURVEY_HULL =
            ITEMS.register("survey_hull", key -> new BlockItem(ModBlocks.SURVEY_HULL.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> RUSTED_SURVEY_HULL =
            ITEMS.register("rusted_survey_hull", key -> new BlockItem(ModBlocks.RUSTED_SURVEY_HULL.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> LOG_TERMINAL =
            ITEMS.register("log_terminal", key -> new BlockItem(ModBlocks.LOG_TERMINAL.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> VAULT_CACHE =
            ITEMS.register("vault_cache", key -> new BlockItem(ModBlocks.VAULT_CACHE.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> LATTICEWORK =
            ITEMS.register("latticework", key -> new BlockItem(ModBlocks.LATTICEWORK.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> LATTICE_FLOOR =
            ITEMS.register("lattice_floor", key -> new BlockItem(ModBlocks.LATTICE_FLOOR.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> RESONANCE_CRYSTAL_BLOCK =
            ITEMS.register("resonance_crystal_block", key -> new BlockItem(ModBlocks.RESONANCE_CRYSTAL_BLOCK.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> GLYPH_STONE =
            ITEMS.register("glyph_stone", key -> new BlockItem(ModBlocks.GLYPH_STONE.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> BALLAST_PLATE =
            ITEMS.register("ballast_plate", key -> new BlockItem(ModBlocks.BALLAST_PLATE.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<Item> EXPEDITION_MAP =
            ITEMS.register("expedition_map", key -> new za.co.neroland.neroruins.item.ExpeditionMapItem(
                    PropertiesCompat.item(key).stacksTo(1)));
    public static final RegistrationProvider.RegistryEntry<Item> SURVEY_SCANNER =
            ITEMS.register("survey_scanner", key -> new za.co.neroland.neroruins.item.SurveyScannerItem(
                    PropertiesCompat.item(key).stacksTo(1)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> RUIN_SPAWNER =
            ITEMS.register("ruin_spawner", key -> new BlockItem(ModBlocks.RUIN_SPAWNER.get(), PropertiesCompat.item(key)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> ARC_GRATE =
            ITEMS.register("arc_grate", key -> new BlockItem(ModBlocks.ARC_GRATE.get(), PropertiesCompat.item(key)));
    /** Sentinel spawn eggs, in mark order. */
    public static final List<RegistrationProvider.RegistryEntry<Item>> SENTINEL_EGGS = List.of(
            ITEMS.register("sentinel_mk1_spawn_egg", key -> new za.co.neroland.neroruins.guardian.SentinelSpawnEggItem(
                    PropertiesCompat.item(key), ModEntities.SENTINEL_MK1)),
            ITEMS.register("sentinel_mk2_spawn_egg", key -> new za.co.neroland.neroruins.guardian.SentinelSpawnEggItem(
                    PropertiesCompat.item(key), ModEntities.SENTINEL_MK2)),
            ITEMS.register("sentinel_mk3_spawn_egg", key -> new za.co.neroland.neroruins.guardian.SentinelSpawnEggItem(
                    PropertiesCompat.item(key), ModEntities.SENTINEL_MK3)));
    public static final RegistrationProvider.RegistryEntry<Item> WARDEN_SENTINEL_EGG =
            ITEMS.register("warden_sentinel_spawn_egg", key -> new za.co.neroland.neroruins.guardian.SentinelSpawnEggItem(
                    PropertiesCompat.item(key), ModEntities.WARDEN_SENTINEL));

    /** The nine chapter relics, in chapter order (Earth to the Lattice's last room). */
    public static final List<RegistrationProvider.RegistryEntry<Item>> RELICS = List.of(
            relic("surveyors_compass"),
            relic("pale_survey_lens"),
            relic("directors_seal"),
            relic("field_recorder"),
            relic("meridian_keystone"),
            relic("reach_thermal_core"),
            relic("rootglass_vessel"),
            relic("twilight_prism"),
            relic("resonance_heart"));

    // Puzzle fixtures and keycards (decision 032).
    public static final RegistrationProvider.RegistryEntry<BlockItem> SEALED_DOOR = blockItem("sealed_door", ModBlocks.SEALED_DOOR);
    public static final RegistrationProvider.RegistryEntry<BlockItem> GLYPH_CLUE = blockItem("glyph_clue", ModBlocks.GLYPH_CLUE);
    public static final RegistrationProvider.RegistryEntry<BlockItem> GLYPH_LOCK = blockItem("glyph_lock", ModBlocks.GLYPH_LOCK);
    public static final RegistrationProvider.RegistryEntry<BlockItem> CONDUIT = blockItem("conduit", ModBlocks.CONDUIT);
    public static final RegistrationProvider.RegistryEntry<BlockItem> CONDUIT_SOURCE = blockItem("conduit_source", ModBlocks.CONDUIT_SOURCE);
    public static final RegistrationProvider.RegistryEntry<BlockItem> CONDUIT_LOCK = blockItem("conduit_lock", ModBlocks.CONDUIT_LOCK);
    public static final RegistrationProvider.RegistryEntry<BlockItem> RESONANCE_PYLON = blockItem("resonance_pylon", ModBlocks.RESONANCE_PYLON);
    public static final RegistrationProvider.RegistryEntry<BlockItem> RESONANCE_CLUE = blockItem("resonance_clue", ModBlocks.RESONANCE_CLUE);
    public static final RegistrationProvider.RegistryEntry<BlockItem> CARD_READER = blockItem("card_reader", ModBlocks.CARD_READER);
    public static final RegistrationProvider.RegistryEntry<BlockItem> RELIC_SOCKET = blockItem("relic_socket", ModBlocks.RELIC_SOCKET);
    /** Keycards by tier: survey, security, command. */
    public static final List<RegistrationProvider.RegistryEntry<Item>> KEYCARDS = List.of(
            keycard("survey_keycard", 1), keycard("security_keycard", 2), keycard("command_keycard", 3));

    public static final List<RegistrationProvider.RegistryEntry<BlockItem>> REINFORCED = List.of(
            blockItem("reinforced_survey_hull", ModBlocks.REINFORCED_SURVEY_HULL),
            blockItem("reinforced_rusted_survey_hull", ModBlocks.REINFORCED_RUSTED_SURVEY_HULL),
            blockItem("reinforced_latticework", ModBlocks.REINFORCED_LATTICEWORK),
            blockItem("reinforced_lattice_floor", ModBlocks.REINFORCED_LATTICE_FLOOR));

    // Precursor Trail.
    public static final RegistrationProvider.RegistryEntry<Item> STARLOG =
            ITEMS.register("starlog", key -> new za.co.neroland.neroruins.item.StarlogItem(
                    PropertiesCompat.item(key).stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistrationProvider.RegistryEntry<Item> STARLOG_SHARD =
            ITEMS.register("starlog_shard", key -> new za.co.neroland.neroruins.item.TrailItem(
                    PropertiesCompat.item(key).stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistrationProvider.RegistryEntry<BlockItem> ATMOSPHERE_CORE =
            blockItem("atmosphere_core", ModBlocks.ATMOSPHERE_CORE);
    /** The three Precursor relics: Rebreather, Gravity Anchor and (finale only) the Origin Lodestar. */
    public static final RegistrationProvider.RegistryEntry<Item> PRECURSOR_REBREATHER = relic("precursor_rebreather");
    public static final RegistrationProvider.RegistryEntry<Item> GRAVITY_ANCHOR = relic("gravity_anchor");
    public static final RegistrationProvider.RegistryEntry<Item> ORIGIN_LODESTAR = relic("origin_lodestar");
    public static final List<RegistrationProvider.RegistryEntry<Item>> PRECURSOR_RELICS =
            List.of(PRECURSOR_REBREATHER, GRAVITY_ANCHOR, ORIGIN_LODESTAR);

    // Rolled relics (relic/): the Relic Bench and the three relics, in family order.
    public static final RegistrationProvider.RegistryEntry<BlockItem> RELIC_BENCH = blockItem("relic_bench", ModBlocks.RELIC_BENCH);
    public static final RegistrationProvider.RegistryEntry<Item> LATTICE_SIGIL =
            rolledRelicItem(za.co.neroland.neroruins.relic.RelicFamily.LATTICE_SIGIL);
    public static final RegistrationProvider.RegistryEntry<Item> RESONANT_IDOL =
            rolledRelicItem(za.co.neroland.neroruins.relic.RelicFamily.RESONANT_IDOL);
    public static final RegistrationProvider.RegistryEntry<Item> WARDENS_SPLINTER =
            rolledRelicItem(za.co.neroland.neroruins.relic.RelicFamily.WARDENS_SPLINTER);
    public static final List<RegistrationProvider.RegistryEntry<Item>> ROLLED_RELICS =
            List.of(LATTICE_SIGIL, RESONANT_IDOL, WARDENS_SPLINTER);

    // Sealed sites (gate/, run/): the Precursor Gate and the five Expedition Keys, by tier.
    public static final RegistrationProvider.RegistryEntry<BlockItem> PRECURSOR_GATE_FRAME =
            blockItem("precursor_gate_frame", ModBlocks.PRECURSOR_GATE_FRAME);
    public static final RegistrationProvider.RegistryEntry<BlockItem> PRECURSOR_GATE_CORE =
            blockItem("precursor_gate_core", ModBlocks.PRECURSOR_GATE_CORE);
    public static final List<RegistrationProvider.RegistryEntry<Item>> EXPEDITION_KEYS =
            List.of(expeditionKey(1), expeditionKey(2), expeditionKey(3), expeditionKey(4), expeditionKey(5));

    private ModItems() { }

    private static RegistrationProvider.RegistryEntry<Item> expeditionKey(int tier) {
        return ITEMS.register("expedition_key_" + tier, key -> new za.co.neroland.neroruins.gate.ExpeditionKeyItem(tier,
                PropertiesCompat.item(key).stacksTo(1).rarity(tier < 3 ? Rarity.UNCOMMON : tier < 5 ? Rarity.RARE : Rarity.EPIC)));
    }

    public static RegistrationProvider.RegistryEntry<Item> rolledRelic(za.co.neroland.neroruins.relic.RelicFamily family) {
        return ROLLED_RELICS.get(family.ordinal());
    }

    private static RegistrationProvider.RegistryEntry<Item> rolledRelicItem(za.co.neroland.neroruins.relic.RelicFamily family) {
        return ITEMS.register(family.id(), key -> new za.co.neroland.neroruins.relic.RolledRelicItem(family,
                PropertiesCompat.item(key).stacksTo(1).rarity(Rarity.RARE)));
    }

    private static RegistrationProvider.RegistryEntry<BlockItem> blockItem(String name,
            RegistrationProvider.RegistryEntry<? extends net.minecraft.world.level.block.Block> block) {
        return ITEMS.register(name, key -> new BlockItem(block.get(), PropertiesCompat.item(key)));
    }

    private static RegistrationProvider.RegistryEntry<Item> keycard(String name, int tier) {
        return ITEMS.register(name, key -> new za.co.neroland.neroruins.puzzle.KeycardItem(tier,
                PropertiesCompat.item(key).stacksTo(1).rarity(tier == 3 ? Rarity.RARE : Rarity.UNCOMMON)));
    }

    private static RegistrationProvider.RegistryEntry<Item> relic(String name) {
        return ITEMS.register(name, key -> new RelicItem(PropertiesCompat.item(key).stacksTo(1).rarity(Rarity.EPIC)));
    }

    public static void init() { }
}
