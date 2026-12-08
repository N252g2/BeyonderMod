package io.github.n252g2.beyonder.core;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * The acting method: playing the role of your current Sequence digests its potion. Digestion is
 * slow on purpose, and the same act repeated soon after counts for less (a role is lived, not
 * ground out). The numbers live in {@link Balance}.
 */
public final class Acting {
    /** Per player and act: how many recent repeats it carries, and when that was last updated. */
    private static final Map<UUID, Map<String, float[]>> STALENESS = new ConcurrentHashMap<>();

    private Acting() {}

    /** Digests the player's potion by this act, if it is their role. Returns the digestion gained. */
    public static float perform(ServerPlayer player, Act act) {
        BeyonderData d = Beyonders.get(player);
        if (d.pathway() != act.pathway() || d.sequence() != act.sequence() || d.digestion() >= 100.0F || d.corrupted()) {
            return 0.0F;
        }
        float gain = act.amount() * Balance.digestionPace(act.sequence());
        if (!act.steady()) {
            gain /= 1.0F + Balance.stalePenalty() * repeat(player, act.id());
        }
        d.setDigestion(d.digestion() + gain);
        if (d.digestion() >= 100.0F) {
            Beyonders.tell(player, Component.translatable("message.beyonder.digested").withStyle(ChatFormatting.GOLD), false);
            if (player.connection != null) {
                player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F);
            }
        }
        Beyonders.sync(player);
        return gain;
    }

    /** Records one more use of an act and returns how many recent uses it already had. */
    private static float repeat(ServerPlayer player, String id) {
        long now = player.level().getGameTime();
        float[] st = STALENESS.computeIfAbsent(player.getUUID(), k -> new ConcurrentHashMap<>())
                .computeIfAbsent(id, k -> new float[] {0.0F, now});
        st[0] = Math.max(0.0F, st[0] - (now - st[1]) / Balance.staleForgetTicks());
        st[1] = now;
        float before = st[0];
        st[0] += 1.0F;
        return before;
    }

    public static void forget(Player player) {
        STALENESS.remove(player.getUUID());
    }
}
