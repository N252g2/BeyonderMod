package io.github.n252g2.beyonder.anim;

/**
 * How a character carries themselves. Every player animation follows it: how they stand and
 * breathe, their stride and the swing of their arms, what they do with their hands while idle, how
 * they hold and swing a weapon. Ordinals match the Bearing choice in core.Appearance.
 *
 * <p>Plain Java (no game classes) so tools/anim can run the very same motion outside the game.</p>
 */
public enum Bearing {
    /** Relaxed and unremarkable: arms loose at the sides, an easy stride, a stretch now and then. */
    NATURAL(0.0F, 0.0F, 0.0F,
            new float[] {-0.02F, 0.0F, 0.07F, -0.02F, 0.0F, -0.07F}, 0.025F, 0.0F,
            new Gait(0.62F, 0.55F, 0.030F, 0.01F, 0.05F, 1.00F, 0.02F, 0.0F, 0.0F, 0.0F),
            new Gait(0.95F, 0.95F, 0.065F, 0.012F, 0.08F, 1.00F, 0.20F, -0.25F, 0.04F, 0.0F),
            new Fidget[] {Fidget.LOOK_AROUND, Fidget.STRETCH, Fidget.ROLL_SHOULDERS, Fidget.CHECK_HANDS},
            1.0F, 1.0F, 1.0F, 1.0F, 0.0F),
    /** Upright and measured: chin up, chest out, the left hand behind the back; checks a pocket watch, tips a hat. */
    GENTLEMAN(-0.035F, -0.05F, 0.0F,
            arms(new float[] {-0.08F, 0.0F, 0.05F}, Pose.reach(false, 0.6F, 10.5F, 3.8F), 0.0F, -0.08F), 0.0F, 1.0F,
            new Gait(0.55F, 0.45F, 0.018F, 0.0F, 0.03F, 0.92F, -0.02F, 0.0F, 0.0F, 0.0F),
            new Gait(0.9F, 0.8F, 0.055F, 0.0F, 0.06F, 1.00F, 0.15F, -0.2F, 0.02F, 0.0F),
            new Fidget[] {Fidget.POCKET_WATCH, Fidget.TIP_HAT, Fidget.STRAIGHTEN_LAPELS, Fidget.LOOK_AROUND},
            0.85F, 0.7F, 0.8F, 1.25F, 0.85F),
    /** Poised and light: hands folded in front, a short gliding step, a tilt of the head. */
    LADY(-0.02F, -0.02F, 0.06F,
            arms(Pose.reach(true, -0.8F, 9.5F, -3.6F), Pose.reach(false, 0.8F, 9.5F, -3.6F), 0.06F, -0.06F), -0.02F, 0.75F,
            new Gait(0.42F, 0.25F, 0.012F, 0.015F, 0.07F, 1.15F, -0.01F, 0.0F, -0.02F, 0.02F),
            new Gait(0.75F, 0.6F, 0.045F, 0.012F, 0.08F, 1.10F, 0.12F, -0.15F, -0.02F, 0.01F),
            new Fidget[] {Fidget.TUCK_HAIR, Fidget.SMOOTH_SKIRT, Fidget.GLANCE_OVER_SHOULDER, Fidget.LOOK_AROUND},
            0.9F, 1.2F, 0.7F, 0.8F, 0.4F),
    /** A working man's swagger: shoulders forward, hands in pockets, a heavy rolling gait. */
    DOCKHAND(0.06F, 0.03F, 0.0F,
            new float[] {-0.1F, 0.1F, 0.13F, -0.1F, -0.1F, -0.13F}, 0.07F, 0.35F,
            new Gait(0.7F, 0.7F, 0.03F, 0.03F, 0.1F, 0.88F, 0.06F, 0.0F, 0.12F, 0.0F),
            new Gait(1.0F, 1.05F, 0.075F, 0.025F, 0.12F, 0.95F, 0.24F, -0.3F, 0.1F, 0.0F),
            new Fidget[] {Fidget.CRACK_KNUCKLES, Fidget.STRETCH_BACK, Fidget.WIPE_BROW, Fidget.ROLL_SHOULDERS},
            1.15F, 1.35F, 1.3F, 1.1F, 0.0F),
    /** Stooped and watchful: hands clasped behind, slow careful steps, a glance over the shoulder. */
    SCHOLAR(0.14F, 0.09F, 0.0F,
            arms(Pose.reach(true, -0.6F, 10.5F, 3.8F), Pose.reach(false, 0.6F, 10.5F, 3.8F), 0.08F, -0.08F), 0.01F, 0.95F,
            new Gait(0.45F, 0.06F, 0.016F, 0.008F, 0.03F, 0.95F, 0.0F, 0.0F, 0.0F, 0.0F),
            new Gait(0.85F, 0.85F, 0.06F, 0.015F, 0.07F, 1.05F, 0.12F, -0.2F, 0.15F, 0.0F),
            new Fidget[] {Fidget.CHIN_RUB, Fidget.ADJUST_SPECTACLES, Fidget.GLANCE_OVER_SHOULDER, Fidget.PONDER},
            0.8F, 0.8F, 0.9F, 0.7F, 0.6F);

