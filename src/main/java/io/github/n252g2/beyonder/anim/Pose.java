package io.github.n252g2.beyonder.anim;

/**
 * One frame of a player's body, as the animator wants it. Angles are radians in the model's own
 * terms (y points down, the front is -z, a negative x turn raises a limb forward, a positive z turn
 * swings the right arm or leg outward and the left one inward).
 *
 * <ul>
 *   <li>Arms, legs and the torso are absolute: they replace the game's own pose.</li>
 *   <li>The head is added to where the player is looking.</li>
 *   <li>The torso's lean ({@code body[0]}) bends at the hips: the shoulders and head move with it.</li>
 *   <li>The root moves the whole figure about the feet: up (blocks), sideways and forward (blocks),
 *       a pitch forward, a roll to the right and a turn of the whole body (degrees, as if its facing
 *       were that much further round).</li>
 *   <li>The view is the first-person hands' sway: offset x, y, z (blocks) and turns about x, y and z
 *       (degrees).</li>
 * </ul>
 */
public final class Pose {
    public final float[] head = new float[3], body = new float[3];
    public final float[] rightArm = new float[3], leftArm = new float[3];
    public final float[] rightLeg = new float[3], leftLeg = new float[3];
    /** How far each leg is drawn up into the hip (pixels), the trick that passes for a bent knee. */
    public float rightLift, leftLift;
    public float rootY, rootX, rootZ, rootPitch, rootRoll, rootYaw;
    public final float[] view = new float[6];
    /** Whether the torso and legs should follow this pose at all (false leaves the game's own, e.g. a sleeping body). */
    public boolean legs = true;

    public void clear() {
        java.util.Arrays.fill(head, 0);
        java.util.Arrays.fill(body, 0);
        java.util.Arrays.fill(rightArm, 0);
        java.util.Arrays.fill(leftArm, 0);
        java.util.Arrays.fill(rightLeg, 0);
        java.util.Arrays.fill(leftLeg, 0);
        java.util.Arrays.fill(view, 0);
        rightLift = leftLift = 0;
        rootY = rootX = rootZ = rootPitch = rootRoll = rootYaw = 0;
        legs = true;
    }

    public void copyFrom(Pose o) {
        System.arraycopy(o.head, 0, head, 0, 3);
        System.arraycopy(o.body, 0, body, 0, 3);
        System.arraycopy(o.rightArm, 0, rightArm, 0, 3);
        System.arraycopy(o.leftArm, 0, leftArm, 0, 3);
        System.arraycopy(o.rightLeg, 0, rightLeg, 0, 3);
        System.arraycopy(o.leftLeg, 0, leftLeg, 0, 3);
        System.arraycopy(o.view, 0, view, 0, 6);
        rightLift = o.rightLift;
        leftLift = o.leftLift;
        rootY = o.rootY;
        rootX = o.rootX;
        rootZ = o.rootZ;
        rootPitch = o.rootPitch;
        rootRoll = o.rootRoll;
        rootYaw = o.rootYaw;
        legs = o.legs;
    }

    /** The same pose for a left-handed body: arms and legs swap sides and everything turning sideways turns the other way. */
    public void mirror() {
        float[] r = rightArm.clone();
        set(rightArm, leftArm[0], -leftArm[1], -leftArm[2]);
        set(leftArm, r[0], -r[1], -r[2]);
        float[] rl = rightLeg.clone();
        set(rightLeg, leftLeg[0], -leftLeg[1], -leftLeg[2]);
        set(leftLeg, rl[0], -rl[1], -rl[2]);
        float lift = rightLift;
        rightLift = leftLift;
        leftLift = lift;
        head[1] = -head[1];
        head[2] = -head[2];
        body[1] = -body[1];
        body[2] = -body[2];
        rootX = -rootX;
        rootRoll = -rootRoll;
        rootYaw = -rootYaw;
        view[0] = -view[0];
        view[4] = -view[4];
        view[5] = -view[5];
    }

    static void set(float[] a, float x, float y, float z) {
        a[0] = x;
        a[1] = y;
        a[2] = z;
    }

    // ------------------------------------------------------------------ reaching

    /** The right shoulder's pivot and the left's, in model pixels. */
    static final float[] RIGHT_SHOULDER = {-5, 2, 0}, LEFT_SHOULDER = {5, 2, 0};

    /**
     * The arm turn that points an arm from its shoulder towards a point in the model
     * (pixels: x to the model's left, y down, z backwards). Minecraft arms don't bend, so this is how a
     * hand gets to a face, a pocket or the small of the back.
     */
    public static float[] reach(boolean right, float px, float py, float pz) {
        float[] s = right ? RIGHT_SHOULDER : LEFT_SHOULDER;
        float dx = px - s[0], dy = py - s[1], dz = pz - s[2];
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4F) {
            return new float[] {0, 0, 0};
        }
        dx /= len;
        dy /= len;
        dz /= len;
        if (dy > 0.3F) {
            // below the shoulder: swing forward or back (x), then roll in or out (z), which sends the arm to
            // (-sin z cos x, cos z cos x, sin x); the arm's faces stay square to the body
            float x = (float) Math.asin(Math.max(-1, Math.min(1, dz)));
            float z = (float) Math.atan2(-dx, dy);
            return new float[] {x, 0, z};
        }
        // level with the shoulder or above: raise (x), then turn (y), which sends it to (sin x sin y, cos x, sin x cos y)
        float x = (float) Math.acos(Math.max(-1, Math.min(1, dy)));
        float y1 = (float) Math.atan2(dx, dz), y2 = (float) Math.atan2(-dx, -dz);
        return Math.abs(y1) <= Math.abs(y2) ? new float[] {x, y1, 0} : new float[] {-x, y2, 0};
    }
}
