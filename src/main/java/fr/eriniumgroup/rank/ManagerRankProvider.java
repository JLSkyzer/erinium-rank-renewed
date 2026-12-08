package fr.eriniumgroup.rank;

import fr.eriniumgroup.api.PermissionKey;
import fr.eriniumgroup.api.RankInfo;
import fr.eriniumgroup.api.RankProvider;
import fr.eriniumgroup.permission.PermissionResolver;
import fr.eriniumgroup.permission.PermissionValue;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémentation de {@link RankProvider} au-dessus du {@link RankManager}. */
public final class ManagerRankProvider implements RankProvider {

    private final RankManager manager;

    public ManagerRankProvider(RankManager manager) {
        this.manager = manager;
    }

    public static RankInfo toInfo(Rank r) {
        return new RankInfo(r.id(), r.displayName(), r.prefix(), r.suffix(), r.weight(), r.color());
    }

    @Override
    public Optional<RankInfo> displayRank(UUID player) {
        return manager.displayRank(player).map(ManagerRankProvider::toInfo);
    }

    @Override
    public List<RankInfo> ranks(UUID player) {
        return manager.effectiveRanks(player).stream().map(ManagerRankProvider::toInfo).toList();
    }

    @Override
    public <T> T get(UUID player, PermissionKey<T> key) {
        return typed(manager.resolver(), manager.playerData(player), manager.now(), key);
    }

    /** Valeur typée d'une clé (partagée avec le fournisseur client) ; jamais {@code null}. */
    @SuppressWarnings("unchecked")
    static <T> T typed(PermissionResolver resolver, PlayerData data, long now, PermissionKey<T> key) {
        PermissionValue.Type type = PermissionValue.Type.valueOf(key.type().name());
        Optional<PermissionValue> resolved = resolver.resolve(data, now, key.node());
        if (resolved.isEmpty()) return key.defaultValue();
        PermissionValue v = resolved.get();
        if (v.type() != type) {
            // type incohérent : le résolveur avertit une fois, on retourne le défaut
            return resolver.get(data, now, key.node(), type, key.defaultValue());
        }
        if (type == PermissionValue.Type.ID) {
            ResourceLocation id = ResourceLocation.tryParse((String) v.value());
            return id != null ? (T) id : key.defaultValue();
        }
        return (T) v.value();
    }
}
