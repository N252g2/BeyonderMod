package io.github.n252g2.beyonder.anim;


import static io.github.n252g2.beyonder.anim.Motion.TAU;

/**
 * Turns a body's {@link Motion} and {@link Bearing} into a {@link Pose}: how it stands and breathes,
 * walks, runs and sprints (forwards, backwards and sideways), sneaks, jumps, falls and lands,
 * wades, treads water, swims and crawls, climbs, rides, glides, sleeps, eats and drinks, carries a
 * light, flinches, swaps what it holds, follows its own gaze, and fidgets while it waits. All of it
 * plain arithmetic on the state, so the same code runs in the game and in tools/anim.
 */
public final class BodyAnimator {
    private BodyAnimator() {}

    /**
     * @param s    the body's state for this frame ({@link Motion#sample})
     * @param b    how it carries itself
     * @param time a steady clock in ticks (breathing and other idle life)
     * @param p    filled in
     */
    public static void animate(Motion.State s, Bearing b, float time, Pose p) {
        p.clear();
        float[] R = p.rightArm, L = p.leftArm;

        // ------------------------------------------------------------ standing: the bearing at rest
        float[] rest = b.rest;
        if (s.leftHanded) {
            Pose.set(R, rest[3], -rest[4], -rest[5]);
            Pose.set(L, rest[0], -rest[1], -rest[2]);
        } else {
            Pose.set(R, rest[0], rest[1], rest[2]);
            Pose.set(L, rest[3], rest[4], rest[5]);
        }
        float torso = b.lean + (sneakLean(b) - b.lean) * s.sneak;
        p.body[0] = torso;
        p.head[0] = b.headPitch;
        p.head[2] = b.headRoll;
        feet(b, p);

        // breathing, and the slow shift of weight from one foot to the other
        float breath = sin(time * TAU / 70.0F);
        float settle = (1.0F - s.walk) * (1.0F - s.air);
        p.body[0] -= 0.014F * breath * settle;
        p.head[0] += 0.012F * breath * settle;
        R[2] += 0.018F * breath;
        L[2] -= 0.018F * breath;
        float shift = sin(time * TAU / 190.0F) * idleSway(b) * settle * (1.0F - s.sneak);
        p.rootX += 0.018F * shift;
        p.rootRoll += 0.02F * shift;
        p.rightLeg[2] -= 0.02F * shift;
        p.leftLeg[2] -= 0.02F * shift;
        p.rightLift += Math.max(0.0F, -shift) * 0.4F;
        p.leftLift += Math.max(0.0F, shift) * 0.4F;

        // ------------------------------------------------------------ the stride
        float w = s.walk * (1.0F - s.air) * (1.0F - s.swim) * (1.0F - s.crawl) * (1.0F - s.climb) * (1.0F - s.ride)
                * (1.0F - s.fly) * (1.0F - s.sleep) * (1.0F - s.tread);
        Bearing.Gait g = blend(b.walk, b.run, s.run);
        float slow = 0.5F + 0.5F * Motion.clamp(s.speed / 0.2F);
        float stride = g.stride() * slow * (1.0F - 0.3F * s.back) * (1.0F - 0.3F * s.sneak) * (1.0F - 0.3F * s.wade);
        float c = cos(s.phase), sn = sin(s.phase);
        // walking, the feet come in under the body: no turned-out toes (a turned leg would swing its foot sideways) and less spread
        p.rightLeg[1] *= 1.0F - w;
        p.leftLeg[1] *= 1.0F - w;
        p.rightLeg[2] *= 1.0F - 0.7F * w;
        p.leftLeg[2] *= 1.0F - 0.7F * w;
        // straight sideways the feet shuffle (one steps out, the other closes up); otherwise they swing along the way they're going
        float shuffle = Motion.clamp((Math.abs(s.side) - 0.9F) / 0.08F);
        float along = 1.0F - shuffle;
        p.rightLeg[0] += stride * c * w * along;
        p.leftLeg[0] -= stride * c * w * along;
        p.rightLeg[1] += s.legYaw * w * along;
        p.leftLeg[1] += s.legYaw * w * along;
        float dir = Math.signum(s.side) * (s.back > 0.5F ? -1.0F : 1.0F), step = 0.2F * slow * w * shuffle;
        p.rightLeg[2] += dir * step * (0.5F + 0.5F * sn);
        p.leftLeg[2] += dir * step * (0.5F - 0.5F * sn);
        p.rightLeg[2] -= g.narrow() * w * along;
        p.leftLeg[2] += g.narrow() * w * along;
        float lift = (1.0F + 2.0F * s.run + 1.6F * s.sneak + 3.0F * s.wade) * w;
        p.rightLift += lift * Math.max(0.0F, along * sn + shuffle * c);
        p.leftLift += lift * Math.max(0.0F, -(along * sn + shuffle * c));
        p.body[1] -= g.twist() * c * w;
        p.rootRoll -= g.sway() * sn * w;
        p.rootRoll += s.legYaw * 0.04F * w;
        p.rootY += g.bounce() * (Math.abs(sn) - 0.6F) * w;
        p.rootPitch += (g.lean() - 0.06F * s.back) * w + s.lean * (1.0F - s.air);

        // the arms: each either keeps the bearing's place for it, swings, carries something or holds up a light
        float keep = b.keepRest * (1.0F - s.run) * (1.0F - 0.5F * s.sneak);
        float swing = g.armSwing() * slow * (1.0F - 0.5F * s.sneak) * w;
        arm(R, true, s.holdR, s.torchR, s.lanternR, keep, swing, -c, g, w, torso, b);
        arm(L, false, s.holdL, s.torchL, s.lanternL, keep, swing, c, g, w, torso, b);
        R[0] += 0.35F * s.sneak;
        L[0] += 0.35F * s.sneak;

        // ------------------------------------------------------------ a fidget while standing about
        if (s.fidget >= 0 && s.fidgetW > 0.0F) {
            Fidget f = Fidget.values()[s.fidget];
            if (s.leftHanded) {
                p.mirror();
                f.apply(p, s.fidgetT, s.fidgetW);
                p.mirror();
            } else {
                f.apply(p, s.fidgetT, s.fidgetW);
            }
        }

        // ------------------------------------------------------------ turning on the spot
        float tw = (1.0F - w) * Motion.clamp(Math.abs(s.turn) / 5.0F) * (1.0F - s.air) * (1.0F - s.ride) * (1.0F - s.swim)
                * (1.0F - s.climb) * (1.0F - s.sleep);
        if (tw > 0.0F) {
            float tp = s.turnPhase;
            p.rightLeg[0] += 0.16F * sin(tp) * tw;
            p.leftLeg[0] -= 0.16F * sin(tp) * tw;
            p.rightLift += 1.4F * Math.max(0.0F, cos(tp)) * tw;
            p.leftLift += 1.4F * Math.max(0.0F, -cos(tp)) * tw;
            p.body[1] += Motion.clamp(s.turn * 0.015F, -0.2F, 0.2F) * tw;
        }

        // ------------------------------------------------------------ in the air
        float air = s.air;
        if (air > 0.0F) {
            float lead = s.jumpLead, rise = s.rising;
            float[] tuckR = {lead > 0 ? -0.75F : 0.35F, 0, 0.05F}, tuckL = {lead > 0 ? 0.35F : -0.75F, 0, -0.05F};
            float liftR = lead > 0 ? 3.5F : 1.0F, liftL = lead > 0 ? 1.0F : 3.5F;
            float[] dropR = {-0.1F, 0, 0.07F}, dropL = {0.12F, 0, -0.07F};
            mix(p.rightLeg, lerp3(rise, dropR, tuckR), air);
            mix(p.leftLeg, lerp3(rise, dropL, tuckL), air);
            p.rightLift += (liftR * rise) * air;
            p.leftLift += (liftL * rise) * air;
            float armUp = 1.0F - 0.5F * b.keepRest;
            mix(R, lerp3(rise, new float[] {-0.35F, 0, 0.42F}, new float[] {-0.55F, 0, 0.2F}), air * armUp);
            mix(L, lerp3(rise, new float[] {-0.35F, 0, -0.42F}, new float[] {-0.55F, 0, -0.2F}), air * armUp);
            p.body[0] += (0.1F * rise - 0.05F * (1.0F - rise)) * air;
            if (s.flail > 0.0F) {
                float f = s.flail, t = time * 0.8F;
                mix(R, new float[] {-1.6F + 1.3F * sin(t), 0, 0.9F}, f);
                mix(L, new float[] {-1.6F + 1.3F * sin(t + (float) Math.PI), 0, -0.9F}, f);
                mix(p.rightLeg, new float[] {0.45F * sin(t * 0.75F), 0, 0.12F}, f);
                mix(p.leftLeg, new float[] {-0.45F * sin(t * 0.75F), 0, -0.12F}, f);
                p.head[0] -= 0.3F * f;
            }
        }

        // ------------------------------------------------------------ landing: a give at the knees
        if (s.land > 0.0F) {
            float d = s.land;
            float drop = 2.4F * d;
            p.rootY -= drop / 16.0F;
            p.rightLift += drop;
            p.leftLift += drop;
            p.rightLeg[0] -= 0.15F * d;
            p.leftLeg[0] -= 0.15F * d;
            p.body[0] += 0.3F * d;
            R[0] -= 0.3F * d;
            L[0] -= 0.3F * d;
            R[2] += 0.2F * d;
            L[2] -= 0.2F * d;
            p.head[0] += 0.12F * d;
        }

        // ------------------------------------------------------------ water
        if (s.wade > 0.0F) {
            float ww = s.wade;
            float bob = sin(time * 0.12F) * 0.08F;
            mix(R, new float[] {-0.35F + bob, -0.1F, 0.5F}, ww);
            mix(L, new float[] {-0.35F - bob, 0.1F, -0.5F}, ww);
            p.body[0] += 0.1F * ww;
        }
        if (s.tread > 0.0F) {
            float tr = s.tread, sp = s.swimPhase, up = Motion.clamp((s.rising - 0.5F) * 3.0F);
            float sweep = 0.4F * sin(sp);
            float out = 1.05F + 0.25F * cos(sp) - up * (0.45F + 0.45F * cos(sp));
            mix(R, new float[] {-0.3F, sweep, out}, tr);
            mix(L, new float[] {-0.3F, -sweep, -out}, tr);
            mix(p.rightLeg, new float[] {-0.3F + 0.4F * sin(sp), 0, 0.08F}, tr);
            mix(p.leftLeg, new float[] {-0.3F + 0.4F * sin(sp + (float) Math.PI), 0, -0.08F}, tr);
            p.rightLift += 2.0F * Math.max(0.0F, -sin(sp)) * tr;
            p.leftLift += 2.0F * Math.max(0.0F, sin(sp)) * tr;
            p.rootY += 0.03F * sin(sp) * tr;
            p.head[0] -= 0.15F * tr;
        }
        if (s.swim > 0.0F) {
            float sw = s.swim, sp = s.swimPhase;
            mix(R, crawlStroke(sp, true), sw);
            mix(L, crawlStroke(sp + (float) Math.PI, false), sw);
            mix(p.rightLeg, new float[] {0.3F * sin(sp * 3.0F), 0, 0.05F}, sw);
            mix(p.leftLeg, new float[] {-0.3F * sin(sp * 3.0F), 0, -0.05F}, sw);
            p.body[0] -= torso * sw;
        }
        if (s.crawl > 0.0F) {
            float cw = s.crawl, sp = s.swimPhase;
            mix(R, new float[] {-2.75F + 0.35F * sin(sp), 0, 0.55F + 0.15F * cos(sp)}, cw);
            mix(L, new float[] {-2.75F - 0.35F * sin(sp), 0, -0.55F + 0.15F * cos(sp)}, cw);
            float kr = 0.5F + 0.5F * sin(sp), kl = 0.5F - 0.5F * sin(sp);
            mix(p.rightLeg, new float[] {-0.1F * kr, 0, 0.2F + 0.3F * kr}, cw);
            mix(p.leftLeg, new float[] {-0.1F * kl, 0, -0.2F - 0.3F * kl}, cw);
            p.body[0] -= torso * cw;
        }

        // ------------------------------------------------------------ a ladder: hand over hand, facing the rungs
        if (s.climb > 0.0F) {
            float cl = s.climb, cp = s.climbPhase, k = sin(cp);
            mix(R, new float[] {-2.6F - 0.35F * k, 0, 0.1F}, cl);
            mix(L, new float[] {-2.6F + 0.35F * k, 0, -0.1F}, cl);
            mix(p.rightLeg, new float[] {-0.1F - 0.55F * Math.max(0.0F, -k), 0, 0.04F}, cl);
            mix(p.leftLeg, new float[] {-0.1F - 0.55F * Math.max(0.0F, k), 0, -0.04F}, cl);
            p.rightLift += 3.0F * Math.max(0.0F, -k) * cl;
            p.leftLift += 3.0F * Math.max(0.0F, k) * cl;
            p.body[0] += (0.06F - torso) * cl;
            p.head[0] -= 0.12F * cl;
            p.rootYaw += s.ladder * cl;
            p.head[1] -= (float) Math.toRadians(s.ladder * cl); // the eyes stay where they were looking
        }

        // ------------------------------------------------------------ seated on something
        if (s.ride > 0.0F) {
            ride(s, b, p, s.ride);
        }

        // ------------------------------------------------------------ gliding
        if (s.fly > 0.0F) {
            float fw = s.fly, bank = Motion.clamp(s.turn * 0.02F, -0.35F, 0.35F), flutter = 0.05F * sin(time * 0.35F);
            mix(R, new float[] {0.25F + flutter, 0, 1.15F + bank}, fw);
            mix(L, new float[] {0.25F - flutter, 0, -1.15F + bank}, fw);
            mix(p.rightLeg, new float[] {0.06F + flutter, 0, -0.03F}, fw);
            mix(p.leftLeg, new float[] {0.06F - flutter, 0, 0.03F}, fw);
            p.body[0] -= torso * fw;
        }

        // ------------------------------------------------------------ asleep
        if (s.sleep > 0.0F) {
            float sl = s.sleep, drift = sin(time * TAU / 90.0F);
            mix(R, new float[] {0.0F, 0, 0.06F + 0.02F * drift}, sl);
            mix(L, new float[] {0.0F, 0, -0.06F - 0.02F * drift}, sl);
            mix(p.rightLeg, new float[] {0, 0, 0.02F}, sl);
            mix(p.leftLeg, new float[] {0, 0, -0.02F}, sl);
            p.body[0] = (p.body[0] - torso) * (1.0F - sl) + 0.015F * drift * sl;
            p.head[1] += 0.25F * sl;
            p.head[0] = p.head[0] * (1.0F - sl);
            p.rightLift *= 1.0F - sl;
            p.leftLift *= 1.0F - sl;
        }

        // ------------------------------------------------------------ eating and drinking
        float busyBody = 1.0F - Math.max(s.swim, Math.max(s.crawl, s.climb));
        if (s.eat > 0.0F || s.drink > 0.0F) {
            float[] arm = s.useRight ? R : L;
            boolean right = s.useRight;
            float chew = sin(s.chew * 1.3F);
            float[] mouth = Pose.reach(right, right ? -0.5F : 0.5F, -1.0F, -6.5F);
            mouth[0] += 0.1F * chew;
            mix(arm, mouth, s.eat * busyBody);
            float[] sip = Pose.reach(right, right ? -0.5F : 0.5F, -2.5F, -6.0F);
            sip[0] -= 0.25F;
            mix(arm, sip, s.drink * busyBody);
            p.head[0] += (0.12F + 0.06F * chew) * s.eat * busyBody - 0.35F * s.drink * busyBody;
        }

        // ------------------------------------------------------------ a flinch, and the dip of changing what's in hand
        if (s.hurt > 0.0F) {
            float h = s.hurt, side = s.hurtSide;
            p.body[0] -= 0.22F * h;
            p.body[1] += 0.25F * h * side;
            p.rootPitch -= 0.06F * h;
            p.head[0] -= 0.3F * h;
            p.head[2] += 0.15F * h * side;
            R[0] -= 0.35F * h;
            R[2] += 0.35F * h;
            L[0] -= 0.35F * h;
            L[2] -= 0.35F * h;
            p.rightLeg[0] += 0.15F * h;
            p.leftLeg[0] -= 0.1F * h;
        }
        if (s.equip > 0.0F) {
            float[] arm = s.leftHanded ? L : R;
            arm[0] += 0.75F * s.equip;
            p.body[1] += (s.leftHanded ? -0.08F : 0.08F) * s.equip;
        }

        // ------------------------------------------------------------ following the gaze
        float share = (1.0F - s.swim) * (1.0F - s.crawl) * (1.0F - s.fly) * (1.0F - s.sleep) * (1.0F - s.climb) * (1.0F - s.ride * 0.5F);
        float yaw = (float) Math.toRadians(Motion.clamp(s.headYaw, -75.0F, 75.0F));
        float pitch = (float) Math.toRadians(Motion.clamp(s.headPitch, -80.0F, 80.0F));
        p.body[1] += yaw * 0.2F * share;
        p.head[1] -= yaw * 0.2F * share;
        p.body[0] += pitch * 0.1F * share;
        p.head[0] -= pitch * 0.1F * share;
        // keep the eyes on the horizon when the whole body pitches
        p.head[0] -= p.rootPitch * 0.8F;

        // planted feet: when the root sinks, the knees take it
        float ground = (1.0F - s.air) * (1.0F - s.swim) * (1.0F - s.crawl) * (1.0F - s.ride) * (1.0F - s.fly) * (1.0F - s.sleep)
                * (1.0F - s.tread);
        if (p.rootY < 0.0F) {
            float sink = -p.rootY * 16.0F * ground;
            p.rightLift += sink;
            p.leftLift += sink;
        }
        // root moves don't suit a body the game has laid flat
        float flat = Math.max(Math.max(s.swim, s.crawl), Math.max(s.fly, s.sleep));
        p.rootPitch *= 1.0F - flat;
        p.rootRoll *= 1.0F - flat;
        p.rootX *= 1.0F - flat;
        p.rootY *= 1.0F - Math.max(flat, 0.0F);
        p.rightLift = Math.max(0.0F, Math.min(6.0F, p.rightLift));
        p.leftLift = Math.max(0.0F, Math.min(6.0F, p.leftLift));

        view(s, b, time, breath, w, p);
    }

