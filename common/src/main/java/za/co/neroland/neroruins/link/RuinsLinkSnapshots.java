package za.co.neroland.neroruins.link;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.link.LinkSnapshotProvider;

import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.telemetry.NeroRuinsTelemetry;

/**
 * The read side of the link module: one section at a time, for the asking player only. Gathers that player's
 * rows through {@link RuinsLinkSource} and hands them to {@link RuinsLinkJson}; nothing here writes anything.
 *
 * <p>Server thread only (Core's contract). A failing section answers with an empty object and is logged by
 * section name and exception class only, never by who asked.
 */
final class RuinsLinkSnapshots implements LinkSnapshotProvider {

    private final RuinsLinkSource source;

    RuinsLinkSnapshots(RuinsLinkSource source) {
        this.source = source;
    }

    @Override
    public String moduleId() {
        return RuinsLinkModule.MODULE_ID;
    }

    @Override
    public int schemaVersion() {
        return RuinsLinkModule.SCHEMA_VERSION;
    }

    @Override
    public List<String> sections() {
        return RuinsLinkModule.SECTIONS;
    }

    @Override
    public JsonObject snapshot(UUID playerId, String section, Map<String, String> params) {
        if (playerId == null || section == null) {
            return new JsonObject();
        }
        try {
            return switch (section) {
                case RuinsLinkModule.SECTION_CATALOGUE -> RuinsLinkJson.catalogue();
                case RuinsLinkModule.SECTION_ARCHIVE -> RuinsLinkJson.archive(source.archive(playerId));
                case RuinsLinkModule.SECTION_EXPEDITIONS -> RuinsLinkJson.expeditions(source.discoveries(playerId));
                case RuinsLinkModule.SECTION_VAULTS ->
                        RuinsLinkJson.vaults(source.claims(playerId), source.heldRewards(playerId));
                case RuinsLinkModule.SECTION_MILESTONES ->
                        RuinsLinkJson.milestones(RuinsLinkJson.milestoneGates(), gate -> source.gateOpen(playerId, gate));
                case RuinsLinkModule.SECTION_RUNS -> RuinsLinkJson.runs(source.runs(playerId));
                default -> new JsonObject();
            };
        } catch (RuntimeException e) {
            NeroRuinsCommon.LOGGER.warn("[NeroRuins] NeroLink snapshot section '{}' failed ({}); returning nothing.",
                    section, e.getClass().getSimpleName());
            NeroRuinsTelemetry.captureHandledException(e, "link-snapshot", section);
            return new JsonObject();
        }
    }
}
