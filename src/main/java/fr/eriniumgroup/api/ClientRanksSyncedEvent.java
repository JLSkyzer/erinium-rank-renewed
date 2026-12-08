package fr.eriniumgroup.api;

import net.minecraftforge.eventbus.api.Event;

/**
 * Posté sur {@code MinecraftForge.EVENT_BUS}, <b>côté client</b> (thread client), quand les permissions du
 * joueur local viennent d'être mises à jour dans {@link ClientRankAPI} ou effacées (déconnexion).
 * Utile pour rafraîchir une GUI. Non annulable.
 *
 * @since API 1.1.0
 */
public class ClientRanksSyncedEvent extends Event {
}
