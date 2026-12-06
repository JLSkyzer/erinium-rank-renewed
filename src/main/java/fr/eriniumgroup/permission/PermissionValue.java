package fr.eriniumgroup.permission;

import java.util.Objects;

/**
 * Valeur typée d'un nœud de permission.
 * <p>
 * Aucune classe Minecraft ici : l'id d'item/bloc est porté sous forme de chaîne {@code namespace:path}
 * afin que le modèle reste testable sans lancer le jeu.
 */
public record PermissionValue(Type type, Object value) {

    /** Types supportés. {@link #jsonName} est la forme écrite dans les fichiers JSON. */
    public enum Type {
        BOOLEAN("boolean", Boolean.class),
        INT("int", Integer.class),
        DOUBLE("double", Double.class),
        FLOAT("float", Float.class),
        STRING("string", String.class),
        ID("id", String.class);

        public final String jsonName;
        final Class<?> javaType;

        Type(String jsonName, Class<?> javaType) {
            this.jsonName = jsonName;
            this.javaType = javaType;
        }

        public static Type fromJsonName(String name) {
            for (Type t : values()) {
                if (t.jsonName.equals(name)) return t;
            }
            throw new IllegalArgumentException("Type de permission inconnu : " + name);
        }
    }

    public PermissionValue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(value, "value");
        if (!type.javaType.isInstance(value)) {
            throw new IllegalArgumentException("La valeur " + value + " n'est pas de type " + type.jsonName);
        }
        if (type == Type.ID && !isValidId((String) value)) {
            throw new IllegalArgumentException("Id invalide (attendu namespace:path) : " + value);
        }
    }

    public static PermissionValue ofBoolean(boolean v) { return new PermissionValue(Type.BOOLEAN, v); }
    public static PermissionValue ofInt(int v) { return new PermissionValue(Type.INT, v); }
    public static PermissionValue ofDouble(double v) { return new PermissionValue(Type.DOUBLE, v); }
    public static PermissionValue ofFloat(float v) { return new PermissionValue(Type.FLOAT, v); }
    public static PermissionValue ofString(String v) { return new PermissionValue(Type.STRING, v); }
    public static PermissionValue ofId(String v) { return new PermissionValue(Type.ID, v); }

    private static boolean isValidId(String s) {
        return s.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
    }
}
