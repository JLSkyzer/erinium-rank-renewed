package fr.eriniumgroup.client;

import fr.eriniumgroup.Erinium_rank_renewed;
import fr.eriniumgroup.api.ClientRankAPI;
import fr.eriniumgroup.api.ClientRanksSyncedEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Côté client uniquement : efface la copie des permissions à la déconnexion. */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {}

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        if (!ClientRankAPI.isReady()) return;
        ClientRankAPI.setProvider(null, null);
        MinecraftForge.EVENT_BUS.post(new ClientRanksSyncedEvent());
    }
}
