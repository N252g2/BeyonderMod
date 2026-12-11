import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.Blade;
import io.github.n252g2.beyonder.anim.BodyAnimator;
import io.github.n252g2.beyonder.anim.Fidget;
import io.github.n252g2.beyonder.anim.Motion;
import io.github.n252g2.beyonder.anim.Pose;
import io.github.n252g2.beyonder.anim.Rig;
import io.github.n252g2.beyonder.client.combat.CombatClips;
import io.github.n252g2.beyonder.combat.Clip;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Runs the player animator outside the game: each scenario feeds a Motion what the game would (a
 * walk, a jump, a swim...) tick by tick, poses the body for every bearing, and writes the frames as
 * JSON for tools/anim/render.py to draw. Weapon scenarios layer the drawn stance, the guard and a
 * swing on top the way client.PlayerAnimator and CombatAnimator do.
 *
 *   javac -d /tmp/anim src/main/java/io/github/n252g2/beyonder/anim/*.java \
 *       src/main/java/io/github/n252g2/beyonder/combat/Clip.java \
 *       src/main/java/io/github/n252g2/beyonder/client/combat/CombatClips.java tools/anim/AnimHarness.java
 *   java -cp /tmp/anim AnimHarness /tmp/anim/frames.json [scenario...]
 */
public final class AnimHarness {
    private record Scenario(String name, int ticks, int weapon, BiConsumer<Motion, Integer> drive) {}

    static final float WALK = 0.2158F, SPRINT = 0.2806F, SNEAK = 0.0647F;