    /**
     * How a gait moves: leg swing, arm swing, bounce (blocks), side-to-side roll of the body, twist of
     * the shoulders, cadence (steps per distance), forward lean, how far the arms are carried forward
     * (a runner's pump), how far out from the body they swing, and how much the steps cross inward.
     */
    public record Gait(float stride, float armSwing, float bounce, float sway, float twist, float cadence, float lean,
            float pump, float armOut, float narrow) {}

    /** Body lean at rest (forward), head pitch (down) and roll. */
    public final float lean, headPitch, headRoll;
    /** Arms at rest: right x, y, z, left x, y, z. */
    public final float[] rest;
    /** How far the legs stand apart (each leg's outward roll). */
    public final float spread;
    /** How much of the rest pose the arms keep while walking (a hand behind the back stays there). */
    public final float keepRest;
    public final Gait walk, run;
    public final Fidget[] fidgets;
    /** With a weapon: arm motion, shoulder twist, lean and footwork relative to the plain swing, and how firmly the free hand keeps its own place. */
    public final float swing, twist, leanScale, step, freeArm;

    Bearing(float lean, float headPitch, float headRoll, float[] rest, float spread, float keepRest, Gait walk, Gait run,
            Fidget[] fidgets, float swing, float twist, float leanScale, float step, float freeArm) {
        this.lean = lean;
        this.headPitch = headPitch;
        this.headRoll = headRoll;
        this.rest = rest;
        this.spread = spread;
        this.keepRest = keepRest;
        this.walk = walk;
        this.run = run;
        this.fidgets = fidgets;
        this.swing = swing;
        this.twist = twist;
        this.leanScale = leanScale;
        this.step = step;
        this.freeArm = freeArm;
    }

    /** Both arms' rest turns from where each hand goes, with a little outward turn to clear the coat. */
    private static float[] arms(float[] right, float[] left, float rightOut, float leftOut) {
        return new float[] {right[0], right[1], right[2] + rightOut, left[0], left[1], left[2] + leftOut};
    }

