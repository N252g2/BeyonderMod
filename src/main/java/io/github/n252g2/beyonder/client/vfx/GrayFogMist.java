package io.github.n252g2.beyonder.client.vfx;

import io.github.n252g2.beyonder.fog.FogPalace;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The gray fog itself, made of particles ({@link FogParticle}): a sea of teal mist below the palace,
 * dark in its depths and lit cyan on its crests; banks of fog rising all around to the horizon, glowing
 * from within here and there; low mist rolling across the palace floor; a dark veil drifting overhead across the stars; billows spilling up over
 * the palace's edges; faint wisps in the hall; red embers drifting everywhere, a few near and large; the
 * haze that veils each figure (The Fool's dark and dense); and the mist that swirls up around someone
 * rising, parts on arrival, closes on leaving and thins as they wake. Every number that shapes the look
 * is in THE LOOK below.
 */
public final class GrayFogMist {
    // ================================================================== THE LOOK
    // the wind that carries everything (blocks a tick, and how fast its heading wanders)
    static final float WIND = 0.012F, WIND_TURN = 0.0004F;
    // the sea below the palace: its depths, its body and its lit crests
    static final double SEA_INNER = 6, SEA_RADIUS = 110, SEA_DEEP = 50, SEA_MID = 66, SEA_TOP = 77;
    static final int SEA_DEEP_PER_TICK = 6, SEA_DEEP_COLOR = 0x123842, SEA_PER_TICK = 8, SEA_COLOR = 0x2A7080;
    static final int CREST_PER_TICK = 3, CREST_COLOR = 0x5DB2C2, SEA_LIFE = 300;
    static final float SEA_DEEP_ALPHA = 0.55F, SEA_ALPHA = 0.42F, CREST_ALPHA = 0.3F;
    static final float SEA_SIZE_MIN = 4.5F, SEA_SIZE_MAX = 11.0F;
    // banks of fog rising all around the palace (never over the hall), darker low and lit high
    static final int BANK_PER_TICK = 16, BANK_LOW_COLOR = 0x1A4A58, BANK_HIGH_COLOR = 0x4FA3B4, BANK_LIFE = 320;
    static final double BANK_INNER = 17, BANK_RADIUS = 95, BANK_LOW = 64, BANK_HIGH = 98, BANK_CLEAR = 3;
    static final float BANK_SIZE_MIN = 5.0F, BANK_SIZE_MAX = 12.0F, BANK_ALPHA = 0.55F;
    // low mist rolling across the palace floor, under the tabletop (clear of the card names)
    static final int FLOOR_PER_TICK = 3, FLOOR_COLOR = 0x5AAFBF, FLOOR_LIFE = 180;
    static final float FLOOR_SIZE_MIN = 1.4F, FLOOR_SIZE_MAX = 3.0F, FLOOR_ALPHA = 0.2F;
    // light caught inside the fog: big faint glowing patches
    static final int GLOW_PER_TICK = 2, GLOW_COLOR = 0x2E95A8, GLOW_LIFE = 260;
    static final float GLOW_ALPHA = 0.12F, GLOW_SIZE_MIN = 6.0F, GLOW_SIZE_MAX = 13.0F;
    // a dark veil drifting overhead, across the stars
    static final int HIGH_PER_TICK = 2, HIGH_COLOR = 0x10303A, HIGH_LIFE = 320;
    static final double HIGH_RADIUS = 90, HIGH_LOW = 104, HIGH_HIGH = 126;
    static final float HIGH_SIZE_MIN = 7.0F, HIGH_SIZE_MAX = 13.0F, HIGH_ALPHA = 0.32F;
    // billows spilling up over the palace's edges
    static final int EDGE_PER_TICK = 6, EDGE_COLOR = 0x4FA4B5, EDGE_LIFE = 160;
    static final float EDGE_SIZE_MIN = 1.8F, EDGE_SIZE_MAX = 3.8F, EDGE_ALPHA = 0.42F, EDGE_RISE = 0.012F;
    // wisps drifting through the hall, above head height (clear of the card names)
    static final int HALL_PER_TICK = 1, HALL_COLOR = 0x74C4D0, HALL_LIFE = 170;
    static final float HALL_SIZE_MIN = 1.0F, HALL_SIZE_MAX = 2.4F, HALL_ALPHA = 0.14F;
    // red embers drifting in the air: mostly specks, some brighter, a few near and large and soft
    static final int EMBER_COLOR = 0xFF2A2A, EMBER_HOT = 0xFF6A3A, EMBER_LIFE = 320;
    static final float EMBERS_PER_TICK = 2.2F, EMBER_ALPHA = 0.95F, EMBER_PULSE = 0.45F;
    static final double EMBER_RADIUS = 48, EMBER_LOW = 74, EMBER_HIGH = 104;
    // the veil around each figure (The Fool's dark and dense), with glimmers in it
    static final int VEIL_COLOR = 0x7FD2DE, FOOL_VEIL_COLOR = 0x0C232B, GLIMMER = 0xC8F6FF, FOOL_GLIMMER = 0xFF3A3A;
    static final float VEIL_ALPHA = 0.3F, FOOL_VEIL_ALPHA = 0.62F, VEIL_SIZE_MIN = 0.32F, VEIL_SIZE_MAX = 0.62F;
    static final int VEIL_PER_TICK = 1, FOOL_VEIL_PER_TICK = 3, VEIL_LIFE = 34, GLIMMER_EVERY = 5;
    // the journey: mist swirling up around someone rising (crimson when summoned), parting on arrival
    static final int RISE_COLOR = 0x3F8E9D, SUMMON_COLOR = 0x8A2A36;
    static final float RISE_RADIUS = 2.4F, RISE_SPIN = 0.07F, RISE_ALPHA = 0.3F;
    static final int RISE_PER_TICK = 14;
    // ==================================================================

    private GrayFogMist() {}

    private static float between(RandomSource r, float a, float b) {
        return a + r.nextFloat() * (b - a);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    private static Vec3 wind(Minecraft mc) {
        double a = mc.level.getGameTime() * WIND_TURN;
        return new Vec3(Math.cos(a), 0, Math.sin(a)).scale(WIND);
    }

    /** A soft puff of mist. */
    private static void puff(Minecraft mc, Vec3 at, Vec3 vel, int color, float alpha, float size, float grow, int life) {
        if (Fx.MIST != null) {
            mc.particleEngine.add(new FogParticle(mc.level, Fx.MIST, at, vel, color, alpha, size, grow, life, false, 0.0F, mc.level.random));
        }
    }

    /** A glowing patch of light, or an ember: light added to the scene. */
    private static void light(Minecraft mc, Vec3 at, Vec3 vel, int color, float alpha, float size, int life, float pulse, boolean ember) {
        var sprites = ember ? Fx.EMBER : Fx.MIST;
        if (sprites != null) {
            mc.particleEngine.add(new FogParticle(mc.level, sprites, at, vel, color, alpha, size, ember ? 1.0F : 1.2F, life, true, pulse,
                    mc.level.random));
        }
    }

    private static int count(float perTick, float density, RandomSource r) {
        float n = perTick * density;
        int whole = (int) n;
        return whole + (r.nextFloat() < n - whole ? 1 : 0);
    }

    private static boolean overHall(double x, double z, double margin) {
        return Math.abs(x) < FogPalace.HALF_W + margin && Math.abs(z) < FogPalace.HALF_L + margin;
    }

    /** The space's own mist and embers, around wherever the camera is. */
    public static void ambient(Minecraft mc, float density) {
        RandomSource r = mc.level.random;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 wind = wind(mc);
        // the sea: deep, body, crests
        for (int layer = 0; layer < 3; layer++) {
            int n = count(layer == 0 ? SEA_DEEP_PER_TICK : layer == 1 ? SEA_PER_TICK : CREST_PER_TICK, density, r);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = SEA_INNER + Math.sqrt(r.nextDouble()) * (SEA_RADIUS - SEA_INNER);
                double lo = layer == 0 ? SEA_DEEP : layer == 1 ? SEA_MID - 6 : SEA_TOP - 4, hi = layer == 0 ? SEA_MID : SEA_TOP;
                Vec3 at = new Vec3(cam.x + Math.cos(a) * d, lo + r.nextDouble() * (hi - lo), cam.z + Math.sin(a) * d);
                int color = layer == 0 ? SEA_DEEP_COLOR : layer == 1 ? SEA_COLOR : CREST_COLOR;
                float alpha = layer == 0 ? SEA_DEEP_ALPHA : layer == 1 ? SEA_ALPHA : CREST_ALPHA;
                puff(mc, at, wind.add(0, (r.nextFloat() - 0.5F) * 0.002F, 0), color, alpha,
                        between(r, SEA_SIZE_MIN, SEA_SIZE_MAX) * (layer == 2 ? 0.7F : 1.0F), 1.3F, SEA_LIFE + r.nextInt(80));
            }
        }
        // the banks around the palace, lit from above
        for (int i = 0, n = count(BANK_PER_TICK, density, r); i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = BANK_INNER + Math.sqrt(r.nextDouble()) * (BANK_RADIUS - BANK_INNER);
            double x = Math.cos(a) * d, z = Math.sin(a) * d;
            if (overHall(x, z, BANK_CLEAR)) {
                continue;
            }
            double h = r.nextDouble();
            Vec3 at = new Vec3(x, BANK_LOW + h * (BANK_HIGH - BANK_LOW), z);
            puff(mc, at, wind, mix(BANK_LOW_COLOR, BANK_HIGH_COLOR, (float) h), BANK_ALPHA, between(r, BANK_SIZE_MIN, BANK_SIZE_MAX), 1.3F,
                    BANK_LIFE + r.nextInt(80));
        }
        for (int i = 0, n = count(GLOW_PER_TICK, density, r); i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = BANK_INNER + r.nextDouble() * (BANK_RADIUS - BANK_INNER);
            Vec3 at = new Vec3(Math.cos(a) * d, BANK_LOW + r.nextDouble() * (BANK_HIGH - BANK_LOW - 10), Math.sin(a) * d);
            light(mc, at, wind, GLOW_COLOR, GLOW_ALPHA, between(r, GLOW_SIZE_MIN, GLOW_SIZE_MAX), GLOW_LIFE, 0.0F, false);
        }
        for (int i = 0, n = count(HIGH_PER_TICK, density, r); i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * HIGH_RADIUS;
            Vec3 at = new Vec3(cam.x + Math.cos(a) * d, HIGH_LOW + r.nextDouble() * (HIGH_HIGH - HIGH_LOW), cam.z + Math.sin(a) * d);
            puff(mc, at, wind.scale(1.4), HIGH_COLOR, HIGH_ALPHA, between(r, HIGH_SIZE_MIN, HIGH_SIZE_MAX), 1.2F, HIGH_LIFE + r.nextInt(80));
        }
        // billows over the edges: from a point on the rim, pushed out a little, rising and leaning inward
        double hw = FogPalace.HALF_W + 0.5, hl = FogPalace.HALF_L + 0.5;
        for (int i = 0, n = count(EDGE_PER_TICK, density, r); i < n; i++) {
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
            puff(mc, at, out.scale(-0.006).add(0, EDGE_RISE * (0.6F + r.nextFloat()), 0).add(wind.scale(0.5)), EDGE_COLOR, EDGE_ALPHA,
                    between(r, EDGE_SIZE_MIN, EDGE_SIZE_MAX), 1.5F, EDGE_LIFE + r.nextInt(40));
        }
        for (int i = 0, n = count(FLOOR_PER_TICK, density, r); i < n; i++) {
            Vec3 at = new Vec3((r.nextDouble() * 2 - 1) * (FogPalace.HALF_W - 0.5), FogPalace.FLOOR + 1.05 + r.nextDouble() * 0.45,
                    (r.nextDouble() * 2 - 1) * (FogPalace.HALF_L - 0.5));
            puff(mc, at, wind.scale(0.8).add(0, -0.0005, 0), FLOOR_COLOR, FLOOR_ALPHA, between(r, FLOOR_SIZE_MIN, FLOOR_SIZE_MAX), 1.5F,
                    FLOOR_LIFE + r.nextInt(60));
        }
        for (int i = 0, n = count(HALL_PER_TICK, density, r); i < n; i++) {
            Vec3 at = new Vec3((r.nextDouble() * 2 - 1) * (FogPalace.HALF_W - 1), FogPalace.FLOOR + 4.5 + r.nextDouble() * 8,
                    (r.nextDouble() * 2 - 1) * (FogPalace.HALF_L - 1));
            puff(mc, at, wind.scale(0.6), HALL_COLOR, HALL_ALPHA, between(r, HALL_SIZE_MIN, HALL_SIZE_MAX), 1.4F, HALL_LIFE + r.nextInt(60));
        }
        // embers: specks drifting all round; now and then a brighter one, and rarely a big soft one close by
        for (int i = 0, n = count(EMBERS_PER_TICK, Math.max(0.5F, density), r); i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 3 + Math.pow(r.nextDouble(), 1.4) * EMBER_RADIUS;
            Vec3 at = new Vec3(cam.x + Math.cos(a) * d, EMBER_LOW + r.nextDouble() * (EMBER_HIGH - EMBER_LOW), cam.z + Math.sin(a) * d);
            float roll = r.nextFloat();
            float size = roll < 0.65F ? between(r, 0.1F, 0.22F) : roll < 0.9F ? between(r, 0.3F, 0.55F) : between(r, 0.8F, 1.6F);
            if (roll >= 0.65F && Math.abs(at.x) < FogPalace.HALF_W + 2 && Math.abs(at.z) < FogPalace.HALF_L + 2 && at.y < FogPalace.FLOOR + 5) {
                at = new Vec3(at.x, FogPalace.FLOOR + 5 + r.nextDouble() * 8, at.z); // big ones float clear of the table and its names
            }
            Vec3 drift = new Vec3((r.nextDouble() - 0.5) * 0.01, 0.003 + r.nextDouble() * 0.004, (r.nextDouble() - 0.5) * 0.01).add(wind.scale(0.4));
            light(mc, at, drift, r.nextInt(6) == 0 ? EMBER_HOT : EMBER_COLOR, roll < 0.9F ? EMBER_ALPHA : EMBER_ALPHA * 0.55F, size,
                    EMBER_LIFE + r.nextInt(160), EMBER_PULSE, true);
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
            float height = p.getBbHeight();
            for (int i = 0; i < (fool ? FOOL_VEIL_PER_TICK : VEIL_PER_TICK); i++) {
                Vec3 at = p.position().add((r.nextDouble() - 0.5) * 0.8, r.nextDouble() * height, (r.nextDouble() - 0.5) * 0.8);
                Vec3 vel = new Vec3((r.nextDouble() - 0.5) * 0.01, 0.004 + r.nextDouble() * 0.01, (r.nextDouble() - 0.5) * 0.01);
                puff(mc, at, vel, fool ? FOOL_VEIL_COLOR : VEIL_COLOR, fool ? FOOL_VEIL_ALPHA : VEIL_ALPHA,
                        between(r, VEIL_SIZE_MIN, VEIL_SIZE_MAX), 1.6F, VEIL_LIFE + r.nextInt(12));
            }
            if ((p.tickCount + p.getId()) % GLIMMER_EVERY == 0) {
                Vec3 at = p.position().add((r.nextDouble() - 0.5) * 0.7, r.nextDouble() * height, (r.nextDouble() - 0.5) * 0.7);
                light(mc, at, new Vec3(0, 0.008, 0), fool ? FOOL_GLIMMER : GLIMMER, 0.8F, 0.05F, 24, 0.3F, true);
            }
        }
    }

    /** Mist swirling up around the player as they rise (counterclockwise, closing in, thickening), at last over the eyes. */
    public static void rising(Minecraft mc, float progress, boolean summoned) {
        swirl(mc, progress, summoned ? SUMMON_COLOR : RISE_COLOR, 1.0F, summoned);
    }

    /** Above the fog, the mist closes in on someone about to go back down. */
    public static void closing(Minecraft mc, float progress) {
        swirl(mc, progress, RISE_COLOR, -1.0F, false);
    }

    private static void swirl(Minecraft mc, float p, int color, float turn, boolean summoned) {
        RandomSource r = mc.level.random;
        Vec3 feet = mc.player.position();
        int n = 2 + Math.round(RISE_PER_TICK * p);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double radius = RISE_RADIUS * (1.0 - 0.65 * p) + (r.nextDouble() - 0.5) * 0.8;
            Vec3 at = feet.add(Math.cos(a) * radius, r.nextDouble() * 2.2 * (0.35 + p), -Math.sin(a) * radius);
            double spin = (RISE_SPIN + 0.06 * p) * turn;
            Vec3 vel = new Vec3(-Math.sin(a) * spin, 0.02 + 0.03 * p, -Math.cos(a) * spin);
            puff(mc, at, vel, color, RISE_ALPHA + 0.36F * p, between(r, 0.5F, 1.0F) * (1.0F + 1.4F * p), 1.6F, 30 + r.nextInt(16));
        }
        if (p > 0.72F) {
            Vec3 eye = mc.player.getEyePosition();
            for (int i = 0; i < 3; i++) {
                Vec3 at = eye.add((r.nextDouble() - 0.5) * 1.4, (r.nextDouble() - 0.5) * 1.0, (r.nextDouble() - 0.5) * 1.4);
                puff(mc, at, Vec3.ZERO, color, 0.55F, between(r, 1.2F, 2.0F), 1.3F, 24);
            }
        }
        if (r.nextInt(2) == 0) {
            Vec3 at = feet.add((r.nextDouble() - 0.5) * 3, r.nextDouble() * 2.5, (r.nextDouble() - 0.5) * 3);
            light(mc, at, new Vec3(0, 0.03, 0), summoned || r.nextInt(3) == 0 ? EMBER_COLOR : GLIMMER, 0.8F, 0.06F, 26, 0.3F, true);
        }
    }

    /** Arriving: the mist around the eyes parts and drifts away. */
    public static void parting(Minecraft mc, float progress) {
        RandomSource r = mc.level.random;
        Vec3 eye = mc.player.getEyePosition();
        int n = Math.round(6 * (1.0F - progress));
        for (int i = 0; i < n; i++) {
            Vec3 dir = new Vec3(r.nextDouble() - 0.5, (r.nextDouble() - 0.5) * 0.4, r.nextDouble() - 0.5).normalize();
            puff(mc, eye.add(dir.scale(0.6)), dir.scale(0.12 * (1.0F - progress)), RISE_COLOR, 0.5F * (1.0F - progress),
                    between(r, 1.4F, 2.2F), 1.8F, 26);
        }
    }

    /** Waking in the body: the last of the mist thins away around it. */
    public static void waking(Minecraft mc, float progress) {
        RandomSource r = mc.level.random;
        Vec3 feet = mc.player.position();
        if (r.nextFloat() < 1.0F - progress) {
            Vec3 at = feet.add((r.nextDouble() - 0.5) * 1.6, r.nextDouble() * 1.9, (r.nextDouble() - 0.5) * 1.6);
            puff(mc, at, new Vec3(0, 0.015, 0), RISE_COLOR, 0.3F * (1.0F - progress), between(r, 0.6F, 1.1F), 1.8F, 30);
        }
    }
}
