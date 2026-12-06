package fr.eriniumgroup;

import fr.eriniumgroup.api.RankAPI;
import fr.eriniumgroup.rank.ManagerRankProvider;
import fr.eriniumgroup.rank.PlayerDataStorage;
import fr.eriniumgroup.rank.RankManager;
import fr.eriniumgroup.rank.RankStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

/** Charge les rangs au démarrage du serveur et les libère à l'arrêt. */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID)
public final class ServerLifecycle {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServerLifecycle.class);

    private static volatile RankManager manager;

    private ServerLifecycle() {}

    /** Gestionnaire du serveur en cours, ou {@code null} s'il n'est pas chargé. */
    public static RankManager manager() {
        return manager;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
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
        manager = m;
        RankAPI.setProvider(new ManagerRankProvider(m));
        LOGGER.info("{} rang(s) chargé(s)", m.ranks().size());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RankAPI.setProvider(null);
        manager = null;
    }
}
