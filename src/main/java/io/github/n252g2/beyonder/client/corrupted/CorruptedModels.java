package io.github.n252g2.beyonder.client.corrupted;

import io.github.n252g2.beyonder.corrupted.BroodMatron;
import io.github.n252g2.beyonder.corrupted.Broodling;
import io.github.n252g2.beyonder.corrupted.Cantor;
import io.github.n252g2.beyonder.corrupted.CarrionKite;
import io.github.n252g2.beyonder.corrupted.FlayedPenitent;
import io.github.n252g2.beyonder.corrupted.GloamCrawler;
import io.github.n252g2.beyonder.corrupted.HollowLamplighter;
import io.github.n252g2.beyonder.corrupted.MirrorWidow;
import io.github.n252g2.beyonder.corrupted.OssuaryHound;
import io.github.n252g2.beyonder.corrupted.TheFitted;
import io.github.n252g2.beyonder.corrupted.TheGorged;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Corrupted's animations. Angles are added to the rest pose; a positive xRot swings a hanging part's
 * lower end backwards (a raised arm is a negative xRot).
 */
public final class CorruptedModels {
    private CorruptedModels() {}

    /** Long, slow strides; the coat swings; the left claw does the killing (the right holds the pole). */
    public static final class Lamplighter extends CorruptedModel<HollowLamplighter> {
        private static final String[] COAT = {"coat_back", "coat_tail_l", "coat_tail_r", "coat_l", "coat_r", "coat_front_l", "coat_front_r"};

        public Lamplighter(ModelPart root) {
            super(root, CorruptedMeshes.hollowLamplighterParts(root));
        }

        @Override
        protected void animate(HollowLamplighter e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 0.45F;
            p("leg_l").xRot += Mth.cos(t) * 0.7F * a;
            p("leg_r").xRot += Mth.cos(t + PI) * 0.7F * a;
            p("shin_l").xRot += Math.max(0.0F, Mth.sin(t + 0.6F)) * 0.9F * a;
            p("shin_r").xRot += Math.max(0.0F, Mth.sin(t + PI + 0.6F)) * 0.9F * a;
            p("hips").y -= Math.abs(Mth.sin(t)) * 0.8F * a;
            p("hips").zRot += Mth.sin(t) * 0.04F * a;
            p("torso").xRot += Mth.sin(age * 0.05F) * 0.03F;
            p("torso").zRot += Mth.cos(t) * 0.05F * a;
            p("arm_l").xRot += -Mth.cos(t) * 0.4F * a + Mth.sin(age * 0.06F) * 0.04F;
            p("arm_r").xRot += Mth.cos(t) * 0.22F * a;
            p("head").yRot += yaw * 0.7F;
            p("head").xRot += pitch * 0.6F;
            p("head").zRot += Mth.sin(age * 0.07F) * 0.08F + twitch(age, e.getId());
            for (int i = 0; i < COAT.length; i++) {
                ModelPart c = p(COAT[i]);
                float flutter = Mth.sin(age * 0.09F + i * 1.3F) * 0.04F;
                if (COAT[i].endsWith("_l") || COAT[i].endsWith("_r")) {
                    c.zRot += (COAT[i].endsWith("_l") ? -1 : 1) * (0.12F * a + flutter);
                }
                c.xRot += (COAT[i].contains("front") ? -1 : 1) * (0.3F * a * Math.abs(Mth.cos(t)) + flutter);
            }
            p("pole_lamp").zRot += Mth.sin(age * 0.11F) * 0.12F;
            p("pole_lamp").xRot += Mth.cos(age * 0.08F) * 0.08F;
            p("candle").zRot += Mth.sin(age * 0.2F) * 0.02F;

            float s = e.swingProgress(age);
            if (s >= 0.0F) {
                p("arm_l").xRot += -2.6F * windup(s, 0.35F) + 0.5F * follow(s, 0.35F);
                p("arm_l").zRot += -0.4F * windup(s, 0.35F) + 0.3F * follow(s, 0.35F);
                p("fore_l").xRot += -0.5F * windup(s, 0.35F);
                p("torso").xRot += 0.25F * follow(s, 0.35F);
                p("torso").yRot += -0.3F * windup(s, 0.35F) + 0.35F * follow(s, 0.35F);
            }
            float k = e.skillProgress(age);
            if (k >= 0.0F) {     // stepping out of nowhere: flung open, then gathering itself
                float jolt = 1.0F - ease(k);
                p("head").zRot += Mth.sin(k * 40.0F) * 0.5F * jolt;
                p("arm_l").zRot -= 1.0F * jolt;
                p("arm_r").zRot += 0.5F * jolt;
                p("torso").xRot += 0.35F * jolt;
            }
        }
    }

