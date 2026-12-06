package fr.eriniumgroup.rank;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Durées abrégées : {@code 30s}, {@code 15m}, {@code 12h}, {@code 7d}, {@code 2w}, combinables ({@code 1w2d12h}). */
public final class DurationParser {

    private static final Pattern WHOLE = Pattern.compile("(\\d+[smhdw])+");
    private static final Pattern PART = Pattern.compile("(\\d+)([smhdw])");

    private DurationParser() {}

    /**
     * @return durée en millisecondes, strictement positive
     * @throws IllegalArgumentException si le format est invalide, la durée nulle ou hors limites
     */
    public static long parseMillis(String text) {
        String s = text.toLowerCase(java.util.Locale.ROOT);
        if (!WHOLE.matcher(s).matches()) {
            throw new IllegalArgumentException("Durée invalide (exemples : 30m, 12h, 7d, 1w2d) : " + text);
        }
        long total = 0;
        Matcher m = PART.matcher(s);
        try {
            while (m.find()) {
                long unit = switch (m.group(2)) {
                    case "s" -> 1_000L;
                    case "m" -> 60_000L;
                    case "h" -> 3_600_000L;
                    case "d" -> 86_400_000L;
                    default -> 604_800_000L;
                };
                total = Math.addExact(total, Math.multiplyExact(Long.parseLong(m.group(1)), unit));
            }
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException("Durée trop grande : " + text);
        }
        if (total <= 0) throw new IllegalArgumentException("La durée doit être positive : " + text);
        return total;
    }

    /** Forme lisible, deux unités au plus ({@code 1d 2h}). Une durée sous la seconde donne {@code 0s}. */
    public static String format(long millis) {
        long s = Math.max(0, millis) / 1000;
        long d = s / 86_400, h = s % 86_400 / 3_600, m = s % 3_600 / 60, sec = s % 60;
        StringBuilder sb = new StringBuilder();
        int units = 0;
        long[] values = {d, h, m, sec};
        String[] names = {"d", "h", "m", "s"};
        for (int i = 0; i < values.length && units < 2; i++) {
            if (values[i] > 0) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(values[i]).append(names[i]);
                units++;
            }
        }
        return sb.length() == 0 ? "0s" : sb.toString();
    }
}
