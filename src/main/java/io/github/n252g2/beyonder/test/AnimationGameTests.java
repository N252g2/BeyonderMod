package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.BodyAnimator;
import io.github.n252g2.beyonder.anim.Face;
import io.github.n252g2.beyonder.anim.FacePainter;
import io.github.n252g2.beyonder.anim.Fidget;
import io.github.n252g2.beyonder.anim.Motion;
import io.github.n252g2.beyonder.anim.Pose;
import io.github.n252g2.beyonder.anim.Rig;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.core.CharacterData;
import io.github.n252g2.beyonder.core.Characters;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Bearings (how a character carries themselves) and the body animator behind them. */
@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class AnimationGameTests {
    private AnimationGameTests() {}

    @GameTest(template = "empty")
    public static void bearingIsKeptAndChangeable(GameTestHelper h) {
        ServerPlayer p = TestPlayers.quiet(h);
        CharacterData data = Characters.get(p);
        int[] look = Appearance.defaults();
        h.assertTrue(Appearance.bearing(look) == 0, "a new character should start Natural");
        data.create("Tester " + p.getUUID().toString().substring(0, 4), Background.HISTORY_GRADUATE, look);
        p.setData(BeyonderAttachments.CHARACTER, data);
        String skin = Appearance.key(Characters.get(p).appearance());
        Characters.setBearing(p, 3);
        h.assertTrue(Appearance.bearing(Characters.get(p).appearance()) == 3, "the bearing didn't change to Dockhand");
        h.assertTrue(Appearance.key(Characters.get(p).appearance()).equals(skin), "changing bearing changed the skin");
        Characters.setBearing(p, 99);
        int b = Appearance.bearing(Characters.get(p).appearance());
        h.assertTrue(b >= 0 && b < Bearing.values().length, "a bearing out of range was stored: " + b);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBearingPosesEveryStateSoundly(GameTestHelper h) {
        Pose pose = new Pose();
        float[][] parts = new float[6][6];
        for (Bearing b : Bearing.values()) {
            for (int state = 0; state < 14; state++) {
                Motion m = new Motion(state);
                m.onGround = true;
                for (int t = 0; t < 90; t++) {
                    drive(m, state, t);
                    m.tick(b);
                    if (state == 0 && t == 10) {
                        m.play(b.fidgets[0]);
                    }
                    for (float partial : new float[] {0.0F, 0.5F}) {
                        Motion.State s = m.sample(partial);
                        BodyAnimator.animate(s, b, t + partial, pose);
                        Rig.solve(pose, s.sneak, 0.2F, -0.1F, parts);
                        for (float[] part : parts) {
                            for (float v : part) {
                                if (!Float.isFinite(v) || Math.abs(v) > 40.0F) {
                                    h.fail(b + " in state " + state + " at tick " + t + " posed a part at " + v);
                                    return;
                                }
                            }
                        }
                        float[] root = {pose.rootX, pose.rootY, pose.rootZ, pose.rootPitch, pose.rootRoll, pose.rightLift, pose.leftLift};
                        for (float v : root) {
                            if (!Float.isFinite(v) || Math.abs(v) > 8.0F) {
                                h.fail(b + " in state " + state + " at tick " + t + " moved the body by " + v);
                                return;
                            }
                        }
                    }
                }
            }
        }
        for (Fidget f : Fidget.values()) {
            h.assertTrue(f.ticks > 10, f + " is too short to read");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void facesPaintEveryExpressionSoundly(GameTestHelper h) {
        // a plain face: skin everywhere, eyes on rows 5-6 (lid, then white and iris), lips on row 7, brows on row 4
        int[] argb = new int[64 * 64], layer = new int[64 * 64];
        java.util.Arrays.fill(layer, -1);
        for (int y = 8; y < 16; y++) {
            for (int x = 8; x < 16; x++) {
                argb[y * 64 + x] = 0xFFE0B8A0;
                layer[y * 64 + x] = FacePainter.BASE << 16 | FacePainter.M_SKIN << 8 | 3;
            }
        }
        int[][] eyes = {{1, 2}, {6, 5}};
        for (int[] e : eyes) {
            for (int c : e) {
                put(argb, layer, c, 5, FacePainter.EYES, FacePainter.M_LASH, 0xFF2E1E20);
                put(argb, layer, c, 4, FacePainter.BROWS, FacePainter.M_HAIR, 0xFF402A20);
            }
            put(argb, layer, e[0], 6, FacePainter.EYES, FacePainter.M_WHITE, 0xFFECEAE6);
            put(argb, layer, e[1], 6, FacePainter.EYES, FacePainter.M_IRIS, 0xFF4678D0);
        }
        put(argb, layer, 3, 7, FacePainter.EYES, FacePainter.M_LIP, 0xFFC08080);
        put(argb, layer, 4, 7, FacePainter.EYES, FacePainter.M_LIP, 0xFFC08080);
        FacePainter.Colors colors = new FacePainter.Colors(0xFFE0B8A0, 0xFFF0CCB4, 0xFFC09880, 0xFF2E1E20, 0xFFECEAE6, 0xFFC08080,
                0xFF8A5050, 0xFF3A161E, 0xFFE8E2D2, 0xFFD65C5C, 0xFFFFF0C0);
        int[] plain = argb.clone();
        FacePainter.paint(plain, layer, colors, 0);
        h.assertTrue(java.util.Arrays.equals(plain, argb), "the plain face changed the skin");
        for (int code = 1; code < 1 << 12; code++) {
            int[] px = argb.clone();
            FacePainter.paint(px, layer, colors, code);
            for (int i = 0; i < px.length; i++) {
                boolean face = i / 64 >= 8 && i / 64 < 16 && i % 64 >= 8 && i % 64 < 16;
                if (!face && px[i] != argb[i]) {
                    h.fail("face " + code + " painted outside the face, at " + (i % 64) + "," + (i / 64));
                    return;
                }
            }
        }
        int shut = Face.code(Face.CLOSED, Face.AHEAD, 0, 0, false, false), right = Face.code(Face.OPEN, Face.RIGHT, 0, 0, false, false);
        int[] px = argb.clone();
        FacePainter.paint(px, layer, colors, shut);
        h.assertTrue(px[(8 + 6) * 64 + 8 + 2] == colors.lash(), "a shut eye isn't a line");
        px = argb.clone();
        FacePainter.paint(px, layer, colors, right);
        h.assertTrue(px[(8 + 6) * 64 + 8 + 1] == 0xFF4678D0, "looking right didn't move the iris to the right");
        // a face over a long tick sequence: blinks happen and every code decodes
        Face f = new Face(5);
        Motion m = new Motion(5);
        m.onGround = true;
        boolean blinked = false;
        for (int t = 0; t < 400; t++) {
            m.tick(Bearing.GENTLEMAN);
            f.tick(m.current(), Bearing.GENTLEMAN);
            int c = f.code();
            h.assertTrue(c >= 0 && c < 1 << 12, "a face code out of range: " + c);
            blinked |= Face.eyes(c) == Face.CLOSED;
        }
        h.assertTrue(blinked, "nobody blinked in 20 seconds");
        h.succeed();
    }

    private static void put(int[] argb, int[] layer, int x, int y, int kind, int mat, int colour) {
        int i = (8 + y) * 64 + 8 + x;
        argb[i] = colour;
        layer[i] = kind << 16 | mat << 8 | 3;
    }

    /** One of the states a body can be in, as the client would report it. */
    private static void drive(Motion m, int state, int t) {
        double yaw = Math.toRadians(m.bodyYaw);
        float speed = switch (state) {
            case 1 -> 0.2158F;
            case 2 -> 0.2806F;
            case 3 -> 0.065F;
            case 4 -> -0.13F;
            default -> 0.0F;
        };
        m.sprinting = state == 2;
        m.sneaking = state == 3;
        m.x += -Math.sin(yaw) * speed;
        m.z += Math.cos(yaw) * speed;
        switch (state) {
            case 5 -> { // jumping
                m.onGround = t % 12 > 9;
                m.y = m.onGround ? 0 : Math.sin((t % 12) / 10.0 * Math.PI) * 1.2;
            }
            case 6 -> { m.inWater = true; m.onGround = false; m.swimming = true; m.water = 1; m.z += 0.2; }
            case 7 -> { m.inWater = true; m.onGround = false; m.water = 0.95F; }
            case 8 -> { m.climbing = true; m.onGround = false; m.y += 0.1; m.ladderTurn = 40; }
            case 9 -> { m.vehicle = Motion.HORSE; m.onGround = false; m.vehicleSpeed = 0.3F; }
            case 10 -> { m.flying = true; m.onGround = false; m.bodyYaw += 2; }
            case 11 -> m.sleeping = true;
            case 12 -> { m.rightHand = Motion.ITEM; m.use = Motion.EAT; m.hurtTime = t % 20 < 10 ? 10 - t % 20 : 0; }
            case 13 -> { m.leftHanded = true; m.rightHand = Motion.TORCH; m.leftHand = Motion.LANTERN; m.bodyYaw += 7; }
            default -> {}
        }
    }
}
