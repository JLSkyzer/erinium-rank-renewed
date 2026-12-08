package fr.eriniumgroup.network;

import fr.eriniumgroup.Erinium_rank_renewed;
import fr.eriniumgroup.ServerLifecycle;
import fr.eriniumgroup.api.PermissionChangedEvent;
import fr.eriniumgroup.rank.PlayerSnapshot;
import fr.eriniumgroup.rank.RankManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Côté serveur : envoie à chaque joueur ses permissions effectives à la connexion et à chaque changement.
 * {@link PermissionChangedEvent} est posté pour tout changement (définitions, rangs, surcharges, expiration).
 */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID)
public final class PermissionSync {

    private static final Logger LOGGER = LoggerFactory.getLogger(PermissionSync.class);

    private PermissionSync() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) send(p);
    }

    @SubscribeEvent
    public static void onPermissionChanged(PermissionChangedEvent event) {
        MinecraftServer server = ServerLifecycle.server();
        if (server == null) return;
        UUID target = event.getPlayer();
        server.execute(() -> {
            if (target == null) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) send(p);
            } else {
                ServerPlayer p = server.getPlayerList().getPlayer(target);
                if (p != null) send(p);
            }
        });
    }

    private static void send(ServerPlayer player) {
        RankManager m = ServerLifecycle.manager();
        if (m == null) return;
        String json = PlayerSnapshot.of(m, player.getUUID()).toJson();
        if (json.length() > SyncPermissionsPacket.MAX_CHARS) {
            LOGGER.error("Permissions de {} trop volumineuses pour le client ({} caractères) : non envoyées",
                    player.getGameProfile().getName(), json.length());
            return;
        }
        RankNetwork.sendTo(player, new SyncPermissionsPacket(json));
    }
}
