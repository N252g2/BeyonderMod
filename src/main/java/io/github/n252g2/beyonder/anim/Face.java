package io.github.n252g2.beyonder.anim;

import java.util.Random;

/**
 * A character's face from moment to moment: blinking, the eyes glancing about and towards whoever is
 * near, the mouth moving with chat and voice, and the expressions of what the body is doing (wincing
 * when hit, gritting the teeth in a fight, a yawn in a stretch, chewing, sleep) and of who they are
 * (a gentleman's half smirk, a lady's smile, a scholar's tired eyes). Worked out once a tick into a
 * small code that {@link FacePainter} turns into pixels on the skin.
 *
 * <p>Plain Java, like the rest of this package, so tools/anim can show it outside the game.</p>
 */
public final class Face {
    // ------------------------------------------------------------------ the code

    /** Eyes. */
    public static final int OPEN = 0, HALF = 1, CLOSED = 2, HAPPY = 3, SQUEEZE = 4, ANGRY = 5, SAD = 6, WIDE = 7;
    /** Where the eyes look (the character's own right and left). */
    public static final int AHEAD = 0, RIGHT = 1, LEFT = 2;
    /** Brows. */
    public static final int BROWS_NEUTRAL = 0, BROWS_RAISED = 1, BROWS_ANGRY = 2, BROWS_SAD = 3;
    /** Mouth. */
    public static final int SHUT = 0, SMILE = 1, SMIRK = 2, MOUTH_OPEN = 3, MOUTH_WIDE = 4, TEETH = 5, TIGHT = 6;

    /** 0 is the plain face (eyes open and ahead, brows at rest, mouth shut). */
    public static int code(int eyes, int gaze, int brows, int mouth, boolean flush, boolean glow) {
        return eyes | gaze << 3 | brows << 5 | mouth << 7 | (flush ? 1 << 10 : 0) | (glow ? 1 << 11 : 0);
    }

    public static int eyes(int code) {
        return code & 7;
    }

    public static int gaze(int code) {
        return code >> 3 & 3;
    }

    public static int brows(int code) {
        return code >> 5 & 3;
    }

    public static int mouth(int code) {
        return code >> 7 & 7;
    }

    public static boolean flush(int code) {
        return (code & 1 << 10) != 0;
    }

    public static boolean glow(int code) {
        return (code & 1 << 11) != 0;
    }

    // ------------------------------------------------------------------ what the game says, each tick

    /** In the middle of a swing (0-1 through it), or -1. */
    public float swing = -1.0F;
    public boolean guarding, casting, underwater, corrupted, spiritVision, winded;
    /** Health left, 0-1. */
    public float health = 1.0F;
    /** How loud they are on voice chat right now (0 silent, 1 shouting). */
    public float voice;
    /** Someone worth looking at: -1 off to the character's left, 1 to their right, 0 nobody. */
    public float lookAt;

    // ------------------------------------------------------------------ inside

    private final Random random;
    private int current, ticks;
    private int nextBlink, blinkAge = 99, doubleBlink;
    private int glanceAt, glanceUntil, glanceSide;
    private int moodUntil, mood;
    private int talk, syllable, syllableUntil;
    private int sprinting, flushed;

    public Face(long seed) {
        random = new Random(seed);
        nextBlink = 40 + random.nextInt(80);
        glanceAt = 60 + random.nextInt(120);
    }

    /** The face for now. */
    public int code() {
        return current;
    }

    /** They said something in chat: the mouth moves for a while, longer for more words. */
    public void say(int letters) {
        talk = Math.max(talk, Math.min(140, 12 + letters * 2));
    }

