package fr.eriniumgroup.network;

import fr.eriniumgroup.Erinium_rank_renewed;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Canal réseau du mod. Optionnel des deux côtés : un client sans le mod peut rejoindre un serveur qui l'a
 * (il n'aura simplement pas {@code ClientRankAPI}), et inversement.
 */
public final class RankNetwork {

    /** À incrémenter si un paquet change de façon incompatible. */
    public static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Erinium_rank_renewed.MODID, "main"),
            () -> PROTOCOL_VERSION,
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION),
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION));

    private static boolean registered;

    private RankNetwork() {}

    /** Enregistre les paquets ; appelé une fois au chargement du mod. */
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(SyncPermissionsPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPermissionsPacket::encode)
                .decoder(SyncPermissionsPacket::decode)
                .consumerMainThread(SyncPermissionsPacket::handle)
                .add();
    }

    /** Envoie le paquet si le client du joueur possède le mod ; sinon ne fait rien. */
    public static void sendTo(ServerPlayer player, Object packet) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }
}
