package io.github.n252g2.beyonder.client.combat;

import io.github.n252g2.beyonder.combat.Clip;
import java.util.EnumMap;
import java.util.Map;

/**
 * The poses of every swing, authored right-handed (the left hand mirrors them), with the blow
 * landing at t = 0.5 (the animator stretches time so it lands at each attack's own moment).
 *
 * <p>Third person: per keyframe, the right arm's x, y, z rotation, the left arm's, the body's twist
 * (positive draws the right shoulder back) and lean (forward), the right and left legs' swing
 * (negative steps forward), how far the right and left hand's weapon turns towards the line of the
 * arm (about 1.5 points a blade straight along it, for a thrust), and a whole-body spin. {@link #S}
 * means "the stance's value", so a swing starts and ends in the weapon's stance.</p>
 *
 * <p>First person: per keyframe, the hand's offset (x right, y up, z towards the camera, in blocks)
 * and its turn in degrees about x (tips the blade away when negative), y (swings a forward-pointing
 * blade to the left when positive) and z (rolls it anticlockwise on screen), about the hand.</p>
 */
public final class CombatClips {
    /** Stands in for the stance's value of an arm angle. */
    public static final float S = 999.0F;
    public static final int CHANNELS = 13;
    public static final int RX = 0, RY = 1, RZ = 2, LX = 3, LY = 4, LZ = 5, TWIST = 6, LEAN = 7, RLEG = 8, LLEG = 9,
            RITEM = 10, LITEM = 11, SPIN = 12;

    /** One swing: its third-person keys, its first-person keys, and whether first person moves the left fist. */
    public record Data(float[][] body, float[][] view, boolean leftFist) {}

    private static final Map<Clip, Data> CLIPS = new EnumMap<>(Clip.class);

    private CombatClips() {}

    public static Data get(Clip clip) {
        return CLIPS.get(clip);
    }

    private static float[] k(float t, float... v) {
        float[] out = new float[CHANNELS + 1];
        out[0] = t;
        System.arraycopy(v, 0, out, 1, Math.min(v.length, CHANNELS));
        return out;
    }

    private static float[] rest(float t) {
        return k(t, S, S, S, S, S, S, 0, 0, 0, 0, 0, 0, 0);
    }

    private static float[] v(float t, float dx, float dy, float dz, float rx, float ry, float rz) {
        return new float[] {t, dx, dy, dz, rx, ry, rz};
    }

    private static float[] v0(float t) {
        return v(t, 0, 0, 0, 0, 0, 0);
    }

    private static void put(Clip clip, float[][] body, float[][] view) {
        CLIPS.put(clip, new Data(body, view, false));
    }

