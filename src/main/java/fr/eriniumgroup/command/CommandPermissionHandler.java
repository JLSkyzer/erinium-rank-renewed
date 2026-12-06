package fr.eriniumgroup.command;

import com.mojang.brigadier.tree.CommandNode;
import fr.eriniumgroup.Erinium_rank_renewed;
import fr.eriniumgroup.ServerLifecycle;
import fr.eriniumgroup.api.PermissionChangedEvent;
import fr.eriniumgroup.permission.PermissionValue;
import fr.eriniumgroup.rank.RankManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Blanc/rouge des commandes : remplace le {@code requirement} de chaque commande racine par un wrapper
 * {@code source -> permission <modid>.command.<nom> si définie, sinon requirement d'origine}.
 * <p>
 * Le serveur n'envoie au client que les nœuds dont le requirement passe : une commande OP avec la permission à
 * {@code true} apparaît (et fonctionne) pour le joueur ; une commande ouverte avec {@code false} disparaît
 * (rouge côté client). Sans nœud, le comportement d'origine est conservé. Seuls les joueurs sont concernés :
 * console, command blocks et autres sources gardent leur requirement.
 */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID)
public final class CommandPermissionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandPermissionHandler.class);
    private static final String MAPPING_FILE = "command_mapping.json";

    private static volatile CommandModMapping mapping;

    private CommandPermissionHandler() {}

    /** Wrapper reconnaissable, pour ne jamais empiler deux wrappers sur un même nœud. */
    private record Wrapper(Predicate<CommandSourceStack> original, String node)
            implements Predicate<CommandSourceStack> {
        @Override
        public boolean test(CommandSourceStack source) {
            if (source.getEntity() instanceof ServerPlayer player) {
                Boolean override = override(player.getUUID(), node);
                if (override != null) return override;
            }
            return original.test(source);
        }
    }

    /** Valeur booléenne explicite du nœud pour ce joueur, ou {@code null} (rien de défini ou mauvais type). */
    static Boolean override(UUID player, String node) {
        RankManager m = ServerLifecycle.manager();
        if (m == null) return null;
        Optional<PermissionValue> v = m.resolve(player, node);
        if (v.isPresent() && v.get().type() == PermissionValue.Type.BOOLEAN) {
            return (Boolean) v.get().value();
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandModMapping map = mapping();
        int wrapped = 0;
        for (CommandNode<CommandSourceStack> node : event.getDispatcher().getRoot().getChildren()) {
            Predicate<CommandSourceStack> original = node.getRequirement();
            if (original instanceof Wrapper) continue;
            String perm = map.nodeFor(node.getName());
            if (perm == null) continue;
            RequirementAccess.set(node, new Wrapper(original, perm));
            wrapped++;
        }
        LOGGER.info("{} commande(s) soumise(s) aux permissions", wrapped);
    }

    /** Rafraîchit l'arbre de commandes envoyé aux clients quand des permissions ou des rangs changent. */
    @SubscribeEvent
    public static void onPermissionChanged(PermissionChangedEvent event) {
        MinecraftServer server = ServerLifecycle.server();
        if (server == null) return;
        UUID target = event.getPlayer();
        server.execute(() -> {
            if (target == null) {
                for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
                    server.getCommands().sendCommands(p);
                }
            } else {
                ServerPlayer p = server.getPlayerList().getPlayer(target);
                if (p != null) server.getCommands().sendCommands(p);
            }
        });
    }

    /** Table chargée depuis {@code config/erinium_rank_renewed/command_mapping.json} (créée au premier lancement). */
    private static CommandModMapping mapping() {
        CommandModMapping m = mapping;
        if (m != null) return m;
        Path file = FMLPaths.CONFIGDIR.get().resolve(Erinium_rank_renewed.MODID).resolve(MAPPING_FILE);
        CommandModMapping loaded = CommandModMapping.withModDefaults();
        try {
            if (Files.exists(file)) {
                loaded = CommandModMapping.fromJson(Files.readString(file, StandardCharsets.UTF_8));
            } else {
                Files.createDirectories(file.getParent());
                Files.writeString(file, loaded.toJson(), StandardCharsets.UTF_8);
            }
        } catch (IOException | IllegalArgumentException e) {
            // Fichier illisible : valeurs par défaut en mémoire, jamais d'écrasement du fichier de l'utilisateur.
            LOGGER.error("Mapping des commandes inutilisable ({}), valeurs par défaut utilisées.", e.getMessage());
            loaded = CommandModMapping.withModDefaults();
        }
        mapping = loaded;
        return loaded;
    }
}