    // ------------------------------------------------------------------ pieces

    /** One arm while standing or walking: its rest place, a swing, something carried, a light held up. */
    private static void arm(float[] a, boolean right, float hold, float torch, float lantern, float keep, float swing, float phase,
            Bearing.Gait g, float w, float torso, Bearing b) {
        float side = right ? 1.0F : -1.0F;
        // the rest place follows the torso's lean, as hands clasped at the back or folded in front would
        a[0] += torso * b.keepRest;
        float[] natural = {g.pump() * w + swing * phase, 0.0F, side * (0.06F + g.armOut() * w)};
        // a small sway that carries through even when the hands stay put
        float[] held = {a[0] + 0.06F * phase * w * keep, a[1], a[2]};
        float[] walking = lerp3(1.0F - keep, held, natural);
        mix(a, walking, w);
        // something in this hand: carried a little forward, swinging less (as the game does it)
        if (hold > 0.0F) {
            mix(a, new float[] {-0.31F + 0.5F * swing * phase, 0.0F, side * 0.06F}, hold);
        }
        if (torch > 0.0F) {
            mix(a, new float[] {-1.05F + 0.06F * swing * phase, side * -0.12F, side * 0.05F}, torch);
        }
        if (lantern > 0.0F) {
            mix(a, new float[] {-0.6F + 0.08F * swing * phase, side * 0.05F, side * 0.14F}, lantern);
        }
    }

