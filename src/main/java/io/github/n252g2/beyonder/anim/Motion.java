package io.github.n252g2.beyonder.anim;

import java.util.Random;

/**
 * What one body is doing, worked out a tick at a time from what the game reports (where it is, what
 * it's standing in, what it holds) into smooth amounts the animator can use: how much it's walking
 * and at what point in its stride, whether it's in the air or the water, the jolt of a landing, a
 * flinch, a fidget. Every amount eases towards where it's heading so one movement flows into the
 * next, and {@link #sample} blends the last two ticks for each frame.
 */
public final class Motion {
    // ------------------------------------------------------------------ what the game reports, each tick

    public static final int EMPTY = 0, ITEM = 1, TORCH = 2, LANTERN = 3, BUSY = 4;
    public static final int NO_USE = 0, EAT = 1, DRINK = 2;
    public static final int ON_FOOT = 0, HORSE = 1, BOAT = 2, CART = 3, SEAT = 4;

    public double x, y, z;
    /** Body facing (degrees, the game's own: 0 faces +z) and the head's turn and tilt relative to it (degrees, down positive). */
    public float bodyYaw, headYaw, headPitch;
    public boolean onGround, inWater, swimming, crawling, climbing, sneaking, sprinting, flying, sleeping, leftHanded;
    /** How deep the water is: 0 dry, 1 up to the chin. */
    public float water;
    /** What it rides (ON_FOOT when walking) and how fast that's going (blocks a tick). */
    public int vehicle;
    public float vehicleSpeed;
    public int hurtTime;
    public int use;
    /** Which arm eats or drinks. */
    public boolean useRight = true;
    /** What each hand holds (right and left as the body has them): EMPTY, ITEM, TORCH, LANTERN or BUSY (the game is posing that arm itself). */
    public int rightHand, leftHand;
    /** Something that changes when the item in the main hand does. */
    public int mainId;
    /** Degrees the body turns to face a ladder it's on (NaN when it isn't on one). */
    public float ladderTurn = Float.NaN;
    /** A weapon is out (its stance and the fight take the arms over). */
    public boolean drawn;
    /** How soon fidgets come (1 normal; the creator's preview is impatient). */
    public float eagerness = 1.0F;

    // ------------------------------------------------------------------ the smooth state

    /** Everything that eases over time; two of these (last tick and this one) blend for a frame. */
    public static final class State {
        public float walk, speed, phase, run, back, legYaw, side, sneak;
        public float air, rising, jumpLead, flail, land, landPhase;
        public float wade, tread, swim, swimPhase, crawl, climb, climbPhase, ride, ridePhase, rideSpeed, fly, sleep;
        public float turn, turnPhase, lean;
        public float hurt, hurtSide, equip, eat, drink, chew;
        public float torchR, torchL, lanternR, lanternL, holdR, holdL;
        public float headYaw, headPitch, ladder;
        public float fidgetT, fidgetW, idle;
        public int fidget = -1, vehicle;
        public boolean leftHanded, drawn, crouching, useRight;

        public void copyFrom(State o) {
            copy(o);
        }

        void copy(State o) {
            walk = o.walk; speed = o.speed; phase = o.phase; run = o.run; back = o.back; legYaw = o.legYaw; side = o.side; sneak = o.sneak;
            air = o.air; rising = o.rising; jumpLead = o.jumpLead; flail = o.flail; land = o.land; landPhase = o.landPhase;
            wade = o.wade; tread = o.tread; swim = o.swim; swimPhase = o.swimPhase; crawl = o.crawl; climb = o.climb;
            climbPhase = o.climbPhase; ride = o.ride; ridePhase = o.ridePhase; rideSpeed = o.rideSpeed; fly = o.fly; sleep = o.sleep;
            turn = o.turn; turnPhase = o.turnPhase; lean = o.lean;
            hurt = o.hurt; hurtSide = o.hurtSide; equip = o.equip; eat = o.eat; drink = o.drink; chew = o.chew;
            torchR = o.torchR; torchL = o.torchL; lanternR = o.lanternR; lanternL = o.lanternL; holdR = o.holdR; holdL = o.holdL;
            headYaw = o.headYaw; headPitch = o.headPitch; ladder = o.ladder;
            fidgetT = o.fidgetT; fidgetW = o.fidgetW; idle = o.idle; fidget = o.fidget; vehicle = o.vehicle;
            leftHanded = o.leftHanded; drawn = o.drawn; crouching = o.crouching; useRight = o.useRight;
        }

