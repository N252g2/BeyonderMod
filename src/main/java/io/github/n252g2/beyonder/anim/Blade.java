package io.github.n252g2.beyonder.anim;

/**
 * Which way a weapon points in the hand during a swing, worked out from the swing itself: the blade
 * is cocked back against the cut while the arm winds up, runs out along the arm through the blow,
 * and whips a little ahead as the arm follows through. A cut across the body lays the blade flat, an
 * overhead chop stands it upright, all from how the arm moves. Thrusts (the arm moving along its own
 * length) and still poses keep the turn the clips give.
 *
 * <p>Directions are in a model part's own terms (y down the arm, -z to the front). The answer is a
 * rotation (quaternion x, y, z, w) to apply at the fist after the game has placed the arm.</p>
 */
public final class Blade {
    /**
     * Where a held weapon points with nothing turned: forward from the fist and a little down the arm.
     * Every weapon model shares this (third-person display rotation [-10, 90, 0], see tools/gen_models.py,
     * then the game's own turn into the hand).
     */
    public static final float[] REST = {0.0F, (float) Math.sin(Math.toRadians(10)), (float) -Math.cos(Math.toRadians(10))};

    private Blade() {}

    /** Which way an arm turned (x, y, z as a model part turns: z of y of x) points from the shoulder. */
    public static float[] armDir(float x, float y, float z) {
        float sx = (float) Math.sin(x), cx = (float) Math.cos(x);
        float sy = (float) Math.sin(y), cy = (float) Math.cos(y);
        float sz = (float) Math.sin(z), cz = (float) Math.cos(z);
        // (0,1,0) turned about x, then y, then z
        float ax = sy * sx, ay = cx, az = cy * sx;
        return new float[] {cz * ax - sz * ay, sz * ax + cz * ay, az};
    }

    /** A direction in the model put into the arm's own terms (the arm's turn undone). */
    public static float[] toArm(float x, float y, float z, float[] v) {
        // undo z, then y, then x
        float sz = (float) Math.sin(z), cz = (float) Math.cos(z);
        float vx = cz * v[0] + sz * v[1], vy = -sz * v[0] + cz * v[1], vz = v[2];
        float sy = (float) Math.sin(y), cy = (float) Math.cos(y);
        float wx = cy * vx - sy * vz, wz = sy * vx + cy * vz;
        float sx = (float) Math.sin(x), cx = (float) Math.cos(x);
        return new float[] {wx, cx * vy + sx * wz, -sx * vy + cx * wz};
    }

    /** The blade's way with a turn about the fist's x axis only (as the clips key it). */
    public static float[] keyed(float turn) {
        float s = (float) Math.sin(turn), c = (float) Math.cos(turn);
        return new float[] {REST[0], c * REST[1] - s * REST[2], s * REST[1] + c * REST[2]};
    }

    /**
     * The blade's way in the arm's terms for a moment of a swing.
     *
     * @param arm    the striking arm's turn now (x, y, z, its torso twist already in y)
     * @param strike which way the hand travels through the blow, in the model (from the blow's start to its end)
     * @param u      how far through the clip (0-1, the blow at 0.5)
     * @param turn   the turn the clip keys for now
     */
    public static float[] aim(float[] arm, float[] strike, float u, float turn) {
        float[] keyed = keyed(turn);
        float[] t = toArm(arm[0], arm[1], arm[2], strike);
        t[1] = 0.0F; // only the part of the cut that crosses the arm says which way the blade lies
        float across = (float) Math.sqrt(t[0] * t[0] + t[2] * t[2]);
        if (across < 0.15F) {
            return keyed; // a thrust, or barely moving: the clip knows best
        }
        t[0] /= across;
        t[2] /= across;
        // cocked back for the wind-up, out along the arm at the blow, a little ahead after it
        float lag = u < 0.5F ? 0.85F : u < 0.7F ? lerp((u - 0.5F) / 0.2F, 0.85F, 0.1F) : lerp((u - 0.7F) / 0.3F, 0.1F, -0.3F);
        float c = (float) Math.cos(lag), s = (float) Math.sin(lag);
        float[] swing = normalize(new float[] {-s * t[0], c, -s * t[2]});
        // eased in from the stance and back out to it, and more so the more the cut crosses the arm
        float w = BodyAnimator.smooth(u / 0.2F) * (1.0F - BodyAnimator.smooth((u - 0.85F) / 0.15F)) * Math.min(1.0F, (across - 0.15F) / 0.3F);
        return normalize(new float[] {keyed[0] + (swing[0] - keyed[0]) * w, keyed[1] + (swing[1] - keyed[1]) * w,
                keyed[2] + (swing[2] - keyed[2]) * w});
    }

    /** The shortest turn (quaternion x, y, z, w) that takes direction a to direction b. */
    public static float[] turnBetween(float[] a, float[] b) {
        float dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
        if (dot > 0.99999F) {
            return new float[] {0, 0, 0, 1};
        }
        float cx = a[1] * b[2] - a[2] * b[1], cy = a[2] * b[0] - a[0] * b[2], cz = a[0] * b[1] - a[1] * b[0];
        if (dot < -0.9999F) {
            return new float[] {1, 0, 0, 0}; // half a turn about x (a and b lie in the arm's y-z plane here)
        }
        float w = 1.0F + dot;
        float n = (float) Math.sqrt(cx * cx + cy * cy + cz * cz + w * w);
        return new float[] {cx / n, cy / n, cz / n, w / n};
    }

    private static float[] normalize(float[] v) {
        float n = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return n < 1.0E-6F ? new float[] {0, 1, 0} : new float[] {v[0] / n, v[1] / n, v[2] / n};
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * Math.max(0.0F, Math.min(1.0F, t));
    }
}
