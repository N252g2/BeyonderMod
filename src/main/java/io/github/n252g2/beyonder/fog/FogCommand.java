package io.github.n252g2.beyonder.fog;

import com.mojang.brigadier.arguments.IntegerArgumentType;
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
 * (The Fool or an op) convene everyone, summon one card alone, or dismiss them. Honorific names (shown to anyone; set by an op or
 * the card's holder) and, above the fog, the prayers: list, answer and bless (see {@link Prayers}).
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
                .then(Commands.literal("honorific")
                        .then(Commands.argument("card", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.asList(Divination.ARCANA), b))
                                .executes(ctx -> honorific(ctx, null))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> honorific(ctx, StringArgumentType.getString(ctx, "name"))))))
                .then(Commands.literal("prayers").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (!GrayFog.inFog(p)) {
                        ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.prayer.not_above"));
                        return 0;
                    }
                    int n = Prayers.arrived(p);
                    if (n == 0) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.prayer.quiet"), false);
                    }
                    return n;
                }))
                .then(Commands.literal("answer")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1))
                                .then(Commands.argument("words", StringArgumentType.greedyString()).executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    Component why = Prayers.answer(p, IntegerArgumentType.getInteger(ctx, "id"), StringArgumentType.getString(ctx, "words"));
                                    if (why != null) {
                                        ctx.getSource().sendFailure(why);
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.prayer.answered"), false);
                                    return 1;
                                }))))
                .then(Commands.literal("bless")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            Component why = Prayers.bless(p, IntegerArgumentType.getInteger(ctx, "id"));
                            if (why != null) {
                                ctx.getSource().sendFailure(why);
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.prayer.blessed"), false);
                            return 1;
                        })))
                .then(Commands.literal("convene").requires(FogCommand::host).executes(ctx -> {
                    int n = GrayFog.convene(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.convened", n), true);
                    return n;
                }))
                .then(Commands.literal("summon").requires(FogCommand::host)
                        .then(Commands.argument("card", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.asList(Divination.ARCANA), b))
                                .executes(ctx -> {
                                    String card = StringArgumentType.getString(ctx, "card");
                                    int arcana = Arrays.asList(Divination.ARCANA).indexOf(card);
                                    if (arcana < 0 || arcana == GrayFog.FOOL) {
                                        ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.no_card", card));
                                        return 0;
                                    }
                                    int n = GrayFog.summon(ctx.getSource().getServer(), arcana);
                                    if (n == 0) {
                                        ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.summon.none", GrayFog.card(arcana)));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.summoned", GrayFog.card(arcana)), true);
                                    return 1;
                                })))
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

    /** Shows a card's honorific name, or sets it (an op, or the card's holder). */
    private static int honorific(CommandContext<CommandSourceStack> ctx, String name) {
        String card = StringArgumentType.getString(ctx, "card");
        int arcana = Arrays.asList(Divination.ARCANA).indexOf(card);
        if (arcana < 0) {
            ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.no_card", card));
            return 0;
        }
        FogRoles roles = FogRoles.get(ctx.getSource().getServer());
        if (name != null) {
            ServerPlayer p = ctx.getSource().getPlayer();
            Integer mine = p == null ? null : roles.arcana(p.getUUID());
            if (!ctx.getSource().hasPermission(2) && (mine == null || mine != arcana)) {
                ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.honorific.not_yours"));
                return 0;
            }
            if (Prayers.normalize(name).trim().split(" ").length < 3) {
                ctx.getSource().sendFailure(Component.translatable("command.beyonder.fog.honorific.short"));
                return 0;
            }
            roles.setHonorific(arcana, name);
        }
        String now = roles.honorific(arcana);
        ctx.getSource().sendSuccess(() -> Component.translatable("command.beyonder.fog.honorific.is", GrayFog.card(arcana),
                Component.literal(now).withStyle(ChatFormatting.ITALIC)), false);
        return 1;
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
