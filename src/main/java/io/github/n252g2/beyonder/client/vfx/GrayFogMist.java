package io.github.n252g2.beyonder.client.vfx;

import io.github.n252g2.beyonder.fog.FogPalace;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The gray fog itself, made of particles: an endless sea of slow, wide puffs below the palace, banks of
 * fog rising all around it to the horizon, a veil rolling overhead, billows spilling up over the palace's edges, thin wisps drifting through the hall,
 * the haze that veils each figure (thicker and darker around The Fool), and the mist that swirls up
 * around someone rising, parts on arrival, closes on leaving and thins as they wake. Every number that
 * shapes the look is in THE LOOK below.
 */
public final class GrayFogMist {
    // ================================================================== THE LOOK
    // the wind that carries everything (blocks a tick, and how fast its heading wanders)
    static final float WIND = 0.014F, WIND_TURN = 0.0004F;
    // the sea of mist below the palace
    static final int SEA_PER_TICK = 12, SEA_LIFE = 280, SEA_COLOR = 0xD2D4DA;
    static final double SEA_INNER = 6, SEA_RADIUS = 110, SEA_LOW = 52, SEA_HIGH = 76;
    static final float SEA_SIZE_MIN = 4.0F, SEA_SIZE_MAX = 10.0F, SEA_ALPHA = 0.42F;
    // banks of fog rising all around the palace (never over the hall itself)
    static final int BANK_PER_TICK = 10, BANK_LIFE = 280, BANK_COLOR = 0xD6D8DE;
    static final double BANK_INNER = 22, BANK_RADIUS = 100, BANK_LOW = 70, BANK_HIGH = 102, BANK_CLEAR = 5;
    static final float BANK_SIZE_MIN = 5.0F, BANK_SIZE_MAX = 11.0F, BANK_ALPHA = 0.36F;
    // the veil rolling overhead
    static final int HIGH_PER_TICK = 3, HIGH_LIFE = 300, HIGH_COLOR = 0xC6C8CE;
    static final double HIGH_RADIUS = 80, HIGH_LOW = 100, HIGH_HIGH = 122;
    static final float HIGH_SIZE_MIN = 6.0F, HIGH_SIZE_MAX = 11.0F, HIGH_ALPHA = 0.34F;
    // billows spilling up over the palace's edges
    static final int EDGE_PER_TICK = 2, EDGE_LIFE = 140, EDGE_COLOR = 0xDCDEE4;
    static final float EDGE_SIZE_MIN = 1.6F, EDGE_SIZE_MAX = 3.4F, EDGE_ALPHA = 0.4F, EDGE_RISE = 0.012F;
    // wisps drifting through the hall
    static final int HALL_PER_TICK = 1, HALL_LIFE = 160, HALL_COLOR = 0xE4E6EC;
    static final float HALL_SIZE_MIN = 0.9F, HALL_SIZE_MAX = 2.2F, HALL_ALPHA = 0.16F;
    // the veil around each figure (and The Fool's, thicker and darker), with faint glimmers in it
    static final int VEIL_COLOR = 0xD8D8E0, FOOL_VEIL_COLOR = 0x56565F, GLIMMER = 0xE8D8A8, FOOL_GLIMMER = 0xB89A58;
    static final float VEIL_ALPHA = 0.32F, FOOL_VEIL_ALPHA = 0.55F, VEIL_SIZE_MIN = 0.32F, VEIL_SIZE_MAX = 0.62F;
    static final int VEIL_PER_TICK = 1, FOOL_VEIL_PER_TICK = 3, VEIL_LIFE = 34, GLIMMER_EVERY = 5;
    // the journey: mist swirling up around someone rising (crimson-tinged when summoned), parting on arrival
    static final int RISE_COLOR = 0xA6A6AE, SUMMON_COLOR = 0x9E6A70;
    static final float RISE_RADIUS = 2.4F, RISE_SPIN = 0.07F, RISE_ALPHA = 0.24F;
    static final int RISE_PER_TICK = 14;
    // ==================================================================

    private GrayFogMist() {}

    private static float between(RandomSource r, float a, float b) {
        return a + r.nextFloat() * (b - a);
    }

    private static Vec3 wind(Minecraft mc) {
        double a = mc.level.getGameTime() * WIND_TURN;
        return new Vec3(Math.cos(a), 0, Math.sin(a)).scale(WIND);
    }

    /** A soft puff of mist. */
    private static void puff(Vec3 at, Vec3 vel, int color, float alpha, float size, float grow, int life, RandomSource r) {
        Fx.of(Fx.MIST).at(at).vel(vel).color(color).alpha(alpha).size(size, size * grow).life(life)
                .fadeIn(Math.max(4, life / 5)).fadeOutFrom(0.55F).roll(r.nextFloat() * Mth.TWO_PI)
                .spin((r.nextFloat() - 0.5F) * 0.004F).solid().key().spawn();
    }

