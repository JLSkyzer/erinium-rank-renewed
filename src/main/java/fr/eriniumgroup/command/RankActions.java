package fr.eriniumgroup.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import fr.eriniumgroup.ServerLifecycle;
import fr.eriniumgroup.permission.PermissionValue;
import fr.eriniumgroup.rank.DurationParser;
import fr.eriniumgroup.rank.PlayerData;
import fr.eriniumgroup.rank.Rank;
import fr.eriniumgroup.rank.RankManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.Collection;
import java.util.function.UnaryOperator;

/** Logique des sous-commandes de {@code /rank} ; toute erreur devient un message traduit, jamais une exception. */
final class RankActions {

    private RankActions() {}

    static CommandSyntaxException error(String key, Object... args) {
        return new SimpleCommandExceptionType(Component.translatable(key, args)).create();
    }

    static RankManager manager() throws CommandSyntaxException {
        RankManager m = ServerLifecycle.manager();
        if (m == null) throw error("erinium_rank_renewed.command.not_ready");
        return m;
    }

    /** Exécute une opération du manager en convertissant ses erreurs en messages. */
    interface Op {
        void run(RankManager m) throws IOException;
    }

    static int run(Op op) throws CommandSyntaxException {
        RankManager m = manager();
        try {
            op.run(m);
            return 1;
        } catch (IllegalArgumentException e) {
            throw error("erinium_rank_renewed.command.invalid", e.getMessage());
        } catch (IOException e) {
            throw error("erinium_rank_renewed.command.io_error", e.getMessage());
        }
    }

    static void ok(CommandContext<CommandSourceStack> ctx, String key, Object... args) {
        ctx.getSource().sendSuccess(() -> Component.translatable(key, args), true);
    }

    static Collection<GameProfile> profiles(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return GameProfileArgument.getGameProfiles(ctx, "targets");
    }

    // ------------------------------------------------------------ rangs

    static int create(CommandContext<CommandSourceStack> ctx, String id, int weight) throws CommandSyntaxException {
        run(m -> m.createRank(Rank.builder(id).weight(weight).build()));
        ok(ctx, "erinium_rank_renewed.command.created", id);
        return 1;
    }

    static int delete(CommandContext<CommandSourceStack> ctx, String id) throws CommandSyntaxException {
        run(m -> m.deleteRank(id));
        ok(ctx, "erinium_rank_renewed.command.deleted", id);
        return 1;
    }

    /** Modifie un rang existant ; {@code change} peut lever {@link IllegalArgumentException}. */
    static int edit(CommandContext<CommandSourceStack> ctx, String id, String field, UnaryOperator<Rank.Builder> change)
            throws CommandSyntaxException {
        run(m -> {
            Rank r = m.rank(id).orElseThrow(() -> new IllegalArgumentException("Rang inconnu : " + id));
            m.updateRank(change.apply(r.toBuilder()).build());
        });
        ok(ctx, "erinium_rank_renewed.command.updated", id, field);
        return 1;
    }

    static int permSet(CommandContext<CommandSourceStack> ctx, String id, String node, PermissionValue v)
            throws CommandSyntaxException {
        return edit(ctx, id, node, b -> b.permission(node, v));
    }

    static int permUnset(CommandContext<CommandSourceStack> ctx, String id, String node) throws CommandSyntaxException {
        return edit(ctx, id, node, b -> b.removePermission(node));
    }

    static int reload(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        run(RankManager::load);
        ok(ctx, "erinium_rank_renewed.command.reloaded", manager().ranks().size());
        return 1;
    }

    // ------------------------------------------------------------ joueurs

    static int give(CommandContext<CommandSourceStack> ctx, String rankId, String duration) throws CommandSyntaxException {
        Long expires = null;
        if (duration != null) {
            try {
                expires = System.currentTimeMillis() + DurationParser.parseMillis(duration);
            } catch (IllegalArgumentException e) {
                throw error("erinium_rank_renewed.command.invalid", e.getMessage());
            }
        }
        Long exp = expires;
        Collection<GameProfile> targets = profiles(ctx);
        run(m -> {
            for (GameProfile p : targets) m.giveRank(p.getId(), rankId, exp);
        });
        ok(ctx, "erinium_rank_renewed.command.given", rankId, targets.size());
        return targets.size();
    }

    static int take(CommandContext<CommandSourceStack> ctx, String rankId) throws CommandSyntaxException {
        Collection<GameProfile> targets = profiles(ctx);
        run(m -> {
            for (GameProfile p : targets) m.removeRank(p.getId(), rankId);
        });
        ok(ctx, "erinium_rank_renewed.command.taken", rankId, targets.size());
        return targets.size();
    }

    static int playerPerm(CommandContext<CommandSourceStack> ctx, String node, PermissionValue v)
            throws CommandSyntaxException {
        Collection<GameProfile> targets = profiles(ctx);
        run(m -> {
            for (GameProfile p : targets) {
                if (v == null) m.unsetOverride(p.getId(), node);
                else m.setOverride(p.getId(), node, v);
            }
        });
        ok(ctx, "erinium_rank_renewed.command.player_perm", node, targets.size());
        return targets.size();
    }

    // ------------------------------------------------------------ lecture

    static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        RankManager m = manager();
        var ranks = m.ranks().stream()
                .sorted(java.util.Comparator.comparingInt(Rank::weight).reversed().thenComparing(Rank::id)).toList();
        if (ranks.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("erinium_rank_renewed.command.list.empty"), false);
            return 0;
        }
        for (Rank r : ranks) {
            ctx.getSource().sendSuccess(() -> Component.translatable("erinium_rank_renewed.command.list.entry",
                    r.id(), r.weight(), r.permissions().size()), false);
        }
        return ranks.size();
    }

    static int info(CommandContext<CommandSourceStack> ctx, String id) throws CommandSyntaxException {
        Rank r = manager().rank(id).orElseThrow(() -> error("erinium_rank_renewed.command.unknown_rank", id));
        send(ctx, "erinium_rank_renewed.command.info.header", r.id(), r.displayName());
        send(ctx, "erinium_rank_renewed.command.info.display", r.prefix(), r.suffix(), r.weight());
        send(ctx, "erinium_rank_renewed.command.info.flags", r.isDefault(), r.hidden(), r.color().isEmpty() ? "-" : r.color());
        send(ctx, "erinium_rank_renewed.command.info.parents", r.parents().isEmpty() ? "-" : String.join(", ", r.parents()));
        r.permissions().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(e ->
                send(ctx, "erinium_rank_renewed.command.info.perm", e.getKey(), String.valueOf(e.getValue().value())));
        return 1;
    }

    static int playerInfo(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        RankManager m = manager();
        for (GameProfile p : profiles(ctx)) {
            PlayerData d = m.playerData(p.getId());
            send(ctx, "erinium_rank_renewed.command.player.header", p.getName());
            for (PlayerData.Assignment a : d.ranks()) {
                String left = a.expiresAt() == null ? "∞"
                        : DurationParser.format(a.expiresAt() - m.now());
                send(ctx, "erinium_rank_renewed.command.player.rank", a.rankId(), left);
            }
            d.overrides().forEach((n, v) ->
                    send(ctx, "erinium_rank_renewed.command.info.perm", n, String.valueOf(v.value())));
        }
        return 1;
    }

    private static void send(CommandContext<CommandSourceStack> ctx, String key, Object... args) {
        ctx.getSource().sendSuccess(() -> Component.translatable(key, args), false);
    }
}
