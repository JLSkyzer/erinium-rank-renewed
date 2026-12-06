package fr.eriniumgroup.api;

import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Posté sur {@code MinecraftForge.EVENT_BUS}, côté serveur, quand les rangs d'un joueur changent
 * (attribution, retrait, expiration) ou quand la définition des rangs change (création, modification,
 * suppression, rechargement). Non annulable.
 */
public class RankChangedEvent extends Event {

    private final UUID player;

    public RankChangedEvent(@Nullable UUID player) {
        this.player = player;
    }

    /** Joueur concerné, ou {@code null} si le changement concerne tous les joueurs (définition d'un rang). */
    @Nullable
    public UUID getPlayer() {
        return player;
    }
}
