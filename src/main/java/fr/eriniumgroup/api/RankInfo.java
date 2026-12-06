package fr.eriniumgroup.api;

/**
 * Vue en lecture seule d'un rang.
 *
 * @param id          identifiant ({@code [a-z0-9_]+})
 * @param displayName nom affiché
 * @param prefix      préfixe (chat et TAB)
 * @param suffix      suffixe (chat uniquement)
 * @param weight      poids : le rang de plus haut poids est le rang d'affichage
 * @param color       couleur (nom Minecraft ou {@code #RRGGBB}), vide si aucune
 */
public record RankInfo(String id, String displayName, String prefix, String suffix, int weight, String color) {}
