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

    private static DataResult<String> validateLogId(String id) {
        return LogCatalog.translationPrefix(id).isPresent()
                ? DataResult.success(id) : DataResult.error(() -> "Unknown data-log id");
    }
    public static final RegistrationProvider.RegistryEntry<Item> ROVER_BLACK_BOX =
            ITEMS.register("rover_black_box", key -> new Item(PropertiesCompat.item(key).stacksTo(1).rarity(Rarity.RARE)));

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

    private ModItems() { }

    private static RegistrationProvider.RegistryEntry<BlockItem> blockItem(String name,
            RegistrationProvider.RegistryEntry<? extends net.minecraft.world.level.block.Block> block) {
        return ITEMS.register(name, key -> new BlockItem(block.get(), PropertiesCompat.item(key)));
    }

    private static RegistrationProvider.RegistryEntry<Item> keycard(String name, int tier) {
        return ITEMS.register(name, key -> new za.co.neroland.neroruins.puzzle.KeycardIt…8506 tokens truncated…eroruins.pale_survey_lens.tooltip.0": "A frosted glass ring from the lunar crews.",
  "item.neroruins.pale_survey_lens.tooltip.1": "The first Lattice fragments answered to motion.",
  "item.neroruins.directors_seal": "Director's Seal",
  "item.neroruins.directors_seal.tooltip.0": "A silver-edged Survey badge.",
  "item.neroruins.directors_seal.tooltip.1": "Carried aboard the Ark until its network fell quiet.",
  "item.neroruins.field_recorder": "Field Recorder",
  "item.neroruins.field_recorder.tooltip.0": "A scarred hand unit with a dim display.",
  "item.neroruins.field_recorder.tooltip.1": "The Lattice recorded changes, not speech.",
  "item.neroruins.meridian_keystone": "Meridian Keystone",
  "item.neroruins.meridian_keystone.tooltip.0": "A heat-darkened geometric key.",
  "item.neroruins.meridian_keystone.tooltip.1": "A freighter crew's warning, shaped to fit a lock.",
  "item.neroruins.reach_thermal_core": "Reach Thermal Core",
  "item.neroruins.reach_thermal_core.tooltip.0": "A blue ceramic capsule, still faintly warm.",
  "item.neroruins.reach_thermal_core.tooltip.1": "The frozen settlement lived by cutting itself off.",
  "item.neroruins.rootglass_vessel": "Rootglass Vessel",
  "item.neroruins.rootglass_vessel.tooltip.0": "A green chamber holding inert seed patterns.",
  "item.neroruins.rootglass_vessel.tooltip.1": "Life went on where the network did not reach.",
  "item.neroruins.twilight_prism": "Twilight Prism",
  "item.neroruins.twilight_prism.tooltip.0": "A smoky crystal wedge.",
  "item.neroruins.twilight_prism.tooltip.1": "The Architects let their network go on purpose.",
  "item.neroruins.resonance_heart": "Resonance Heart",
  "item.neroruins.resonance_heart.tooltip.0": "A dark crystal crossed by a moving pale line.",
  "item.neroruins.resonance_heart.tooltip.1": "A record that still admits change.",
  "block.neroruins.ballast_plate": "Ballast Plate",
  "item.neroruins.ballast_plate": "Ballast Plate",
  "gui.neroruins.vault.status.6": "This vault is sealed. Solve this room's puzzle to open it. Ballast plates need exactly as many items as they show lights; other locks open the doors and vaults around them.",
  "command.neroruins.gallery.creative_only": "The gallery can only be built or cleared in creative mode.",
  "command.neroruins.gallery.failed": "The gallery could not be built. Check the server log.",
  "command.neroruins.gallery.built": "Gallery built: %s blocks, %s items and %s structure pieces. Run /neroruins gallery clear from this spot to remove it.",
  "command.neroruins.gallery.cleared": "Gallery cleared: %s blocks and %s entities removed.",
  "command.neroruins.gallery.built_family": "Gallery built: %s blocks, %s items and %s structure pieces from %s. Run /neroruins gallery clear %4$s from this spot to remove it.",
  "command.neroruins.gallery.unknown_family": "No structure family called %s is loaded.",
  "command.neroruins.bench.timing": "%s: %s attempts, %s structures generated. Time per attempt: mean %s ms, 95th percentile %s ms, max %s ms.",
  "command.neroruins.bench.size": "Pieces per structure: mean %s, max %s. Largest extent: %s × %s × %s blocks.",
  "command.neroruins.bench.no_starts": "No sampled position produced the structure. Run the bench in a world and dimension where it generates.",
  "command.neroruins.bench.not_ruin": "Only NeroRuins structures can be benchmarked.",
  "command.neroruins.bench.failed": "The benchmark could not finish. Check the server log.",
  "command.neroruins.gallery.label.blocks": "Blocks",
  "command.neroruins.gallery.label.plate": "Target %s",
  "command.neroruins.gallery.label.items": "Items and relics",
  "command.neroruins.gallery.label.plates": "Ballast Plates",
  "block.neroruins.latticework": "Latticework",
  "item.neroruins.latticework": "Latticework",
  "block.neroruins.lattice_floor": "Lattice Floor",
  "item.neroruins.lattice_floor": "Lattice Floor",
  "block.neroruins.resonance_crystal_block": "Resonance Crystal Block",
  "item.neroruins.resonance_crystal_block": "Resonance Crystal Block",
  "block.neroruins.glyph_stone": "Glyph Stone",
  "item.neroruins.glyph_stone": "Glyph Stone",
  "command.neroruins.gallery.label.glyphs": "Architect glyphs",
  "command.neroruins.gallery.label.sentinels": "Sentinels",
  "item.neroruins.expedition_map": "Expedition Map",
  "item.neroruins.survey_scanner": "Survey Scanner",
  "expedition.neroruins.title": "Expedition Record",
  "expedition.neroruins.empty": "You have not entered any ruins yet.",
  "expedition.neroruins.hint": "Ruins you have entered, newest first. Only you can see this record.",
  "expedition.neroruins.entry": "%s (%s)",
  "expedition.neroruins.world": "World: %s",
  "expedition.neroruins.position": "Hub: %s, %s",
  "expedition.neroruins.position_not_kept": "Position not kept",
  "size.neroruins.outpost": "outpost",
  "size.neroruins.complex": "complex",
  "size.neroruins.citadel": "citadel",
  "bearing.neroruins.reading": "%s, %s",
  "bearing.neroruins.n": "north",
  "bearing.neroruins.ne": "north-east",
  "bearing.neroruins.e": "east",
  "bearing.neroruins.se": "south-east",
  "bearing.neroruins.s": "south",
  "bearing.neroruins.sw": "south-west",
  "bearing.neroruins.w": "west",
  "bearing.neroruins.nw": "north-west",
  "bearing.neroruins.here": "right here",
  "bearing.neroruins.band.near": "close by",
  "bearing.neroruins.band.medium": "some distance away",
  "bearing.neroruins.band.far": "far away",
  "message.neroruins.scanner.signal": "Ruin signal: %s, %s",
  "message.neroruins.scanner.none": "No ruin signal in range",
  "message.neroruins.relic.compass": "The needle points %s",
  "message.neroruins.relic.compass.none": "The needle drifts: no unexplored ruin in range",
  "message.neroruins.relic.recording": "Archive: %s of %s logs recorded",
  "item.neroruins.surveyors_compass.passive": "While held: points to the nearest ruin you have not entered.",
  "item.neroruins.pale_survey_lens.passive": "While held: night vision.",
  "item.neroruins.directors_seal.passive": "While held: Luck.",
  "item.neroruins.field_recorder.passive": "While held: shows how much of your archive is recorded.",
  "item.neroruins.meridian_keystone.passive": "While held: fire resistance.",
  "item.neroruins.reach_thermal_core.passive": "While held: you do not freeze.",
  "item.neroruins.rootglass_vessel.passive": "While held: slow regeneration below half health.",
  "item.neroruins.twilight_prism.passive": "While held: nearby hostile creatures glow.",
  "item.neroruins.resonance_heart.passive": "While held: slowly repairs worn equipment.",
  "block.neroruins.ruin_spawner": "Ruin Spawner",
  "item.neroruins.ruin_spawner": "Ruin Spawner",
  "block.neroruins.arc_grate": "Arc Grate",
  "item.neroruins.arc_grate": "Arc Grate",
  "entity.neroruins.sentinel_mk1": "Sentinel Mk I",
  "entity.neroruins.sentinel_mk2": "Sentinel Mk II",
  "entity.neroruins.sentinel_mk3": "Sentinel Mk III",
  "item.neroruins.sentinel_mk1_spawn_egg": "Sentinel Mk I Spawn Egg",
  "item.neroruins.sentinel_mk2_spawn_egg": "Sentinel Mk II Spawn Egg",
  "item.neroruins.sentinel_mk3_spawn_egg": "Sentinel Mk III Spawn Egg",
  "block.neroruins.sealed_door": "Sealed Door",
  "item.neroruins.sealed_door": "Sealed Door",
  "block.neroruins.glyph_clue": "Glyph Clue",
  "item.neroruins.glyph_clue": "Glyph Clue",
  "block.neroruins.glyph_lock": "Glyph Lock",
  "item.neroruins.glyph_lock": "Glyph Lock",
  "container.neroruins.glyph_lock": "Glyph Lock",
  "block.neroruins.conduit": "Conduit",
  "item.neroruins.conduit": "Conduit",
  "block.neroruins.conduit_source": "Conduit Source",
  "item.neroruins.conduit_source": "Conduit Source",
  "block.neroruins.conduit_lock": "Conduit Lock",
  "item.neroruins.conduit_lock": "Conduit Lock",
  "block.neroruins.resonance_pylon": "Resonance Pylon",
  "item.neroruins.resonance_pylon": "Resonance Pylon",
  "block.neroruins.resonance_clue": "Tuning Crystal",
  "item.neroruins.resonance_clue": "Tuning Crystal",
  "block.neroruins.card_reader": "Card Reader",
  "item.neroruins.card_reader": "Card Reader",
  "block.neroruins.relic_socket": "Relic Socket",
  "block.neroruins.reinforced_survey_hull": "Reinforced Survey Hull",
  "item.neroruins.reinforced_survey_hull": "Reinforced Survey Hull",
  "block.neroruins.reinforced_rusted_survey_hull": "Reinforced Rusted Survey Hull",
  "item.neroruins.reinforced_rusted_survey_hull": "Reinforced Rusted Survey Hull",
  "block.neroruins.reinforced_latticework": "Reinforced Latticework",
  "item.neroruins.reinforced_latticework": "Reinforced Latticework",
  "block.neroruins.reinforced_lattice_floor": "Reinforced Lattice Floor",
  "item.neroruins.reinforced_lattice_floor": "Reinforced Lattice Floor",
  "item.neroruins.relic_socket": "Relic Socket",
  "item.neroruins.survey_keycard": "Survey Keycard (Tier 1)",
  "item.neroruins.security_keycard": "Security Keycard (Tier 2)",
  "item.neroruins.command_keycard": "Command Keycard (Tier 3)",
  "gui.neroruins.glyph_lock.clear": "Clear",
  "gui.neroruins.glyph_lock.enter": "Enter",
  "gui.neroruins.glyph_lock.status.0": "Enter the four glyphs carved on this room's wall, read from left to right as you face it.",
  "gui.neroruins.glyph_lock.status.1": "Wrong sequence. The lock is resetting.",
  "gui.neroruins.glyph_lock.status.2": "The lock is open.",
  "gui.neroruins.glyph_lock.status.3": "This lock is dead. It has no sequence to check.",
  "gui.neroruins.glyph_lock.status.4": "The lock is resetting. Wait a moment.",
  "gui.neroruins.puzzle.opened": "Something unseals nearby.",
  "gui.neroruins.card_reader.denied": "Access denied. This reader needs a tier %s keycard or higher.",
  "gui.neroruins.relic_socket.wants": "The socket is shaped for the %s.",
  "gui.neroruins.relic_socket.returned": "The socket reads the relic and releases it back to you.",
  "gui.neroruins.vault.status.7": "Another explorer opened this vault first. It has been claimed.",
  "map.layer.neroruins.ruins": "Ruins",
  "map.neroruins.ruin.claimed": "Vault claimed",
  "map.layer.neroruins.expedition_target": "Expedition bearing",
  "map.neroruins.expedition_target": "Surveyor's Compass bearing",
  "map.layer.neroruins.rooms": "Ruin rooms",
  "chart.neroruins.ruin": "Charted ruin",
  "message.neroruins.recovery.hint": "Frontier Recovery: This sample vault doubles as the lab control panel. With both hands empty, sneak-use it to begin.",
  "message.neroruins.recovery.disabled": "Frontier Recovery is disabled while vaults are disabled.",
  "message.neroruins.recovery.open_vault": "Solve and claim this sample vault before commissioning the lab.",
  "message.neroruins.recovery.no_signal": "Lab offline: connect a redstone signal to the sample vault.",
  "message.neroruins.recovery.no_air": "Lab offline: use Nerospace life support to make the air above the sample vault breathable.",
  "message.neroruins.recovery.air_unavailable": "This Nerospace build does not expose the breathable-zone check needed for Frontier Recovery.",
  "message.neroruins.recovery.online": "Commissioning. Stand clear of the panel while the lab runs its startup checks.",
  "message.neroruins.recovery.need_resupply": "The lab can exchange 16 raw hematite for 2 hull plating.",
  "message.neroruins.recovery.analysed": "Black box decoded: O₂ Reclaimer recovered. The restored lab now exchanges 16 raw hematite for 2 hull plating.",
  "message.neroruins.recovery.resupplied": "Resupply complete: 2 hull plating received.",
  "message.neroruins.recovery.full": "Make room in your inventory. Nothing was used.",
  "message.neroruins.recovery.unavailable": "The recovery supplies are not available with these installed mods.",
  "item.neroruins.rover_black_box": "Rover Black Box",
  "message.neroruins.recovery.stable": "ATMOSPHERE STABLE · LAB ONLINE",
  "message.neroruins.recovery.booting": "The lab is running its startup checks.",
  "message.neroruins.recovery.rover_signal": "Distress signal acquired. On the Martian surface, sneak-use a Survey Scanner to follow it. Recover the Rover Black Box and bring it here.",
  "message.neroruins.recovery.bearing": "ROVER DISTRESS SIGNAL: %1$s (%2$s blocks)",
  "message.neroruins.recovery.no_signal_found": "No rover signal in range. Move farther across the Martian surface and scan again.",
  "message.neroruins.recovery.transmission_one": "ROVER 07 / FINAL LOG: The storm took the antenna. We have one bottle for the two of us.",
  "message.neroruins.recovery.transmission_two": "Override the suit's recirculation curve. Don't come looking for us. Keep the lab breathing."
}
