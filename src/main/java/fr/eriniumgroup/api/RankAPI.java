package fr.eriniumgroup.api;

import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Point d'entrée de l'API publique (côté serveur : c'est lui qui décide).
 * <p>
 * Tant que le serveur n'a pas chargé les rangs (ou si le chargement a échoué), toutes les méthodes
 * retournent la valeur par défaut de l'appelant : le comportement d'origine n'est jamais modifié.
 * <p>
 * Version de l'API : voir {@link #API_VERSION}.
 */
public final class RankAPI {

    /** Version sémantique de l'API (rupture de signature = version majeure). */
    public static final String API_VERSION = "1.1.0";

    private static volatile RankProvider provider;

    private RankAPI() {}

    /** Réservé à l'implémentation du mod ; ne pas appeler depuis un autre mod. */
    public static void setProvider(RankProvider p) {
        provider = p;
    }

    /** {@code true} si les rangs sont chargés et l'API opérationnelle. */
    public static boolean isReady() {
        return provider != null;
    }

    /**
     * Valeur d'une permission typée.
     *
     * @return la valeur résolue, sinon {@link PermissionKey#defaultValue()} ; jamais {@code null}
     */
    public static <T> T get(UUID player, PermissionKey<T> key) {
        RankProvider p = provider;
        return p == null ? key.defaultValue() : p.get(player, key);
    }

    public static <T> T get(Player player, PermissionKey<T> key) {
        return get(player.getUUID(), key);
    }

    /**
     * Raccourci pour une permission booléenne.
     *
     * @param def valeur retournée si le nœud n'est défini nulle part
     */
    public static boolean hasPermission(UUID player, String node, boolean def) {
        return get(player, PermissionKey.bool(node, def));
    }

    public static boolean hasPermission(Player player, String node, boolean def) {
        return hasPermission(player.getUUID(), node, def);
    }

    /** Rang d'affichage (plus haut poids), s'il y en a un. */
    public static Optional<RankInfo> getRank(UUID player) {
        RankProvider p = provider;
        return p == null ? Optional.empty() : p.displayRank(player);
    }

    public static Optional<RankInfo> getRank(Player player) {
        return getRank(player.getUUID());
    }

    /** Tous les rangs effectifs du joueur, du plus haut poids au plus bas. */
    public static List<RankInfo> getRanks(UUID player) {
        RankProvider p = provider;
        return p == null ? List.of() : p.ranks(player);
    }

    public static List<RankInfo> getRanks(Player player) {
        return getRanks(player.getUUID());
    }
}