    public void tick(Motion.State s, Bearing b) {
        ticks++;
        int eyes = OPEN, gaze = AHEAD, brows = BROWS_NEUTRAL, mouth = SHUT;

        // ---------------------------------------------------------------- who they are, at rest
        if (ticks >= moodUntil) {
            mood = restMood(b);
            moodUntil = ticks + 80 + random.nextInt(160);
        }
        switch (mood) {
            case 1 -> mouth = SMILE;
            case 2 -> mouth = SMIRK;
            case 3 -> mouth = TIGHT;
            case 4 -> eyes = HALF;
            case 5 -> {
                eyes = HALF;
                mouth = TIGHT;
            }
            default -> {}
        }
        if (corrupted) {
            eyes = WIDE;
            brows = BROWS_ANGRY;
            mouth = (ticks / 50) % 3 == 0 ? SHUT : TEETH;
        }
        if (health < 0.3F && !corrupted) {
            eyes = SAD;
            brows = BROWS_SAD;
            mouth = TIGHT;
        }

        // ---------------------------------------------------------------- breathing hard after a long run
        sprinting = s.run > 0.6F ? sprinting + 1 : Math.max(0, sprinting - 2);
        flushed = sprinting > 160 || winded ? Math.min(flushed + 1, 200) : Math.max(0, flushed - 1);
        if (winded || sprinting > 60) {
            mouth = (ticks / 4) % 2 == 0 ? MOUTH_OPEN : (winded ? MOUTH_WIDE : SHUT);
            if (winded) {
                eyes = HALF;
            }
        }

        // ---------------------------------------------------------------- a fidget's own face
        if (s.fidget >= 0 && s.fidgetW > 0.5F) {
            int[] f = fidgetFace(Fidget.values()[s.fidget], s.fidgetT);
            if (f != null) {
                if (f[0] >= 0) eyes = f[0];
                if (f[1] >= 0) gaze = f[1];
                if (f[2] >= 0) brows = f[2];
                if (f[3] >= 0) mouth = f[3];
            }
        }

        // ---------------------------------------------------------------- the body's doings
        if (underwater) {
            eyes = HALF;
            mouth = TIGHT;
        }
        if (s.eat > 0.5F) {
            mouth = Math.sin(s.chew * 1.3F) > 0.2 ? MOUTH_OPEN : SHUT;
            eyes = (ticks / 30) % 3 == 0 ? HAPPY : OPEN;
        }
        if (s.drink > 0.5F) {
            eyes = CLOSED;
            mouth = MOUTH_OPEN;
        }
        if (guarding) {
            boolean nervous = b == Bearing.SCHOLAR;
            eyes = nervous ? WIDE : ANGRY;
            brows = nervous ? BROWS_SAD : BROWS_ANGRY;
            mouth = TIGHT;
        }
        if (swing >= 0.0F) {
            int[] f = fightFace(b, swing);
            eyes = f[0];
            brows = f[1];
            mouth = f[2];
        }
        if (casting) {
            eyes = WIDE;
            brows = BROWS_RAISED;
            mouth = MOUTH_OPEN;
        }
        if (s.land > 0.45F) {
            eyes = SQUEEZE;
            mouth = TIGHT;
        }
        if (s.flail > 0.5F) {
            eyes = WIDE;
            brows = BROWS_RAISED;
            mouth = MOUTH_WIDE;
        }

        // ---------------------------------------------------------------- talking (chat or voice)
        if (talk > 0) {
            talk--;
        }
        boolean speaking = talk > 0 || voice > 0.06F;
        if (speaking && s.eat < 0.5F && s.drink < 0.5F) {
            if (ticks >= syllableUntil) {
                if (voice > 0.06F) {
                    syllable = voice > 0.45F ? MOUTH_WIDE : voice > 0.15F ? MOUTH_OPEN : random.nextInt(3) == 0 ? SHUT : MOUTH_OPEN;
                } else {
                    int r = random.nextInt(10);
                    syllable = r < 3 ? SHUT : r < 8 ? MOUTH_OPEN : MOUTH_WIDE;
                }
                syllableUntil = ticks + 2 + random.nextInt(2);
            }
            mouth = syllable;
            if (talk > 0 && random.nextInt(40) == 0) {
                brows = BROWS_RAISED; // the odd raised brow for emphasis
            }
        }

        if (s.hurt > 0.3F) {
            eyes = SQUEEZE;
            brows = BROWS_SAD;
            mouth = TEETH;
        }
        if (s.sleep > 0.5F) {
            eyes = CLOSED;
            brows = BROWS_NEUTRAL;
            mouth = (ticks / 70) % 2 == 0 ? SHUT : MOUTH_OPEN;
        }

        // ---------------------------------------------------------------- blinking (half, shut, half; now and then twice)
        if (blinkAge >= 3 && --nextBlink <= 0) {
            blinkAge = 0;
            if (doubleBlink == 0 && random.nextInt(5) == 0) {
                doubleBlink = 1;
                nextBlink = 5;
            } else {
                doubleBlink = 0;
                nextBlink = corrupted ? 200 + random.nextInt(200) : 50 + random.nextInt(90);
            }
        }
        if (blinkAge < 3) {
            if (eyes == OPEN || eyes == HALF || eyes == WIDE || eyes == ANGRY || eyes == SAD) {
                eyes = blinkAge == 1 ? CLOSED : HALF;
            }
            blinkAge++;
        }

        // ---------------------------------------------------------------- where the eyes go
        if (gaze == AHEAD && eyes != CLOSED && eyes != SQUEEZE && eyes != HAPPY) {
            if (Math.abs(lookAt) > 0.3F) {
                gaze = lookAt > 0 ? RIGHT : LEFT;
            } else if (Math.abs(s.turn) > 4.0F) {
                gaze = s.turn > 0 ? RIGHT : LEFT;          // the eyes lead a turn
            } else {
                if (ticks >= glanceAt) {
                    glanceSide = random.nextBoolean() ? RIGHT : LEFT;
                    glanceUntil = ticks + 15 + random.nextInt(35);
                    glanceAt = glanceUntil + (s.walk > 0.3F ? 120 : 50) + random.nextInt(120);
                }
                if (ticks < glanceUntil) {
                    gaze = glanceSide;
                }
            }
        }

        current = code(eyes, gaze, brows, mouth, flushed > 60, spiritVision || casting);
    }