    /** The front crawl: a long pull under the body, then the arm swung round over the water. */
    private static float[] crawlStroke(float phase, boolean right) {
        float u = phase / TAU;
        u -= (float) Math.floor(u);
        float side = right ? 1.0F : -1.0F;
        if (u < 0.55F) {
            float k = smooth(u / 0.55F);
            return new float[] {-3.0F + 2.85F * k, 0.0F, side * (0.2F + 0.1F * sin(k * (float) Math.PI))};
        }
        float k = smooth((u - 0.55F) / 0.45F);
        return new float[] {-0.15F - 2.85F * k, 0.0F, side * (0.25F + 1.1F * sin(k * (float) Math.PI))};
    }

    private static void ride(Motion.State s, Bearing b, Pose p, float rw) {
        float spd = Motion.clamp(s.rideSpeed / 0.3F), rp = s.ridePhase;
        float[] R = p.rightArm, L = p.leftArm;
        float spread, legX;
        switch (s.vehicle) {
            case Motion.HORSE -> {
                spread = 0.45F;
                legX = -1.15F;
            }
            case Motion.BOAT, Motion.CART -> {
                spread = 0.12F;
                legX = -1.42F;
            }
            default -> {
                spread = 0.25F;
                legX = -1.4F;
            }
        }
        if (s.vehicle != Motion.HORSE) {
            spread *= switch (b) {
                case LADY -> 0.2F;
                case GENTLEMAN -> 0.8F;
                case DOCKHAND -> 2.2F;
                default -> 1.0F;
            };
        }
        if (s.vehicle == Motion.HORSE) {
            // astride: legs down the horse's flanks rather than stuck out in front
            mix(p.rightLeg, new float[] {-0.55F, 0.0F, 0.42F}, rw);
            mix(p.leftLeg, new float[] {-0.55F, 0.0F, -0.42F}, rw);
        } else {
            mix(p.rightLeg, new float[] {legX, spread, 0.05F}, rw);
            mix(p.leftLeg, new float[] {legX, -spread, -0.05F}, rw);
        }
        p.rightLift *= 1.0F - rw;
        p.leftLift *= 1.0F - rw;
        float[] rArm, lArm;
        if (s.vehicle == Motion.HORSE) {
            float jog = 0.08F * sin(rp) * spd;
            rArm = new float[] {-0.8F + jog, -0.15F, 0.0F};
            lArm = new float[] {-0.8F + jog, 0.15F, 0.0F};
            p.rootY += 0.035F * sin(2.0F * rp) * spd * rw;
            p.rootPitch += 0.04F * sin(rp) * spd * rw;
            p.body[0] += 0.12F * spd * rw;
        } else if (s.vehicle == Motion.BOAT && spd > 0.05F) {
            float pull = sin(rp);
            rArm = new float[] {-1.05F - 0.45F * pull, -0.2F, 0.15F};
            lArm = new float[] {-1.05F - 0.45F * pull, 0.2F, -0.15F};
            p.body[0] += 0.1F * pull * spd * rw;
        } else {
            // hands resting on the knees
            rArm = new float[] {-0.75F, -0.12F, 0.04F};
            lArm = new float[] {-0.75F, 0.12F, -0.04F};
        }
        mix(R, rArm, rw);
        mix(L, lArm, rw);
    }

