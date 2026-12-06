package fr.eriniumgroup.api;

/** Types de valeur supportés par une permission. */
public enum PermissionType {
    BOOLEAN, INT, DOUBLE, FLOAT, STRING,
    /** Identifiant {@code namespace:path} d'un item ou d'un bloc (lu comme {@code ResourceLocation}). */
    ID
}
