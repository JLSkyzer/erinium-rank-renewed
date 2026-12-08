package fr.eriniumgroup.rank;

import fr.eriniumgroup.api.PermissionKey;
import fr.eriniumgroup.api.RankInfo;
import fr.eriniumgroup.api.RankProvider;
import fr.eriniumgroup.permission.PermissionResolver;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * {@link RankProvider} côté client, au-dessus d'un {@link PlayerSnapshot} reçu du serveur.
 * Ne connaît que le joueur de l'instantané : pour tout autre joueur, valeurs par défaut.
 */
public final class SnapshotRankProvider implements RankProvider {

    private final UUID player;
    private final PlayerData data;
    private final PermissionResolver resolver = new PermissionResolver();

    public SnapshotRankProvider(PlayerSnapshot snapshot) {
        this.player = snapshot.player();
        this.data = snapshot.toPlayerData();
        resolver.setRanks(snapshot.ranks());
    }

    @Override
    public Optional<RankInfo> displayRank(UUID p) {
        if (!player.equals(p)) return Optional.empty();
        return resolver.displayRank(data, 0L).map(ManagerRankProvider::toInfo);
    }

    @Override
    public List<RankInfo> ranks(UUID p) {
        if (!player.equals(p)) return List.of();
        return resolver.effectiveRanks(data, 0L).stream().map(ManagerRankProvider::toInfo).toList();
    }

    @Override
    public <T> T get(UUID p, PermissionKey<T> key) {
        if (!player.equals(p)) return key.defaultValue();
        return ManagerRankProvider.typed(resolver, data, 0L, key);
    }
}
