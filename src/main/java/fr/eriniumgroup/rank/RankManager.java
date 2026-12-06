package fr.eriniumgroup.rank;

import fr.eriniumgroup.permission.PermissionResolver;
import fr.eriniumgroup.permission.PermissionValue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.LongSupplier;

/**
 * Gestionnaire central (côté serveur) : rangs, données joueurs, persistance, résolution.
 * Sans dépendance Minecraft. Les mutations sont synchronisées et persistées immédiatement ;
 * les lectures passent par le {@link PermissionResolver} (instantané immuable + cache).
 *
 * <p>Si la persistance échoue, la mutation est annulée (l'état mémoire reste cohérent avec le disque)
 * et une {@link IOException} est levée.
 */
public final class RankManager {

    /** Notification de changement. {@code player == null} : changement global (rang modifié, rechargement). */
    public interface ChangeListener {
        void onChange(UUID player, Kind kind);
    }

    /** Nature d'un changement. */
    public enum Kind {
        /** Rangs (re)chargés, créés, modifiés ou supprimés : concerne tous les joueurs. */
        DEFINITIONS,
        /** Attribution ou retrait d'un rang (y compris expiration) pour un joueur. */
        PLAYER_RANKS,
        /** Surcharge de permission propre à un joueur. */
        PLAYER_PERMISSIONS
    }

    private final RankStorage rankStorage;
    private final PlayerDataStorage playerStorage;
    private final LongSupplier clock;
    private final PermissionResolver resolver = new PermissionResolver();
    private final List<ChangeListener> listeners = new CopyOnWriteArrayList<>();

    private Map<String, Rank> ranks = new TreeMap<>();
    private volatile Map<UUID, PlayerData> players = Map.of();

    public RankManager(RankStorage rankStorage, PlayerDataStorage playerStorage) {
        this(rankStorage, playerStorage, System::currentTimeMillis);
    }

    public RankManager(RankStorage rankStorage, PlayerDataStorage playerStorage, LongSupplier clock) {
        this.rankStorage = rankStorage;
        this.playerStorage = playerStorage;
        this.clock = clock;
    }

    public PermissionResolver resolver() {
        return resolver;
    }

    public void addListener(ChangeListener l) {
        listeners.add(l);
    }

    public long now() {
        return clock.getAsLong();
    }

    // ------------------------------------------------------------ chargement

    /** (Re)charge rangs et joueurs depuis le disque. En cas d'échec, l'état actuel est conservé. */
    public synchronized void load() throws IOException {
        List<Rank> loaded = rankStorage.loadAll();
        Map<UUID, PlayerData> loadedPlayers = playerStorage.load();
        Map<String, Rank> map = new TreeMap<>();
        loaded.forEach(r -> map.put(r.id(), r));
        ranks = map;
        players = Map.copyOf(loadedPlayers);
        resolver.setRanks(map.values());
        fire(null, Kind.DEFINITIONS);
    }

    // ------------------------------------------------------------ rangs

    public synchronized List<Rank> ranks() {
        return new ArrayList<>(ranks.values());
    }

    public synchronized Optional<Rank> rank(String id) {
        return Optional.ofNullable(ranks.get(id));
    }

    /** Crée un rang. Échoue si l'id existe déjà. */
    public synchronized void createRank(Rank rank) throws IOException {
        if (ranks.containsKey(rank.id())) throw new IllegalArgumentException("Le rang existe déjà : " + rank.id());
        putRank(rank);
    }

    /** Remplace un rang existant (même id). */
    public synchronized void updateRank(Rank rank) throws IOException {
        if (!ranks.containsKey(rank.id())) throw new IllegalArgumentException("Rang inconnu : " + rank.id());
        putRank(rank);
    }

    private void putRank(Rank rank) throws IOException {
        for (String parent : rank.parents()) {
            if (!ranks.containsKey(parent)) throw new IllegalArgumentException("Parent inconnu : " + parent);
        }
        Map<String, Rank> next = new TreeMap<>(ranks);
        next.put(rank.id(), rank);
        if (hasCycle(next, rank.id())) {
            throw new IllegalArgumentException("Cycle de parents détecté pour le rang " + rank.id());
        }
        rankStorage.save(rank);
        ranks = next;
        resolver.setRanks(next.values());
        fire(null, Kind.DEFINITIONS);
    }

