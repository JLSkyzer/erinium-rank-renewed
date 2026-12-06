package fr.eriniumgroup.rank;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import fr.eriniumgroup.permission.PermissionValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Stockage des données joueurs dans un seul fichier JSON ({@code players.json}), écrit de
 * façon atomique. Un fichier illisible lève une {@link IOException} : on ne l'écrase jamais
 * silencieusement (sinon la sauvegarde suivante détruirait les données).
 */
public final class PlayerDataStorage {

    public static final int FORMAT_VERSION = 1;

    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerDataStorage.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;

    public PlayerDataStorage(Path file) {
        this.file = file;
    }

    public Map<UUID, PlayerData> load() throws IOException {
        Map<UUID, PlayerData> result = new LinkedHashMap<>();
        if (!Files.isRegularFile(file)) return result;
        try {
            JsonElement root = com.google.gson.JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!root.isJsonObject()) throw new JsonParseException("Racine JSON invalide");
            JsonObject o = root.getAsJsonObject();
            int version = o.has("formatVersion") ? o.get("formatVersion").getAsInt() : 1;
            if (version > FORMAT_VERSION) {
                throw new JsonParseException("Format de joueurs trop récent (" + version + " > " + FORMAT_VERSION + ")");
            }
            if (!o.has("players")) return result;
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("players").entrySet()) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(e.getKey());
                } catch (IllegalArgumentException ex) {
                    LOGGER.warn("UUID invalide dans {}, entrée ignorée : {}", file, e.getKey());
                    continue;
                }
                result.put(uuid, readPlayer(e.getValue().getAsJsonObject()));
            }
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException | IllegalArgumentException ex) {
            throw new IOException("Fichier joueurs illisible : " + file + " (" + ex.getMessage() + ")", ex);
        }
        return result;
    }

    public void save(Map<UUID, PlayerData> players) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("formatVersion", FORMAT_VERSION);
        JsonObject playersJson = new JsonObject();
        Map<String, PlayerData> sorted = new TreeMap<>();
        players.forEach((u, d) -> {
            if (!d.isEmpty()) sorted.put(u.toString(), d);
        });
        sorted.forEach((u, d) -> playersJson.add(u, writePlayer(d)));
        root.add("players", playersJson);

        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path tmp = parent.resolve(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static JsonObject writePlayer(PlayerData d) {
        JsonObject o = new JsonObject();
        JsonArray ranks = new JsonArray();
        for (PlayerData.Assignment a : d.ranks()) {
            JsonObject r = new JsonObject();
            r.addProperty("rank", a.rankId());
            if (a.expiresAt() != null) r.addProperty("expiresAt", a.expiresAt());
            ranks.add(r);
        }
        o.add("ranks", ranks);
        JsonObject perms = new JsonObject();
        new TreeMap<>(d.overrides()).forEach((n, v) -> perms.add(n, RankSerializer.valueToJson(v)));
        o.add("permissions", perms);
        return o;
    }

    private static PlayerData readPlayer(JsonObject o) {
        List<PlayerData.Assignment> ranks = new ArrayList<>();
        if (o.has("ranks")) {
            for (JsonElement e : o.getAsJsonArray("ranks")) {
                JsonObject r = e.getAsJsonObject();
                Long exp = r.has("expiresAt") && !r.get("expiresAt").isJsonNull() ? r.get("expiresAt").getAsLong() : null;
                ranks.add(new PlayerData.Assignment(r.get("rank").getAsString(), exp));
            }
        }
        Map<String, PermissionValue> perms = new LinkedHashMap<>();
        if (o.has("permissions")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("permissions").entrySet()) {
                perms.put(e.getKey(), RankSerializer.valueFromJson(e.getValue()));
            }
        }
        return new PlayerData(ranks, perms);
    }
}
