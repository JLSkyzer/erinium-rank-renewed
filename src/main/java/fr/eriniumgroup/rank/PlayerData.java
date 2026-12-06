package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Données propres à un joueur : rangs attribués (avec expiration optionnelle) et permissions
 * de surcharge. Immuable.
 *
 * @param ranks     rangs attribués explicitement (les rangs {@code isDefault} s'appliquent en plus, implicitement)
 * @param overrides surcharges propres au joueur, prioritaires sur tous les rangs
 */
public record PlayerData(List<Assignment> ranks, Map<String, PermissionValue> overrides) {

    /**
     * Attribution d'un rang.
     *
     * @param rankId    id du rang
     * @param expiresAt instant d'expiration en millisecondes epoch ; {@code null} = permanent
     */
    public record Assignment(String rankId, Long expiresAt) {
        public Assignment {
            Objects.requireNonNull(rankId, "rankId");
        }

        public boolean isActive(long nowMillis) {
            return expiresAt == null || nowMillis < expiresAt;
        }
    }

    public static final PlayerData EMPTY = new PlayerData(List.of(), Map.of());

    public PlayerData {
        for (String node : overrides.keySet()) {
            if (!Rank.NODE_PATTERN.matcher(node).matches()) {
                throw new IllegalArgumentException("Nœud de permission invalide : " + node);
            }
        }
        ranks = List.copyOf(ranks);
        overrides = Map.copyOf(overrides);
    }

    /** Ajoute (ou remplace) l'attribution d'un rang. */
    public PlayerData withRank(String rankId, Long expiresAt) {
        List<Assignment> list = new ArrayList<>(ranks);
        list.removeIf(a -> a.rankId().equals(rankId));
        list.add(new Assignment(rankId, expiresAt));
        return new PlayerData(list, overrides);
    }

    public PlayerData withoutRank(String rankId) {
        List<Assignment> list = new ArrayList<>(ranks);
        list.removeIf(a -> a.rankId().equals(rankId));
        return new PlayerData(list, overrides);
    }

    public PlayerData withOverride(String node, PermissionValue value) {
        Map<String, PermissionValue> map = new LinkedHashMap<>(overrides);
        map.put(node, value);
        return new PlayerData(ranks, map);
    }

    public PlayerData withoutOverride(String node) {
        Map<String, PermissionValue> map = new LinkedHashMap<>(overrides);
        map.remove(node);
        return new PlayerData(ranks, map);
    }

    public boolean isEmpty() {
        return ranks.isEmpty() && overrides.isEmpty();
    }
}