    /** A loping gait, a panting jaw, a restless tail; a bite, and a pounce with every leg flung out. */
    public static final class Hound extends CorruptedModel<OssuaryHound> {
        public Hound(ModelPart root) {
            super(root, CorruptedMeshes.ossuaryHoundParts(root));
        }

        @Override
        protected void animate(OssuaryHound e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 0.7F;
            p("front_l").xRot += Mth.cos(t) * 0.8F * a;
            p("front_r").xRot += Mth.cos(t + PI) * 0.8F * a;
            p("hind_l").xRot += Mth.cos(t + PI) * 0.8F * a;
            p("hind_r").xRot += Mth.cos(t) * 0.8F * a;
            p("front_lower_l").xRot += Math.max(0.0F, -Mth.sin(t)) * 0.7F * a;
            p("front_lower_r").xRot += Math.max(0.0F, Mth.sin(t)) * 0.7F * a;
            p("hind_shin_l").xRot += Math.max(0.0F, Mth.sin(t)) * 0.4F * a;
            p("hind_shin_r").xRot += Math.max(0.0F, -Mth.sin(t)) * 0.4F * a;
            p("body").y -= Math.abs(Mth.sin(t)) * 0.7F * a;
            p("body").xRot += Mth.sin(t * 2.0F) * 0.03F * a + Mth.sin(age * 0.08F) * 0.015F;
            p("neck").yRot += yaw * 0.5F;
            p("head").yRot += yaw * 0.3F;
            p("head").xRot += pitch * 0.5F;
            p("jaw").xRot += 0.08F + Mth.sin(age * 0.3F) * 0.06F;
            p("tail").yRot += Mth.sin(age * 0.15F) * 0.2F + Mth.sin(t) * 0.2F * a;
            p("tail_mid").yRot += Mth.sin(age * 0.15F - 0.6F) * 0.2F;
            p("tail_end").yRot += Mth.sin(age * 0.15F - 1.2F) * 0.25F;
            p("tail").xRot -= 0.2F * a;
            p("mane_0").xRot += Mth.sin(age * 0.2F) * 0.05F + 0.15F * a;

            float s = e.swingProgress(age);
            if (s >= 0.0F) {
                p("jaw").xRot += 0.9F * bump(s);
                p("neck").xRot += -0.25F * windup(s, 0.4F) + 0.35F * follow(s, 0.4F);
                p("head").xRot += 0.2F * follow(s, 0.4F);
            }
            float k = e.skillProgress(age);
            if (k >= 0.0F) {
                float b = bump(k);
                p("front_l").xRot -= 1.2F * b;
                p("front_r").xRot -= 1.2F * b;
                p("hind_l").xRot += 1.0F * b;
                p("hind_r").xRot += 1.0F * b;
                p("body").xRot -= 0.25F * Mth.sin(k * PI);
                p("jaw").xRot += 0.6F * b;
                p("tail").xRot -= 0.5F * b;
            }
        }
    }

    /** A rocking, swaying shuffle; the scythe comes down from the right, the hook is thrown from the left. */
    public static final class Penitent extends CorruptedModel<FlayedPenitent> {
        private static final String[] HOOD = {"hood_tip", "hood_end", "hood_point", "hood_last"};

        public Penitent(ModelPart root) {
            super(root, CorruptedMeshes.flayedPenitentParts(root));
        }

