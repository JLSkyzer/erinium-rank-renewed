package fr.eriniumgroup.permission;

import fr.eriniumgroup.rank.PlayerData;
import fr.eriniumgroup.rank.Rank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unique point de résolution des permissions. Sans dépendance Minecraft.
 *
 * <p>Ordre : surcharge du joueur, puis rangs par {@code weight} décroissant (chaque rang avant ses parents),
 * puis la valeur par défaut de l'appelant. Dans une même couche, le nœud le plus spécifique l'emporte
 * (exact &gt; {@code a.b.*} &gt; {@code a.*} &gt; {@code *}) ; à spécificité égale, {@code false} l'emporte,
 * et pour les autres types la plus petite valeur textuelle est retenue (résultat déterministe).
 * Les rangs de même {@code weight} forment une seule couche.
 *
 * <p>Thread-safe en lecture : l'état est un instantané immuable, le cache est concurrent et vidé par
 * {@link #setRanks(Iterable)}.
 */
public final class PermissionResolver {

    private static final Logger LOGGER = LoggerFactory.getLogger(PermissionResolver.class);

    /** Résultat d'une correspondance : valeur + spécificité du nœud qui a matché. */
    private record Match(PermissionValue value, int specificity, String node) {}

    private static final Match NONE = new Match(null, -1, null);

    private volatile Map<String, Rank> ranks = Map.of();
    private volatile ConcurrentHashMap<String, Match> cache = new ConcurrentHashMap<>();
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    /** Remplace l'ensemble des rangs et invalide le cache. */
    public void setRanks(Iterable<Rank> newRanks) {
        Map<String, Rank> map = new TreeMap<>();
        for (Rank r : newRanks) map.put(r.id(), r);
        this.ranks = Map.copyOf(map);
        this.cache = new ConcurrentHashMap<>();
    }

    public Optional<Rank> getRank(String id) {
        return Optional.ofNullable(ranks.get(id));
    }

    /**
     * Rangs effectifs d'un joueur : attributions actives (rang existant) + rangs par défaut,
     * triés par {@code weight} décroissant puis id.
     */
    public List<Rank> effectiveRanks(PlayerData data, long nowMillis) {
        Map<String, Rank> snapshot = ranks;
        Set<String> seen = new HashSet<>();
        List<Rank> result = new ArrayList<>();
        for (PlayerData.Assignment a : data.ranks()) {
            Rank r = snapshot.get(a.rankId());
            if (r != null && a.isActive(nowMillis) && seen.add(r.id())) result.add(r);
        }
        for (Rank r : snapshot.values()) {
            if (r.isDefault() && seen.add(r.id())) result.add(r);
        }
        result.sort(Comparator.comparingInt(Rank::weight).reversed().thenComparing(Rank::id));
        return result;
    }

    /** Rang d'affichage : celui de plus haut {@code weight}. */
    public Optional<Rank> displayRank(PlayerData data, long nowMillis) {
        List<Rank> list = effectiveRanks(data, nowMillis);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    /** Valeur brute résolue pour un nœud, ou vide si aucune couche ne le définit. */
    public Optional<PermissionValue> resolve(PlayerData data, long nowMillis, String node) {
        Match own = bestMatch(data.overrides(), node);
        if (own != null) return Optional.of(own.value());

        List<Rank> effective = effectiveRanks(data, nowMillis);
        int i = 0;
        while (i < effective.size()) {
            int weight = effective.get(i).weight();
            Match best = null;
            while (i < effective.size() && effective.get(i).weight() == weight) {
                Match m = rankMatch(effective.get(i).id(), node);
                if (m != NONE) best = better(best, m);
                i++;
            }
            if (best != null) return Optional.of(best.value());
        }
        return Optional.empty();
    }

    /**
     * Valeur typée. Si le type stocké diffère du type demandé, retourne {@code def} et logge un
     * avertissement (une seule fois par nœud et type).
     */
    @SuppressWarnings("unchecked")
    public <T> T get(PlayerData data, long nowMillis, String node, PermissionValue.Type type, T def) {
        Optional<PermissionValue> v = resolve(data, nowMillis, node);
        if (v.isEmpty()) return def;
        if (v.get().type() != type) {
            if (warned.add(node + "|" + type)) {
                LOGGER.warn("Permission '{}' : type demandé {} mais valeur stockée de type {} ; valeur par défaut utilisée",
                        node, type.jsonName, v.get().type().jsonName);
            }
            return def;
        }
        return (T) v.get().value();
    }

    public boolean getBoolean(PlayerData data, long nowMillis, String node, boolean def) {
        return get(data, nowMillis, node, PermissionValue.Type.BOOLEAN, def);
    }

    // ---------------------------------------------------------------- internes

    /** Meilleure correspondance d'un rang pour un nœud : ses propres nœuds, sinon ses parents. */
    private Match rankMatch(String rankId, String node) {
        ConcurrentHashMap<String, Match> c = cache;
        String key = rankId + "\0" + node;
        Match cached = c.get(key);
        if (cached != null) return cached;
        Match m = rankMatch(ranks, rankId, node, new HashSet<>());
        c.put(key, m);
        return m;
    }

    private static Match rankMatch(Map<String, Rank> snapshot, String rankId, String node, Set<String> visiting) {
        Rank rank = snapshot.get(rankId);
        if (rank == null || !visiting.add(rankId)) return NONE; // rang inconnu ou cycle
        try {
            Match own = bestMatch(rank.permissions(), node);
            if (own != null) return own;
            Match best = null;
            for (String parent : rank.parents()) {
                Match m = rankMatch(snapshot, parent, node, visiting);
                if (m != NONE) best = better(best, m);
            }
            return best != null ? best : NONE;
        } finally {
            visiting.remove(rankId);
        }
    }

    /** Meilleure correspondance dans une table de permissions, ou {@code null}. */
    private static Match bestMatch(Map<String, PermissionValue> perms, String node) {
        Match best = null;
        PermissionValue exact = perms.get(node);
        if (exact != null) return new Match(exact, Integer.MAX_VALUE, node);
        for (Map.Entry<String, PermissionValue> e : perms.entrySet()) {
            String k = e.getKey();
            int spec;
            if (k.equals("*")) {
                spec = 0;
            } else if (k.endsWith(".*") && node.startsWith(k.substring(0, k.length() - 1))) {
                spec = k.split("\\.").length - 1;
            } else {
                continue;
            }
            best = better(best, new Match(e.getValue(), spec, k));
        }
        return best;
    }

    private static Match better(Match a, Match b) {
        if (a == null) return b;
        if (b.specificity() != a.specificity()) return b.specificity() > a.specificity() ? b : a;
        return tieBreak(a, b);
    }

    private static Match tieBreak(Match a, Match b) {
        Object va = a.value().value();
        Object vb = b.value().value();
        if (va instanceof Boolean ba && vb instanceof Boolean bb) {
            return !ba ? a : (!bb ? b : a); // false l'emporte
        }
        return String.valueOf(va).compareTo(String.valueOf(vb)) <= 0 ? a : b;
    }
}
