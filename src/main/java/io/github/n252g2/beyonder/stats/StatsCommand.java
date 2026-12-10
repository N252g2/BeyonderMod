package io.github.n252g2.beyonder.stats;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Arrays;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /beyonder stats [player]                       a player's stats (others: ops)
 * /beyonder stats set &lt;players&gt; &lt;stat&gt; &lt;level&gt;    ops: set a stat's level
 * /beyonder stats reset &lt;players&gt;               ops: every stat back to 0
 */
public final class StatsCommand {
    private StatsCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("stats")
                .executes(ctx -> show(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(ctx -> show(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Stat.values()).map(Stat::id), b))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0))
                                                .executes(StatsCommand::set)))))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> {
                                    Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "players");
                                    for (ServerPlayer p : players) {
                                        for (Stat s : Stat.values()) {
                                            PlayerStats.get(p).setXp(s, 0.0F);
                                        }
                                        PlayerStats.apply(p);
                                        PlayerStats.sync(p);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.stats.reset", players.size()), true);
                                    return players.size();
                                })));
    }

    private static int show(CommandSourceStack source, ServerPlayer player) {
        Object[] args = new Object[1 + Stat.values().length];
        args[0] = player.getDisplayName();
        for (Stat s : Stat.values()) {
            args[1 + s.ordinal()] = PlayerStats.level(player, s);
        }
        source.sendSuccess(() -> Component.translatable("command.beyonder.stats.show", args), false);
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Stat stat = Stat.byId(StringArgumentType.getString(ctx, "stat"));
        if (stat == null) {
            ctx.getSource().sendFailure(Component.translatable("command.beyonder.stats.unknown", StringArgumentType.getString(ctx, "stat")));
            return 0;
        }
        int level = IntegerArgumentType.getInteger(ctx, "level");
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "players");
        for (ServerPlayer p : players) {
            PlayerStats.setLevel(p, stat, level);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.stats.set", stat.title(),
                PlayerStats.levelFor(PlayerStats.xpFor(level)), players.size()), true);
        return players.size();
    }
}
