package za.co.neroland.neroruins.map;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.neroruins.NeroRuinsCommon;

/**
 * NeroRuins' map layers for any Neroland map consumer (Neroland Core's map API). {@code neroruins:ruins}: the hubs of
 * ruin complexes the viewer has entered themself, from their own Expedition Record, shown only while that record
 * still holds the hub position. A ruin where the viewer has claimed a vault is drawn in its claimed state.
 * {@code neroruins:rooms} (since 0.10.0): the rooms of those same ruins, one area per structure piece with the
 * piece's height band, so a map can show a ruin floor by floor. {@code neroruins:expedition_target}: the
 * Surveyor's Compass bearing. Nothing is shown to anyone else, and NeroRuins stores nothing new for it.
 */
public final class RuinsMapLayers {

    private static final Logger LOGGER = LoggerFactory.getLogger("NeroRuins/Map");

    public static final Identifier RUINS = id("ruins");
    static final Identifier ICON_RUIN = id("ruin");
    static final Identifier ICON_CLAIMED = id("vault_claimed");
    /** One area per room of each ruin in {@link #RUINS}, with its height band. */
    public static final Identifier ROOMS = id("rooms");
    /** Direction-only marker towards the holder's Surveyor's Compass target. */
    public static final Identifier EXPEDITION_TARGET = id("expedition_target");
    static final Identifier ICON_EXPEDITION_TARGET = id("expedition_target");

    private RuinsMapLayers() {
    }

    /** Registers the provider with Core; never throws. Called once from {@code NeroRuinsCommon.init()}. */
    public static void register() {
        try {
            MapLayerRegistry.register(new RuinsMapLayerProvider(RuinsMapSource.SERVER));
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("NeroRuins map layers not registered ({})", e.getClass().getSimpleName());
        }
    }

    /** Forgets the remembered room geometry; called when the server stops. */
    public static void serverStopped() {
        RuinRooms.clear();
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, path);
    }
}
