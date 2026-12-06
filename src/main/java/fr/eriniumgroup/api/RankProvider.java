package fr.eriniumgroup.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * SPI : implémentation fournie par Erinium Rank Renewed et branchée dans {@link RankAPI}.
 * <b>Les mods tiers n'ont pas à l'implémenter ni à l'appeler</b> : ils passent par {@link RankAPI}.
 */
public interface RankProvider {

    Optional<RankInfo> displayRank(UUID player);

    /** Rangs effectifs, du plus haut poids au plus bas. */
    List<RankInfo> ranks(UUID player);

    /** Valeur de la clé pour le joueur, ou {@link PermissionKey#defaultValue()}. Jamais {@code null}. */
    <T> T get(UUID player, PermissionKey<T> key);
}
