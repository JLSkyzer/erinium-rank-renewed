package fr.eriniumgroup.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Permissions et rangs du <b>joueur local</b>, côté client : copie envoyée par le serveur à la connexion
 * et à chaque changement.
 * <p>
 * <b>Pour l'affichage uniquement</b> (GUI, rendu, info-bulles). Le client peut être modifié : toute
 * décision qui compte (action, accès, récompense) doit être prise côté serveur avec {@link RankAPI}.
 * <p>
 * Tant que rien n'a été reçu (serveur sans le mod, connexion en cours, après déconnexion), toutes les
 * méthodes retournent la valeur par défaut de l'appelant. {@link ClientRanksSyncedEvent} signale chaque
 * mise à jour. Ces méthodes s'appellent depuis le thread client.
 *
 * @since API 1.1.0
 */
public final class ClientRankAPI {

    private record State(UUID player, RankProvider provider) {}

    private static volatile State state;

    private ClientRankAPI() {}

    /** Réservé à l'implémentation du mod ; ne pas appeler depuis un autre mod. {@code null} = rien de reçu. */
    public static void setProvider(UUID player, RankProvider provider) {
        state = player == null || provider == null ? null : new State(player, provider);
    }

    /** {@code true} si le serveur a envoyé les permissions du joueur local. */
    public static boolean isReady() {
        return state != null;
    }

    /** Valeur d'une permission typée du joueur local, sinon {@link PermissionKey#defaultValue()} ; jamais {@code null}. */
    public static <T> T get(PermissionKey<T> key) {
        State s = state;
        return s == null ? key.defaultValue() : s.provider().get(s.player(), key);
    }

    /** Raccourci pour une permission booléenne du joueur local. */
    public static boolean hasPermission(String node, boolean def) {
        return get(PermissionKey.bool(node, def));
    }

    /** Rang d'affichage du joueur local (plus haut poids), s'il y en a un. */
    public static Optional<RankInfo> getRank() {
        State s = state;
        return s == null ? Optional.empty() : s.provider().displayRank(s.player());
    }

    /** Rangs effectifs du joueur local, du plus haut poids au plus bas. */
    public static List<RankInfo> getRanks() {
        State s = state;
        return s == null ? List.of() : s.provider().ranks(s.player());
    }
}