        void lerp(State a, State b, float t) {
            walk = l(a.walk, b.walk, t); speed = l(a.speed, b.speed, t); phase = l(a.phase, b.phase, t); run = l(a.run, b.run, t);
            back = l(a.back, b.back, t); legYaw = l(a.legYaw, b.legYaw, t); side = l(a.side, b.side, t); sneak = l(a.sneak, b.sneak, t);
            air = l(a.air, b.air, t); rising = l(a.rising, b.rising, t); jumpLead = l(a.jumpLead, b.jumpLead, t);
            flail = l(a.flail, b.flail, t); land = l(a.land, b.land, t); landPhase = l(a.landPhase, b.landPhase, t);
            wade = l(a.wade, b.wade, t); tread = l(a.tread, b.tread, t); swim = l(a.swim, b.swim, t);
            swimPhase = l(a.swimPhase, b.swimPhase, t); crawl = l(a.crawl, b.crawl, t); climb = l(a.climb, b.climb, t);
            climbPhase = l(a.climbPhase, b.climbPhase, t); ride = l(a.ride, b.ride, t); ridePhase = l(a.ridePhase, b.ridePhase, t);
            rideSpeed = l(a.rideSpeed, b.rideSpeed, t); fly = l(a.fly, b.fly, t); sleep = l(a.sleep, b.sleep, t);
            turn = l(a.turn, b.turn, t); turnPhase = l(a.turnPhase, b.turnPhase, t); lean = l(a.lean, b.lean, t);
            hurt = l(a.hurt, b.hurt, t); hurtSide = b.hurtSide; equip = l(a.equip, b.equip, t); eat = l(a.eat, b.eat, t);
            drink = l(a.drink, b.drink, t); chew = l(a.chew, b.chew, t);
            torchR = l(a.torchR, b.torchR, t); torchL = l(a.torchL, b.torchL, t); lanternR = l(a.lanternR, b.lanternR, t);
            lanternL = l(a.lanternL, b.lanternL, t); holdR = l(a.holdR, b.holdR, t); holdL = l(a.holdL, b.holdL, t);
            headYaw = l(a.headYaw, b.headYaw, t); headPitch = l(a.headPitch, b.headPitch, t); ladder = l(a.ladder, b.ladder, t);
            fidget = b.fidgetW > 0 || a.fidget == b.fidget ? b.fidget : a.fidget;
            fidgetT = a.fidget == b.fidget ? l(a.fidgetT, b.fidgetT, t) : b.fidgetT;
            fidgetW = l(a.fidgetW, b.fidgetW, t); idle = l(a.idle, b.idle, t);
            vehicle = b.vehicle; leftHanded = b.leftHanded; drawn = b.drawn; crouching = b.crouching; useRight = b.useRight;
        }

        private static float l(float a, float b, float t) {
            return a + (b - a) * t;
        }
    }

    private final State prev = new State(), cur = new State(), frame = new State();
    private final Random random;
    private boolean started;
    private double lx, ly, lz;
    private float lastYaw, vy, lastVy;
    private int hover, airTicks, idleTicks, nextFidget, fidgetAge, landAge = 99, lastMainId, equipAge = 99, lastHurt;
    private float landAmount;

    public Motion(long seed) {
        random = new Random(seed);
        nextFidget = 120 + random.nextInt(160);
    }

    private double nudgeX, nudgeY, nudgeZ;

    /**
     * Moves the body this far on top of where the game says it is (the creator's stand-in and the
     * animation check walk and jump on the spot this way).
     */
    public void nudge(double dx, double dy, double dz) {
        nudgeX += dx;
        nudgeY += dy;
        nudgeZ += dz;
    }

    /** Starts a fidget now (previews and the animation check), whatever the body is doing. */
    public void play(Fidget f) {
        cur.fidget = f.ordinal();
        cur.fidgetT = 0;
        cur.fidgetW = 0;
        fidgetAge = 0;
        nextFidget = Integer.MAX_VALUE / 2;
    }

    /** Lets fidgets come by themselves again after {@link #play}. */
    public void resumeFidgets() {
        nextFidget = idleTicks + (int) (60 / eagerness);
    }

    /** The state for a frame between the last tick and this one. */
    public State sample(float partial) {
        frame.lerp(prev, cur, Math.max(0.0F, Math.min(1.0F, partial)));
        return frame;
    }

    /** The latest tick's state. */
    public State current() {
        return cur;
    }