        @Override
        protected void animate(FlayedPenitent e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 0.55F;
            p("leg_l").xRot += Mth.cos(t) * 0.6F * a;
            p("leg_r").xRot += Mth.cos(t + PI) * 0.6F * a;
            p("skirt_front").xRot -= (0.12F + 0.15F * Math.abs(Mth.cos(t))) * a;
            p("skirt_back").xRot += 0.2F * a + Mth.sin(age * 0.07F) * 0.03F;
            p("skirt_l").zRot -= Mth.sin(t) * 0.08F * a;
            p("skirt_r").zRot -= Mth.sin(t) * 0.08F * a;
            p("hips").zRot += Mth.sin(t) * 0.06F * a;
            p("hips").y -= Math.abs(Mth.sin(t)) * 0.5F * a;
            p("torso").xRot += Mth.sin(age * 0.045F) * 0.06F + 0.06F * a;     // it rocks as it prays
            p("torso").zRot += Mth.sin(age * 0.03F) * 0.05F;
            p("hood").yRot += yaw * 0.8F;
            p("hood").xRot += pitch * 0.6F;
            for (int i = 0; i < HOOD.length; i++) {
                p(HOOD[i]).xRot += Mth.sin(age * 0.06F - i * 0.5F) * 0.07F - 0.08F * a;
            }
            p("cape").xRot += 0.18F * a + Mth.sin(age * 0.07F) * 0.04F;
            p("arm_l").xRot += -Mth.cos(t) * 0.35F * a;
            p("arm_r").xRot += Mth.cos(t) * 0.25F * a;
            p("wrist_chain").zRot += Mth.sin(age * 0.1F) * 0.15F;
            p("cord").zRot += Mth.sin(age * 0.08F + 1.0F) * 0.08F;

            float s = e.swingProgress(age);
            if (s >= 0.0F) {
                p("arm_r").xRot += -1.9F * windup(s, 0.4F) + 1.0F * follow(s, 0.4F);
                p("arm_r").yRot += -0.6F * follow(s, 0.4F);
                p("fore_r").xRot += -0.6F * windup(s, 0.4F);
                p("torso").yRot += -0.35F * windup(s, 0.4F) + 0.5F * follow(s, 0.4F);
            }
            float k = e.skillProgress(age);
            if (k >= 0.0F) {
                float release = 0.55F;
                float raise = k < release ? ease(k / release) : 0.0F;
                float thrust = k >= release && k < 0.7F ? 1.0F : 0.0F;
                float yank = k >= 0.7F ? 1.0F - ease((k - 0.7F) / 0.3F) : 0.0F;
                p("arm_l").xRot += -2.4F * raise - 1.5F * thrust + 0.7F * yank;
                p("arm_l").zRot += -0.3F * raise;
                p("torso").yRot += 0.35F * raise - 0.3F * thrust;
                p("torso").xRot += -0.15F * raise + 0.2F * yank;
            }
        }
    }

    /** She barely moves: arms like branches in a wind, pods that breathe, a head that lolls. */
    public static final class Matron extends CorruptedModel<BroodMatron> {
        public Matron(ModelPart root) {
            super(root, CorruptedMeshes.broodMatronParts(root));
        }

        @Override
        protected void animate(BroodMatron e, float walk, float a, float age, float yaw, float pitch) {
            float k = e.skillProgress(age);
            float s = e.swingProgress(age);
            float swell = bump(k);
            p("torso").zRot += Mth.sin(age * 0.04F) * 0.06F;
            p("torso").xRot += Mth.sin(age * 0.05F) * 0.04F - 0.2F * bump(s);
            p("head").yRot += yaw * 0.6F;
            p("head").xRot += pitch * 0.5F - 0.5F * swell;
            p("head").zRot += Mth.sin(age * 0.033F) * 0.12F + twitch(age, e.getId());
            for (int i = 0; i < 4; i++) {
                float side = i % 2 == 0 ? -1.0F : 1.0F;
                p("arm_" + i).zRot += Mth.sin(age * 0.05F + i) * 0.12F + side * 0.7F * swell * (i < 2 ? 1.0F : 0.5F);
                p("arm_" + i).xRot += Mth.cos(age * 0.045F + i * 1.7F) * 0.1F;
                p("elbow_" + i).zRot += Mth.sin(age * 0.07F + i * 1.3F) * 0.18F * side;
                for (int j = 0; j < 3; j++) {
                    p("finger_" + i + "_" + j).xRot += Mth.sin(age * 0.12F + i + j) * 0.15F;
                }
            }
            p("arm_2").xRot += -1.3F * bump(s);
            p("arm_3").xRot += -1.3F * bump(s);
            p("elbow_2").xRot += -0.6F * bump(s);
            p("elbow_3").xRot += -0.6F * bump(s);
            for (int i = 0; i < 7; i++) {
                p("twig_" + i).zRot += Mth.sin(age * 0.1F + i) * 0.05F;
            }
            p("hair_back").xRot += Mth.sin(age * 0.05F) * 0.03F + 0.1F * a;
            for (int i = 0; i < 18; i++) {
                ModelPart pod = p("pod_" + i);
                float breath = Mth.sin(age * 0.12F + i * 1.7F) * 0.04F + 0.12F * swell;
                pod.xScale = 1.0F + breath;
                pod.zScale = 1.0F + breath;
                pod.yScale = 1.0F + breath * 0.5F;
            }
            for (int i = 0; i < 6; i++) {
                p("root_" + i).yRot += Mth.sin(age * 0.04F + i) * 0.04F + Mth.sin(walk * 0.6F + i) * 0.2F * a;
            }
            for (int i = 0; i < 4; i++) {
                p("veil_" + i).xRot += Mth.sin(age * 0.06F + i) * 0.04F;
            }
        }
    }

