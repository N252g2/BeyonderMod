package io.github.n252g2.beyonder.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.n252g2.beyonder.core.Emote;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.PlayerAnim;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /emote <name>: makes a gesture (see core.Emote) that everyone nearby sees. The emote wheel sends it too. */
public final class EmoteCommand {
    private EmoteCommand() {}

    private static final Map<UUID, Long> LAST = new HashMap<>();

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("emote")
                .then(Commands.argument("emote", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Emote.values()).map(Emote::id), b))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "emote");
                            Emote emote = Emote.byName(name);
                            if (emote == null) {
                                ctx.getSource().sendFailure(Component.translatable("command.beyonder.emote.unknown", name));
                                return 0;
                            }
                            return emote(ctx.getSource().getPlayerOrException(), emote) ? 1 : 0;
                        })));
    }

    /** Makes the gesture (no more than one a second). Returns whether it was made. */
    public static boolean emote(ServerPlayer player, Emote emote) {
        long now = player.level().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < Emote.COOLDOWN && now >= last) {
            return false;
        }
        LAST.put(player.getUUID(), now);
        EquipmentRules.anim(player, PlayerAnim.EMOTE, emote.ordinal(), true);
        return true;
    }
}
