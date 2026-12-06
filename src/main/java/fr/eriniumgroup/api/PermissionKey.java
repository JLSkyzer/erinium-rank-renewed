package fr.eriniumgroup.api;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Clé typée d'une permission : nœud, type, valeur par défaut et description.
 * <pre>{@code
 * public static final PermissionKey<Integer> HOME_MAX =
 *         PermissionKeys.register(PermissionKey.integer("mymod.home.max", 1, "Nombre maximum de homes"));
 * int max = RankAPI.get(player, HOME_MAX);
 * }</pre>
 * Le nœud suit la forme {@code <modid>.<système>.<sous-système>...} en minuscules
 * ({@code [a-z0-9_]}, séparés par des points). La valeur par défaut est retournée quand aucun rang
 * ni surcharge ne définit le nœud, ou que la valeur stockée n'a pas le type attendu.
 *
 * @param <T> type Java de la valeur
 */
public final class PermissionKey<T> {

    private static final Pattern NODE = Pattern.compile("[a-z0-9_]+(\\.[a-z0-9_]+)*");

    private final String node;
    private final PermissionType type;
    private final T defaultValue;
    private final String description;

    private PermissionKey(String node, PermissionType type, T defaultValue, String description) {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(defaultValue, "defaultValue");
        if (!NODE.matcher(node).matches()) {
            throw new IllegalArgumentException("Nœud de permission invalide (attendu a.b.c en [a-z0-9_]) : " + node);
        }
        this.node = node;
        this.type = type;
        this.defaultValue = defaultValue;
        this.description = description == null ? "" : description;
    }

    public static PermissionKey<Boolean> bool(String node, boolean def) {
        return bool(node, def, "");
    }

    public static PermissionKey<Boolean> bool(String node, boolean def, String description) {
        return new PermissionKey<>(node, PermissionType.BOOLEAN, def, description);
    }

    public static PermissionKey<Integer> integer(String node, int def) {
        return integer(node, def, "");
    }

    public static PermissionKey<Integer> integer(String node, int def, String description) {
        return new PermissionKey<>(node, PermissionType.INT, def, description);
    }

    public static PermissionKey<Double> doubleKey(String node, double def) {
        return doubleKey(node, def, "");
    }

    public static PermissionKey<Double> doubleKey(String node, double def, String description) {
        return new PermissionKey<>(node, PermissionType.DOUBLE, def, description);
    }

    public static PermissionKey<Float> floatKey(String node, float def) {
        return floatKey(node, def, "");
    }

    public static PermissionKey<Float> floatKey(String node, float def, String description) {
        return new PermissionKey<>(node, PermissionType.FLOAT, def, description);
    }

    public static PermissionKey<String> string(String node, String def) {
        return string(node, def, "");
    }

    public static PermissionKey<String> string(String node, String def, String description) {
        return new PermissionKey<>(node, PermissionType.STRING, def, description);
    }

    /** Clé dont la valeur est l'id d'un item ou d'un bloc. */
    public static PermissionKey<ResourceLocation> id(String node, ResourceLocation def) {
        return id(node, def, "");
    }

    public static PermissionKey<ResourceLocation> id(String node, ResourceLocation def, String description) {
        return new PermissionKey<>(node, PermissionType.ID, def, description);
    }

    public String node() { return node; }

    public PermissionType type() { return type; }

    public T defaultValue() { return defaultValue; }

    public String description() { return description; }

    @Override
    public String toString() {
        return "PermissionKey[" + node + ":" + type + "=" + defaultValue + "]";
    }
}