    static {
        // ---------------------------------------------------------------- one-handed blades
        put(Clip.SLASH_RIGHT, new float[][] {
                rest(0),
                k(0.3F, -1.5F, 1.15F, 0.3F, -0.45F, 0.35F, -0.1F, 0.5F, 0.0F, 0.1F, -0.1F, 1.2F, 0, 0),
                k(0.5F, -1.55F, 0.0F, 0.05F, -0.4F, 0.3F, -0.1F, 0.05F, 0.12F, -0.3F, 0.25F, 1.25F, 0, 0),
                k(0.65F, -1.35F, -1.15F, -0.2F, -0.3F, 0.2F, -0.2F, -0.45F, 0.12F, -0.3F, 0.25F, 1.2F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.2F, 0.15F, 0.05F, -60, -70, -15), v(0.5F, -0.1F, 0.12F, -0.15F, -75, 0, 0),
                v(0.65F, -0.45F, 0.05F, -0.05F, -65, 75, 15), v0(1)});
        put(Clip.SLASH_LEFT, new float[][] {
                rest(0),
                k(0.3F, -1.35F, -1.2F, -0.25F, -0.35F, 0.3F, -0.1F, -0.45F, 0.0F, 0.1F, -0.1F, 1.2F, 0, 0),
                k(0.5F, -1.55F, 0.0F, 0.0F, -0.4F, 0.3F, -0.1F, 0.0F, 0.12F, -0.3F, 0.25F, 1.25F, 0, 0),
                k(0.65F, -1.45F, 1.15F, 0.35F, -0.45F, 0.35F, -0.1F, 0.45F, 0.1F, -0.3F, 0.25F, 1.2F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.35F, 0.12F, 0.0F, -60, 70, 15), v(0.5F, -0.1F, 0.12F, -0.15F, -75, 0, 0),
                v(0.65F, 0.25F, 0.05F, -0.05F, -65, -75, -15), v0(1)});
        put(Clip.SLASH_DOWN, new float[][] {
                rest(0),
                k(0.3F, -2.75F, 0.4F, 0.35F, -0.6F, 0.35F, -0.1F, 0.35F, -0.05F, 0.1F, -0.1F, 0.4F, 0, 0),
                k(0.5F, -1.4F, -0.35F, 0.0F, -0.4F, 0.25F, -0.15F, -0.05F, 0.2F, -0.35F, 0.3F, 1.0F, 0, 0),
                k(0.65F, -0.6F, -0.75F, -0.1F, -0.3F, 0.2F, -0.2F, -0.25F, 0.22F, -0.35F, 0.3F, 1.1F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.05F, 0.3F, 0.1F, 25, 10, -20), v(0.5F, -0.15F, 0.05F, -0.15F, -95, 20, 25),
                v(0.65F, -0.35F, -0.2F, -0.05F, -140, 35, 35), v0(1)});
        put(Clip.CHOP, new float[][] {
                rest(0),
                k(0.3F, -2.95F, 0.1F, 0.15F, -0.5F, 0.3F, -0.1F, 0.15F, -0.1F, 0.05F, -0.05F, 0.1F, 0, 0),
                k(0.5F, -1.3F, 0.0F, 0.0F, -0.45F, 0.25F, -0.1F, 0.0F, 0.22F, -0.35F, 0.3F, 1.0F, 0, 0),
                k(0.65F, -0.55F, -0.1F, 0.0F, -0.35F, 0.2F, -0.1F, -0.05F, 0.28F, -0.35F, 0.3F, 1.25F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.1F, 0.32F, 0.12F, 35, 0, 5), v(0.5F, -0.15F, 0.05F, -0.15F, -95, 0, 0),
                v(0.65F, -0.15F, -0.22F, -0.05F, -145, 0, 0), v0(1)});
        put(Clip.STAB, new float[][] {
                rest(0),
                k(0.3F, -1.05F, 0.3F, 0.05F, -0.5F, 0.4F, -0.1F, 0.35F, -0.02F, 0.05F, -0.05F, 1.5F, 0, 0),
                k(0.5F, -1.6F, -0.05F, 0.0F, -0.3F, 0.3F, -0.2F, -0.2F, 0.15F, -0.4F, 0.3F, 1.55F, 0, 0),
                k(0.68F, -1.6F, -0.05F, 0.0F, -0.3F, 0.3F, -0.2F, -0.2F, 0.15F, -0.4F, 0.3F, 1.55F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.05F, 0.05F, 0.2F, -85, 0, 0), v(0.5F, -0.28F, 0.12F, -0.4F, -88, 5, 0),
                v(0.68F, -0.28F, 0.12F, -0.4F, -88, 5, 0), v0(1)});
        put(Clip.LUNGE, new float[][] {
                rest(0),
                k(0.25F, -1.1F, 0.3F, 0.05F, 0.4F, 0.1F, -0.8F, 0.45F, -0.05F, 0.1F, -0.1F, 1.5F, 0, 0),
                k(0.5F, -1.6F, 0.0F, 0.0F, 0.6F, 0.0F, -1.0F, -0.35F, 0.25F, -0.75F, 0.55F, 1.55F, 0, 0),
                k(0.72F, -1.6F, 0.0F, 0.0F, 0.6F, 0.0F, -1.0F, -0.35F, 0.25F, -0.75F, 0.55F, 1.55F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.25F, -0.05F, 0.05F, 0.25F, -85, 0, 0), v(0.5F, -0.3F, 0.14F, -0.55F, -88, 5, 0),
                v(0.72F, -0.3F, 0.14F, -0.55F, -88, 5, 0), v0(1)});

        // ---------------------------------------------------------------- fists (the left fist mirrors in first person)
        put(Clip.JAB, new float[][] {
                rest(0),
                k(0.3F, -1.05F, 0.05F, 0.0F, S, S, S, 0.15F, 0, 0, 0, 0, 0, 0),
                k(0.5F, -1.62F, -0.12F, 0.0F, S, S, S, -0.25F, 0.1F, -0.15F, 0.1F, 0, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0, 0, 0.08F, 0, 0, 0), v(0.5F, -0.18F, 0.08F, -0.32F, 0, 0, 0), v0(1)});
        CLIPS.put(Clip.CROSS, new Data(new float[][] {
                rest(0),
                k(0.3F, S, S, S, -1.05F, -0.05F, 0.0F, -0.15F, 0, 0, 0, 0, 0, 0),
                k(0.5F, S, S, S, -1.62F, 0.12F, 0.0F, 0.35F, 0.12F, -0.2F, 0.15F, 0, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0, 0, 0.08F, 0, 0, 0), v(0.5F, -0.2F, 0.08F, -0.34F, 0, 0, 0), v0(1)}, true));
        put(Clip.HOOK, new float[][] {
                rest(0),
                k(0.3F, -1.3F, 1.0F, 0.45F, S, S, S, 0.45F, 0, 0.05F, -0.05F, 0, 0, 0),
                k(0.5F, -1.5F, -0.15F, 0.25F, S, S, S, -0.15F, 0.1F, -0.2F, 0.15F, 0, 0, 0),
                k(0.65F, -1.4F, -0.85F, 0.0F, S, S, S, -0.45F, 0.1F, -0.2F, 0.15F, 0, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.15F, 0.05F, 0.05F, 0, -25, -20), v(0.5F, -0.15F, 0.1F, -0.25F, 0, 25, 10),
                v(0.65F, -0.35F, 0.05F, -0.15F, 0, 45, 20), v0(1)});

        // ---------------------------------------------------------------- daggers: short and quick
        put(Clip.DAGGER_SLASH, new float[][] {
                rest(0),
                k(0.3F, -1.3F, 0.8F, 0.2F, -0.5F, 0.35F, -0.1F, 0.3F, 0, 0.05F, -0.05F, 0.6F, 0, 0),
                k(0.5F, -1.45F, 0.0F, 0.0F, -0.45F, 0.3F, -0.1F, 0.0F, 0.08F, -0.2F, 0.15F, 0.7F, 0, 0),
                k(0.62F, -1.3F, -0.85F, -0.15F, -0.4F, 0.25F, -0.1F, -0.3F, 0.08F, -0.2F, 0.15F, 0.6F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.15F, 0.1F, 0.03F, -55, -55, -10), v(0.5F, -0.08F, 0.1F, -0.12F, -70, 0, 0),
                v(0.62F, -0.32F, 0.04F, -0.04F, -60, 60, 10), v0(1)});
        put(Clip.DAGGER_BACKSLASH, new float[][] {
                rest(0),
                k(0.3F, -1.25F, -0.9F, -0.2F, -0.45F, 0.3F, -0.1F, -0.3F, 0, 0.05F, -0.05F, 0.6F, 0, 0),
                k(0.5F, -1.45F, 0.0F, 0.0F, -0.45F, 0.3F, -0.1F, 0.0F, 0.08F, -0.2F, 0.15F, 0.7F, 0, 0),
                k(0.62F, -1.35F, 0.85F, 0.25F, -0.45F, 0.3F, -0.1F, 0.3F, 0.08F, -0.2F, 0.15F, 0.6F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.3F, 0.1F, 0.0F, -55, 55, 10), v(0.5F, -0.08F, 0.1F, -0.12F, -70, 0, 0),
                v(0.62F, 0.15F, 0.04F, -0.04F, -60, -60, -10), v0(1)});
        put(Clip.DAGGER_STAB, new float[][] {
                rest(0),
                k(0.3F, -1.0F, 0.2F, 0.0F, -0.5F, 0.35F, -0.1F, 0.25F, 0, 0, 0, 1.45F, 0, 0),
                k(0.5F, -1.6F, -0.1F, 0.0F, -0.4F, 0.3F, -0.15F, -0.2F, 0.15F, -0.3F, 0.2F, 1.5F, 0, 0),
                k(0.65F, -1.6F, -0.1F, 0.0F, -0.4F, 0.3F, -0.15F, -0.2F, 0.15F, -0.3F, 0.2F, 1.5F, 0, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.05F, 0.05F, 0.15F, -85, 0, 0), v(0.5F, -0.22F, 0.1F, -0.32F, -88, 0, 0),
                v(0.65F, -0.22F, 0.1F, -0.32F, -88, 0, 0), v0(1)});

        // ---------------------------------------------------------------- two-handed
        put(Clip.CLEAVE_RIGHT, new float[][] {
                rest(0),
                k(0.3F, -1.35F, 1.05F, 0.25F, -1.3F, 1.35F, 0.1F, 0.65F, -0.02F, 0.15F, -0.15F, 1.1F, 1.1F, 0),
                k(0.5F, -1.45F, 0.0F, 0.0F, -1.45F, 0.35F, 0.0F, 0.0F, 0.15F, -0.35F, 0.3F, 1.2F, 1.2F, 0),
                k(0.68F, -1.2F, -1.2F, -0.2F, -1.2F, -0.85F, -0.1F, -0.65F, 0.15F, -0.35F, 0.3F, 1.1F, 1.1F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.28F, 0.15F, 0.1F, -55, -85, -20), v(0.5F, -0.15F, 0.1F, -0.12F, -75, 0, 0),
                v(0.68F, -0.55F, 0.0F, 0.0F, -60, 90, 20), v0(1)});
        put(Clip.CLEAVE_LEFT, new float[][] {
                rest(0),
                k(0.3F, -1.3F, -1.25F, -0.2F, -1.3F, -0.9F, -0.1F, -0.65F, 0.0F, 0.15F, -0.15F, 1.1F, 1.1F, 0),
                k(0.5F, -1.45F, 0.0F, 0.0F, -1.45F, 0.35F, 0.0F, 0.0F, 0.15F, -0.35F, 0.3F, 1.2F, 1.2F, 0),
                k(0.68F, -1.35F, 1.1F, 0.25F, -1.3F, 1.4F, 0.1F, 0.6F, 0.15F, -0.35F, 0.3F, 1.1F, 1.1F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.45F, 0.12F, 0.05F, -55, 85, 20), v(0.5F, -0.15F, 0.1F, -0.12F, -75, 0, 0),
                v(0.68F, 0.3F, 0.0F, 0.0F, -60, -90, -20), v0(1)});
        put(Clip.SLAM, new float[][] {
                rest(0),
                k(0.32F, -3.0F, -0.15F, 0.1F, -3.0F, 0.35F, -0.1F, 0.1F, -0.15F, 0.1F, -0.1F, 0.0F, 0.0F, 0),
                k(0.5F, -1.45F, -0.05F, 0.0F, -1.45F, 0.3F, 0.0F, 0.0F, 0.3F, -0.45F, 0.35F, 1.0F, 1.0F, 0),
                k(0.68F, -0.65F, -0.1F, 0.0F, -0.7F, 0.3F, 0.0F, 0.0F, 0.38F, -0.45F, 0.35F, 1.35F, 1.35F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.32F, -0.15F, 0.38F, 0.15F, 40, 0, 0), v(0.5F, -0.2F, 0.05F, -0.15F, -95, 0, 0),
                v(0.68F, -0.2F, -0.3F, -0.05F, -150, 0, 0), v0(1)});
        put(Clip.POLE_THRUST, new float[][] {
                rest(0),
                k(0.3F, -0.85F, 0.25F, 0.05F, -0.95F, 0.6F, 0.0F, 0.35F, -0.02F, 0.05F, -0.05F, 1.45F, 1.45F, 0),
                k(0.5F, -1.5F, -0.05F, 0.0F, -1.5F, 0.3F, 0.0F, -0.15F, 0.18F, -0.4F, 0.3F, 1.55F, 1.55F, 0),
                k(0.66F, -1.5F, -0.05F, 0.0F, -1.5F, 0.3F, 0.0F, -0.15F, 0.18F, -0.4F, 0.3F, 1.55F, 1.55F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.1F, 0.0F, 0.2F, -85, 0, 0), v(0.5F, -0.25F, 0.08F, -0.45F, -88, 0, 0),
                v(0.66F, -0.25F, 0.08F, -0.45F, -88, 0, 0), v0(1)});
        put(Clip.POLE_SWEEP, new float[][] {
                rest(0),
                k(0.3F, -1.1F, 0.95F, 0.2F, -1.2F, 1.25F, 0.1F, 0.55F, 0, 0.1F, -0.1F, 1.1F, 1.1F, 0),
                k(0.5F, -1.3F, 0.0F, 0.0F, -1.35F, 0.35F, 0, 0.0F, 0.12F, -0.3F, 0.25F, 1.2F, 1.2F, 0),
                k(0.66F, -1.1F, -1.1F, -0.15F, -1.1F, -0.8F, -0.1F, -0.55F, 0.12F, -0.3F, 0.25F, 1.1F, 1.1F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.25F, 0.05F, 0.05F, -65, -80, -10), v(0.5F, -0.12F, 0.05F, -0.12F, -78, 0, 0),
                v(0.66F, -0.5F, 0.0F, 0.0F, -65, 85, 10), v0(1)});
        put(Clip.POLE_SWEEP_BACK, new float[][] {
                rest(0),
                k(0.3F, -1.1F, -1.1F, -0.15F, -1.1F, -0.8F, -0.1F, -0.55F, 0, 0.1F, -0.1F, 1.1F, 1.1F, 0),
                k(0.5F, -1.3F, 0.0F, 0.0F, -1.35F, 0.35F, 0, 0.0F, 0.12F, -0.3F, 0.25F, 1.2F, 1.2F, 0),
                k(0.66F, -1.1F, 0.95F, 0.2F, -1.2F, 1.25F, 0.1F, 0.55F, 0.12F, -0.3F, 0.25F, 1.1F, 1.1F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.5F, 0.05F, 0.05F, -65, 85, 10), v(0.5F, -0.12F, 0.05F, -0.12F, -78, 0, 0),
                v(0.66F, 0.25F, 0.0F, 0.0F, -65, -80, -10), v0(1)});
        put(Clip.REAP, new float[][] {
                rest(0),
                k(0.3F, -1.15F, 1.1F, 0.3F, -1.15F, 1.4F, 0.1F, 0.8F, -0.02F, 0.15F, -0.15F, 0.6F, 0.6F, 0),
                k(0.5F, -1.3F, 0.0F, 0.0F, -1.35F, 0.35F, 0.0F, 0.0F, 0.18F, -0.4F, 0.3F, 0.7F, 0.7F, 0),
                k(0.7F, -1.1F, -1.25F, -0.25F, -1.1F, -0.9F, -0.1F, -0.8F, 0.18F, -0.4F, 0.3F, 0.6F, 0.6F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, 0.3F, 0.12F, 0.1F, -55, -95, -20), v(0.5F, -0.15F, 0.08F, -0.12F, -75, 0, 0),
                v(0.7F, -0.6F, 0.0F, 0.0F, -60, 100, 20), v0(1)});
        put(Clip.REAP_BACK, new float[][] {
                rest(0),
                k(0.3F, -1.1F, -1.25F, -0.25F, -1.1F, -0.9F, -0.1F, -0.8F, 0.0F, 0.15F, -0.15F, 0.6F, 0.6F, 0),
                k(0.5F, -1.3F, 0.0F, 0.0F, -1.35F, 0.35F, 0.0F, 0.0F, 0.18F, -0.4F, 0.3F, 0.7F, 0.7F, 0),
                k(0.7F, -1.15F, 1.1F, 0.3F, -1.15F, 1.4F, 0.1F, 0.8F, 0.18F, -0.4F, 0.3F, 0.6F, 0.6F, 0),
                rest(1)}, new float[][] {
                v0(0), v(0.3F, -0.5F, 0.12F, 0.1F, -55, 95, 20), v(0.5F, -0.15F, 0.08F, -0.12F, -75, 0, 0),
                v(0.7F, 0.3F, 0.0F, 0.0F, -60, -100, -20), v0(1)});
        float turn = (float) (-2.0 * Math.PI);
        put(Clip.SPIN, new float[][] {
                rest(0),
                k(0.25F, -1.45F, 0.9F, 0.3F, -1.4F, 1.2F, 0.1F, 0.5F, 0.05F, 0.1F, -0.1F, 1.1F, 1.1F, 0),
                k(0.5F, -1.45F, 0.0F, 0.1F, -1.45F, 0.35F, 0.0F, 0.0F, 0.1F, -0.2F, 0.2F, 1.2F, 1.2F, turn * 0.5F),
                k(0.75F, -1.45F, -0.6F, 0.0F, -1.4F, -0.3F, 0.0F, -0.3F, 0.1F, -0.2F, 0.2F, 1.2F, 1.2F, turn),
                k(1.0F, S, S, S, S, S, S, 0, 0, 0, 0, 0, 0, turn)}, new float[][] {
                v0(0), v(0.25F, 0.3F, 0.1F, 0.1F, -60, -90, -10), v(0.5F, -0.1F, 0.1F, -0.12F, -75, 0, 0),
                v(0.75F, -0.5F, 0.0F, 0.0F, -65, 110, 10), v0(1)});
    }

