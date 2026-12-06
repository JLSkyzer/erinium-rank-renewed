package fr.eriniumgroup.chat;

import fr.eriniumgroup.rank.Rank;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.ChatFormatting;

/**
 * Construit les composants affichés (chat, TAB) à partir d'un rang.
 * Les préfixes/suffixes acceptent les codes {@code &} : {@code &0-9a-f} couleurs, {@code &l &o &n &m &k}
 * styles, {@code &r} remise à zéro, {@code &#RRGGBB} couleur hexadécimale. Aucun {@code §} brut n'est interprété.
 */
public final class RankText {

    private RankText() {}

    /** Chat : {@code prefix + pseudo + suffix}. */
    public static Component chat(Rank rank, Component name) {
        if (rank == null || rank.hidden()) return name;
        MutableComponent out = parse(rank.prefix());
        out.append(colored(rank, name));
        out.append(parse(rank.suffix()));
        return out;
    }

    /** TAB : {@code prefix + pseudo}, jamais de suffix. */
    public static Component tab(Rank rank, Component name) {
        if (rank == null || rank.hidden()) return name;
        MutableComponent out = parse(rank.prefix());
        out.append(colored(rank, name));
        return out;
    }

    private static Component colored(Rank rank, Component name) {
        if (rank.color().isEmpty()) return name;
        TextColor c = parseColor(rank.color());
        return c == null ? name : name.copy().withStyle(s -> s.withColor(c));
    }

    /** Nom Minecraft ({@code gold}, {@code red}...) ou {@code #RRGGBB} ; {@code null} si invalide. */
    static TextColor parseColor(String s) {
        return TextColor.parseColor(s.toLowerCase(java.util.Locale.ROOT));
    }

    static MutableComponent parse(String text) {
        MutableComponent root = Component.empty();
        if (text.isEmpty()) return root;
        Style style = Style.EMPTY;
        StringBuilder buf = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char ch = text.charAt(i);
            if (ch == '&' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (code == '#' && i + 8 <= text.length() && isHex(text, i + 2, 6)) {
                    flush(root, buf, style);
                    style = Style.EMPTY.withColor(TextColor.parseColor("#" + text.substring(i + 2, i + 8)));
                    i += 8;
                    continue;
                }
                ChatFormatting f = ChatFormatting.getByCode(code);
                if (f != null) {
                    flush(root, buf, style);
                    style = f == ChatFormatting.RESET ? Style.EMPTY
                            : f.isColor() ? Style.EMPTY.applyFormat(f) : style.applyFormat(f);
                    i += 2;
                    continue;
                }
            }
            buf.append(ch);
            i++;
        }
        flush(root, buf, style);
        return root;
    }

    private static boolean isHex(String s, int from, int len) {
        for (int k = from; k < from + len; k++) {
            if (Character.digit(s.charAt(k), 16) < 0) return false;
        }
        return true;
    }

    private static void flush(MutableComponent root, StringBuilder buf, Style style) {
        if (buf.length() == 0) return;
        root.append(Component.literal(buf.toString()).withStyle(style));
        buf.setLength(0);
    }
}