    /** Six legs in a scuttle; mandibles that never stop working. */
    public static final class Brood extends CorruptedModel<Broodling> {
        public Brood(ModelPart root) {
            super(root, CorruptedMeshes.broodlingParts(root));
        }

        @Override
        protected void animate(Broodling e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 1.3F;
            for (int k = 0; k < 3; k++) {
                for (int side = 0; side < 2; side++) {
                    String n = k + (side == 0 ? "l" : "r");
                    float sgn = side == 0 ? 1.0F : -1.0F;
                    float phase = t + k * 2.1F + side * PI;
                    p("leg_" + n).yRot += Mth.cos(phase) * 0.4F * a;
                    p("leg_" + n).zRot += sgn * Math.max(0.0F, Mth.sin(phase)) * 0.35F * a + sgn * Mth.sin(age * 0.3F + k) * 0.02F;
                }
            }
            p("body").y -= Math.abs(Mth.sin(t * 2.0F)) * 0.3F * a;
            p("head").yRot += yaw * 0.5F;
            p("head").xRot += pitch * 0.4F;
            float s = e.swingProgress(age);
            float chew = Mth.sin(age * 0.45F) * 0.15F - 0.6F * bump(s);
            p("mandible_l").yRot += chew;
            p("mandible_r").yRot -= chew;
            p("head").xRot += 0.3F * bump(s);
        }
    }

    /** A heavy, rolling walk on its knuckles; a belly that breathes; a haymaker; both fists brought down. */
    public static final class Gorged extends CorruptedModel<TheGorged> {
        public Gorged(ModelPart root) {
            super(root, CorruptedMeshes.gorgedParts(root));
        }

        @Override
        protected void animate(TheGorged e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 0.4F;
            p("leg_l").xRot += Mth.cos(t) * 0.5F * a;
            p("leg_r").xRot += Mth.cos(t + PI) * 0.5F * a;
            p("shin_l").xRot += Math.max(0.0F, Mth.sin(t + 0.5F)) * 0.5F * a;
            p("shin_r").xRot += Math.max(0.0F, Mth.sin(t + PI + 0.5F)) * 0.5F * a;
            p("hips").zRot += Mth.sin(t) * 0.07F * a;
            p("hips").y -= Math.abs(Mth.sin(t)) * 0.9F * a;
            p("chest").zRot -= Mth.sin(t) * 0.06F * a;
            p("chest").xRot += Mth.sin(age * 0.05F) * 0.03F;
            float breath = Mth.sin(age * 0.05F) * 0.025F;
            p("belly").xScale = 1.0F + breath;
            p("belly").zScale = 1.0F + breath;
            p("belly").yScale = 1.0F + breath * 0.8F;
            p("arm_l").xRot += -Mth.cos(t) * 0.45F * a;
            p("arm_r").xRot += -Mth.cos(t + PI) * 0.45F * a;
            p("head").yRot += yaw * 0.6F;
            p("head").xRot += pitch * 0.4F;
            p("jaw").xRot += 0.15F + Mth.sin(age * 0.06F) * 0.1F;
            p("tongue").xRot += Mth.sin(age * 0.1F) * 0.1F;
            p("tongue_tip").xRot += Mth.sin(age * 0.1F - 0.6F) * 0.15F;
            p("chain_l").zRot += Mth.sin(age * 0.09F) * 0.1F + Mth.sin(t) * 0.2F * a;
            p("chain_r").zRot += Mth.sin(age * 0.09F + 1.0F) * 0.1F - Mth.sin(t) * 0.2F * a;
            p("loin").xRot -= 0.25F * a * Math.abs(Mth.cos(t));

            float s = e.swingProgress(age);
            if (s >= 0.0F) {
                p("arm_r").xRot += -2.0F * windup(s, 0.45F) + 0.6F * follow(s, 0.45F);
                p("arm_r").zRot += 0.3F * windup(s, 0.45F);
                p("chest").yRot += 0.3F * windup(s, 0.45F) - 0.4F * follow(s, 0.45F);
            }
            float k = e.skillProgress(age);
            if (k >= 0.0F) {
                float impact = 16.0F / 30.0F;
                float up = windup(k, impact);
                float down = follow(k, impact);
                p("arm_l").xRot += -2.8F * up + 0.5F * down;
                p("arm_r").xRot += -2.8F * up + 0.5F * down;
                p("chest").xRot += -0.35F * up + 0.55F * down;
                p("head").xRot += 0.3F * down;
                p("jaw").xRot += 0.8F * up;
            }
        }
    }

