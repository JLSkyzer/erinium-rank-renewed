package fr.eriniumgroup.chat;

import fr.eriniumgroup.Erinium_rank_renewed;
import fr.eriniumgroup.ServerLifecycle;
import fr.eriniumgroup.api.PermissionChangedEvent;
import fr.eriniumgroup.api.RankChangedEvent;
import fr.eriniumgroup.rank.Rank;
import fr.eriniumgroup.rank.RankManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Chat : {@code prefix + pseudo + suffix} via {@link PlayerEvent.NameFormat}.
 * TAB : {@code prefix + pseudo} (jamais de suffix) via {@link PlayerEvent.TabListNameFormat}.
 * Sans rang, les noms restent ceux de Minecraft.
 */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID)
public final class ChatTabHandler {

    private ChatTabHandler() {}

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        Rank rank = rankOf(event.getEntity().getUUID());
        if (rank != null) event.setDisplayname(RankText.chat(rank, event.getDisplayname()));
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        Rank rank = rankOf(event.getEntity().getUUID());
        if (rank == null) return;
        net.minecraft.network.chat.Component base = event.getDisplayName() != null
                ? event.getDisplayName() : event.getEntity().getName();
        event.setDisplayName(RankText.tab(rank, base));
    }

    /** Rafraîchit l'affichage quand les rangs changent (le {@link RankManager} n'a pas de dépendance Minecraft). */
    @SubscribeEvent
    public static void onRankChanged(RankChangedEvent event) {
        refresh(event.getPlayer());
    }

    @SubscribeEvent
    public static void onPermissionChanged(PermissionChangedEvent event) {
        // Les permissions seules ne changent pas l'affichage ; rien à faire ici (le rafraîchissement des
        // commandes viendra avec le wrapper de l'étape 5).
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            p.refreshDisplayName();
            p.refreshTabListName();
        }
    }

    private static Rank rankOf(UUID id) {
        RankManager m = ServerLifecycle.manager();
        return m == null ? null : m.displayRank(id).orElse(null);
    }

    private static void refresh(UUID player) {
        MinecraftServer server = ServerLifecycle.server();
        if (server == null) return;
        server.execute(() -> {
            if (player == null) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) refreshOne(p);
            } else {
                ServerPlayer p = server.getPlayerList().getPlayer(player);
                if (p != null) refreshOne(p);
            }
        });
    }

    private static void refreshOne(ServerPlayer p) {
        p.refreshDisplayName();
        p.refreshTabListName();
    }
}
