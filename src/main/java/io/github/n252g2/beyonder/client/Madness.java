package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * What losing control feels like from the inside. Past about 40% loss of control a heartbeat
 * starts, the edges of sight darken and throb red with it, colours drain and fringe, and the
 * world swims at the edges; whispers come and go. Close to 100% the whole view begins to turn.
 * The grade shader draws it (uniforms Madness, Pulse, Distort); the distortion and fringes can be
 * turned off in the client settings, the vignette and heartbeat stay.
 */
public final class Madness {
    /** Loss of control (percent) where it begins, and where it is at its worst. */
    static final float FROM = 40.0F;
    static final float FULL = 100.0F;

    private static final List<String> WHISPERS = List.of(
            "message.beyonder.madness.0", "message.beyonder.madness.1", "message.beyonder.madness.2",
            "message.beyonder.madness.3", "message.beyonder.madness.4", "message.beyonder.madness.5");

    private static float level;
    private static float previousLevel;
    private static float pulse;
    private static float previousPulse;
    private static int beatTimer;
    private static int whisperTimer = 200;

    private Madness() {}

    /** 0..1: how far gone the player is, eased in from {@link #FROM}. */
    static float target(float lossOfControl) {
        float t = Mth.clamp((lossOfControl - FROM) / (FULL - FROM), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Ticks between heartbeats: slow at first, racing near the end. */
    static int beatInterval(float madness) {
        return Math.round(Mth.lerp(madness, 34.0F, 9.0F));
    }

    public static float amount(float partial) {
        return Mth.lerp(partial, previousLevel, level);
    }

    public static float pulse(float partial) {
        return Mth.lerp(partial, previousPulse, pulse);
    }

    /** Whether the distortion and colour fringes are on (the vignette and heartbeat always are). */
    public static boolean distort() {
        return ClientConfig.bool(ClientConfig.MADNESS_DISTORTION, true);
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        previousLevel = level;
        previousPulse = pulse;
        if (player == null || mc.level == null) {
            level = 0.0F;
            pulse = 0.0F;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        BeyonderSyncPayload self = ClientInbox.get(player.getId());
        float goal = self == null || !player.isAlive() ? 0.0F : target(self.lossOfControl());
        level += (goal - level) * 0.06F;
        if (level < 0.002F && goal == 0.0F) {
            level = 0.0F;
        }
        pulse *= 0.78F;
        if (level <= 0.05F) {
            beatTimer = 0;
            return;
        }
        RandomSource r = mc.level.getRandom();
        if (--beatTimer <= 0) {
            beatTimer = beatInterval(level);
            pulse = 1.0F;
            play(mc, player, SoundEvents.WARDEN_HEARTBEAT, 0.35F + 0.6F * level, 0.75F);
        }
        if (level > 0.35F && r.nextFloat() < 0.004F * level) {
            play(mc, player, SoundEvents.AMBIENT_CAVE.value(), 0.25F + 0.4F * level, 0.5F + r.nextFloat() * 0.5F);
        }
        if (level > 0.5F && --whisperTimer <= 0) {
            whisperTimer = 260 + r.nextInt(300);
            player.displayClientMessage(Component.translatable(WHISPERS.get(r.nextInt(WHISPERS.size())))
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
        }
    }

    private static void play(Minecraft mc, Player player, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }
}