    /** A bearing's resting look: 0 plain, 1 a smile, 2 a half smirk, 3 lips pressed, 4 heavy-lidded, 5 tired. */
    private int restMood(Bearing b) {
        int r = random.nextInt(10);
        return switch (b) {
            case GENTLEMAN -> r < 4 ? 2 : r < 5 ? 1 : 0;
            case LADY -> r < 5 ? 1 : r < 6 ? 4 : 0;
            case DOCKHAND -> r < 2 ? 3 : r < 3 ? 2 : 0;
            case SCHOLAR -> r < 3 ? 5 : r < 5 ? 3 : 0;
            default -> r < 2 ? 1 : 0;
        };
    }

    /** The face in a swing, in the bearing's manner: eyes, brows, mouth. */
    private static int[] fightFace(Bearing b, float p) {
        boolean blow = p > 0.35F && p < 0.75F;
        return switch (b) {
            case GENTLEMAN -> new int[] {ANGRY, BROWS_NEUTRAL, TIGHT};                     // composed
            case LADY -> new int[] {ANGRY, BROWS_ANGRY, blow ? MOUTH_OPEN : TIGHT};
            case DOCKHAND -> new int[] {ANGRY, BROWS_ANGRY, blow ? MOUTH_WIDE : TEETH};      // a roar on the blow
            case SCHOLAR -> new int[] {WIDE, BROWS_SAD, TEETH};                            // out of his depth
            default -> new int[] {ANGRY, BROWS_ANGRY, blow ? TEETH : TIGHT};
        };
    }

    /** What the face does during a fidget (eyes, gaze, brows, mouth; -1 leaves one be), or null. */
    private static int[] fidgetFace(Fidget f, float t) {
        boolean mid = t > 0.25F && t < 0.8F;
        return switch (f) {
            case LOOK_AROUND -> new int[] {-1, t < 0.12F || t > 0.92F ? AHEAD : t < 0.55F ? RIGHT : LEFT, -1, -1};
            case GLANCE_OVER_SHOULDER -> new int[] {-1, t > 0.15F && t < 0.75F ? RIGHT : AHEAD, t > 0.2F && t < 0.6F ? BROWS_RAISED : -1, -1};
            case STRETCH -> mid ? new int[] {CLOSED, AHEAD, BROWS_RAISED, MOUTH_WIDE} : null;  // a yawn
            case ROLL_SHOULDERS -> mid ? new int[] {CLOSED, AHEAD, -1, SHUT} : null;
            case CHECK_HANDS -> mid ? new int[] {HALF, AHEAD, -1, -1} : null;
            case POCKET_WATCH -> t > 0.3F && t < 0.75F ? new int[] {HALF, AHEAD, -1, SHUT}
                    : t >= 0.75F && t < 0.92F ? new int[] {-1, -1, -1, SMIRK} : null;
            case TIP_HAT -> t > 0.35F && t < 0.75F ? new int[] {HAPPY, AHEAD, -1, SMILE} : null;
            case STRAIGHTEN_LAPELS -> t > 0.45F && t < 0.85F ? new int[] {HALF, AHEAD, BROWS_RAISED, SMIRK} : null;
            case TUCK_HAIR -> mid ? new int[] {HALF, LEFT, -1, SMILE} : null;
            case SMOOTH_SKIRT -> mid ? new int[] {HALF, AHEAD, -1, -1} : null;
            case CRACK_KNUCKLES -> mid ? new int[] {ANGRY, AHEAD, BROWS_ANGRY, TEETH} : null;
            case STRETCH_BACK -> mid ? new int[] {CLOSED, AHEAD, BROWS_SAD, MOUTH_WIDE} : null;
            case WIPE_BROW -> t > 0.25F && t < 0.7F ? new int[] {CLOSED, AHEAD, -1, MOUTH_OPEN} : null;
            case CHIN_RUB -> mid ? new int[] {-1, LEFT, BROWS_SAD, TIGHT} : null;
            case ADJUST_SPECTACLES -> t > 0.3F && t < 0.65F ? new int[] {HALF, AHEAD, -1, TIGHT} : null;
            case PONDER -> t > 0.2F && t < 0.85F ? new int[] {-1, RIGHT, BROWS_RAISED, TIGHT} : null;
        };
    }
}
