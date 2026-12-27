package za.co.neroland.neroruins.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;

public final class ArchiveExport {
    private static final String DIRECTORY = "neroruins-exports";

    private ArchiveExport() { }

    public static Path write(Path worldRoot, UUID player, Map<String, Long> archive,
            Map<ClaimLedger.Location, Long> claims, Map<ClaimLedger.Location, ClaimLedger.Reservation> reservations,
            java.util.List<ExpeditionRecord.Discovery> expeditions) throws IOException {
        return write(worldRoot, player, archive, claims, reservations, expeditions, java.util.List.of());
    }

    public static Path write(Path worldRoot, UUID player, Map<String, Long> archive,
            Map<ClaimLedger.Location, Long> claims, Map<ClaimLedger.Location, ClaimLedger.Reservation> reservations,
            java.util.List<ExpeditionRecord.Discovery> expeditions, java.util.List<ExpeditionRecord.Chart> charts)
            throws IOException {
        return write(worldRoot, player, document(archive, claims, reservations, expeditions, charts));
    }

    /** Writes a finished {@link #document} to the player's export file. */
    public static Path write(Path worldRoot, UUID player, JsonObject document) throws IOException {
        Path directory = directory(worldRoot, true);
        Path output = directory.resolve(player + ".json");
        JsonObject root = new JsonObject();
        root.addProperty("player", player.toString());
        document.entrySet().forEach(entry -> root.add(entry.getKey(), entry.getValue()));
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n";
        Files.writeString(output, json, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
        return Path.of(DIRECTORY, output.getFileName().toString());
    }

    /**
     * One player's own NeroRuins records as JSON, without their UUID: the archive, vault claims, held vault
     * rewards and expedition discoveries. The body of both the {@code /neroruins privacy export} file and
     * Neroland Core's {@code /neroland data exportme}.
     */
    public static JsonObject document(Map<String, Long> archive,
            Map<ClaimLedger.Location, Long> claims, Map<ClaimLedger.Location, ClaimLedger.Reservation> reservations,
            java.util.List<ExpeditionRecord.Discovery> expeditions) {
        return document(archive, claims, reservations, expeditions, java.util.List.of());
    }

    /** As above, plus the player's sealed-site row, or null when they have none. */
    public static JsonObject document(Map<String, Long> archive,
            Map<ClaimLedger.Location, Long> claims, Map<ClaimLedger.Location, ClaimLedger.Reservation> reservations,
            java.util.List<ExpeditionRecord.Discovery> expeditions, java.util.List<ExpeditionRecord.Chart> charts,
            @org.jetbrains.annotations.Nullable JsonObject runs) {
        JsonObject root = document(archive, claims, reservations, expeditions, charts);
        if (runs != null) root.add("sealed_sites", runs);
        return root;
    }

    /** As above, plus the trail charts a decoded Starlog wrote into the player's Expedition Record. */
    public static JsonObject document(Map<String, Long> archive,
            Map<ClaimLedger.Location, Long> claims, Map<ClaimLedger.Location, ClaimLedger.Reservation> reservations,
            java.util.List<ExpeditionRecord.Discovery> expeditions, java.util.List<ExpeditionRecord.Chart> charts) {
        JsonObject root = new JsonObject();
        JsonObject entries = new JsonObject();
        new TreeMap<>(archive).forEach(entries::addProperty);
        root.add("archive", entries);
        JsonArray vaultClaims = new JsonArray();
        claims.entrySet().stream().sorted(java.util.Comparator
                .comparing((Map.Entry<ClaimLedger.Location, Long> entry) -> entry.getKey().dimension())
                .thenComparingInt(entry -> entry.getKey().x()).thenComparingInt(entry -> entry.getKey().y())
                .thenComparingInt(entry -> entry.getKey().z())).forEach(entry -> {
                    JsonObject claim = new JsonObject();
                    claim.addProperty("dimension", entry.getKey().dimension());
                    claim.addProperty("x", entry.getKey().x());
                    claim.addProperty("y", entry.getKey().y());
                    claim.addProperty("z", entry.getKey().z());
                    claim.addProperty("claimed_at", entry.getValue());
                    vaultClaims.add(claim);
                });
        root.add("vault_claims", vaultClaims);
        JsonArray held = new JsonArray();
        reservations.entrySet().stream().sorted(java.util.Comparator
                .comparing((Map.Entry<ClaimLedger.Location, ClaimLedger.Reservation> entry) -> entry.getKey().dimension())
                .thenComparingInt(entry -> entry.getKey().x()).thenComparingInt(entry -> entry.getKey().y())
                .thenComparingInt(entry -> entry.getKey().z())).forEach(entry -> {
                    JsonObject reservation = new JsonObject();
                    reservation.addProperty("dimension", entry.getKey().dimension());
                    reservation.addProperty("x", entry.getKey().x());
                    reservation.addProperty("y", entry.getKey().y());
                    reservation.addProperty("z", entry.getKey().z());
                    reservation.addProperty("loot_table", entry.getValue().lootTable());
                    reservation.addProperty("reserved_at", entry.getValue().reservedAt());
                    JsonArray items = new JsonArray();
                    entry.getValue().items().forEach(item -> items.add(item.toString()));
                    reservation.add("items", items);
                    held.add(reservation);
                });
        root.add("held_vault_rewards", held);
        JsonArray discoveries = new JsonArray();
        expeditions.forEach(discovery -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("structure", discovery.structure());
            entry.addProperty("family", discovery.family());
            entry.addProperty("size_class", discovery.sizeClass());
            entry.addProperty("dimension", discovery.dimension());
            discovery.hub().ifPresent(hub -> {
                entry.addProperty("x", hub.x());
                entry.addProperty("y", hub.y());
                entry.addProperty("z", hub.z());
            });
            entry.addProperty("first_seen", discovery.firstSeen());
            discoveries.add(entry);
        });
        root.add("expeditions", discoveries);
        if (!charts.isEmpty()) {
            JsonArray charted = new JsonArray();
            charts.forEach(chart -> {
                JsonObject entry = new JsonObject();
                entry.addProperty("structure", chart.structure());
                entry.addProperty("dimension", chart.dimension());
                entry.addProperty("x", chart.hub().x());
                entry.addProperty("y", chart.hub().y());
                entry.addProperty("z", chart.hub().z());
                entry.addProperty("charted_at", chart.charted());
                charted.add(entry);
            });
            root.add("trail_charts", charted);
        }
        return root;
    }

    public static void erase(Path worldRoot, UUID player) throws IOException {
        Path directory = directory(worldRoot, false);
        if (directory != null) Files.deleteIfExists(directory.resolve(player + ".json"));
    }

    private static Path directory(Path root, boolean create) throws IOException {
        Path directory = root.resolve(DIRECTORY);
        if (create) Files.createDirectories(directory);
        if (!Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) return null;
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Archive export directory is not a directory");
        }
        return directory;
    }
}
