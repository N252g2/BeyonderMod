package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.BodyAnimator;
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