    /** The space's own mist, around wherever the camera is. */
    public static void ambient(Minecraft mc, float density) {
        RandomSource r = mc.level.random;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 wind = wind(mc);
        for (int i = 0; i < Math.round(SEA_PER_TICK * density); i++) {
            double a = r.nextDouble() * Math.PI * 2, d = SEA_INNER + Math.sqrt(r.nextDouble()) * (SEA_RADIUS - SEA_INNER);
            Vec3 at = new Vec3(cam.x + Math.cos(a) * d, SEA_LOW + r.nextDouble() * (SEA_HIGH - SEA_LOW), cam.z + Math.sin(a) * d);
            puff(at, wind.add(0, (r.nextFloat() - 0.5F) * 0.002F, 0), SEA_COLOR, SEA_ALPHA,
                    between(r, SEA_SIZE_MIN, SEA_SIZE_MAX), 1.3F, SEA_LIFE + r.nextInt(80), r);
        }
        // the banks: anywhere around the palace out to the horizon, but kept clear of the hall
        for (int i = 0; i < Math.round(BANK_PER_TICK * density); i++) {
            double a = r.nextDouble() * Math.PI * 2, d = BANK_INNER + Math.sqrt(r.nextDouble()) * (BANK_RADIUS - BANK_INNER);
            double x = Math.cos(a) * d, z = Math.sin(a) * d;
            if (Math.abs(x) < FogPalace.HALF_W + BANK_CLEAR && Math.abs(z) < FogPalace.HALF_L + BANK_CLEAR) {
                continue;
            }
            Vec3 at = new Vec3(x, BANK_LOW + r.nextDouble() * (BANK_HIGH - BANK_LOW), z);
            puff(at, wind, BANK_COLOR, BANK_ALPHA, between(r, BANK_SIZE_MIN, BANK_SIZE_MAX), 1.3F, BANK_LIFE + r.nextInt(80), r);
        }
        for (int i = 0; i < Math.round(HIGH_PER_TICK * density); i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * HIGH_RADIUS;
            Vec3 at = new Vec3(cam.x + Math.cos(a) * d, HIGH_LOW + r.nextDouble() * (HIGH_HIGH - HIGH_LOW), cam.z + Math.sin(a) * d);
            puff(at, wind.scale(1.4), HIGH_COLOR, HIGH_ALPHA, between(r, HIGH_SIZE_MIN, HIGH_SIZE_MAX), 1.2F, HIGH_LIFE + r.nextInt(80), r);
        }
        // billows over the edges: from a point on the rim, pushed out a little, rising and leaning inward
        double hw = FogPalace.HALF_W + 0.5, hl = FogPalace.HALF_L + 0.5;
        for (int i = 0; i < Math.round(EDGE_PER_TICK * density); i++) {
            double t = r.nextDouble() * (hw * 2 + hl * 2) * 2, x, z;
            if (t < hw * 2) {
                x = -hw + t;
                z = -hl;
            } else if (t < hw * 4) {
                x = -hw + (t - hw * 2);
                z = hl;
            } else if (t < hw * 4 + hl * 2) {
                x = -hw;
                z = -hl + (t - hw * 4);
            } else {
                x = hw;
                z = -hl + (t - hw * 4 - hl * 2);
            }
            Vec3 out = new Vec3(x, 0, z).normalize();
            double push = 0.5 + r.nextDouble() * 2.0;
            Vec3 at = new Vec3(x + out.x * push, FogPalace.FLOOR - 3.0 + r.nextDouble() * 3.5, z + out.z * push);
            puff(at, out.scale(-0.006).add(0, EDGE_RISE * (0.6F + r.nextFloat()), 0).add(wind.scale(0.5)), EDGE_COLOR,
                    EDGE_ALPHA, between(r, EDGE_SIZE_MIN, EDGE_SIZE_MAX), 1.5F, EDGE_LIFE + r.nextInt(40), r);
        }
        for (int i = 0; i < Math.round(HALL_PER_TICK * density); i++) {
            // above head height, so they never drift across the card names on the table
            Vec3 at = new Vec3((r.nextDouble() * 2 - 1) * (FogPalace.HALF_W - 1), FogPalace.FLOOR + 4.5 + r.nextDouble() * 8,
                    (r.nextDouble() * 2 - 1) * (FogPalace.HALF_L - 1));
            puff(at, wind.scale(0.6), HALL_COLOR, HALL_ALPHA, between(r, HALL_SIZE_MIN, HALL_SIZE_MAX), 1.4F, HALL_LIFE + r.nextInt(60), r);
        }
    }

