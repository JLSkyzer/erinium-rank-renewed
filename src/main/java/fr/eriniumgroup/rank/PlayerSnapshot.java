package fr.eriniumgroup.rank;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import fr.eriniumgroup.permission.PermissionValue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Ce que le serveur envoie à un joueur pour que son client puisse résoudre ses propres permissions
 * (GUI, rendu ; jamais une décision de sécurité).
 *
 * <p>Contient uniquement les rangs effectifs du joueur et leurs parents, les rangs effectifs sous forme
 * d'attributions permanentes (l'expiration reste décidée par le serveur, qui renvoie un instantané quand
 * un rang expire) et les surcharges du joueur. Sans dépendance Minecraft.
 *
 * @param player    joueur concerné
 * @param ranks     rangs effectifs + parents (définitions complètes)
 * @param assigned  ids des rangs effectifs, du plus haut poids au plus bas
 * @param overrides permissions propres au joueur
 */
public record PlayerSnapshot(UUID player, List<Rank> ranks, List<String> assigned,
                             Map<String, PermissionValue> overrides) {

    /** Version du format ; un client plus ancien refuse un format plus récent. */
    public static final int FORMAT_VERSION = 1;

    private static final Gson GSON = new Gson();

    public PlayerSnapshot {
        ranks = List.copyOf(ranks);
        assigned = List.copyOf(assigned);
        overrides = Map.copyOf(new TreeMap<>(overrides));
    }

    /** Instantané du joueur à cet instant (horloge du serveur). */
    public static PlayerSnapshot of(RankManager manager, UUID player) {
        List<Rank> effective = manager.effectiveRanks(player);
        Map<String, Rank> closure = new LinkedHashMap<>();
        Deque<Rank> todo = new ArrayDeque<>(effective);
        while (!todo.isEmpty()) {
            Rank r = todo.poll();
            if (closure.putIfAbsent(r.id(), r) != null) continue; // déjà vu (protège aussi des cycles)
            for (String parent : r.parents()) {
                Optional<Rank> p = manager.rank(parent);
                p.ifPresent(todo::add);
            }
        }
        return new PlayerSnapshot(player, new ArrayList<>(closure.values()),
                effective.stream().map(Rank::id).toList(), manager.playerData(player).overrides());
    }

    /** Données joueur équivalentes pour le résolveur : attributions permanentes des rangs effectifs. */
    public PlayerData toPlayerData() {
        List<PlayerData.Assignment> list = assigned.stream().map(id -> new PlayerData.Assignment(id, null)).toList();
        return new PlayerData(list, overrides);
    }

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("formatVersion", FORMAT_VERSION);
        o.addProperty("player", player.toString());
        JsonArray rankArray = new JsonArray();
        ranks.forEach(r -> rankArray.add(RankSerializer.toJsonObject(r)));
        o.add("ranks", rankArray);
        JsonArray assignedArray = new JsonArray();
        assigned.forEach(assignedArray::add);
        o.add("assigned", assignedArray);
        JsonObject perms = new JsonObject();
        overrides.forEach((n, v) -> perms.add(n, RankSerializer.valueToJson(v)));
        o.add("permissions", perms);
        return GSON.toJson(o);
    }

    /** @throws JsonParseException si le contenu est invalide ou d'un format plus récent */
    public static PlayerSnapshot fromJson(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            int version = o.get("formatVersion").getAsInt();
            if (version > FORMAT_VERSION) {
                throw new JsonParseException("Format d'instantané trop récent (" + version + " > " + FORMAT_VERSION + ")");
            }
            List<Rank> ranks = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("ranks")) ranks.add(RankSerializer.fromJsonObject(e.getAsJsonObject()));
            List<String> assigned = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("assigned")) assigned.add(e.getAsString());
            Map<String, PermissionValue> perms = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("permissions").entrySet()) {
                perms.put(e.getKey(), RankSerializer.valueFromJson(e.getValue()));
            }
            return new PlayerSnapshot(UUID.fromString(o.get("player").getAsString()), ranks, assigned, perms);
        } catch (IllegalStateException | IllegalArgumentException | NullPointerException | ClassCastException e) {
            throw new JsonParseException("Instantané invalide : " + e.getMessage(), e);
        }
    }
}
