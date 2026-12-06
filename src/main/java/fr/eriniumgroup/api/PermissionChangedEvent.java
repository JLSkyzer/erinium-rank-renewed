package fr.eriniumgroup.api;

import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Posté sur {@code MinecraftForge.EVENT_BUS}, côté serveur, quand les permissions effectives d'un joueur
 * ont pu changer : surcharge propre au joueur, changement de rang (attribution, expiration) ou
 * modification de la définition des rangs. Non annulable.
 * <p>
 * À utiliser pour invalider un cache dépendant de {@link RankAPI}.
 */
public class PermissionChangedEvent extends Event {

    private final UUID player;

    public PermissionChangedEvent(@Nullable UUID player) {
        this.player = player;
    }

    /** Joueur concerné, ou {@code null} si tous les joueurs peuvent être concernés. */
    @Nullable
    public UUID getPlayer() {
        return player;
    }
}
