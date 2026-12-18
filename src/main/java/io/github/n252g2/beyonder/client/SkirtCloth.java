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
    /** A leg's length, how far clear of it the cloth keeps, and half the hem panel's width (pixels). */
    static final float LEG = 12.0F, CLEAR = 0.6F, HEM_HALF = 1.9F;
    /** The longest step taken at once (ticks), for a steady spring. */
    static final float STEP = 0.25F;
    /** How strongly neighbouring panels pull each other along, and how much of a leg's push reaches the next panel. */
    static final float K_SIDE = 0.18F, SPREAD = 0.7F;

    /** Outward angle of each panel at the waist and the hem's bend beyond it (radians), and their speeds. */
    public final float[] up = new float[PANELS], low = new float[PANELS];
    final float[] upV = new float[PANELS], lowV = new float[PANELS];
    private final float[] raw = new float[PANELS], needs = new float[PANELS], before = new float[PANELS];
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

        // how far out the legs push each panel, spread to its neighbours as woven cloth would be
        for (int i = 0; i < PANELS; i++) {
            raw[i] = Math.max(legNeed(i, rightLeg, true), legNeed(i, leftLeg, false));
        }
        for (int i = 0; i < PANELS; i++) {
            float n1 = Math.max(raw[(i + 1) % PANELS], raw[(i + PANELS - 1) % PANELS]);
            float n2 = Math.max(raw[(i + 2) % PANELS], raw[(i + PANELS - 2) % PANELS]);
            needs[i] = Math.max(raw[i], Math.max(n1 * SPREAD, n2 * SPREAD * SPREAD));
        }
        float left = dt;
        while (left > 0.0F) {
            float h = Math.min(STEP, left);
            left -= h;
            System.arraycopy(up, 0, before, 0, PANELS);
            for (int i = 0; i < PANELS; i++) {
                float a = angle(i), nf = Mth.cos(a), nr = Mth.sin(a);
                float wind = -(forward * nf + right * nr) * WIND;
                float target = Mth.clamp(rest + wind + lift + flare, MIN_UP, MAX_UP);
                float side = before[(i + 1) % PANELS] + before[(i + PANELS - 1) % PANELS] - 2.0F * before[i];
                float acc = K_UP * (target - up[i]) - C_UP * upV[i] + K_SIDE * side; // neighbours pull each other along
                upV[i] += acc * h;
                up[i] += upV[i] * h;
                // the hem lags the waist (it's pushed the other way by the waist's swing) and feels the air more
                float lowTarget = Mth.clamp(wind * 0.6F + lift * 0.5F, MIN_LOW, MAX_LOW);
                float lowAcc = K_LOW * (lowTarget - low[i]) - C_LOW * lowV[i] - 0.5F * acc;
                lowV[i] += lowAcc * h;
                low[i] += lowV[i] * h;
                // the legs push the cloth in their way out of it
                float need = needs[i];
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
     * The least outward angle panel i needs to clear one leg, worked out from where the leg really is.
     * The leg is a bar {@link #LEG} pixels long and four thick, hung from the hip at {@code legSide}
     * (model x: the right leg at -1.9, the left at +1.9) and swung by {@code legX}. Take the point of the
     * leg level with the hem; if it lies behind this panel (within the panel's width, sideways), the hem
     * has to swing out past the leg's far face, plus {@link #CLEAR}.
     */
    static float legNeed(int i, float legX, boolean rightLeg) {
        float a = angle(i);
        float nx = -Mth.sin(a), nz = -Mth.cos(a);                 // the panel's outward direction (model x, z)
        float tx = Mth.cos(a), tz = -Mth.sin(a);                  // and along the waist
        float px = WAIST_X * nx, pz = WAIST_Z * nz;              // the top of the panel
        float length = UPPER + LOWER;
        float down = Math.min(LEG, length / Math.max(0.3F, Mth.cos(legX)));
        float lx = rightLeg ? -1.9F : 1.9F, lz = down * Mth.sin(legX); // the leg, level with the hem
        float halfLeg = 2.0F;
        float across = Math.abs((lx - px) * tx + (lz - pz) * tz);
        if (across > HEM_HALF + halfLeg * (Math.abs(tx) + Math.abs(tz))) {
            return MIN_UP; // the leg passes beside this panel, not behind it
        }
        float far = lx * nx + lz * nz + halfLeg * (Math.abs(nx) + Math.abs(nz)); // the leg's face furthest out
        float out = far + CLEAR - (px * nx + pz * nz);
        if (out <= 0.0F) {
            return MIN_UP;
        }
        return (float) Math.asin(Math.min(1.0F, out / length));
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
