package io.github.n252g2.beyonder.anim;


import static io.github.n252g2.beyonder.anim.Pose.reach;

/**
 * Small things a character does while standing about. Each is a handful of keyframes: where the
 * hands go (found by reaching for a point on the body, see {@link Pose#reach}), a turn of the head,
 * a lean and a twist of the torso, and sometimes a little repeated movement (rubbing a chin,
 * cracking knuckles). Authored for the right hand; left-handed characters get the mirror image.
 */
public enum Fidget {
    LOOK_AROUND(70, false, false, null, keys(
            k(0.0F).head(0, 0, 0),
            k(0.2F).head(0.05F, 0.7F, 0.04F).twist(0.08F),
            k(0.45F).head(0.05F, 0.7F, 0.04F).twist(0.08F),
            k(0.65F).head(0.0F, -0.6F, -0.03F).twist(-0.07F),
            k(0.85F).head(0.0F, -0.6F, -0.03F).twist(-0.07F),
            k(1.0F).head(0, 0, 0))),
    STRETCH(60, true, true, null, keys(
            k(0.0F).right(-6, 10, -1).left(6, 10, -1),
            k(0.3F).right(-3, -14, -1).left(3, -14, -1).head(-0.3F, 0, 0).lean(-0.08F),
            k(0.6F).right(-4, -15, 0).left(4, -15, 0).head(-0.35F, 0, 0.1F).lean(-0.1F),
            k(1.0F).right(-6, 10, -1).left(6, 10, -1))),
    ROLL_SHOULDERS(40, true, true, null, keys(
            k(0.0F).right(-6, 12, 0).left(6, 12, 0),
            k(0.25F).right(-7, 11, -2).left(7, 11, -2).head(0.05F, 0, 0.12F),
            k(0.5F).right(-7, 10, 1).left(7, 10, 1).head(0.0F, 0, -0.12F),
            k(0.75F).right(-6, 11, 2).left(6, 11, 2).head(-0.05F, 0, 0),
            k(1.0F).right(-6, 12, 0).left(6, 12, 0))),
    CHECK_HANDS(55, true, false, null, keys(
            k(0.0F).right(-6, 11, 0),
            k(0.25F).right(-2, 2, -9).head(0.45F, 0.12F, 0),
            k(0.75F).right(-2, 2, -9).head(0.45F, 0.12F, 0.08F),
            k(1.0F).right(-6, 11, 0))),