    /** The first-person hands' sway: breathing, the stride, strafing, turning, jumps and landings, flinches. */
    private static void view(Motion.State s, Bearing b, float time, float breath, float w, Pose p) {
        float[] v = p.view;
        float k = switch (b) {
            case GENTLEMAN -> 0.75F;
            case LADY -> 0.85F;
            case DOCKHAND -> 1.25F;
            case SCHOLAR -> 0.9F;
            default -> 1.0F;
        };
        v[1] += 0.004F * breath;
        v[5] += 1.4F * sin(s.phase) * w * (1.0F + s.run);
        v[1] -= 0.02F * s.run * w;
        v[2] += 0.025F * s.run * w;
        v[5] -= s.legYaw * 5.0F * w;
        v[0] -= Motion.clamp(s.turn * 0.0025F, -0.04F, 0.04F);
        v[4] += Motion.clamp(s.turn * 0.2F, -4.0F, 4.0F);
        v[1] += (0.5F - s.rising) * 0.05F * s.air;
        v[1] -= 0.08F * s.land;
        v[3] -= 6.0F * s.land;
        v[1] -= 0.025F * s.sneak;
        v[1] += 0.03F * sin(s.climbPhase) * s.climb;
        v[5] += 5.0F * s.hurt * s.hurtSide;
        v[1] -= 0.03F * s.hurt;
        for (int i = 0; i < 6; i++) {
            v[i] *= k;
        }
    }

