package fr.eriniumgroup.command;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Déduit le nœud de permission d'une commande : {@code <modid>.command.<nom>}.
 * <p>
 * Brigadier ne porte pas l'identité du mod qui a enregistré une commande ; la correspondance est donc une table
 * configurable : nom exact de commande, puis préfixe (ex. {@code /} pour WorldEdit), puis mod par défaut
 * ({@code minecraft}). Sans dépendance Minecraft, pour rester testable.
 */
public final class CommandModMapping {

    public static final int FORMAT_VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final String defaultModId;
    private final Map<String, String> prefixes;
    private final Map<String, String> commands;

    public CommandModMapping(String defaultModId, Map<String, String> prefixes, Map<String, String> commands) {
        this.defaultModId = defaultModId;
        this.prefixes = new LinkedHashMap<>(prefixes);
        this.commands = new LinkedHashMap<>(commands);
    }

    /**
     * Table livrée par défaut : vanilla = {@code minecraft}, commandes en {@code /x} = WorldEdit,
     * et {@code /rank} = ce mod.
     */
    public static CommandModMapping withModDefaults() {
        Map<String, String> prefixes = new LinkedHashMap<>();
        prefixes.put("/", "worldedit");
        Map<String, String> commands = new LinkedHashMap<>();
        commands.put("worldedit", "worldedit");
        commands.put("we", "worldedit");
        commands.put("rank", "erinium_rank_renewed");
        return new CommandModMapping("minecraft", prefixes, commands);
    }

    /** Mod auquel appartient la commande racine {@code rootName} (ex. {@code gamemode}, {@code /set}). */
    public String modIdFor(String rootName) {
        String exact = commands.get(rootName);
        if (exact != null) return exact;
        for (Map.Entry<String, String> e : prefixes.entrySet()) {
            if (!e.getKey().isEmpty() && rootName.startsWith(e.getKey())) return e.getValue();
        }
        return defaultModId;
    }

    /**
     * Nœud de permission de la commande racine, ou {@code null} si le nom ne donne aucun nœud valide.
     * Le préfixe d'un mod est retiré du nom ({@code /set} -> {@code worldedit.command.set}).
     */
    public String nodeFor(String rootName) {
        String modId = modIdFor(rootName);
        String name = rootName;
        if (!commands.containsKey(rootName)) {
            for (String p : prefixes.keySet()) {
                if (!p.isEmpty() && rootName.startsWith(p)) { name = rootName.substring(p.length()); break; }
            }
        }
        name = sanitize(name);
        String mod = sanitize(modId);
        if (name.isEmpty() || mod.isEmpty()) return null;
        return mod + ".command." + name;
    }

    /** Minuscules, et tout caractère hors {@code [a-z0-9_]} devient {@code _} ; bords nettoyés. */
    static String sanitize(String s) {
        String lower = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        return lower.replaceAll("^_+|_+$", "");
    }

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("formatVersion", FORMAT_VERSION);
        o.addProperty("defaultModId", defaultModId);
        o.add("prefixes", GSON.toJsonTree(prefixes));
        o.add("commands", GSON.toJsonTree(commands));
        return GSON.toJson(o);
    }

    /** @throws IllegalArgumentException si le JSON est invalide ou d'un format plus récent */
    public static CommandModMapping fromJson(String json) {
        try {
            JsonElement root = GSON.fromJson(json, JsonElement.class);
            if (root == null || !root.isJsonObject()) throw new IllegalArgumentException("objet JSON attendu");
            JsonObject o = root.getAsJsonObject();
            if (o.has("formatVersion") && o.get("formatVersion").getAsInt() > FORMAT_VERSION) {
                throw new IllegalArgumentException("formatVersion plus récent que le mod");
            }
            String def = o.has("defaultModId") ? o.get("defaultModId").getAsString() : "minecraft";
            return new CommandModMapping(def, readMap(o, "prefixes"), readMap(o, "commands"));
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException | NumberFormatException e) {
            throw new IllegalArgumentException("mapping invalide : " + e.getMessage(), e);
        }
    }

    private static Map<String, String> readMap(JsonObject o, String key) {
        Map<String, String> out = new LinkedHashMap<>();
        if (o.has(key)) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(key).entrySet()) {
                out.put(e.getKey(), e.getValue().getAsString());
            }
        }
        return out;
    }
}
