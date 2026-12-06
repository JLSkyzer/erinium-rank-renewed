package fr.eriniumgroup.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.eriniumgroup.Erinium_rank_renewed;
import fr.eriniumgroup.ServerLifecycle;
import fr.eriniumgroup.api.PermissionKeys;
import fr.eriniumgroup.permission.PermissionValueParser;
import fr.eriniumgroup.rank.Rank;
import fr.eriniumgroup.rank.RankManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.stream.Stream;

/**
 * Arbre Brigadier de {@code /rank}. Réservé aux OP de niveau 4 par défaut ; la permission
 * {@code erinium_rank_renewed.command.rank} pourra le surcharger quand le wrapper de commandes existera.
 */
@Mod.EventBusSubscriber(modid = Erinium_rank_renewed.MODID)
public final class RankCommand {

    private static final SuggestionProvider<CommandSourceStack> RANKS = (ctx, b) -> {
        RankManager m = ServerLifecycle.manager();
        return SharedSuggestionProvider.suggest(m == null ? Stream.<String>empty() : m.ranks().stream().map(Rank::id), b);
    };

    private static final SuggestionProvider<CommandSourceStack> NODES = (ctx, b) ->
            SharedSuggestionProvider.suggest(PermissionKeys.all().stream().map(k -> k.node()), b);

    private static final SuggestionProvider<CommandSourceStack> BOOLEANS = (ctx, b) ->
            SharedSuggestionProvider.suggest(List.of("true", "false"), b);

    private RankCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("rank").requires(s -> s.hasPermission(4))
                .then(Commands.literal("list").executes(RankActions::list))
                .then(Commands.literal("reload").executes(RankActions::reload))
                .then(Commands.literal("create")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(c -> RankActions.create(c, StringArgumentType.getString(c, "id"), 0))
                                .then(Commands.argument("weight", IntegerArgumentType.integer())
                                        .executes(c -> RankActions.create(c, StringArgumentType.getString(c, "id"),
                                                IntegerArgumentType.getInteger(c, "weight"))))))
                .then(Commands.literal("delete")
                        .then(rankArg().executes(c -> RankActions.delete(c, id(c)))))
                .then(Commands.literal("info")
                        .then(rankArg().executes(c -> RankActions.info(c, id(c)))))
                .then(Commands.literal("set").then(rankArg()
                        .then(text("displayname", (c, v, b) -> b.displayName(v)))
                        .then(text("prefix", (c, v, b) -> b.prefix(v)))
                        .then(text("suffix", (c, v, b) -> b.suffix(v)))
                        .then(text("color", (c, v, b) -> b.color(v)))
                        .then(text("chatformat", (c, v, b) -> b.chatFormat(v)))
                        .then(Commands.literal("weight").then(Commands.argument("value", IntegerArgumentType.integer())
                                .executes(c -> RankActions.edit(c, id(c), "weight",
                                        b -> b.weight(IntegerArgumentType.getInteger(c, "value"))))))
                        .then(Commands.literal("default").then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(c -> RankActions.edit(c, id(c), "default",
                                        b -> b.isDefault(BoolArgumentType.getBool(c, "value"))))))
                        .then(Commands.literal("hidden").then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(c -> RankActions.edit(c, id(c), "hidden",
                                        b -> b.hidden(BoolArgumentType.getBool(c, "value"))))))
                        .then(Commands.literal("parents")
                                .then(Commands.literal("add").then(Commands.argument("parent", StringArgumentType.word())
                                        .suggests(RANKS).executes(c -> parents(c, true))))
                                .then(Commands.literal("remove").then(Commands.argument("parent", StringArgumentType.word())
                                        .suggests(RANKS).executes(c -> parents(c, false)))))))
                .then(Commands.literal("perm")
                        .then(Commands.literal("set").then(rankArg().then(node()
                                .then(Commands.argument("value", StringArgumentType.word()).suggests(BOOLEANS)
                                        .executes(c -> RankActions.permSet(c, id(c), StringArgumentType.getString(c, "node"),
                                                value(c)))))))
                        .then(Commands.literal("unset").then(rankArg().then(node()
                                .executes(c -> RankActions.permUnset(c, id(c), StringArgumentType.getString(c, "node")))))))
                .then(Commands.literal("give").then(Commands.argument("targets", GameProfileArgument.gameProfile())
                        .then(Commands.argument("rank", StringArgumentType.word()).suggests(RANKS)
                                .executes(c -> RankActions.give(c, StringArgumentType.getString(c, "rank"), null))
                                .then(Commands.argument("duration", StringArgumentType.word())
                                        .executes(c -> RankActions.give(c, StringArgumentType.getString(c, "rank"),
                                                StringArgumentType.getString(c, "duration")))))))
                .then(Commands.literal("remove").then(Commands.argument("targets", GameProfileArgument.gameProfile())
                        .then(Commands.argument("rank", StringArgumentType.word()).suggests(RANKS)
                                .executes(c -> RankActions.take(c, StringArgumentType.getString(c, "rank"))))))
                .then(Commands.literal("player")
                        .then(Commands.argument("targets", GameProfileArgument.gameProfile())
                                .executes(RankActions::playerInfo)
                                .then(Commands.literal("set").then(node()
                                        .then(Commands.argument("value", StringArgumentType.word()).suggests(BOOLEANS)
                                                .executes(c -> RankActions.playerPerm(c,
                                                        StringArgumentType.getString(c, "node"), value(c))))))
                                .then(Commands.literal("unset").then(node()
                                        .executes(c -> RankActions.playerPerm(c,
                                                StringArgumentType.getString(c, "node"), null)))))));
    }

    // ------------------------------------------------------------ helpers

    private interface TextEdit {
        Rank.Builder apply(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String v, Rank.Builder b);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> rankArg() {
        return Commands.argument("id", StringArgumentType.word()).suggests(RANKS);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> node() {
        return Commands.argument("node", StringArgumentType.word()).suggests(NODES);
    }

    private static String id(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) {
        return StringArgumentType.getString(c, "id");
    }

    private static fr.eriniumgroup.permission.PermissionValue value(
            com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        try {
            return PermissionValueParser.parse(StringArgumentType.getString(c, "value"));
        } catch (IllegalArgumentException e) {
            throw RankActions.error("erinium_rank_renewed.command.invalid", e.getMessage());
        }
    }

    /** {@code set <rang> <champ> <texte>} : le texte est « greedy » (espaces autorisés). */
    private static LiteralArgumentBuilder<CommandSourceStack> text(String field, TextEdit edit) {
        return Commands.literal(field).then(Commands.argument("value", StringArgumentType.greedyString())
                .executes(c -> RankActions.edit(c, id(c), field,
                        b -> edit.apply(c, StringArgumentType.getString(c, "value"), b))));
    }

    private static int parents(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, boolean add)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String parent = StringArgumentType.getString(c, "parent");
        return RankActions.edit(c, id(c), "parents", b -> {
            java.util.List<String> list = new java.util.ArrayList<>(
                    ServerLifecycle.manager().rank(id(c)).orElseThrow().parents());
            if (add) {
                if (!list.contains(parent)) list.add(parent);
            } else {
                list.remove(parent);
            }
            return b.parents(list);
        });
    }
}