    // ---------------------------------------------------------------- the guard

    /** How a weapon is held up to guard. */
    public enum Style { ONE_HAND, TWO_HAND, FISTS }

    /** Third-person guard poses, as a full set of channels (no {@link #S}). */
    public static float[] guardBody(Style style) {
        return switch (style) {
            case ONE_HAND -> new float[] {-1.35F, -0.6F, 0.2F, -0.5F, 0.45F, -0.1F, -0.15F, 0.05F, -0.1F, 0.1F, 0.0F, 0.0F, 0};
            case TWO_HAND -> new float[] {-1.15F, -0.35F, 0.1F, -1.2F, 0.45F, 0.0F, -0.2F, 0.05F, -0.1F, 0.1F, 0.2F, 0.2F, 0};
            case FISTS -> new float[] {-1.95F, -0.6F, 0.05F, -1.95F, 0.6F, -0.05F, 0.0F, 0.08F, -0.1F, 0.1F, 0, 0, 0};
        };
    }

    /** First-person guard: the weapon brought across the middle of the view. */
    public static float[] guardView(Style style) {
        return switch (style) {
            case ONE_HAND -> new float[] {-0.28F, 0.12F, 0.08F, -10, 10, 65};
            case TWO_HAND -> new float[] {-0.32F, 0.08F, 0.05F, -10, 10, 70};
            case FISTS -> new float[] {-0.12F, 0.14F, 0.05F, 0, 0, 0};
        };
    }
}
