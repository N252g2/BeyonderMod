package io.github.n252g2.beyonder.anim;

/**
 * Places the six parts of a player model for a {@link Pose}: the torso bends at the hips (taking
 * the head and shoulders with it), twists at the waist (taking the arms round), and the crouch eases
 * in rather than snapping. The game copies the result into its model parts; tools/anim draws it.
 */
public final class Rig {
    public static final int HEAD = 0, BODY = 1, RIGHT_ARM = 2, LEFT_ARM = 3, RIGHT_LEG = 4, LEFT_LEG = 5;

    private Rig() {}

    /**
     * Every part's place and turn: {@code out[part] = {x, y, z, xRot, yRot, zRot}} (pixels, radians).
     *
     * @param crouch    how far into a crouch (0-1)
     * @param lookYaw   the head's turn from looking (radians)
     * @param lookPitch the head's tilt from looking (radians)
     */
    public static void solve(Pose p, float crouch, float lookYaw, float lookPitch, float[][] out) {
        solve(p, crouch, lookYaw, lookPitch, 0.0F, 0.0F, out);
    }

    /** As above, with a further lean and twist of the torso on top of the pose's own (a weapon stance's footing, a swing). */
    public static void solve(Pose p, float crouch, float lookYaw, float lookPitch, float extraLean, float extraTwist, float[][] out) {
        float lean = p.body[0] + extraLean, twist = p.body[1] + extraTwist;
        // the hips: where the standing torso ends, or where the game's own crouch puts them
        float hipY = 12.0F + 1.73F * crouch, hipZ = 5.75F * crouch;
        float neckY = hipY - 12.0F * cos(lean), neckZ = hipZ - 12.0F * sin(lean);
        set(out[BODY], 0, neckY, neckZ, lean, twist, p.body[2]);
        set(out[HEAD], 0, neckY + 1.0F * crouch, neckZ, lookPitch + p.head[0], lookYaw + p.head[1], p.head[2]);
        float[] s = new float[3];
        shoulder(0, neckY, neckZ, lean, twist, true, s);
        set(out[RIGHT_ARM], s[0], s[1], s[2], p.rightArm[0], p.rightArm[1] + twist, p.rightArm[2]);
        shoulder(0, neckY, neckZ, lean, twist, false, s);
        set(out[LEFT_ARM], s[0], s[1], s[2], p.leftArm[0], p.leftArm[1] + twist, p.leftArm[2]);
        float legY = 12.0F + 0.2F * crouch, legZ = 4.0F * crouch;
        set(out[RIGHT_LEG], -1.9F, legY - p.rightLift, legZ, p.rightLeg[0], p.rightLeg[1], p.rightLeg[2]);
        set(out[LEFT_LEG], 1.9F, legY - p.leftLift, legZ, p.leftLeg[0], p.leftLeg[1], p.leftLeg[2]);
    }

    /** Where a shoulder sits on a torso placed at (x, y, z) with this lean and twist. */
    public static void shoulder(float x, float y, float z, float lean, float twist, boolean right, float[] out) {
        float sx = right ? -5.0F : 5.0F;
        // (sx, 2, 0) from the neck, leant forward then turned about the upright
        float ly = 2.0F * cos(lean), lz = 2.0F * sin(lean);
        float c = cos(twist), s = sin(twist);
        out[0] = x + sx * c + lz * s;
        out[1] = y + ly;
        out[2] = z - sx * s + lz * c;
    }

    private static void set(float[] a, float x, float y, float z, float xr, float yr, float zr) {
        a[0] = x;
        a[1] = y;
        a[2] = z;
        a[3] = xr;
        a[4] = yr;
        a[5] = zr;
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float cos(float v) {
        return (float) Math.cos(v);
    }
}
