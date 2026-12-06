package fr.eriniumgroup.permission;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Déduit une {@link PermissionValue} d'un texte saisi en commande :
 * {@code true|false} → boolean ; {@code 5} → int ; {@code 1.5} → double ; {@code 1.5f} → float ;
 * {@code namespace:path} → id ; tout le reste → string.
 */
public final class PermissionValueParser {

    private static final Pattern INT = Pattern.compile("-?\\d+");
    private static final Pattern DOUBLE = Pattern.compile("-?\\d+\\.\\d+");
    private static final Pattern FLOAT = Pattern.compile("-?\\d+(\\.\\d+)?[fF]");

    private PermissionValueParser() {}

    /** @throws IllegalArgumentException si un nombre est hors limites */
    public static PermissionValue parse(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.equals("true") || lower.equals("false")) return PermissionValue.ofBoolean(Boolean.parseBoolean(lower));
        if (INT.matcher(text).matches()) {
            try {
                return PermissionValue.ofInt(Integer.parseInt(text));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Entier hors limites : " + text);
            }
        }
        if (FLOAT.matcher(text).matches()) {
            float f = Float.parseFloat(text.substring(0, text.length() - 1));
            if (Float.isInfinite(f)) throw new IllegalArgumentException("Float hors limites : " + text);
            return PermissionValue.ofFloat(f);
        }
        if (DOUBLE.matcher(text).matches()) {
            double d = Double.parseDouble(text);
            if (Double.isInfinite(d)) throw new IllegalArgumentException("Double hors limites : " + text);
            return PermissionValue.ofDouble(d);
        }
        if (text.indexOf(':') > 0) {
            try {
                return PermissionValue.ofId(text);
            } catch (IllegalArgumentException ignored) {
                // pas un id valide : texte libre
            }
        }
        return PermissionValue.ofString(text);
    }
}