    /** Wings beating in the air, folded along its back when it lands; a dive with everything swept back. */
    public static final class Kite extends CorruptedModel<CarrionKite> {
        public Kite(ModelPart root) {
            super(root, CorruptedMeshes.carrionKiteParts(root));
        }

        @Override
        protected void animate(CarrionKite e, float walk, float a, float age, float yaw, float pitch) {
            boolean perched = e.onGround();
            float k = e.skillProgress(age);
            float dive = k >= 0.0F ? bump(Math.min(1.0F, k * 1.5F)) : (e.isDiving() ? 1.0F : 0.0F);
            float beat = perched ? 0.0F : Mth.sin(age * 0.55F) * (1.0F - dive);
            for (int side = 0; side < 2; side++) {
                String n = side == 0 ? "l" : "r";
                float sgn = side == 0 ? 1.0F : -1.0F;
                ModelPart wing = p("wing_" + n);
                ModelPart mid = p("wing_" + n + "_mid");
                ModelPart tip = p("wing_" + n + "_tip");
                wing.zRot += -sgn * (beat * 0.65F);
                mid.zRot += -sgn * (Mth.sin(age * 0.55F - 0.6F) * 0.35F * (perched ? 0.0F : 1.0F - dive));
                tip.zRot += -sgn * (Mth.sin(age * 0.55F - 1.2F) * 0.3F * (perched ? 0.0F : 1.0F - dive));
                if (perched) {
                    wing.yRot += -sgn * 1.4F;
                    wing.zRot += sgn * 0.35F;
                    mid.yRot += -sgn * 0.3F;
                    tip.yRot += -sgn * 0.2F;
                }
                wing.yRot += -sgn * 0.9F * dive;
                mid.yRot += -sgn * 0.5F * dive;
                p("leg_" + n).xRot += perched ? Mth.cos(walk * 0.9F + side * PI) * 0.6F * a : 0.9F;
            }
            p("body").xRot += 0.55F * dive + (perched ? 0.0F : Mth.sin(age * 0.55F + 0.8F) * 0.04F);
            p("body").y += beat * -0.6F;
            p("neck").xRot += Mth.sin(age * 0.07F) * 0.06F - 0.3F * dive;
            p("neck_mid").xRot += 0.2F * dive;
            p("head").yRot += yaw * 0.6F;
            p("head").xRot += pitch * 0.5F;
            p("tail").xRot += -0.25F * dive + Mth.sin(age * 0.2F) * 0.05F;
            float s = e.swingProgress(age);
            p("jaw").xRot += 0.15F + 0.7F * bump(s) + Mth.sin(age * 0.13F) * 0.05F;
            p("neck").xRot += 0.4F * follow(s, 0.3F) - 0.3F * windup(s, 0.3F);
        }
    }

