package io.github.n252g2.beyonder.client;

import net.minecraft.util.Mth;

/**
 * The cloth of one character's skirt: a ring of {@link #PANELS} panels hanging from the waist, each
 * hinged twice (at the waist, and again partway down) so the hem can lag behind and whip. Every hinge
 * is a damped spring. What moves the cloth:
 * <ul>
 *   <li>walking: the air presses the panels in front in and lets the ones behind billow out;</li>
 *   <li>turning on the spot: the cloth flares out all round;</li>
 *   <li>falling: it lifts; landing: it settles;</li>
 *   <li>the legs: a leg swung forward or back pushes the panels in its way out of it, so legs never
 *   poke through (sitting, the cloth drapes over the knees the same way).</li>
 * </ul>
 * Plain Java, stepped in game ticks (fractions of one too), so it can run for any frame rate. All the
 * numbers are here.
 */
public final class SkirtCloth {
    public static final int PANELS = 14;
    /** The waist the panels hang from (half width, half depth) and the two lengths, in model pixels. */
    public static final float WAIST_X = 4.4F, WAIST_Z = 2.6F, UPPER = 5.0F, LOWER = 6.0F;
    /** The hinges: stiffness and damping per tick (the hem a little quicker), and their limits. */
    static final float K_UP = 0.35F, C_UP = 0.5F, K_LOW = 0.6F, C_LOW = 0.55F;
    static final float MIN_UP = -0.05F, MAX_UP = 1.45F, MIN_LOW = -0.6F, MAX_LOW = 0.9F;
    /** How hard the air (per block a tick), a fall (per block a tick), and a turn (per degree a tick) move the cloth. */
    static final float WIND = 2.6F, FALL = 1.1F, TURN = 0.016F;
    /** A leg's length and how far clear of it the cloth keeps (pixels). */
    static final float LEG = 12.0F, CLEAR = 0.7F;
    /** The longest step taken at once (ticks), for a steady spring. */
    static final float STEP = 0.25F;

    /** Outward angle of each panel at the waist and the hem's bend beyond it (radians), and their speeds. */
    public final float[] up = new float[PANELS], low = new float[PANELS];
    final float[] upV = new float[PANELS], lowV = new float[PANELS];
    /** How far the cloth flares when nothing moves it (an A-line skirt a little, a full dress more). */
    public float rest;
    double lastX, lastY, lastZ;
    float lastYaw;
    float lastTime = Float.NaN;

    public SkirtCloth(float rest) {
        this.rest = rest;
        for (int i = 0; i < PANELS; i++) {
            up[i] = rest;
        }
    }

    /** Where panel i hangs round the waist: its angle from the front, towards the right (radians). */
    public static float angle(int i) {
        return i * Mth.TWO_PI / PANELS;
    }

    /** How far out from the middle panel i's top is (pixels, along its own outward direction). */
    static float radius(int i) {
        float a = angle(i);
        float sx = WAIST_X * Mth.sin(a), sz = WAIST_Z * Mth.cos(a);
        return Mth.sqrt(sx * sx + sz * sz);
    }