    /** Moves on a tick, from what the fields above say now. */
    public void tick(Bearing bearing) {
        prev.copy(cur);
        State s = cur;
        if (!started) {
            lx = x + nudgeX;
            ly = y + nudgeY;
            lz = z + nudgeZ;
            lastYaw = bodyYaw;
            lastMainId = mainId;
            started = true;
        }
        double px = x + nudgeX, py = y + nudgeY, pz = z + nudgeZ;
        double dx = px - lx, dy = py - ly, dz = pz - lz;
        lx = px;
        ly = py;
        lz = pz;
        if (dx * dx + dy * dy + dz * dz > 16.0) { // teleported
            dx = dy = dz = 0;
        }
        float yaw = (float) Math.toRadians(bodyYaw);
        float fwd = (float) (dx * -Math.sin(yaw) + dz * Math.cos(yaw));
        float side = (float) (dx * -Math.cos(yaw) + dz * -Math.sin(yaw));
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        float turnNow = wrap(bodyYaw - lastYaw);
        lastYaw = bodyYaw;

        // off the ground but not moving up or down for a few ticks: standing on something after all
        // (a client that hasn't heard, a hovering creative flyer)
        hover = !onGround && !inWater && !climbing && Math.abs(dy) < 0.002 ? hover + 1 : 0;
        boolean grounded = onGround || hover >= 3;
        boolean riding = vehicle != ON_FOOT;
        boolean swim = swimming && !crawling;
        boolean climb = climbing && !grounded && !riding;
        boolean treading = inWater && !grounded && !swimming && !crawling && !climb && !riding && water > 0.45F;
        boolean wading = inWater && grounded && !swimming && !riding;
        boolean airborne = !grounded && !inWater && !climb && !riding && !flying && !swimming && !sleeping;

        // ---------------------------------------------------------------- the stride
        s.speed = ease(s.speed, grounded || wading ? flat : 0.0F, 0.45F);
        float walkTarget = (grounded || wading) && !riding && !sleeping ? clamp(s.speed / 0.11F) : 0.0F;
        s.walk = ease(s.walk, walkTarget, walkTarget > s.walk ? 0.35F : 0.25F);
        float runTarget = sprinting ? 1.0F : clamp((s.speed - 0.24F) / 0.06F);
        s.run = ease(s.run, sneaking ? 0.0F : runTarget, 0.2F);
        s.sneak = ease(s.sneak, sneaking && !riding && !swimming ? 1.0F : 0.0F, 0.3F);
        s.crouching = sneaking && !riding && !swimming && !flying && !sleeping;
        if (flat > 1.0E-3F) {
            float a = (float) Math.atan2(side, fwd);              // 0 straight ahead, + to the right
            boolean backwards = Math.abs(a) > Math.PI / 2 + 0.2F;
            float plane = backwards ? a - (float) Math.copySign(Math.PI, a) : a;
            // the game turns the body after the camera: while it's still catching up, the way it walks isn't a
            // sidestep, so the legs keep to the body's own line (a steady body walking crabwise does sidestep)
            float steady = clamp(1.0F - (Math.abs(turnNow) - 1.0F) / 3.0F);
            s.legYaw = ease(s.legYaw, clamp(plane * 0.6F, -0.35F, 0.35F) * steady, 0.3F);
            s.side = ease(s.side, (float) Math.sin(plane) * steady, 0.3F);
            s.back = ease(s.back, backwards ? 1.0F : 0.0F, 0.3F);
            float cycle = lerp(clamp(s.speed / 0.21F), 1.7F, 2.7F);   // blocks per two steps
            cycle = lerp(s.run, cycle, 3.5F) / lerp(s.run, bearing.walk.cadence(), bearing.run.cadence());
            if (sneaking) {
                cycle = 1.3F;
            }
            if (wading) {
                cycle *= 0.8F;
            }
            s.phase += (backwards ? -1.0F : 1.0F) * flat / cycle * TAU;
        } else {
            s.legYaw = ease(s.legYaw, 0.0F, 0.2F);
            s.side = ease(s.side, 0.0F, 0.2F);
            s.back = ease(s.back, 0.0F, 0.2F);
            if (s.walk < 0.25F) {
                // let the stride settle to a standing step rather than freezing mid-swing
                float rest = Math.round(s.phase / (float) Math.PI) * (float) Math.PI + (float) Math.PI / 2;
                s.phase = ease(s.phase, rest, 0.15F);
            }
        }
        // a lean into speeding up and back from stopping
        s.lean = ease(s.lean, clamp((flat - s.speed) * 3.0F, -0.12F, 0.12F), 0.3F);

        // turning on the spot shuffles the feet
        s.turn = ease(s.turn, clamp(turnNow, -25.0F, 25.0F), 0.4F);
        if (Math.abs(turnNow) > 1.5F && s.walk < 0.3F && grounded) {
            s.turnPhase += Math.min(Math.abs(turnNow), 25.0F) * 0.035F;
        } else if (Math.abs(s.turn) < 1.0F) {
            float rest = Math.round(s.turnPhase / (float) Math.PI) * (float) Math.PI;
            s.turnPhase = ease(s.turnPhase, rest, 0.2F);
        }

        // ---------------------------------------------------------------- air and landing
        lastVy = vy;
        vy = (float) dy;
        if (airborne) {
            if (airTicks == 0) {
                s.jumpLead = Math.cos(s.phase) >= 0 ? 1.0F : -1.0F;
            }
            airTicks++;
        } else {
            if (airTicks > 4 && (grounded || wading)) {
                landAge = 0;
                landAmount = clamp(-lastVy / 0.75F) * 0.8F + 0.2F;
            }
            airTicks = 0;
        }
        s.air = ease(s.air, airborne && airTicks > 1 ? 1.0F : 0.0F, 0.5F);
        s.rising = ease(s.rising, clamp(vy * 3.0F + 0.5F), 0.3F);
        s.flail = ease(s.flail, airborne && airTicks > 14 && vy < -0.6F ? 1.0F : 0.0F, 0.15F);
        landAge++;
        s.landPhase = landAge;
        s.land = landAge < 10 ? landAmount * (float) Math.sin(Math.PI * Math.min(1.0F, landAge / 10.0F) * 0.5F + Math.PI * 0.5F) : 0.0F;
        if (landAge < 2) {
            s.land = landAmount * (landAge / 2.0F);
        }

        // ---------------------------------------------------------------- water, ladders, mounts, wings, beds
        s.wade = ease(s.wade, wading ? clamp((water - 0.15F) / 0.45F) : 0.0F, 0.2F);
        s.tread = ease(s.tread, treading ? 1.0F : 0.0F, 0.2F);
        s.swim = ease(s.swim, swim ? 1.0F : 0.0F, 0.2F);
        s.crawl = ease(s.crawl, crawling ? 1.0F : 0.0F, 0.2F);
        if (swim || crawling) {
            float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            s.swimPhase += TAU * (crawling ? dist / 0.9F : Math.max(dist / 2.2F, 0.012F));
        } else if (treading) {
            s.swimPhase += TAU * (0.05F + Math.max(0.0F, vy) * 0.6F);
        }
        s.climb = ease(s.climb, climb ? 1.0F : 0.0F, 0.3F);
        if (climb) {
            s.climbPhase += (float) dy * TAU / 1.1F;
        }
        s.ladder = ease(s.ladder, climb && !Float.isNaN(ladderTurn) ? ladderTurn : 0.0F, 0.35F);
        s.ride = ease(s.ride, riding ? 1.0F : 0.0F, 0.3F);
        s.vehicle = vehicle;
        s.rideSpeed = ease(s.rideSpeed, riding ? vehicleSpeed : 0.0F, 0.25F);
        if (riding) {
            s.ridePhase += TAU * (vehicle == HORSE ? Math.max(0.0F, s.rideSpeed) / 0.55F + (s.rideSpeed > 0.02F ? 0.04F : 0.0F)
                    : s.rideSpeed / 1.2F);
        }
        s.fly = ease(s.fly, flying ? 1.0F : 0.0F, 0.25F);
        s.sleep = sleeping ? 1.0F : ease(s.sleep, 0.0F, 0.5F);

        // ---------------------------------------------------------------- hands, flinches, switching
        s.holdR = ease(s.holdR, rightHand == ITEM || rightHand == BUSY ? 1.0F : 0.0F, 0.35F);
        s.holdL = ease(s.holdL, leftHand == ITEM || leftHand == BUSY ? 1.0F : 0.0F, 0.35F);
        s.torchR = ease(s.torchR, rightHand == TORCH ? 1.0F : 0.0F, 0.25F);
        s.torchL = ease(s.torchL, leftHand == TORCH ? 1.0F : 0.0F, 0.25F);
        s.lanternR = ease(s.lanternR, rightHand == LANTERN ? 1.0F : 0.0F, 0.25F);
        s.lanternL = ease(s.lanternL, leftHand == LANTERN ? 1.0F : 0.0F, 0.25F);
        s.useRight = useRight;
        s.eat = ease(s.eat, use == EAT ? 1.0F : 0.0F, 0.3F);
        s.drink = ease(s.drink, use == DRINK ? 1.0F : 0.0F, 0.3F);
        if (use != NO_USE) {
            s.chew += 1.0F;
        }
        if (mainId != lastMainId) {
            equipAge = 0;
            lastMainId = mainId;
        }
        equipAge++;
        s.equip = equipAge < 8 ? (float) Math.sin(Math.PI * equipAge / 8.0F) : 0.0F;
        if (hurtTime > lastHurt) {
            s.hurtSide = random.nextBoolean() ? 1.0F : -1.0F;
        }
        lastHurt = hurtTime;
        s.hurt = hurtTime > 0 ? (float) Math.sin(Math.PI * Math.min(1.0F, (10 - hurtTime) / 9.0F + 0.12F)) : 0.0F;

        s.headYaw = headYaw;
        s.headPitch = headPitch;
        s.leftHanded = leftHanded;
        s.drawn = drawn;

        // ---------------------------------------------------------------- standing about
        boolean still = grounded && flat < 0.01F && Math.abs(turnNow) < 2.0F && !riding && !inWater && !sleeping
                && use == NO_USE && hurtTime == 0 && !sneaking;
        idleTicks = still ? idleTicks + 1 : 0;
        s.idle = ease(s.idle, still ? 1.0F : 0.0F, 0.1F);
        if (s.fidget >= 0) {
            Fidget f = Fidget.values()[s.fidget];
            boolean stop = !still || drawn;
            fidgetAge++;
            s.fidgetT = Math.min(1.0F, fidgetAge / (float) f.ticks);
            s.fidgetW = ease(s.fidgetW, stop || s.fidgetT >= 1.0F ? 0.0F : 1.0F, stop ? 0.35F : 0.4F);
            if (s.fidgetW < 0.01F && (stop || s.fidgetT >= 1.0F)) {
                s.fidget = -1;
                s.fidgetW = 0;
                nextFidget = idleTicks + (int) ((140 + random.nextInt(260)) / eagerness);
            }
        } else if (still && !drawn && idleTicks >= nextFidget && nextFidget < Integer.MAX_VALUE / 4) {
            Fidget f = pick(bearing);
            if (f != null) {
                s.fidget = f.ordinal();
                s.fidgetT = 0;
                fidgetAge = 0;
            } else {
                nextFidget = idleTicks + 100;
            }
        } else if (!still) {
            nextFidget = Math.max(nextFidget, (int) ((80 + random.nextInt(120)) / eagerness));
        }

        wrapPhases();
    }

