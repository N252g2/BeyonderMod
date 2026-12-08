package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.core.TingenWeather;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Small things that make Tingen feel inhabited: soot and ash drifting through the night air, dust by day,
 * thick soot on smog days, crimson spores and whispers under a full moon, and church bells at dawn, dusk
 * and midnight.
 */
public final class TingenAmbience {
    private static long lastTime = -1;
    private static int tollsLeft;
    private static int tollTimer;
    private static boolean crimsonAnnounced;
    private static long smogAnnounced = Long.MIN_VALUE;

    private TingenAmbience() {}

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player player = mc.player;
        if (level == null || player == null || mc.isPaused() || level.dimension() != Level.OVERWORLD) {
            return;
        }
        float night = TingenAtmosphere.nightFactor(level, 1.0F);
        boolean crimson = TingenAtmosphere.isCrimsonNight(level);
        boolean outdoors = level.canSeeSky(BlockPos.containing(player.getEyePosition()));

        float smog = TingenAtmosphere.smogFactor(level, 1.0F);
        if (outdoors && ClientConfig.bool(ClientConfig.AMBIENT_PARTICLES, true)) {
            drift(level, player, night, crimson, smog);
        }
        bells(mc, level, player);

        // Under the crimson moon something keeps whispering just out of sight.
        if (crimson && night > 0.6F && level.getRandom().nextFloat() < 0.0012F) {
            level.playLocalSound(player.getX() + (level.getRandom().nextDouble() - 0.5) * 16.0, player.getEyeY(),
                    player.getZ() + (level.getRandom().nextDouble() - 0.5) * 16.0, SoundEvents.AMBIENT_CAVE.value(),
                    SoundSource.AMBIENT, 0.5F, 0.6F + level.getRandom().nextFloat() * 0.3F, false);
        }

        long day = TingenWeather.day(level);
        if (smog > 0.5F && outdoors && smogAnnounced != day) {
            smogAnnounced = day;
            player.displayClientMessage(Component.translatable("message.beyonder.smog_day").withStyle(ChatFormatting.GOLD), true);
        }

        if (crimson && night > 0.6F && !crimsonAnnounced) {
            crimsonAnnounced = true;
            player.displayClientMessage(Component.translatable("message.beyonder.crimson_night")
                    .withStyle(ChatFormatting.DARK_RED), true);
        } else if (night < 0.2F) {
            crimsonAnnounced = false;
        }
    }

    private static void drift(ClientLevel level, Player player, float night, boolean crimson, float smog) {
        RandomSource r = level.getRandom();
        int count = crimson ? 4 : night > 0.5F ? 3 : 1;
        if (smog > 0.2F) {
            count += 3; // soot hangs in the air all day
            night = Math.max(night, 0.6F);
        }
        for (int i = 0; i < count; i++) {
            if (night <= 0.5F && r.nextFloat() > 0.45F) {
                continue; // daytime dust is sparse
            }
            double x = player.getX() + (r.nextDouble() - 0.5) * 28.0;
            double y = player.getY() + r.nextDouble() * 10.0 - 2.0;
            double z = player.getZ() + (r.nextDouble() - 0.5) * 28.0;
            ParticleOptions particle;
            if (crimson && r.nextFloat() < 0.6F) {
                particle = ParticleTypes.CRIMSON_SPORE;
            } else if (night > 0.5F) {
                particle = r.nextFloat() < 0.35F ? ParticleTypes.ASH : ParticleTypes.WHITE_ASH; // soot from a thousand chimneys
            } else {
                particle = ParticleTypes.WHITE_ASH;
            }
            level.addParticle(particle, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    /** The cathedral tolls three times at dawn and dusk, four at midnight. */
    private static void bells(Minecraft mc, ClientLevel level, Player player) {
        long time = level.getDayTime() % 24000L;
        if (lastTime >= 0 && time != lastTime && ClientConfig.bool(ClientConfig.CHURCH_BELLS, true)) {
            if (crossed(lastTime, time, 0L) || crossed(lastTime, time, 12000L)) {
                tollsLeft = 3;
            } else if (crossed(lastTime, time, 18000L)) {
                tollsLeft = 4;
            }
        }
        lastTime = time;
        if (tollsLeft > 0 && --tollTimer <= 0) {
            tollsLeft--;
            tollTimer = 36;
            // Far away to the north, over the rooftops.
            level.playLocalSound(player.getX(), player.getY() + 12.0, player.getZ() - 24.0,
                    SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 2.5F, 0.5F, false);
        }
    }

    private static boolean crossed(long from, long to, long mark) {
        return from < to ? from < mark && mark <= to : from < mark || mark <= to;
    }
}