    /** Supprime un rang ; il est retiré des parents des autres rangs et des attributions joueurs. */
    public synchronized void deleteRank(String id) throws IOException {
        if (!ranks.containsKey(id)) throw new IllegalArgumentException("Rang inconnu : " + id);
        Map<String, Rank> next = new TreeMap<>(ranks);
        next.remove(id);
        List<Rank> modified = new ArrayList<>();
        for (Rank r : next.values()) {
            if (r.parents().contains(id)) {
                List<String> parents = new ArrayList<>(r.parents());
                parents.remove(id);
                Rank updated = r.toBuilder().parents(parents).build();
                modified.add(updated);
                next.put(r.id(), updated);
            }
        }
        Map<UUID, PlayerData> nextPlayers = new LinkedHashMap<>(players);
        nextPlayers.replaceAll((u, d) -> d.withoutRank(id));

        for (Rank r : modified) rankStorage.save(r);
        rankStorage.delete(id);
        playerStorage.save(nextPlayers);
        ranks = next;
        players = Map.copyOf(nextPlayers);
        resolver.setRanks(next.values());
        fire(null, Kind.DEFINITIONS);
    }

    private static boolean hasCycle(Map<String, Rank> all, String start) {
        return visit(all, start, new HashSet<>(), new HashSet<>());
    }

    private static boolean visit(Map<String, Rank> all, String id, Set<String> path, Set<String> done) {
        if (path.contains(id)) return true;
        if (done.contains(id)) return false;
        Rank r = all.get(id);
        if (r == null) return false;
        path.add(id);
        for (String p : r.parents()) {
            if (visit(all, p, path, done)) return true;
        }
        path.remove(id);
        done.add(id);
        return false;
    }

    // ------------------------------------------------------------ joueurs

    public PlayerData playerData(UUID player) {
        return players.getOrDefault(player, PlayerData.EMPTY);
    }

    /** Donne un rang (remplace une éventuelle attribution existante). {@code expiresAt} null = permanent. */
    public synchronized void giveRank(UUID player, String rankId, Long expiresAt) throws IOException {
        if (!ranks.containsKey(rankId)) throw new IllegalArgumentException("Rang inconnu : " + rankId);
        updatePlayer(player, playerData(player).withRank(rankId, expiresAt), Kind.PLAYER_RANKS);
    }

    public synchronized void removeRank(UUID player, String rankId) throws IOException {
        updatePlayer(player, playerData(player).withoutRank(rankId), Kind.PLAYER_RANKS);
    }

    public synchronized void setOverride(UUID player, String node, PermissionValue value) throws IOException {
        updatePlayer(player, playerData(player).withOverride(node, value), Kind.PLAYER_PERMISSIONS);
    }

    public synchronized void unsetOverride(UUID player, String node) throws IOException {
        updatePlayer(player, playerData(player).withoutOverride(node), Kind.PLAYER_PERMISSIONS);
    }

    private void updatePlayer(UUID player, PlayerData data, Kind kind) throws IOException {
        Map<UUID, PlayerData> next = new LinkedHashMap<>(players);
        if (data.isEmpty()) next.remove(player);
        else next.put(player, data);
        playerStorage.save(next);
        players = Map.copyOf(next);
        fire(player, kind);
    }

    /**
     * Retire les attributions expirées de tous les joueurs et renvoie les joueurs concernés.
     * À appeler périodiquement (le résolveur ignore déjà les rangs expirés ; ceci nettoie le disque
     * et permet de notifier le changement).
     */
    public synchronized List<UUID> purgeExpired() throws IOException {
        long now = now();
        Map<UUID, PlayerData> next = new LinkedHashMap<>(players);
        List<UUID> affected = new ArrayList<>();
        for (Map.Entry<UUID, PlayerData> e : players.entrySet()) {
            PlayerData d = e.getValue();
            PlayerData cleaned = d;
            for (PlayerData.Assignment a : d.ranks()) {
                if (!a.isActive(now)) cleaned = cleaned.withoutRank(a.rankId());
            }
            if (!cleaned.equals(d)) {
                affected.add(e.getKey());
                if (cleaned.isEmpty()) next.remove(e.getKey());
                else next.put(e.getKey(), cleaned);
            }
        }
        if (affected.isEmpty()) return affected;
        playerStorage.save(next);
        players = Map.copyOf(next);
        affected.forEach(u -> fire(u, Kind.PLAYER_RANKS));
        return affected;
    }

    // ------------------------------------------------------------ lecture / résolution

    public Optional<Rank> displayRank(UUID player) {
        return resolver.displayRank(playerData(player), now());
    }

    public List<Rank> effectiveRanks(UUID player) {
        return resolver.effectiveRanks(playerData(player), now());
    }

    public boolean getBoolean(UUID player, String node, boolean def) {
        return resolver.getBoolean(playerData(player), now(), node, def);
    }

    public Optional<PermissionValue> resolve(UUID player, String node) {
        return resolver.resolve(playerData(player), now(), node);
    }

    private void fire(UUID player, Kind kind) {
        for (ChangeListener l : listeners) l.onChange(player, kind);
    }
}