    /** Keeps the running phases from growing without end (both ticks shift together, by whole turns). */
    private void wrapPhases() {
        if (Math.abs(cur.phase) > LOOP) {
            float shift = Math.copySign(LOOP, cur.phase);
            cur.phase -= shift;
            prev.phase -= shift;
        }
        if (Math.abs(cur.swimPhase) > LOOP) {
            float shift = Math.copySign(LOOP, cur.swimPhase);
            cur.swimPhase -= shift;
            prev.swimPhase -= shift;
        }
        if (Math.abs(cur.climbPhase) > LOOP) {
            float shift = Math.copySign(LOOP, cur.climbPhase);
            cur.climbPhase -= shift;
            prev.climbPhase -= shift;
        }
        if (Math.abs(cur.ridePhase) > LOOP) {
            float shift = Math.copySign(LOOP, cur.ridePhase);
            cur.ridePhase -= shift;
            prev.ridePhase -= shift;
        }
        if (Math.abs(cur.turnPhase) > LOOP) {
            float shift = Math.copySign(LOOP, cur.turnPhase);
            cur.turnPhase -= shift;
            prev.turnPhase -= shift;
        }
        if (cur.chew > LOOP) {
            cur.chew -= LOOP;
            prev.chew -= LOOP;
        }
    }

    /** A fidget this bearing might do now, leaving out any that needs a hand that's full. */
    private Fidget pick(Bearing bearing) {
        Fidget[] options = bearing.fidgets;
        for (int tries = 0; tries < 6; tries++) {
            Fidget f = options[random.nextInt(options.length)];
            // gestures are authored for the main hand; a left-handed body makes them with its left
            boolean rightFull = (leftHanded ? leftHand : rightHand) != EMPTY;
            boolean leftFull = (leftHanded ? rightHand : leftHand) != EMPTY;
            if ((f.right && rightFull) || (f.left && leftFull)) {
                continue;
            }
            return f;
        }
        return null;
    }

    // ------------------------------------------------------------------ helpers

    static final float TAU = (float) (Math.PI * 2);
    /** A whole number of turns, so wrapping a phase by it changes nothing. */
    private static final float LOOP = TAU * 256;

    static float ease(float from, float to, float rate) {
        return from + (to - from) * rate;
    }

    static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    static float wrap(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) {
            d -= 360.0F;
        }
        if (d < -180.0F) {
            d += 360.0F;
        }
        return d;
    }
}
