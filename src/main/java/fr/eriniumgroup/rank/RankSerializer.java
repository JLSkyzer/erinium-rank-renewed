package fr.eriniumgroup.rank;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import fr.eriniumgroup.permission.PermissionValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Conversion {@link Rank} <-> JSON. Tolérante : un champ absent prend sa valeur par défaut,
 * seul {@code id} est obligatoire. Les permissions sont écrites sous la forme
 * {@code "nœud": {"type": "int", "value": 5}}.
 */
public final class RankSerializer {

    /** Version du format de fichier ; à incrémenter si le format change de façon incompatible. */
    public static final int FORMAT_VERSION = 1;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private RankSerializer() {}

    public static String toJson(Rank rank) {
        return GSON.toJson(toJsonObject(rank));
    }

    public static Rank fromJson(String json) {
        JsonElement root = com.google.gson.JsonParser.parseString(json);
        if (!root.isJsonObject()) throw new JsonParseException("Un rang doit être un objet JSON");
        return fromJsonObject(root.getAsJsonObject());
    }

    static JsonObject toJsonObject(Rank r) {
        JsonObject o = new JsonObject();
        o.addProperty("formatVersion", FORMAT_VERSION);
        o.addProperty("id", r.id());
        o.addProperty("displayName", r.displayName());
        o.addProperty("prefix", r.prefix());
        o.addProperty("suffix", r.suffix());
        o.addProperty("weight", r.weight());
        o.addProperty("isDefault", r.isDefault());
        o.addProperty("color", r.color());
        if (r.chatFormat() != null) o.addProperty("chatFormat", r.chatFormat());
        if (r.tabSortPriority() != null) o.addProperty("tabSortPriority", r.tabSortPriority());
        o.addProperty("hidden", r.hidden());
        JsonArray parents = new JsonArray();
        r.parents().forEach(parents::add);
        o.add("parents", parents);
        JsonObject perms = new JsonObject();
        new java.util.TreeMap<>(r.permissions()).forEach((node, v) -> perms.add(node, valueToJson(v)));
        o.add("permissions", perms);
        return o;
    }

    static Rank fromJsonObject(JsonObject o) {
        int version = o.has("formatVersion") ? o.get("formatVersion").getAsInt() : 1;
        if (version > FORMAT_VERSION) {
            throw new JsonParseException("Format de rang trop récent (" + version + " > " + FORMAT_VERSION + ")");
        }
        if (!o.has("id")) throw new JsonParseException("Champ 'id' manquant");

        Rank.Builder b = Rank.builder(o.get("id").getAsString());
        if (o.has("displayName")) b.displayName(o.get("displayName").getAsString());
        if (o.has("prefix")) b.prefix(o.get("prefix").getAsString());
        if (o.has("suffix")) b.suffix(o.get("suffix").getAsString());
        if (o.has("weight")) b.weight(o.get("weight").getAsInt());
        if (o.has("isDefault")) b.isDefault(o.get("isDefault").getAsBoolean());
        if (o.has("color")) b.color(o.get("color").getAsString());
        if (o.has("chatFormat") && !o.get("chatFormat").isJsonNull()) b.chatFormat(o.get("chatFormat").getAsString());
        if (o.has("tabSortPriority") && !o.get("tabSortPriority").isJsonNull()) {
            b.tabSortPriority(o.get("tabSortPriority").getAsInt());
        }
        if (o.has("hidden")) b.hidden(o.get("hidden").getAsBoolean());
        if (o.has("parents")) {
            List<String> parents = new ArrayList<>();
            o.getAsJsonArray("parents").forEach(e -> parents.add(e.getAsString()));
            b.parents(parents);
        }
        if (o.has("permissions")) {
            Map<String, PermissionValue> perms = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("permissions").entrySet()) {
                perms.put(e.getKey(), valueFromJson(e.getValue()));
            }
            b.permissions(perms);
        }
        try {
            return b.build();
        } catch (IllegalArgumentException ex) {
            throw new JsonParseException(ex.getMessage(), ex);
        }
    }

    static JsonObject valueToJson(PermissionValue v) {
        JsonObject o = new JsonObject();
        o.addProperty("type", v.type().jsonName);
        switch (v.type()) {
            case BOOLEAN -> o.addProperty("value", (Boolean) v.value());
            case INT -> o.addProperty("value", (Integer) v.value());
            case DOUBLE -> o.addProperty("value", (Double) v.value());
            case FLOAT -> o.addProperty("value", (Float) v.value());
            case STRING, ID -> o.add("value", new JsonPrimitive((String) v.value()));
        }
        return o;
    }

    static PermissionValue valueFromJson(JsonElement e) {
        if (!e.isJsonObject()) throw new JsonParseException("Valeur de permission invalide : " + e);
        JsonObject o = e.getAsJsonObject();
        if (!o.has("type") || !o.has("value")) throw new JsonParseException("Permission sans type/value : " + e);
        try {
            PermissionValue.Type type = PermissionValue.Type.fromJsonName(o.get("type").getAsString());
            JsonElement v = o.get("value");
            return switch (type) {
                case BOOLEAN -> PermissionValue.ofBoolean(v.getAsBoolean());
                case INT -> PermissionValue.ofInt(v.getAsInt());
                case DOUBLE -> PermissionValue.ofDouble(v.getAsDouble());
                case FLOAT -> PermissionValue.ofFloat(v.getAsFloat());
                case STRING -> PermissionValue.ofString(v.getAsString());
                case ID -> PermissionValue.ofId(v.getAsString());
            };
        } catch (IllegalArgumentException | UnsupportedOperationException | IllegalStateException ex) {
            throw new JsonParseException("Permission invalide : " + e, ex);
        }
    }
}