    public static void main(String[] args) throws IOException {
        List<Scenario> all = scenarios();
        List<String> only = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            only.add(args[i]);
        }
        StringBuilder out = new StringBuilder("[");
        boolean first = true;
        for (Scenario sc : all) {
            if (!only.isEmpty() && !only.contains(sc.name)) {
                continue;
            }
            for (Bearing b : Bearing.values()) {
                if (!first) {
                    out.append(",\n");
                }
                first = false;
                run(sc, b, out);
            }
        }
        out.append("]\n");
        try (FileWriter w = new FileWriter(args[0])) {
            w.write(out.toString());
        }
    }

    private static void run(Scenario sc, Bearing b, StringBuilder out) {
        current = b;
        Motion m = new Motion(7);
        m.onGround = true;
        m.eagerness = 1.0F;
        float[][] parts = new float[6][6];
        Pose p = new Pose();
        out.append("{\"scenario\":\"").append(sc.name).append("\",\"bearing\":\"").append(b.name()).append("\",\"frames\":[");
        for (int t = 0; t < sc.ticks; t++) {
            sc.drive.accept(m, t);
            m.tick(b);
            Motion.State s = m.sample(1.0F);
            BodyAnimator.animate(s, b, t, p);
            float lookYaw = (float) Math.toRadians(s.headYaw), lookPitch = (float) Math.toRadians(s.headPitch);
            Rig.solve(p, s.sneak, lookYaw, lookPitch, parts);
            float turn = 0;
            if (sc.weapon >= 0) {
                turn = weapon(sc, b, t, s, parts);
            }
            if (t > 0) {
                out.append(',');
            }
            out.append("{\"parts\":[");
            for (int i = 0; i < 6; i++) {
                if (i > 0) {
                    out.append(',');
                }
                out.append(arr(parts[i]));
            }
            out.append("],\"root\":").append(arr(new float[] {p.rootX, p.rootY, p.rootZ, p.rootPitch, p.rootRoll, p.rootYaw}));
            out.append(",\"view\":").append(arr(p.view));
            out.append(",\"right\":\"").append(item(sc, m.rightHand)).append("\",\"left\":\"").append(m.leftHand == Motion.TORCH ? "torch"
                    : m.leftHand == Motion.LANTERN ? "lantern" : "").append("\"");
            out.append(",\"turn\":").append(String.format(Locale.ROOT, "%.3f", turn));
            out.append(",\"blade\":").append(arr(sc.weapon >= 0 ? lastBlade : new float[] {0, 0, 0, 1}));
            out.append(",\"y\":").append(String.format(Locale.ROOT, "%.3f", (float) m.y));
            out.append(",\"swim\":").append(String.format(Locale.ROOT, "%.3f", Math.max(s.swim, s.crawl)));
            out.append(",\"fly\":").append(String.format(Locale.ROOT, "%.3f", s.fly));
            out.append(",\"sleep\":").append(String.format(Locale.ROOT, "%.3f", s.sleep));
            out.append(",\"ride\":").append(String.format(Locale.ROOT, "%.3f", s.ride));
            out.append(",\"water\":").append(String.format(Locale.ROOT, "%.3f", m.water));
            out.append('}');
        }
        out.append("]}");
    }

    private static String item(Scenario sc, int hand) {
        if (sc.weapon == Bearing.BLADE) {
            return "sword";
        }
        if (sc.weapon == Bearing.GUN) {
            return "gun";
        }
        return switch (hand) {
            case Motion.TORCH -> "torch";
            case Motion.LANTERN -> "lantern";
            case Motion.ITEM -> "item";
            default -> "";
        };
    }

    // ------------------------------------------------------------------ weapons, as PlayerAnimator and CombatAnimator layer them

    private static float weapon(Scenario sc, Bearing b, int t, Motion.State s, float[][] parts) {
        boolean freeHand = true;
        float[] stance = b.stance(sc.weapon, Bearing.baseStance(sc.weapon), freeHand);
        float sway = (float) Math.cos(s.phase) * 0.12F * s.walk;
        float[] st = stance.clone();
        st[0] += sway;
        st[3] -= sway;
        setArms(parts, st, 1.0F);
        // the footing while standing with it drawn
        float[] foot = b.footing(sc.weapon);
        float still = 1.0F - s.walk;
        parts[Rig.RIGHT_LEG][3] += (foot[0] - parts[Rig.RIGHT_LEG][3]) * still;
        parts[Rig.LEFT_LEG][3] += (foot[1] - parts[Rig.LEFT_LEG][3]) * still;
        float[] acc = {parts[2][3], parts[2][4], parts[2][5], parts[3][3], parts[3][4], parts[3][5], foot[3] * still, foot[4] * still - b.lean * still,
                parts[4][3], parts[5][3], 0, 0, 0};
        int style = sc.weapon == Bearing.FISTS ? 2 : 0;
        if (sc.name.startsWith("guard")) {
            float gw = Math.min(1.0F, t / 4.0F);
            float[] g = b.guard(style, CombatClips.guardBody(style == 2 ? CombatClips.Style.FISTS : CombatClips.Style.ONE_HAND), freeHand);
            for (int c = 0; c < 13; c++) {
                acc[c] += (g[c] - acc[c]) * gw;
            }
        }
        float[] strike = null;
        float clipTime = 0.0F;
        if (sc.name.startsWith("swing") || sc.name.startsWith("chop") || sc.name.startsWith("thrust")) {
            Clip clip = style == 2 ? Clip.JAB : sc.name.startsWith("chop") ? Clip.CHOP : sc.name.startsWith("thrust") ? Clip.STAB : Clip.SLASH_RIGHT;
            int len = 12;
            float p = (t % (len + 6)) / (float) len;
            if (p < 1.0F) {
                float[][] keys = CombatClips.get(clip).body();
                clipTime = remap(p, 0.45F);
                float[] pose = sample(keys, clipTime, stance);
                b.swing(pose, stance, style == 2 ? -1 : 3);
                float[] from = sample(keys, 0.5F, stance), to = sample(keys, 0.85F, stance);
                b.swing(from, stance, 3);
                b.swing(to, stance, 3);
                float[] d0 = Blade.armDir(from[0], from[1] + from[6], from[2]), d1 = Blade.armDir(to[0], to[1] + to[6], to[2]);
                strike = new float[] {d1[0] - d0[0], d1[1] - d0[1], d1[2] - d0[2]};
                float env = BodyAnimator.smooth(p / 0.08F) * (1.0F - BodyAnimator.smooth((p - 0.88F) / 0.12F));
                for (int c = 0; c < 13; c++) {
                    if (c == 12) {
                        continue;
                    }
                    acc[c] += (pose[c] - acc[c]) * env;
                }
            }
        }
        parts[2][3] = acc[0];
        parts[2][4] = acc[1];
        parts[2][5] = acc[2];
        parts[3][3] = acc[3];
        parts[3][4] = acc[4];
        parts[3][5] = acc[5];
        parts[4][3] = acc[8];
        parts[5][3] = acc[9];
        float twist = acc[6];
        parts[1][4] += twist;
        parts[1][3] += acc[7];
        float[] sh = new float[3];
        for (int side = 0; side < 2; side++) {
            Rig.shoulder(parts[1][0], parts[1][1], parts[1][2], parts[1][3], parts[1][4], side == 0, sh);
            parts[2 + side][0] = sh[0];
            parts[2 + side][1] = sh[1];
            parts[2 + side][2] = sh[2];
            parts[2 + side][4] += parts[1][4];
        }
        float[] aim = strike != null ? Blade.aim(new float[] {parts[2][3], parts[2][4], parts[2][5]}, strike, clipTime, acc[10]) : Blade.keyed(acc[10]);
        lastBlade = Blade.turnBetween(Blade.REST, aim);
        return acc[10];
    }

    static float[] lastBlade = {0, 0, 0, 1};

    private static void setArms(float[][] parts, float[] s, float w) {
        for (int i = 0; i < 3; i++) {
            parts[Rig.RIGHT_ARM][3 + i] += (s[i] - parts[Rig.RIGHT_ARM][3 + i]) * w;
            parts[Rig.LEFT_ARM][3 + i] += (s[3 + i] - parts[Rig.LEFT_ARM][3 + i]) * w;
        }
        // arms' turn above was relative to the torso; the twist is put back after the fight layers
        parts[Rig.RIGHT_ARM][4] -= 0;
    }

    static float remap(float p, float upswing) {
        return p < upswing ? 0.5F * p / upswing : 0.5F + 0.5F * (p - upswing) / (1.0F - upswing);
    }

    static float[] sample(float[][] keys, float t, float[] stance) {
        float[] a = keys[0], b = keys[keys.length - 1];
        float f = 0;
        for (int i = 1; i < keys.length; i++) {
            if (t <= keys[i][0]) {
                a = keys[i - 1];
                b = keys[i];
                f = BodyAnimator.smooth((t - a[0]) / Math.max(1.0E-4F, b[0] - a[0]));
                break;
            }
        }
        float[] out = new float[13];
        for (int c = 0; c < 13; c++) {
            float x = a[c + 1], y = b[c + 1];
            if (c < 6) {
                if (x == CombatClips.S) {
                    x = stance[c];
                }
                if (y == CombatClips.S) {
                    y = stance[c];
                }
            }
            out[c] = x + (y - x) * f;
        }
        return out;
    }

    // ------------------------------------------------------------------ scenarios

    private static List<Scenario> scenarios() {
        List<Scenario> l = new ArrayList<>();
        l.add(new Scenario("idle", 400, -1, (m, t) -> {
            if (t == 20 || t == 140 || t == 270) {
                Fidget[] fs = bearingOf(m).fidgets;
                m.play(fs[(t / 120) % fs.length]);
            }
        }));
        l.add(new Scenario("walk", 60, -1, (m, t) -> forward(m, t < 6 ? WALK * t / 6 : WALK, 0)));
        l.add(new Scenario("sprint", 50, -1, (m, t) -> {
            m.sprinting = true;
            forward(m, SPRINT, 0);
        }));
        l.add(new Scenario("back", 50, -1, (m, t) -> forward(m, -WALK * 0.6F, 0)));
        l.add(new Scenario("strafe", 50, -1, (m, t) -> forward(m, 0, WALK * 0.9F)));
        l.add(new Scenario("sneak", 60, -1, (m, t) -> {
            m.sneaking = true;
            forward(m, t > 10 ? SNEAK : 0, 0);
        }));
        l.add(new Scenario("jump", 46, -1, new BiConsumer<>() {
            float vy;

            @Override
            public void accept(Motion m, Integer t) {
                forward(m, WALK, 0);
                if (t == 8 || t == 26) {
                    vy = 0.42F;
                    m.onGround = false;
                }
                if (!m.onGround) {
                    m.y += vy;
                    vy = (vy - 0.08F) * 0.98F;
                    if (m.y <= 0) {
                        m.y = 0;
                        m.onGround = true;
                    }
                }
            }
        }));
        l.add(new Scenario("fall", 50, -1, new BiConsumer<>() {
            float vy;

            @Override
            public void accept(Motion m, Integer t) {
                if (t == 0) {
                    m.y = 14;
                    m.onGround = false;
                }
                if (!m.onGround) {
                    m.y += vy;
                    vy = (vy - 0.08F) * 0.98F;
                    if (m.y <= 0) {
                        m.y = 0;
                        m.onGround = true;
                    }
                }
            }
        }));
        l.add(new Scenario("turn", 50, -1, (m, t) -> m.bodyYaw += t > 5 && t < 35 ? 6.0F : 0.0F));
        // walking while steering with the mouse: the way flips round and the body catches up a moment later, as the game turns it
        l.add(new Scenario("steer", 60, -1, new BiConsumer<>() {
            float way;

            @Override
            public void accept(Motion m, Integer t) {
                way += t % 30 < 15 ? 7.0F : -7.0F;
                double r = Math.toRadians(way);
                m.x += -Math.sin(r) * WALK;
                m.z += Math.cos(r) * WALK;
                float lag = way - m.bodyYaw;
                m.bodyYaw += Math.max(-75.0F, Math.min(75.0F, lag)) * 0.3F;
                if (way - m.bodyYaw > 75.0F) {
                    m.bodyYaw = way - 75.0F;
                } else if (way - m.bodyYaw < -75.0F) {
                    m.bodyYaw = way + 75.0F;
                }
            }
        }));
        l.add(new Scenario("wade", 60, -1, (m, t) -> {
            m.inWater = true;
            m.water = 0.6F;
            forward(m, WALK * 0.55F, 0);
        }));
        l.add(new Scenario("tread", 60, -1, (m, t) -> {
            m.inWater = true;
            m.onGround = false;
            m.water = 0.95F;
            m.y += t > 30 ? 0.04F : 0.0F;
        }));
        l.add(new Scenario("swim", 60, -1, (m, t) -> {
            m.inWater = true;
            m.onGround = false;
            m.water = 1.0F;
            m.swimming = true;
            forward(m, 0.2F, 0);
        }));
        l.add(new Scenario("crawl", 60, -1, (m, t) -> {
            m.crawling = true;
            m.swimming = true;
            forward(m, 0.06F, 0);
        }));
        l.add(new Scenario("climb", 60, -1, (m, t) -> {
            m.climbing = true;
            m.onGround = t < 3;
            m.y += t >= 3 && t < 45 ? 0.1176F : 0.0F;
            m.ladderTurn = 30.0F;
        }));
        l.add(new Scenario("ride", 60, -1, (m, t) -> {
            m.vehicle = Motion.HORSE;
            m.onGround = false;
            m.vehicleSpeed = t > 10 ? 0.3F : 0.0F;
        }));
        l.add(new Scenario("boat", 60, -1, (m, t) -> {
            m.vehicle = Motion.BOAT;
            m.onGround = false;
            m.vehicleSpeed = t > 10 ? 0.2F : 0.0F;
        }));
        l.add(new Scenario("glide", 50, -1, (m, t) -> {
            m.flying = true;
            m.onGround = false;
            m.bodyYaw += t > 20 && t < 35 ? 3.0F : 0.0F;
        }));
        l.add(new Scenario("sleep", 50, -1, (m, t) -> m.sleeping = true));
        l.add(new Scenario("eat", 50, -1, (m, t) -> {
            m.rightHand = Motion.ITEM;
            m.use = t > 6 && t < 40 ? Motion.EAT : Motion.NO_USE;
        }));
        l.add(new Scenario("drink", 50, -1, (m, t) -> {
            m.rightHand = Motion.ITEM;
            m.use = t > 6 && t < 40 ? Motion.DRINK : Motion.NO_USE;
        }));
        l.add(new Scenario("torch", 60, -1, (m, t) -> {
            m.rightHand = Motion.TORCH;
            forward(m, t > 20 ? WALK : 0, 0);
        }));
        l.add(new Scenario("lantern", 60, -1, (m, t) -> {
            m.leftHand = Motion.LANTERN;
            forward(m, t > 20 ? WALK : 0, 0);
        }));
        l.add(new Scenario("hurt", 40, -1, (m, t) -> m.hurtTime = t >= 8 && t < 18 ? 18 - t : t >= 24 && t < 34 ? 34 - t : 0));
        l.add(new Scenario("equip", 40, -1, (m, t) -> {
            m.rightHand = t < 12 ? Motion.EMPTY : Motion.ITEM;
            m.mainId = t < 12 ? 0 : t < 26 ? 1 : 2;
        }));
        l.add(new Scenario("look", 60, -1, (m, t) -> {
            m.headYaw = (float) Math.sin(t * 0.1F) * 70.0F;
            m.headPitch = (float) Math.cos(t * 0.07F) * 40.0F;
        }));
        l.add(new Scenario("stance_blade", 40, Bearing.BLADE, (m, t) -> m.drawn = true));
        l.add(new Scenario("guard_blade", 30, Bearing.BLADE, (m, t) -> m.drawn = true));
        l.add(new Scenario("swing_blade", 36, Bearing.BLADE, (m, t) -> m.drawn = true));
        l.add(new Scenario("chop_blade", 36, Bearing.BLADE, (m, t) -> m.drawn = true));
        l.add(new Scenario("thrust_blade", 36, Bearing.BLADE, (m, t) -> m.drawn = true));
        l.add(new Scenario("walk_blade", 40, Bearing.BLADE, (m, t) -> {
            m.drawn = true;
            forward(m, WALK, 0);
        }));
        l.add(new Scenario("stance_fists", 30, Bearing.FISTS, (m, t) -> m.drawn = true));
        l.add(new Scenario("guard_fists", 30, Bearing.FISTS, (m, t) -> m.drawn = true));
        l.add(new Scenario("swing_fists", 36, Bearing.FISTS, (m, t) -> m.drawn = true));
        l.add(new Scenario("stance_gun", 30, Bearing.GUN, (m, t) -> m.drawn = true));
        return l;
    }

    private static Bearing current = Bearing.NATURAL;

    private static Bearing bearingOf(Motion m) {
        return current;
    }

    private static void forward(Motion m, float speed, float strafe) {
        double yaw = Math.toRadians(m.bodyYaw);
        m.x += -Math.sin(yaw) * speed + -Math.cos(yaw) * strafe;
        m.z += Math.cos(yaw) * speed + -Math.sin(yaw) * strafe;
    }

    private static String arr(float[] a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(String.format(Locale.ROOT, "%.4f", a[i]));
        }
        return sb.append(']').toString();
    }
}