    /** The haze that veils each figure above the fog, so nobody can be told apart but by their card. */
    public static void veils(Minecraft mc, Map<UUID, Integer> titles) {
        RandomSource r = mc.level.random;
        boolean firstPerson = mc.options.getCameraType().isFirstPerson();
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == mc.player && firstPerson || p.isInvisible()) {
                continue;
            }
            Integer arcana = titles.get(p.getUUID());
            boolean fool = arcana != null && arcana == 0;
            int n = fool ? FOOL_VEIL_PER_TICK : VEIL_PER_TICK;
            float height = p.getBbHeight();
            for (int i = 0; i < n; i++) {
                Vec3 at = p.position().add((r.nextDouble() - 0.5) * 0.8, r.nextDouble() * height, (r.nextDouble() - 0.5) * 0.8);
                Vec3 vel = new Vec3((r.nextDouble() - 0.5) * 0.01, 0.004 + r.nextDouble() * 0.01, (r.nextDouble() - 0.5) * 0.01);
                puff(at, vel, fool ? FOOL_VEIL_COLOR : VEIL_COLOR, fool ? FOOL_VEIL_ALPHA : VEIL_ALPHA,
                        between(r, VEIL_SIZE_MIN, VEIL_SIZE_MAX), 1.6F, VEIL_LIFE + r.nextInt(12), r);
            }
            if ((p.tickCount + p.getId()) % GLIMMER_EVERY == 0) {
                Vec3 at = p.position().add((r.nextDouble() - 0.5) * 0.7, r.nextDouble() * height, (r.nextDouble() - 0.5) * 0.7);
                Fx.of(Fx.MOTE).at(at).vel(0, 0.008, 0).color(fool ? FOOL_GLIMMER : GLIMMER).size(0.05F, 0.0F).life(20).spawn();
            }
        }
    }

    /** Mist swirling up around the player as they rise (counterclockwise, closing in, thickening), at last over the eyes. */
    public static void rising(Minecraft mc, float progress, boolean summoned) {
        swirl(mc, progress, summoned ? SUMMON_COLOR : RISE_COLOR, 1.0F);
    }

    /** Above the fog, the mist closes in on someone about to go back down. */
    public static void closing(Minecraft mc, float progress) {
        swirl(mc, progress, RISE_COLOR, -1.0F);
    }

    private static void swirl(Minecraft mc, float p, int color, float turn) {
        RandomSource r = mc.level.random;
        Vec3 feet = mc.player.position();
        int n = 2 + Math.round(RISE_PER_TICK * p);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double radius = RISE_RADIUS * (1.0 - 0.65 * p) + (r.nextDouble() - 0.5) * 0.8;
            Vec3 at = feet.add(Math.cos(a) * radius, r.nextDouble() * 2.2 * (0.35 + p), -Math.sin(a) * radius);
            double spin = (RISE_SPIN + 0.06 * p) * turn;
            Vec3 vel = new Vec3(-Math.sin(a) * spin, 0.02 + 0.03 * p, -Math.cos(a) * spin);
            puff(at, vel, color, RISE_ALPHA + 0.36F * p, between(r, 0.5F, 1.0F) * (1.0F + 1.4F * p), 1.6F, 30 + r.nextInt(16), r);
        }
        if (p > 0.72F) {
            Vec3 eye = mc.player.getEyePosition();
            for (int i = 0; i < 3; i++) {
                Vec3 at = eye.add((r.nextDouble() - 0.5) * 1.4, (r.nextDouble() - 0.5) * 1.0, (r.nextDouble() - 0.5) * 1.4);
                puff(at, Vec3.ZERO, color, 0.55F, between(r, 1.2F, 2.0F), 1.3F, 24, r);
            }
        }
        if (r.nextInt(3) == 0) {
            Vec3 at = feet.add((r.nextDouble() - 0.5) * 3, r.nextDouble() * 2.5, (r.nextDouble() - 0.5) * 3);
            Fx.of(Fx.MOTE).at(at).vel(0, 0.03, 0).color(GLIMMER).size(0.05F, 0.0F).life(24).spawn();
        }
    }

    /** Arriving: the mist around the eyes parts and drifts away. */
    public static void parting(Minecraft mc, float progress) {
        RandomSource r = mc.level.random;
        Vec3 eye = mc.player.getEyePosition();
        int n = Math.round(6 * (1.0F - progress));
        for (int i = 0; i < n; i++) {
            Vec3 dir = new Vec3(r.nextDouble() - 0.5, (r.nextDouble() - 0.5) * 0.4, r.nextDouble() - 0.5).normalize();
            puff(eye.add(dir.scale(0.6)), dir.scale(0.12 * (1.0F - progress)), RISE_COLOR, 0.5F * (1.0F - progress),
                    between(r, 1.4F, 2.2F), 1.8F, 26, r);
        }
    }

    /** Waking in the body: the last of the mist thins away around it. */
    public static void waking(Minecraft mc, float progress) {
        RandomSource r = mc.level.random;
        Vec3 feet = mc.player.position();
        if (r.nextFloat() < 1.0F - progress) {
            Vec3 at = feet.add((r.nextDouble() - 0.5) * 1.6, r.nextDouble() * 1.9, (r.nextDouble() - 0.5) * 1.6);
            puff(at, new Vec3(0, 0.015, 0), RISE_COLOR, 0.3F * (1.0F - progress), between(r, 0.6F, 1.1F), 1.8F, 30, r);
        }
    }
}