    public static Bearing of(int ordinal) {
        Bearing[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : NATURAL;
    }

    // ------------------------------------------------------------------ weapons

    /** Weapon kinds as the stances know them (core.Equipment.Kind's order). */
    public static final int FISTS = 0, BLADE = 1, HEAVY = 2, STAFF = 3, GUN = 4, BOW = 5;

    /** The plain ready stance's arms for each kind (right x, y, z, left x, y, z). */
    public static float[] baseStance(int kind) {
        return switch (kind) {
            case BLADE -> new float[] {-0.7F, 0.05F, 0.1F, -0.35F, 0.35F, -0.1F};
            case HEAVY -> new float[] {-0.9F, -0.5F, 0.0F, -1.05F, 0.75F, 0.0F};
            case STAFF -> new float[] {-0.55F, -0.15F, 0.0F, -1.0F, 0.55F, 0.0F};
            case GUN -> new float[] {-1.1F, -0.2F, 0.0F, -0.3F, 0.15F, -0.05F};
            case BOW -> new float[] {-0.25F, 0.0F, 0.05F, -0.15F, 0.0F, -0.05F};
            default -> new float[] {-1.25F, -0.35F, 0.0F, -1.35F, 0.45F, 0.0F};
        };
    }

    /**
     * The drawn stance's arms in this bearing's manner, from the plain stance: a duellist's raised
     * point with the free hand behind the back, a lady's low point with the free hand at her waist, a
     * brawler's low blade and raised left fist, a scholar's weapon held high and close.
     */
    public float[] stance(int kind, float[] base, boolean freeHand) {
        float[] s = base.clone();
        switch (this) {
            case GENTLEMAN -> {
                if (kind == BLADE || kind == GUN) {
                    s[0] -= 0.25F; s[1] += 0.05F;
                    if (freeHand) {
                        s[3] = rest[3]; s[4] = rest[4]; s[5] = rest[5];
                    }
                } else if (kind == FISTS) {
                    s[0] += 0.05F; s[3] -= 0.15F; s[4] += 0.05F;
                }
            }
            case LADY -> {
                if (kind == BLADE || kind == GUN) {
                    s[0] += 0.12F; s[1] -= 0.15F;
                    if (freeHand) {
                        float[] waist = Pose.reach(false, 1.5F, 8.0F, -3.5F);
                        s[3] = waist[0]; s[4] = waist[1]; s[5] = -0.05F;
                    }
                } else {
                    s[0] += 0.1F; s[3] += 0.1F;
                }
            }
            case DOCKHAND -> {
                if (kind == BLADE) {
                    s[0] += 0.2F; s[1] -= 0.1F; s[2] += 0.12F;
                    if (freeHand) {
                        s[3] = -1.2F; s[4] = 0.45F; s[5] = -0.05F;
                    }
                } else if (kind == FISTS) {
                    s[0] -= 0.35F; s[2] += 0.15F; s[3] -= 0.3F; s[5] -= 0.15F;
                } else {
                    s[0] += 0.1F; s[3] += 0.1F;
                }
            }
            case SCHOLAR -> {
                if (kind == BLADE || kind == GUN) {
                    s[0] -= 0.3F; s[1] -= 0.25F;
                    if (freeHand) {
                        s[3] = -0.55F; s[4] = 0.3F; s[5] = -0.02F;
                    }
                } else {
                    s[0] -= 0.12F; s[3] -= 0.12F;
                }
            }
            default -> {}
        }
        return s;
    }

    /** The drawn stance's footing: right and left leg swing, legs' outward turn, torso twist and lean. */
    public float[] footing(int kind) {
        if (kind == BOW || kind == GUN && this != GENTLEMAN) {
            return new float[] {0, 0, spread, 0, lean};
        }
        return switch (this) {
            case NATURAL -> new float[] {-0.12F, 0.1F, 0.04F, -0.08F, 0.04F};
            case GENTLEMAN -> new float[] {-0.28F, 0.22F, 0.0F, -0.3F, -0.02F};   // side-on, leading with the right
            case LADY -> new float[] {-0.18F, 0.08F, -0.02F, -0.15F, 0.0F};
            case DOCKHAND -> new float[] {-0.15F, 0.15F, 0.13F, 0.12F, 0.12F};    // wide, low, shoulders squared
            case SCHOLAR -> new float[] {0.12F, -0.08F, 0.03F, -0.05F, 0.1F};     // weight back, wary
        };
    }

    /**
     * The raised guard in this bearing's manner (13 channels as the fight's clips have them): a
     * fencer's en garde, side-on with the free hand behind the back; a lady's blade angled across
     * her; a dockhand's crouched brawl with the free fist up; a scholar's tight, high guard.
     * {@code style}: 0 one hand, 1 both hands, 2 fists.
     */
    public float[] guard(int style, float[] base, boolean freeHand) {
        float[] g = base.clone();
        switch (this) {
            case GENTLEMAN -> {
                if (style == 0) {
                    g[0] = -1.5F; g[1] = -0.3F; g[2] = 0.15F;
                    if (freeHand) {
                        g[3] = rest[3]; g[4] = rest[4]; g[5] = rest[5];
                    }
                    g[6] = -0.3F; g[8] = -0.3F; g[9] = 0.25F;
                } else if (style == 2) {
                    g[0] = -1.5F; g[3] = -1.65F; g[6] = -0.2F; g[7] = -0.02F;
                }
            }
            case LADY -> {
                if (style == 0) {
                    g[0] = -1.05F; g[1] = -0.8F; g[2] = 0.1F;
                    if (freeHand) {
                        g[3] = -0.9F; g[4] = 0.6F; g[5] = -0.1F;
                    }
                    g[6] = -0.1F; g[7] = 0.0F;
                } else if (style == 2) {
                    g[0] = -1.7F; g[3] = -1.7F; g[7] = 0.0F;
                }
            }
            case DOCKHAND -> {
                if (style == 0) {
                    g[0] = -1.1F; g[1] = -0.3F; g[2] = 0.35F;
                    if (freeHand) {
                        g[3] = -1.55F; g[4] = 0.5F; g[5] = -0.1F;
                    }
                    g[7] = 0.15F; g[8] = -0.15F; g[9] = 0.15F;
                } else {
                    g[2] += 0.15F; g[5] -= 0.15F; g[7] = 0.15F;
                }
            }
            case SCHOLAR -> {
                if (style == 0) {
                    g[0] = -1.6F; g[1] = -0.75F; g[2] = 0.1F;
                    if (freeHand) {
                        g[3] = -0.7F; g[4] = 0.5F; g[5] = -0.05F;
                    }
                    g[6] = -0.1F; g[7] = 0.12F;
                } else {
                    g[0] -= 0.15F; g[3] -= 0.15F; g[7] = 0.12F;
                }
            }
            default -> {}
        }
        return g;
    }

    /**
     * A moment of a swing (13 channels) in this bearing's manner: arms move further or less from the
     * stance, the torso twists and leans more or less, the feet step more or less, and a free hand
     * keeps more or less of its own place. {@code free}: the free arm's first channel (0 right, 3 left)
     * or -1 when both hands are busy.
     */
    public void swing(float[] pose, float[] stance, int free) {
        for (int c = 0; c < 6; c++) {
            pose[c] = stance[c] + (pose[c] - stance[c]) * swing;
        }
        pose[6] *= twist;
        pose[7] *= leanScale;
        pose[8] *= step;
        pose[9] *= step;
        if (free >= 0 && freeArm > 0.0F) {
            for (int c = free; c < free + 3; c++) {
                pose[c] += (stance[c] - pose[c]) * freeArm;
            }
        }
    }

    /** How wide the first-person swings run. */
    public float viewScale() {
        return switch (this) {
            case GENTLEMAN -> 0.88F;
            case LADY -> 0.94F;
            case DOCKHAND -> 1.12F;
            case SCHOLAR -> 0.9F;
            default -> 1.0F;
        };
    }
}
