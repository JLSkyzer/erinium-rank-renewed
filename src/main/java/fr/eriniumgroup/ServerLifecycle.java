package fr.eriniumgroup;

import fr.eriniumgroup.api.PermissionChangedEvent;
import fr.eriniumgroup.api.RankAPI;
import fr.eriniumgroup.api.RankChangedEvent;
import fr.eriniumgroup.rank.ManagerRankProvider;
import fr.eriniumgroup.rank.PlayerDataStorage;
import fr.eriniumgroup.rank.RankManager;
import fr.eriniumgroup.rank.RankStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

/** Charge les rangs au démarrage du serveur et les libère à l'arrêt. */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID)
public final class ServerLifecycle {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServerLifecycle.class);

    private static volatile RankManager manager;
    private static volatile MinecraftServer server;

    private ServerLifecycle() {}

    /** Serveur en cours, ou {@code null} hors session. */
    public static MinecraftServer server() {
        return server;
    }

    /** Gestionnaire du serveur en cours, ou {@code null} s'il n'est pas chargé. */
    public static RankManager manager() {
        return manager;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        ServerLifecycle.server = server;
        Path root = server.getWorldPath(LevelResource.ROOT).resolve("erinium_rank");
        RankManager m = new RankManager(new RankStorage(root.resolve("ranks")),
                new PlayerDataStorage(root.resolve("players.json")));
        try {
            m.load();
        } catch (IOException e) {
            // On ne branche pas l'API : comportement d'origine conservé, et on n'écrase rien sur le disque.
            LOGGER.error("Impossible de charger les rangs ({}). Le mod reste inactif.", e.getMessage());
            return;
        }
        m.addListener(ServerLifecycle::postEvents);
        manager = m;
        RankAPI.setProvider(new ManagerRankProvider(m));
        LOGGER.info("{} rang(s) chargé(s)", m.ranks().size());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RankAPI.setProvider(null);
        manager = null;
        server = null;
    }

    /** Purge périodique des rangs expirés (toutes les 10 s) : nettoie le disque et notifie. */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        RankManager m = manager;
        if (m == null || event.phase != TickEvent.Phase.END) return;
        if (++tickCounter < PURGE_INTERVAL_TICKS) return;
        tickCounter = 0;
        try {
            m.purgeExpired();
        } catch (IOException e) {
            LOGGER.error("Purge des rangs expirés impossible : {}", e.getMessage());
        }
    }

    private static void postEvents(UUID player, RankManager.Kind kind) {
        switch (kind) {
            case DEFINITIONS -> {
                MinecraftForge.EVENT_BUS.post(new RankChangedEvent(null));
                MinecraftForge.EVENT_BUS.post(new PermissionChangedEvent(null));
            }
            case PLAYER_RANKS -> {
                MinecraftForge.EVENT_BUS.post(new RankChangedEvent(player));
                MinecraftForge.EVENT_BUS.post(new PermissionChangedEvent(player));
            }
            case PLAYER_PERMISSIONS -> MinecraftForge.EVENT_BUS.post(new PermissionChangedEvent(player));
        }
    }

    private static final int PURGE_INTERVAL_TICKS = 200;
    private static int tickCounter;
}