    // ------------------------------------------------------------------ bearing details

    private static float sneakLean(Bearing b) {
        return switch (b) {
            case GENTLEMAN -> 0.4F;
            case LADY -> 0.45F;
            case DOCKHAND -> 0.55F;
            case SCHOLAR -> 0.6F;
            default -> 0.5F;
        };
    }

    private static float idleSway(Bearing b) {
        return switch (b) {
            case GENTLEMAN -> 0.35F;
            case LADY -> 0.6F;
            case DOCKHAND -> 1.4F;
            case SCHOLAR -> 0.7F;
            default -> 1.0F;
        };
    }

    /** How the feet stand: apart or together, toes turned out, one a little ahead. */
    private static void feet(Bearing b, Pose p) {
        float spread = b.spread, toes, ahead = 0.0F;
        switch (b) {
            case GENTLEMAN -> toes = 0.12F;
            case LADY -> {
                toes = 0.22F;
                ahead = -0.08F;
            }
            case DOCKHAND -> toes = 0.22F;
            case SCHOLAR -> toes = 0.08F;
            default -> toes = 0.08F;
        }
        p.rightLeg[2] = spread;
        p.leftLeg[2] = -spread;
        p.rightLeg[1] = toes;
        p.leftLeg[1] = -toes;
        p.rightLeg[0] = ahead;
        p.leftLeg[0] = -ahead * 0.3F;
    }

    // ------------------------------------------------------------------ helpers

    private static Bearing.Gait blend(Bearing.Gait a, Bearing.Gait c, float t) {
        return new Bearing.Gait(l(a.stride(), c.stride(), t), l(a.armSwing(), c.armSwing(), t), l(a.bounce(), c.bounce(), t),
                l(a.sway(), c.sway(), t), l(a.twist(), c.twist(), t), l(a.cadence(), c.cadence(), t), l(a.lean(), c.lean(), t),
                l(a.pump(), c.pump(), t), l(a.armOut(), c.armOut(), t), l(a.narrow(), c.narrow(), t));
    }

    private static void mix(float[] a, float[] to, float w) {
        if (w <= 0.0F) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            a[i] += (to[i] - a[i]) * w;
        }
    }

    private static float[] lerp3(float t, float[] a, float[] c) {
        return new float[] {l(a[0], c[0], t), l(a[1], c[1], t), l(a[2], c[2], t)};
    }

    private static float l(float a, float c, float t) {
        return a + (c - a) * t;
    }

    static float sin(float v) {
        return (float) Math.sin(v);
    }

    static float cos(float v) {
        return (float) Math.cos(v);
    }

    public static float smooth(float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3.0F - 2.0F * t);
    }
}