    // ---------------------------------------------------------------- the gentleman
    POCKET_WATCH(80, true, false, new Wiggle(Wiggle.RY, 0.06F, 0.9F, 0.35F, 0.7F), keys(
            k(0.0F).right(-6, 11, 0),
            k(0.18F).right(-2, 9, -3).head(0.2F, 0.05F, 0),
            k(0.32F).right(-1.5F, 3, -8).head(0.5F, 0.1F, 0).lean(0.03F),
            k(0.72F).right(-1.5F, 3, -8).head(0.5F, 0.1F, 0.03F).lean(0.03F),
            k(0.85F).right(-2, 9, -3).head(0.1F, 0, 0),
            k(1.0F).right(-6, 11, 0))),
    TIP_HAT(45, true, false, null, keys(
            k(0.0F).right(-6, 11, 0),
            k(0.3F).right(-3, -9, -5).head(0.0F, 0, 0),
            k(0.5F).right(-3, -9.5F, -5.5F).head(0.3F, 0, 0).lean(0.06F),
            k(0.7F).right(-3, -8.5F, -5).head(0.05F, 0, 0),
            k(1.0F).right(-6, 11, 0))),
    STRAIGHTEN_LAPELS(50, true, true, null, keys(
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.25F).right(-1.5F, 1, -4).left(1.5F, 1, -4).head(0.15F, 0, 0),
            k(0.55F).right(-1.5F, 5, -4).left(1.5F, 5, -4).head(-0.12F, 0, 0).lean(-0.04F),
            k(0.75F).right(-1.5F, 5, -4).left(1.5F, 5, -4).head(-0.15F, 0, 0).lean(-0.04F),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0))),

    // ---------------------------------------------------------------- the lady
    TUCK_HAIR(45, true, false, null, keys(
            k(0.0F).right(-0.5F, 9, -3.5F),
            k(0.35F).right(-5, -5, -1).head(0.0F, 0.15F, 0.2F),
            k(0.6F).right(-5.5F, -4, 0).head(0.0F, 0.1F, 0.18F),
            k(1.0F).right(-0.5F, 9, -3.5F))),
    SMOOTH_SKIRT(50, true, true, null, keys(
            k(0.0F).right(-0.5F, 9, -3.5F).left(0.5F, 9, -3.5F),
            k(0.3F).right(-2.5F, 10, -3.5F).left(2.5F, 10, -3.5F).head(0.35F, 0, 0).lean(0.08F),
            k(0.65F).right(-3, 15, -3.5F).left(3, 15, -3.5F).head(0.4F, 0, 0).lean(0.12F),
            k(1.0F).right(-0.5F, 9, -3.5F).left(0.5F, 9, -3.5F))),

    // ---------------------------------------------------------------- the dockhand
    CRACK_KNUCKLES(50, true, true, new Wiggle(Wiggle.RX, 0.08F, 2.2F, 0.4F, 0.8F), keys(
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.3F).right(-0.5F, 4, -8).left(0.5F, 4, -8).head(0.15F, 0, 0),
            k(0.5F).right(-0.5F, 3, -11).left(0.5F, 3, -11).head(0.1F, 0, 0).twist(0.04F),
            k(0.8F).right(-0.5F, 4, -8).left(0.5F, 4, -8).head(0.15F, 0, 0),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0))),
    STRETCH_BACK(60, true, true, null, keys(
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.3F).right(-2.5F, 9, 3.5F).left(2.5F, 9, 3.5F).head(-0.2F, 0, 0).lean(-0.18F),
            k(0.7F).right(-2.5F, 9, 3.5F).left(2.5F, 9, 3.5F).head(-0.25F, 0, 0.1F).lean(-0.2F),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0))),
    WIPE_BROW(45, true, false, null, keys(
            k(0.0F).right(-6, 11, 0),
            k(0.3F).right(-3, -7, -6).head(0.15F, 0, 0),
            k(0.55F).right(2, -7, -6).head(0.15F, 0, -0.05F),
            k(0.75F).right(-4, -2, -6).head(0.0F, 0, 0),
            k(1.0F).right(-6, 11, 0))),

    // ---------------------------------------------------------------- the scholar
    CHIN_RUB(70, true, false, new Wiggle(Wiggle.RY, 0.07F, 0.8F, 0.3F, 0.75F), keys(
            k(0.0F).right(-0.5F, 9, 3.5F),
            k(0.25F).right(-0.5F, -1.5F, -6).head(0.15F, -0.1F, 0.08F),
            k(0.75F).right(-0.5F, -1.5F, -6).head(0.2F, -0.15F, 0.1F),
            k(1.0F).right(-0.5F, 9, 3.5F))),
    ADJUST_SPECTACLES(35, true, false, null, keys(
            k(0.0F).right(-0.5F, 9, 3.5F),
            k(0.35F).right(-0.5F, -4.5F, -6).head(0.1F, 0, 0),
            k(0.5F).right(-0.5F, -5.5F, -5.5F).head(0.0F, 0, 0),
            k(0.7F).right(-0.5F, -5, -6).head(0.05F, 0, 0),
            k(1.0F).right(-0.5F, 9, 3.5F))),
    PONDER(80, false, false, null, keys(
            k(0.0F).head(0, 0, 0),
            k(0.25F).head(-0.35F, 0.25F, 0.12F),
            k(0.7F).head(-0.3F, 0.3F, 0.15F),
            k(1.0F).head(0, 0, 0))),
    GLANCE_OVER_SHOULDER(55, false, false, null, keys(
            k(0.0F).head(0, 0, 0),
            k(0.25F).head(0.05F, 1.05F, 0).twist(0.3F),
            k(0.55F).head(0.05F, 1.1F, 0).twist(0.32F),
            k(0.8F).head(0, 0.2F, 0),
            k(1.0F).head(0, 0, 0))),

    // ================================================================ emotes (core.Emote picks one per bearing)
    BOW(50, false, false, null, keys(
            k(0.0F).head(0, 0, 0),
            k(0.3F).head(0.35F, 0, 0).lean(0.42F),
            k(0.65F).head(0.35F, 0, 0).lean(0.42F),
            k(1.0F).head(0, 0, 0))),
    BOW_GENTLEMAN(60, true, true, null, keys(            // a hand to the heart, the other behind the back, and low
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.25F).right(-1.5F, 3, -4.5F).left(2.5F, 9, 3.5F).head(0.1F, 0, 0),
            k(0.45F).right(-1.5F, 3.5F, -5).left(2.5F, 9, 3.5F).head(0.4F, 0, 0).lean(0.55F),
            k(0.72F).right(-1.5F, 3.5F, -5).left(2.5F, 9, 3.5F).head(0.4F, 0, 0).lean(0.55F),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0))),
    CURTSY(60, true, true, null, keys(                   // the skirt held out a little, head and shoulders dipped
            k(0.0F).right(-0.5F, 9, -3.5F).left(0.5F, 9, -3.5F),
            k(0.3F).right(-5, 12, -1.5F).left(5, 12, -1.5F).head(0.3F, 0, 0.05F).lean(0.14F),
            k(0.68F).right(-5.5F, 12.5F, -1.5F).left(5.5F, 12.5F, -1.5F).head(0.42F, 0, 0.08F).lean(0.2F),
            k(1.0F).right(-0.5F, 9, -3.5F).left(0.5F, 9, -3.5F))),
    NOD_KNUCKLE(36, true, false, null, keys(             // a knuckle to the brow and a short nod
            k(0.0F).right(-6, 11, 0),
            k(0.3F).right(-3, -6, -6.5F).head(0.25F, 0, 0).lean(0.1F),
            k(0.55F).right(-3, -6, -6.5F).head(0.3F, 0, 0).lean(0.12F),
            k(1.0F).right(-6, 11, 0))),
    BOW_SCHOLAR(55, true, false, null, keys(             // a hand on the chest, a modest bow
            k(0.0F).right(-0.5F, 9, 3.5F),
            k(0.3F).right(-1.5F, 3, -4.5F).head(0.3F, 0, 0).lean(0.25F),
            k(0.68F).right(-1.5F, 3, -4.5F).head(0.32F, 0, 0).lean(0.28F),
            k(1.0F).right(-0.5F, 9, 3.5F))),
    WAVE(50, true, false, new Wiggle(Wiggle.RZ, 0.28F, 1.1F, 0.25F, 0.8F), keys(
            k(0.0F).right(-6, 11, 0),
            k(0.22F).right(-8, -8, -2).head(-0.05F, 0, 0.05F),
            k(0.82F).right(-8, -8, -2).head(-0.05F, 0, 0.05F),
            k(1.0F).right(-6, 11, 0))),
    WAVE_SMALL(45, true, false, new Wiggle(Wiggle.RZ, 0.2F, 1.3F, 0.25F, 0.8F), keys(
            k(0.0F).right(-0.5F, 9, -3.5F),
            k(0.25F).right(-4, -2, -6).head(0.0F, 0.1F, 0.08F),
            k(0.8F).right(-4, -2, -6).head(0.0F, 0.1F, 0.08F),
            k(1.0F).right(-0.5F, 9, -3.5F))),
    WAVE_BIG(50, true, false, new Wiggle(Wiggle.RZ, 0.35F, 0.9F, 0.22F, 0.82F), keys(
            k(0.0F).right(-6, 11, 0),
            k(0.2F).right(-6, -14, -1).head(-0.15F, 0, 0),
            k(0.84F).right(-6, -14, -1).head(-0.15F, 0, 0),
            k(1.0F).right(-6, 11, 0))),
    SALUTE(40, true, false, null, keys(
            k(0.0F).right(-6, 11, 0),
            k(0.25F).right(-2.5F, -6.5F, -5.5F).head(-0.05F, 0, 0).lean(-0.03F),
            k(0.75F).right(-2.5F, -6.5F, -5.5F).head(-0.05F, 0, 0).lean(-0.03F),
            k(1.0F).right(-6, 11, 0))),
    SHRUG(40, true, true, null, keys(
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.3F).right(-7, 7, -5).left(7, 7, -5).head(-0.05F, 0, 0.18F),
            k(0.65F).right(-7, 7, -5).left(7, 7, -5).head(-0.05F, 0, 0.18F),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0))),
    POINT(45, true, false, null, keys(
            k(0.0F).right(-6, 11, 0),
            k(0.25F).right(-4, -1, -14).head(0.0F, 0.05F, 0).twist(0.1F),
            k(0.78F).right(-4, -1, -14).head(0.0F, 0.05F, 0).twist(0.1F),
            k(1.0F).right(-6, 11, 0))),
    CLAP(50, true, true, new Wiggle(Wiggle.RY, 0.18F, 2.2F, 0.2F, 0.85F), keys(
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.2F).right(-1, 4, -8).left(1, 4, -8).head(0.05F, 0, 0),
            k(0.85F).right(-1, 4, -8).left(1, 4, -8).head(0.05F, 0, 0),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0))),
    CHEER(45, true, true, new Wiggle(Wiggle.RX, 0.12F, 1.6F, 0.25F, 0.8F), keys(
            k(0.0F).right(-6, 11, 0).left(6, 11, 0),
            k(0.22F).right(-5, -15, -1).left(5, -15, -1).head(-0.3F, 0, 0).lean(-0.08F),
            k(0.8F).right(-5, -15, -1).left(5, -15, -1).head(-0.3F, 0, 0).lean(-0.08F),
            k(1.0F).right(-6, 11, 0).left(6, 11, 0)));

    /** A quick repeated movement on one channel between two moments of the fidget. */
    public record Wiggle(int channel, float amount, float speed, float from, float to) {
        public static final int RX = 1, RY = 2, RZ = 3;
    }

    /** Channels of a key: time, right arm x y z, left arm x y z, head x y z, lean, twist. */
    static final int T = 0, RX = 1, LX = 4, HX = 7, LEAN = 10, TWIST = 11, SIZE = 12;

    public final int ticks;
    /** Whether the gesture needs that hand (one holding something sits the gesture out). */
    public final boolean right, left;
    final Wiggle wiggle;
    final float[][] keys;

    Fidget(int ticks, boolean right, boolean left, Wiggle wiggle, float[][] keys) {
        this.ticks = ticks;
        this.right = right;
        this.left = left;
        this.wiggle = wiggle;
        this.keys = keys;
    }

    /**
     * Lays this fidget over a pose at progress {@code t} (0-1), faded in and out by {@code w}. Arms are
     * held by the fidget only while it uses them; the head, lean and twist add to what's there.
     */
    void apply(Pose p, float t, float w) {
        if (w <= 0.0F) {
            return;
        }
        float[] at = sample(t);
        // the arms ease in and out of the gesture over its first and last stretch
        float arms = w * BodyAnimator.smooth(Math.min(1.0F, t / 0.18F)) * BodyAnimator.smooth(Math.min(1.0F, (1.0F - t) / 0.18F));
        if (right) {
            float wig = wiggle != null ? wiggle(t) : 0.0F;
            lerp(p.rightArm, at[RX] + (wiggle != null && wiggle.channel == Wiggle.RX ? wig : 0),
                    at[RX + 1] + (wiggle != null && wiggle.channel == Wiggle.RY ? wig : 0),
                    at[RX + 2] + (wiggle != null && wiggle.channel == Wiggle.RZ ? wig : 0), arms);
        }
        if (left) {
            float wig = wiggle != null && right ? -wiggle(t) : 0.0F;
            lerp(p.leftArm, at[LX] + (wiggle != null && wiggle.channel == Wiggle.RX ? -wig : 0),
                    at[LX + 1] + (wiggle != null && wiggle.channel == Wiggle.RY ? wig : 0), at[LX + 2], arms);
        }
        p.head[0] += at[HX] * w;
        p.head[1] += at[HX + 1] * w;
        p.head[2] += at[HX + 2] * w;
        p.body[0] += at[LEAN] * w;
        p.body[1] += at[TWIST] * w;
    }

    private float wiggle(float t) {
        if (t < wiggle.from || t > wiggle.to) {
            return 0.0F;
        }
        float in = BodyAnimator.smooth(Math.min(1.0F, (t - wiggle.from) / 0.08F)) * BodyAnimator.smooth(Math.min(1.0F, (wiggle.to - t) / 0.08F));
        return (float) Math.sin(t * ticks * wiggle.speed) * wiggle.amount * in;
    }

    private float[] sample(float t) {
        if (t <= keys[0][T]) {
            return keys[0];
        }
        for (int i = 1; i < keys.length; i++) {
            if (t <= keys[i][T]) {
                float[] a = keys[i - 1], b = keys[i];
                float f = BodyAnimator.smooth((t - a[T]) / Math.max(1.0E-4F, b[T] - a[T]));
                float[] out = new float[SIZE];
                for (int c = 0; c < SIZE; c++) {
                    out[c] = a[c] + (b[c] - a[c]) * f;
                }
                return out;
            }
        }
        return keys[keys.length - 1];
    }

    private static void lerp(float[] arm, float x, float y, float z, float w) {
        arm[0] += (x - arm[0]) * w;
        arm[1] += (y - arm[1]) * w;
        arm[2] += (z - arm[2]) * w;
    }

    // ------------------------------------------------------------------ authoring

    private static final class K {
        final float[] v = new float[SIZE];

        K right(float x, float y, float z) {
            System.arraycopy(reach(true, x, y, z), 0, v, RX, 3);
            v[RX + 2] += 0.04F; // a touch away from the body so the elbow clears the coat
            return this;
        }

        K left(float x, float y, float z) {
            System.arraycopy(reach(false, x, y, z), 0, v, LX, 3);
            v[LX + 2] -= 0.04F;
            return this;
        }

        K head(float x, float y, float z) {
            v[HX] = x;
            v[HX + 1] = y;
            v[HX + 2] = z;
            return this;
        }

        K lean(float l) {
            v[LEAN] = l;
            return this;
        }

        K twist(float t) {
            v[TWIST] = t;
            return this;
        }
    }

    private static K k(float t) {
        K k = new K();
        k.v[T] = t;
        return k;
    }

    private static float[][] keys(K... ks) {
        float[][] out = new float[ks.length][];
        for (int i = 0; i < ks.length; i++) {
            out[i] = ks[i].v;
        }
        return out;
    }
}