    /**
     * Moves the cloth on to this moment.
     *
     * @param time      the entity's age in ticks, with the partial tick
     * @param x y z     where the entity is now (blocks)
     * @param bodyYaw   the way the body faces (degrees)
     * @param rightLeg  the right leg's swing (model x rotation; negative is forward)
     * @param leftLeg   the left leg's swing
     */
    public void update(float time, double x, double y, double z, float bodyYaw, float rightLeg, float leftLeg) {
        if (Float.isNaN(lastTime) || time < lastTime || time - lastTime > 20.0F
                || (x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ) > 16.0) {
            reset(time, x, y, z, bodyYaw); // first sight, or a teleport: start hanging still
            return;
        }
        float dt = time - lastTime;
        if (dt <= 0.0F) {
            return;
        }
        // how the body moved since the last frame, in its own frame (forward, right), and its turn
        double vx = (x - lastX) / dt, vy = (y - lastY) / dt, vz = (z - lastZ) / dt;
        float yawR = bodyYaw * Mth.DEG_TO_RAD;
        float fx = -Mth.sin(yawR), fz = Mth.cos(yawR);           // forward in the world
        float rx = -fz, rz = fx;                                  // the body's right
        float forward = (float) (vx * fx + vz * fz), right = (float) (vx * rx + vz * rz);
        float turn = Mth.wrapDegrees(bodyYaw - lastYaw) / dt;
        float lift = (float) Math.max(0.0, -vy) * FALL - (float) Math.max(0.0, vy) * 0.4F;
        float flare = Math.min(0.5F, Math.abs(turn) * TURN);

        float left = dt;
        while (left > 0.0F) {
            float h = Math.min(STEP, left);
            left -= h;
            for (int i = 0; i < PANELS; i++) {
                float a = angle(i), nf = Mth.cos(a), nr = Mth.sin(a);
                float wind = -(forward * nf + right * nr) * WIND;
                float target = Mth.clamp(rest + wind + lift + flare, MIN_UP, MAX_UP);
                float acc = K_UP * (target - up[i]) - C_UP * upV[i];
                upV[i] += acc * h;
                up[i] += upV[i] * h;
                // the hem lags the waist (it's pushed the other way by the waist's swing) and feels the air more
                float lowTarget = Mth.clamp(wind * 0.6F + lift * 0.5F, MIN_LOW, MAX_LOW);
                float lowAcc = K_LOW * (lowTarget - low[i]) - C_LOW * lowV[i] - 0.5F * acc;
                lowV[i] += lowAcc * h;
                low[i] += lowV[i] * h;
                // the legs push the cloth in their way out of it
                float need = Math.max(legNeed(i, rightLeg, true), legNeed(i, leftLeg, false));
                if (up[i] < need) {
                    up[i] = need;
                    upV[i] = Math.max(upV[i], 0.0F);
                }
                if (up[i] < MIN_UP) {
                    up[i] = MIN_UP;
                    upV[i] = Math.max(0.0F, upV[i]);
                } else if (up[i] > MAX_UP) {
                    up[i] = MAX_UP;
                    upV[i] = Math.min(0.0F, upV[i]);
                }
                low[i] = Mth.clamp(low[i], MIN_LOW, MAX_LOW);
                if (up[i] + low[i] < need) {
                    low[i] = need - up[i]; // the hem can't fold back into a leg either
                }
            }
        }
        lastTime = time;
        lastX = x;
        lastY = y;
        lastZ = z;
        lastYaw = bodyYaw;
    }

    /**
     * The least outward angle panel i needs to clear one leg: how far that leg's foot reaches past the
     * waist on the panel's side, over the panel's length. Panels square in front of (or behind) the leg
     * feel it fully, those off to its side less.
     */
    static float legNeed(int i, float legX, boolean rightLeg) {
        if (Math.abs(legX) < 0.02F) {
            return MIN_UP;
        }
        float a = angle(i), nf = Mth.cos(a), nr = Mth.sin(a);
        float along = legX < 0.0F ? nf : -nf;                    // forward swing meets the front panels
        float side = rightLeg ? nr : -nr;                         // and those on the leg's own side most
        float w = Math.max(0.0F, along) * Mth.clamp(0.55F + 0.6F * side, 0.0F, 1.0F);
        if (w <= 0.0F) {
            return MIN_UP;
        }
        float reach = LEG * Mth.sin(Math.min(Mth.HALF_PI, Math.abs(legX))) * w;
        float out = reach - radius(i) * 0.6F + CLEAR;
        if (out <= 0.0F) {
            return MIN_UP;
        }
        return (float) Math.asin(Math.min(1.0F, out / (UPPER + LOWER)));
    }

    void reset(float time, double x, double y, double z, float bodyYaw) {
        for (int i = 0; i < PANELS; i++) {
            up[i] = rest;
            low[i] = 0.0F;
            upV[i] = 0.0F;
            lowV[i] = 0.0F;
        }
        lastTime = time;
        lastX = x;
        lastY = y;
        lastZ = z;
        lastYaw = bodyYaw;
    }
}
