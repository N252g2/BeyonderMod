package io.github.n252g2.beyonder.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Corruption;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.fog.FogCommand;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import io.github.n252g2.beyonder.server.city.CityCommand;
import io.github.n252g2.beyonder.stats.StatsCommand;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /beyonder status [player]                       anyone, for themselves; ops for others
 * /beyonder set <players> <pathway> <sequence>    ops: make players Beyonders (or "none")
 * /beyonder digestion <players> <0-100>           ops
 * /beyonder spirituality <players> <amount>       ops
 * /beyonder calm <players>                        ops: clear loss of control
 * /beyonder build <building>                      ops: place a Tingen building facing you
 * /beyonder stats [player] | set | reset           trained stats (see StatsCommand)
 */
public final class BeyonderCommands {
    private BeyonderCommands() {}

    static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        EmoteCommand.register(d);
        d.register(Commands.literal("beyonder")
                .then(BuildCommand.node())
                .then(CityCommand.node())
                .then(StatsCommand.node())
                .then(FogCommand.node())
                .then(Outbreaks.node())
                .then(Commands.literal("tarot").then(Commands.literal("accept")
                        .executes(ctx -> Divination.accept(ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                                .executes(ctx -> status(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("pathway", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Pathway.playableIds(), b))
                                        .executes(ctx -> set(ctx, 9))
                                        .then(Commands.argument("sequence", IntegerArgumentType.integer(0, 9))
                                                .executes(ctx -> set(ctx, IntegerArgumentType.getInteger(ctx, "sequence")))))))
                .then(Commands.literal("digestion").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("percent", FloatArgumentType.floatArg(0, 100))
                                        .executes(ctx -> each(ctx, p -> Beyonders.get(p).setDigestion(FloatArgumentType.getFloat(ctx, "percent")))))))
                .then(Commands.literal("spirituality").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> each(ctx, p -> Beyonders.get(p).setSpirituality(FloatArgumentType.getFloat(ctx, "amount")))))))
                .then(Commands.literal("character").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    Characters.reset(target);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.character.reset",
                                            target.getGameProfile().getName()), true);
                                    return 1;
                                }))))
                .then(Commands.literal("calm").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> each(ctx, p -> Beyonders.get(p).setLossOfControl(0.0F)))))
                .then(Commands.literal("lifewave").requires(s -> s.hasPermission(2))
                        .executes(ctx -> {
                            int wave = Corruption.lifeWave(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.lifewave", wave), true);
                            return wave;
                        }))
                .then(Commands.literal("purify").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> each(ctx, p -> {
                                    if (Beyonders.get(p).corrupted()) {
                                        Corruption.free(p, 0);
                                        Beyonders.secondTick(p);
                                    }
                                }))))
                .then(Commands.literal("corrupt").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(ctx -> each(ctx, Corruption::corruptNow))))
                .then(Commands.literal("corruption").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> each(ctx, p -> Beyonders.get(p).setCorruption(FloatArgumentType.getFloat(ctx, "amount"))))))));
    }

    private interface Change {
        void apply(ServerPlayer player);
    }

    private static int each(CommandContext<CommandSourceStack> ctx, Change change) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "players");
        for (ServerPlayer p : players) {
            change.apply(p);
            Beyonders.sync(p);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.updated", players.size()), true);
        return players.size();
    }

    private static int set(CommandContext<CommandSourceStack> ctx, int sequence) throws CommandSyntaxException {
        String id = StringArgumentType.getString(ctx, "pathway");
        Pathway pathway = Pathway.byId(id);
        if (pathway == Pathway.NONE && !id.equals("none")) {
            ctx.getSource().sendFailure(Component.translatable("command.beyonder.unknown_pathway", id,
                    String.join(", ", Pathway.playableIds())));
            return 0;
        }
        return each(ctx, p -> {
            BeyonderData data = Beyonders.get(p);
            data.become(pathway, sequence);
            data.setSpirituality(data.maxSpirituality());
            data.setLossOfControl(0.0F);
        });
    }

    private static int status(CommandSourceStack source, ServerPlayer player) {
        BeyonderData d = Beyonders.get(player);
        // digestion only for ops: players learn how far their potion has settled from a Seer's cards
        Component text = !d.isBeyonder() ? Component.translatable("command.beyonder.status.mortal", player.getName())
                : source.hasPermission(2)
                ? Component.translatable("command.beyonder.status", player.getName(), d.pathway().sequenceName(d.sequence()),
                        d.sequence(), d.pathway().displayName(), Math.round(d.spirituality()), Math.round(d.maxSpirituality()),
                        Math.round(d.digestion()), Math.round(d.lossOfControl()))
                : Component.translatable("command.beyonder.status.private", player.getName(), d.pathway().sequenceName(d.sequence()),
                        d.sequence(), d.pathway().displayName(), Math.round(d.spirituality()), Math.round(d.maxSpirituality()),
                        Math.round(d.lossOfControl()));
        source.sendSuccess(() -> text, false);
        int rank = Corruption.rank(d.corruption());
        Component more = Component.translatable("command.beyonder.status.corruption", d.trialLives(), Corruption.rankName(rank),
                Math.round(d.corruption()), d.corrupted()
                        ? Component.translatable("command.beyonder.status.monster")
                        : Component.empty());
        source.sendSuccess(() -> more, false);
        return 1;
    }
}
