package fr.eriniumgroup.network;

import com.google.gson.JsonParseException;
import fr.eriniumgroup.api.ClientRankAPI;
import fr.eriniumgroup.api.ClientRanksSyncedEvent;
import fr.eriniumgroup.rank.PlayerSnapshot;
import fr.eriniumgroup.rank.SnapshotRankProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Serveur → client : instantané des rangs et permissions du joueur ({@link PlayerSnapshot} en JSON).
 * Aucune classe {@code net.minecraft.client} n'est utilisée : le paquet se charge aussi sur un serveur dédié.
 */
public record SyncPermissionsPacket(String json) {

    private static final Logger LOGGER = LoggerFactory.getLogger(SyncPermissionsPacket.class);

    /** Longueur maximale (caractères) : ~768 Kio au pire, sous la limite de 1 Mio des paquets serveur → client. */
    public static final int MAX_CHARS = 262_144;

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(json, MAX_CHARS);
    }

    public static SyncPermissionsPacket decode(FriendlyByteBuf buf) {
        return new SyncPermissionsPacket(buf.readUtf(MAX_CHARS));
    }

    /** Thread client principal (via {@code consumerMainThread}). */
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        try {
            PlayerSnapshot snapshot = PlayerSnapshot.fromJson(json);
            ClientRankAPI.setProvider(snapshot.player(), new SnapshotRankProvider(snapshot));
            LOGGER.debug("Permissions reçues : rangs {}, {} surcharge(s)", snapshot.assigned(), snapshot.overrides().size());
        } catch (JsonParseException | IllegalArgumentException e) {
            LOGGER.error("Instantané de permissions illisible, ignoré : {}", e.getMessage());
            ClientRankAPI.setProvider(null, null);
        }
        MinecraftForge.EVENT_BUS.post(new ClientRanksSyncedEvent());
    }
}