    /** It moves on its three legs only when unseen, its head lolling and its scissors snipping; watched, it is a dummy. */
    public static final class Fitted extends CorruptedModel<TheFitted> {
        public Fitted(ModelPart root) {
            super(root, CorruptedMeshes.theFittedParts(root));
        }

        @Override
        protected void animate(TheFitted e, float walk, float a, float age, float yaw, float pitch) {
            boolean still = e.isWatched();
            float t = walk * 0.9F;
            for (int k = 0; k < 3; k++) {
                float ph = t + k * 2.09F;
                p("leg_" + k).xRot += Mth.sin(ph) * 0.45F * a;
                p("leg_" + k).zRot += Mth.cos(ph) * 0.25F * a;
                p("knee_" + k).xRot += Math.max(0.0F, Mth.sin(ph + 0.8F)) * 0.4F * a;
            }
            p("stand").y -= Math.abs(Mth.sin(t * 1.5F)) * 0.5F * a;
            float s = e.swingProgress(age);
            if (!still) {
                p("head").zRot += Mth.sin(age * 0.05F) * 0.25F + twitch(age, e.getId()) * 2.0F;
                p("head").xRot += pitch * 0.4F + Mth.sin(age * 0.031F) * 0.1F;
                p("head").yRot += yaw * 0.5F;
                p("torso").yRot += Mth.sin(t) * 0.12F * a;
                for (int k = 0; k < 4; k++) {
                    p("skirt_" + k).xRot += (k == 1 ? 1 : -1) * 0.12F * a;
                }
                p("arm_l").xRot += Mth.cos(t) * 0.4F * a;
                p("arm_r").xRot += -Mth.cos(t) * 0.4F * a;
                p("tape").zRot += Mth.sin(age * 0.09F) * 0.05F;
            }
            float snip = still ? 0.0F : Math.abs(Mth.sin(age * 0.45F)) * 0.35F;
            if (s >= 0.0F) {
                p("arm_l").xRot += -2.3F * windup(s, 0.3F) + 0.6F * follow(s, 0.3F);
                p("fore_l").xRot += -0.5F * windup(s, 0.3F);
                snip = 0.6F * windup(s, 0.3F);
            }
            p("blade_a").zRot += snip;
            p("blade_b").zRot -= snip;
        }
    }

    /** It sways as it sings; for the scream it throws its head back, breathes in, and lets go. */
    public static final class Singer extends CorruptedModel<Cantor> {
        public Singer(ModelPart root) {
            super(root, CorruptedMeshes.cantorParts(root));
        }

        @Override
        protected void animate(Cantor e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 0.6F;
            p("leg_l").xRot += Mth.cos(t) * 0.5F * a;
            p("leg_r").xRot += Mth.cos(t + PI) * 0.5F * a;
            p("cassock_0").xRot -= 0.15F * a * Math.abs(Mth.cos(t));
            p("cassock_1").xRot += 0.15F * a;
            p("surplice_0").xRot -= 0.12F * a;
            p("surplice_1").xRot += 0.12F * a + Mth.sin(age * 0.06F) * 0.03F;
            p("hips").y -= Math.abs(Mth.sin(t)) * 0.4F * a;
            p("torso").zRot += Mth.sin(age * 0.04F) * 0.04F;
            p("neck").zRot += Mth.sin(age * 0.045F) * 0.08F;
            p("head").zRot += Mth.sin(age * 0.045F - 0.5F) * 0.1F;
            p("head").yRot += yaw * 0.5F;
            p("jaw").xRot += Mth.sin(age * 0.08F) * 0.08F;
            p("arm_l").xRot += -Mth.cos(t) * 0.3F * a;
            p("arm_r").xRot += Mth.cos(t) * 0.2F * a;
            p("hymnal").xRot += Mth.sin(age * 0.09F) * 0.12F;
            float k = e.skillProgress(age);
            if (k >= 0.0F) {
                float release = 0.6F;
                float breathe = windup(k, release);
                float cry = follow(k, release);
                p("neck").xRot += -0.25F * breathe + 0.35F * cry;
                p("neck_mid").xRot += -0.2F * breathe + 0.25F * cry;
                p("head").xRot += -0.5F * breathe + 0.7F * cry;
                p("jaw").xRot += 0.3F * breathe + 0.5F * cry;
                p("torso").xRot += -0.15F * breathe + 0.25F * cry;
                p("arm_l").zRot += -0.9F * breathe - 0.5F * cry;
                p("arm_r").zRot += 0.9F * breathe + 0.5F * cry;
            }
        }
    }

