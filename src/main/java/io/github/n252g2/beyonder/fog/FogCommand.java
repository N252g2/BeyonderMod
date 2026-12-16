package io.github.n252g2.beyonder.fog;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /beyonder fog: assign and take back cards (ops), list them, and for card holders: enter, leave, and
 * (The Fool or an op) convene everyone or dismiss them.
 */
public final class FogCommand {
    private FogCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("fog")
                .then(Commands.literal("assign").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("card", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.asList(Divination.ARCANA), b))
                                        .executes(FogCommand::assign))))
                .then(Commands.literal("unassign").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(FogCommand::unassign)))
                .then(Commands.literal("list").executes(FogCommand::list))
                .then(Commands.literal("enter").executes(FogCommand::enter))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    GrayFog.leave(p);
                    return 1;
                }))
                .then(Commands.literal("convene").requires(FogCommand::host).executes(ctx -> {
                    int n = GrayFog.convene(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.convened", n), true);
                    return n;
                }))
                .then(Commands.literal("dismiss").requires(FogCommand::host).executes(ctx -> {
                    int n = GrayFog.dismiss(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.dismissed", n), true);
                    return n;
                }));
    }

    private static boolean host(CommandSourceStack source) {
        if (source.hasPermission(2)) {
            return true;
        }
        ServerPlayer p = source.getPlayer();
        Integer a = p == null ? null : FogRoles.get(source.getServer()).arcana(p.getUUID());
        return a != null && a == GrayFog.FOOL;
    }

    private static int assign(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
        String card = StringArgumentType.getString(ctx, "card");
        int arcana = Arrays.asList(Divination.ARCANA).indexOf(card);
        if (arcana < 0) {
            ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.no_card", card));
            return 0;
        }
        FogRoles roles = FogRoles.get(ctx.getSource().getServer());
        UUID previous = roles.assign(p.getUUID(), p.getGameProfile().getName(), arcana);
        if (previous != null) {
            ServerPlayer old = ctx.getSource().getServer().getPlayerList().getPlayer(previous);
            if (old != null) {
                old.sendSystemMessage(Component.translatable("message.beyonder.gray_fog.taken", GrayFog.card(arcana)).withStyle(ChatFormatting.GRAY));
            }
        }
        p.sendSystemMessage(Component.translatable("message.beyonder.gray_fog.granted", GrayFog.card(arcana).copy().withStyle(ChatFormatting.GOLD))
                .withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.translatable("message.beyonder.gray_fog.how").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.assigned", p.getDisplayName(), GrayFog.card(arcana)), true);
        return 1;
    }

    private static int unassign(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
        boolean had = FogRoles.get(ctx.getSource().getServer()).unassign(p.getUUID());
        if (p.getData(GrayFog.TRIP).away()) {
            GrayFog.descend(p, false);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable(had ? "command.beyonder.fog.unassigned" : "command.beyonder.fog.had_none",
                p.getDisplayName()), true);
        return had ? 1 : 0;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        FogRoles roles = FogRoles.get(ctx.getSource().getServer());
        boolean op = ctx.getSource().hasPermission(2);
        if (roles.cards().isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.none"), false);
            return 0;
        }
        for (int a = 0; a < Divination.ARCANA.length; a++) {
            UUID who = roles.holder(a);
            if (who == null) {
                continue;
            }
            int arcana = a;
            // only ops see who holds what; members see which seats are filled
            Component name = op ? Component.literal(roles.name(who)) : Component.translatable("command.beyonder.fog.filled");
            ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.entry", GrayFog.card(arcana), name), false);
        }
        return roles.cards().size();
    }

    private static int enter(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        Integer a = FogRoles.get(ctx.getSource().getServer()).arcana(p.getUUID());
        if (a == null && !ctx.getSource().hasPermission(2)) {
            ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.no_role"));
            return 0;
        }
        return GrayFog.rise(p, a == null ? GrayFog.FOOL : a, false) ? 1 : 0;
    }
}
