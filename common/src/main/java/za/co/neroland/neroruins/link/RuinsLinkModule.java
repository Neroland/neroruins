package za.co.neroland.neroruins.link;

import java.util.List;

import za.co.neroland.nerolandcore.link.LinkModuleInfo;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;

import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.platform.Services;
import za.co.neroland.neroruins.telemetry.NeroRuinsTelemetry;

/**
 * NeroRuins' plug into Neroland Core's link API: the seam a companion client reaches a player's own expedition
 * records through, without NeroRuins knowing that any such client exists.
 *
 * <p>The module is plain server-side Java against Core's {@link za.co.neroland.nerolandcore.link} package: no
 * loader wiring, no networking and no HTTP of its own. The separate NeroLink bridge mod reads Core's registry and
 * serves it; with no bridge installed this costs one registry entry.
 *
 * <p><b>Snapshot only.</b> NeroRuins registers a {@link RuinsLinkSnapshots} provider and nothing else: no
 * actions (nothing in a ruin should be done from a phone) and no events or alerts.
 *
 * <h2>Privacy (POPIA/GDPR)</h2>
 *
 * <p><b>Own data only.</b> Every player section is read from the requesting player's own rows in the stores the
 * mod already keeps ({@code PlayerArchive}, {@code ExpeditionRecord}, {@code ClaimLedger}, {@code RunLedger})
 * and their own Neroland Core record gates. No coordinates are sent, not even the requester's own: a ruin is named by its
 * structure type, family, size class and world, and a sealed site by its tier only. Nothing carries another player's UUID, name or records, and no
 * section lists ruins, vaults or bases across players. The {@code catalogue} section is static mod data.
 *
 * <p><b>No new store.</b> The module reads the live stores and keeps nothing itself, so Core's
 * {@code PlayerDataErasure} hook (which already covers those stores) needs no extra wiring: an erased player
 * immediately reads as having nothing.
 *
 * <p>Bump {@link #SCHEMA_VERSION} whenever a section's shape changes.
 */
public final class RuinsLinkModule {

    /** The link module id: the mod id, as the ecosystem convention requires. */
    public static final String MODULE_ID = NeroRuinsCommon.MOD_ID;

    /** The snapshot schema revision. Bump on any change to a section's shape. */
    public static final int SCHEMA_VERSION = 2;

    /** Section: ruin families, size classes, loot tiers and Codex chapters. Static, no player data. */
    public static final String SECTION_CATALOGUE = "catalogue";

    /** Section: the requester's own archived data logs and Codex chapter progress. */
    public static final String SECTION_ARCHIVE = "archive";

    /** Section: the requester's own Expedition Record, without positions. */
    public static final String SECTION_EXPEDITIONS = "expeditions";

    /** Section: the requester's own vault claims and held rewards, counted per world, without positions. */
    public static final String SECTION_VAULTS = "vaults";

    /** Section: which of NeroRuins' record gates the requester has opened. */
    public static final String SECTION_MILESTONES = "milestones";

    /** Section: the requester's own sealed site record, and the site they are in now, without any place. */
    public static final String SECTION_RUNS = "runs";

    /** Every section, in discovery order. */
    public static final List<String> SECTIONS = List.of(
            SECTION_CATALOGUE, SECTION_ARCHIVE, SECTION_EXPEDITIONS, SECTION_VAULTS, SECTION_MILESTONES,
            SECTION_RUNS);

    private RuinsLinkModule() {
    }

    /**
     * Registers the snapshot provider with Core. Called <b>last</b> from {@link NeroRuinsCommon#init()}.
     * Never throws: ruins work perfectly well with no link module, so any problem is logged and swallowed.
     */
    public static void init() {
        try {
            LinkModuleInfo info = new LinkModuleInfo(MODULE_ID, modVersion(), SCHEMA_VERSION, SECTIONS, List.of());
            NeroLinkRegistry.registerSnapshotProvider(new RuinsLinkSnapshots(RuinsLinkSource.SERVER), info);
        } catch (RuntimeException | LinkageError e) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] Could not register the NeroLink module; companion clients will "
                    + "not see NeroRuins data. Ruins themselves are unaffected. ({})", e.getClass().getSimpleName());
            NeroRuinsTelemetry.captureHandledException(e, "link-module", "register");
        }
    }

    /** This mod's public version string for discovery, or {@code "unknown"}. */
    private static String modVersion() {
        try {
            String version = Services.PLATFORM.getModVersion();
            return version == null || version.isBlank() ? "unknown" : version;
        } catch (RuntimeException e) {
            return "unknown";
        }
    }
}