    /** A wave down its length as its arms walk it along; feelers that never rest; a lunging bite. */
    public static final class Crawler extends CorruptedModel<GloamCrawler> {
        public Crawler(ModelPart root) {
            super(root, CorruptedMeshes.gloamCrawlerParts(root));
        }

        @Override
        protected void animate(GloamCrawler e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 1.0F;
            for (int k = 0; k < 6; k++) {
                p("seg_" + k).yRot += Mth.sin(t - k * 0.8F) * 0.12F * a + Mth.sin(age * 0.05F - k * 0.6F) * 0.03F;
                p("seg_" + k).xRot += Mth.sin(t * 2.0F - k * 0.9F) * 0.03F * a;
                for (int side = 0; side < 2; side++) {
                    String n = k + (side == 0 ? "l" : "r");
                    float ph = t * 1.4F + k * 1.1F + side * PI;
                    p("arm_" + n).xRot += Mth.sin(ph) * 0.5F * a;
                    p("fore_" + n).xRot += Math.max(0.0F, Mth.cos(ph)) * 0.3F * a;
                }
            }
            p("head").yRot += yaw * 0.4F;
            p("head").xRot += pitch * 0.3F;
            p("feeler_l").xRot += Mth.sin(age * 0.21F) * 0.25F;
            p("feeler_r").xRot += Mth.sin(age * 0.19F + 1.3F) * 0.25F;
            p("feeler_l_tip").xRot += Mth.sin(age * 0.3F) * 0.3F;
            p("feeler_r_tip").xRot += Mth.sin(age * 0.27F + 0.7F) * 0.3F;
            p("tail").yRot += Mth.sin(age * 0.1F) * 0.2F;
            float s = e.swingProgress(age);
            p("jaw").xRot += 0.1F + Mth.sin(age * 0.5F) * 0.06F + 0.8F * bump(s);
            p("head").xRot += 0.35F * follow(s, 0.3F) - 0.2F * windup(s, 0.3F);
        }
    }

    /** She glides, her veils stirring; a shard slashes from her right hand; splitting, she flings her arms wide. */
    public static final class Widow extends CorruptedModel<MirrorWidow> {
        public Widow(ModelPart root) {
            super(root, CorruptedMeshes.mirrorWidowParts(root));
        }

        @Override
        protected void animate(MirrorWidow e, float walk, float a, float age, float yaw, float pitch) {
            float t = walk * 0.5F;
            p("skirt").zRot += Mth.sin(t) * 0.04F * a;
            p("skirt").y -= Mth.sin(age * 0.06F) * 0.25F;
            p("torso").xRot += 0.08F * a + Mth.sin(age * 0.05F) * 0.02F;
            p("head").yRot += yaw * 0.7F;
            p("head").xRot += pitch * 0.5F;
            p("head").zRot += Mth.sin(age * 0.04F) * 0.1F + twitch(age, e.getId());
            p("veil_back").xRot += 0.15F * a + Mth.sin(age * 0.07F) * 0.05F;
            p("chatelaine").zRot += Mth.sin(age * 0.08F) * 0.12F;
            p("arm_l").xRot += -Mth.cos(t) * 0.2F * a + Mth.sin(age * 0.05F) * 0.04F;
            p("arm_r").xRot += Mth.cos(t) * 0.2F * a - Mth.sin(age * 0.05F) * 0.04F;
            float s = e.swingProgress(age);
            if (s >= 0.0F) {
                p("arm_r").xRot += -2.0F * windup(s, 0.35F) + 0.6F * follow(s, 0.35F);
                p("arm_r").yRot += -0.5F * follow(s, 0.35F);
                p("torso").yRot += -0.3F * windup(s, 0.35F) + 0.4F * follow(s, 0.35F);
            }
            float k = e.skillProgress(age);
            if (k >= 0.0F) {
                float b = bump(k);
                p("arm_l").zRot -= 1.2F * b;
                p("arm_r").zRot += 1.2F * b;
                p("head").zRot += Mth.sin(k * 30.0F) * 0.4F * b;
            }
        }
    }
}
