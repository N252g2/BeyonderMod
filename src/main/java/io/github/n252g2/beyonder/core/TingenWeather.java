package io.github.n252g2.beyonder.core;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Tingen's own weather, worked out from the day so every player (and the server) agrees on it
 * without any syncing. Smog days: about one dry day in four the mills and chimneys win over the
 * wind and a yellow-grey haze sits on the city; it builds through the morning, thins at night and
 * rain washes it out. Never on the day of a crimson full moon.
 */
public final class TingenWeather {
    /** One day in this many is a smog day. */
    static final int SMOG_ONE_IN = 4;
    /** How long the smog takes to build in the morning and to clear before the next day (ticks). */
    static final float SMOG_RAMP = 3000.0F;

    private TingenWeather() {}

    /** Which day of the world it is (day 0 begins at the first sunrise). */
    public static long day(Level level) {
        return Math.floorDiv(level.getDayTime(), 24000L);
    }

    /** Whether a given day of the world is a smog day. */
    public static boolean isSmogDay(long day) {
        if (Math.floorMod(day, 8L) == 0) {
            return false; // the crimson full moon's day
        }
        long h = day * 0x9E3779B97F4A7C15L + 0x5DEECE66DL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return Math.floorMod(h, (long) SMOG_ONE_IN) == 0;
    }

    /** The next smog day from (and including) a given day. */
    public static long nextSmogDay(long from) {
        long d = from;
        while (!isSmogDay(d)) {
            d++;
        }
        return d;
    }

    /** How thick the smog is in a level right now, 0..1. */
    public static float smog(Level level, float partialTick) {
        if (level.dimension() != Level.OVERWORLD || !isSmogDay(day(level))) {
            return 0.0F;
        }
        float t = (float) Math.floorMod(level.getDayTime(), 24000L) + partialTick;
        float ramp = Math.min(1.0F, t / SMOG_RAMP) * Math.min(1.0F, (24000.0F - t) / SMOG_RAMP);
        float night = t > 12500.0F && t < 23500.0F ? 0.45F : 0.0F; // the smoke settles after dark
        return Mth.clamp(ramp * (1.0F - night) * (1.0F - level.getRainLevel(partialTick)), 0.0F, 1.0F);
    }
}
