package io.github.n252g2.beyonder.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.Blade;
import io.github.n252g2.beyonder.client.BodyMotion;
import io.github.n252g2.beyonder.client.PlayerAnimator;
import io.github.n252g2.beyonder.client.combat.CombatClips.Style;
import io.github.n252g2.beyonder.combat.Clip;
import io.github.n252g2.beyonder.combat.Moveset;
import io.github.n252g2.beyonder.combat.Movesets;
import io.github.n252g2.beyonder.net.CombatAnimPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import static io.github.n252g2.beyonder.client.combat.CombatClips.CHANNELS;
import static io.github.n252g2.beyonder.client.combat.CombatClips.LEAN;
import static io.github.n252g2.beyonder.client.combat.CombatClips.LITEM;
import static io.github.n252g2.beyonder.client.combat.CombatClips.LLEG;
import static io.github.n252g2.beyonder.client.combat.CombatClips.LX;
import static io.github.n252g2.beyonder.client.combat.CombatClips.LY;
import static io.github.n252g2.beyonder.client.combat.CombatClips.LZ;
import static io.github.n252g2.beyonder.client.combat.CombatClips.RITEM;
import static io.github.n252g2.beyonder.client.combat.CombatClips.RLEG;
import static io.github.n252g2.beyonder.client.combat.CombatClips.RX;
import static io.github.n252g2.beyonder.client.combat.CombatClips.RY;
import static io.github.n252g2.beyonder.client.combat.CombatClips.RZ;
import static io.github.n252g2.beyonder.client.combat.CombatClips.S;
import static io.github.n252g2.beyonder.client.combat.CombatClips.SPIN;
import static io.github.n252g2.beyonder.client.combat.CombatClips.TWIST;

/**
 * Plays fights on players' bodies: swings (full body: arms, a twist of the torso, a lean, a step,
 * the weapon turning in the hand, a spin), the raised guard, and the jolt of a parry, a block or a
 * broken guard. The same state drives the first-person hands. Our own swings start here the moment
 * the button is pressed; everyone else's arrive from the server.
 */
public final class CombatAnimator {
    private record Attack(Clip clip, boolean mirrored, float start, int ticks, float upswing) {
        float progress(float now) {
            return (now - start) / ticks;
        }
    }

    private static final class Guard {
        boolean up;
        float changedAt;
    }

    private record Reaction(int kind, float start) {
        int length() {
            return switch (kind) {
                case CombatAnimPayload.PARRY -> 7;
                case CombatAnimPayload.BLOCK -> 6;
                default -> 16;
            };
        }
    }

    private static final Map<Integer, Attack> ATTACKS = new HashMap<>();
    private static final Map<Integer, Guard> GUARDS = new HashMap<>();
    private static final Map<Integer, Reaction> REACTIONS = new HashMap<>();
    /** The weapon turns worked out when each player was last posed, for the item layer that follows. */
    private static final Map<Integer, float[]> TURNS = new HashMap<>();

    private static final float RAISE = 3.0F;

    private CombatAnimator() {}

    // ------------------------------------------------------------------ state

    public static void startAttack(Entity e, Clip clip, boolean mirrored, int ticks, float upswing) {
        ATTACKS.put(e.getId(), new Attack(clip, mirrored, e.tickCount, Math.max(1, ticks), Mth.clamp(upswing, 0.05F, 0.95F)));
    }

    public static void stop(Entity e) {
        ATTACKS.remove(e.getId());
    }

    public static void guard(Entity e, boolean up) {
        Guard g = GUARDS.computeIfAbsent(e.getId(), k -> new Guard());
        if (g.up != up) {
            float now = e.tickCount;
            // turning round mid-raise starts from where the arms are
            float w = weight(g, now);
            g.changedAt = now - RAISE * (up ? w : 1.0F - w);
            g.up = up;
        }
    }

    public static boolean guarding(Entity e) {
        Guard g = GUARDS.get(e.getId());
        return g != null && g.up;
    }

    public static void react(Entity e, int kind) {
        REACTIONS.put(e.getId(), new Reaction(kind, e.tickCount));
        if (kind == CombatAnimPayload.GUARD_BREAK) {
            guard(e, false);
        }
    }

    /** Server news about a player's fight. */
    public static void accept(ClientLevel level, CombatAnimPayload p) {
        Entity e = level.getEntity(p.entityId());
        if (e == null) {
            return;
        }
        switch (p.kind()) {
            case CombatAnimPayload.ATTACK -> startAttack(e, Clip.byId(p.clip()), p.mirrored(), p.ticks(), p.upswing() / 100.0F);
            case CombatAnimPayload.STOP -> stop(e);
            case CombatAnimPayload.GUARD_ON -> guard(e, true);
            case CombatAnimPayload.GUARD_OFF -> guard(e, false);
            default -> react(e, p.kind());
        }
    }

    /** Forgets players who have gone, and swings that have ended. */
    public static void tick(ClientLevel level) {
        ATTACKS.entrySet().removeIf(en -> {
            Entity e = level.getEntity(en.getKey());
            return e == null || en.getValue().progress(e.tickCount) > 1.2F;
        });
        GUARDS.entrySet().removeIf(en -> {
            Entity e = level.getEntity(en.getKey());
            return e == null || (!en.getValue().up && e.tickCount - en.getValue().changedAt > RAISE + 1);
        });
        REACTIONS.entrySet().removeIf(en -> {
            Entity e = level.getEntity(en.getKey());
            return e == null || e.tickCount - en.getValue().start > en.getValue().length() + 1;
        });
        TURNS.keySet().removeIf(id -> level.getEntity(id) == null);
    }

    public static void clear() {
        ATTACKS.clear();
        GUARDS.clear();
        REACTIONS.clear();
        TURNS.clear();
    }

    /** How far through a swing this body is (0-1), or -1 when it isn't swinging (for its face). */
    public static float swingProgress(Entity e) {
        Attack a = ATTACKS.get(e.getId());
        if (a == null) {
            return -1.0F;
        }
        float p = a.progress(e.tickCount);
        return p >= 0.0F && p < 1.0F ? p : -1.0F;
    }

    private static float weight(Guard g, float now) {
        float t = Mth.clamp((now - g.changedAt) / RAISE, 0.0F, 1.0F);
        return smooth(g.up ? t : 1.0F - t);
    }

    static Style style(Player player) {
        Moveset m = Movesets.of(player.getMainHandItem());
        if (m == null || m == Movesets.FISTS) {
            return Style.FISTS;
        }
        return m.twoHanded() ? Style.TWO_HAND : Style.ONE_HAND;
    }

    // ------------------------------------------------------------------ third person

    /**
     * Poses a player's body for the fight (called after vanilla and the stance), or forgets their
     * weapon turn when they aren't fighting.
     */
    public static void pose(HumanoidModel<?> model, AbstractClientPlayer player, float now, float[] stance, boolean fighting, Bearing bearing) {
        int id = player.getId();
        if (!fighting) {
            TURNS.remove(id);
            return;
        }
        // arm turns are worked in the torso's own terms (the body layer may already have it turned)
        float torso = model.body.yRot;
        float[] acc = new float[CHANNELS];
        acc[RX] = model.rightArm.xRot;
        acc[RY] = model.rightArm.yRot - torso;
        acc[RZ] = model.rightArm.zRot;
        acc[LX] = model.leftArm.xRot;
        acc[LY] = model.leftArm.yRot - torso;
        acc[LZ] = model.leftArm.zRot;
        acc[RLEG] = model.rightLeg.xRot;
        acc[LLEG] = model.leftLeg.xRot;
        boolean leftMain = player.getMainArm() == HumanoidArm.LEFT;
        boolean touched = false;
        Style style = style(player);
        boolean freeHand = player.getOffhandItem().isEmpty();

        Guard g = GUARDS.get(id);
        float gw = g == null ? 0.0F : weight(g, now);
        if (gw > 0.0F) {
            float[] pose = bearing.guard(style.ordinal(), CombatClips.guardBody(style), freeHand);
            if (leftMain) {
                pose = mirror(pose);
            }
            blend(acc, pose, gw, true);
            touched = true;
        }

        Attack a = ATTACKS.get(id);
        float[] strike = null;
        float clipTime = 0.0F;
        boolean strikeLeft = false;
        if (a != null) {
            float p = a.progress(now);
            if (p >= 0.0F && p < 1.0F) {
                int free = freeHand && style == Style.ONE_HAND ? (a.mirrored ? 0 : 3) : -1;
                float[][] keys = CombatClips.get(a.clip).body();
                clipTime = remap(p, a.upswing);
                float[] pose = sample(keys, clipTime, a.mirrored, stance);
                bearing.swing(pose, stance, free);
                // which way the hand travels through the blow (start of the blow to its end), for the blade's lie
                strikeLeft = a.mirrored;
                float[] from = sample(keys, 0.5F, a.mirrored, stance), to = sample(keys, 0.85F, a.mirrored, stance);
                bearing.swing(from, stance, free);
                bearing.swing(to, stance, free);
                float[] d0 = strikeDir(from, strikeLeft, torso), d1 = strikeDir(to, strikeLeft, torso);
                strike = new float[] {d1[0] - d0[0], d1[1] - d0[1], d1[2] - d0[2]};
                float env = smooth(Mth.clamp(p / 0.08F, 0.0F, 1.0F)) * (1.0F - smooth(Mth.clamp((p - 0.88F) / 0.12F, 0.0F, 1.0F)));
                blend(acc, pose, env, false);
                touched = true;
            }
        }

        Reaction r = REACTIONS.get(id);
        if (r != null) {
            float t = (now - r.start) / r.length();
            if (t >= 0.0F && t < 1.0F) {
                react(acc, r.kind, t, leftMain);
                touched = true;
            }
        }

        if (!touched) {
            TURNS.remove(id);
            return;
        }
        set(model.rightArm, acc[RX], acc[RY] + torso, acc[RZ]);
        set(model.leftArm, acc[LX], acc[LY] + torso, acc[LZ]);
        model.rightLeg.xRot = acc[RLEG];
        model.leftLeg.xRot = acc[LLEG];
        float twist = acc[TWIST];
        if (twist != 0.0F) {
            model.body.yRot += twist;
            model.rightArm.yRot += twist;
            model.leftArm.yRot += twist;
        }
        float lean = acc[LEAN];
        if (lean != 0.0F) {
            model.body.xRot += lean;
            float back = Mth.sin(lean) * 12.0F;
            model.rightLeg.z += back;
            model.leftLeg.z += back;
            float drop = 12.0F * (1.0F - Mth.cos(lean));
            model.rightLeg.y -= drop;
            model.leftLeg.y -= drop;
        }
        PlayerAnimator.placeArms(model);
        // each weapon's lie in the hand: through a swing, worked out from the swing; otherwise as the clip keys it
        float[] right = Blade.keyed(acc[RITEM]), left = Blade.keyed(acc[LITEM]);
        if (strike != null) {
            ModelPart arm = strikeLeft ? model.leftArm : model.rightArm;
            float[] aim = Blade.aim(new float[] {arm.xRot, arm.yRot, arm.zRot}, strike, clipTime, strikeLeft ? acc[LITEM] : acc[RITEM]);
            if (strikeLeft) {
                left = aim;
            } else {
                right = aim;
            }
        }
        float[] qr = Blade.turnBetween(Blade.REST, right), ql = Blade.turnBetween(Blade.REST, left);
        TURNS.put(id, new float[] {qr[0], qr[1], qr[2], qr[3], ql[0], ql[1], ql[2], ql[3]});
    }

    /** Which way the striking arm points for a moment of a clip (13 channels), in the model. */
    private static float[] strikeDir(float[] pose, boolean left, float torso) {
        float twist = torso + pose[TWIST];
        return left ? Blade.armDir(pose[LX], pose[LY] + twist, pose[LZ]) : Blade.armDir(pose[RX], pose[RY] + twist, pose[RZ]);
    }

    /** Blends a pose in: arms and legs move towards it, the rest (twist, lean, turns) grows from nothing. */
    private static void blend(float[] acc, float[] pose, float w, boolean all) {
        if (w <= 0.0F) {
            return;
        }
        for (int c = 0; c < CHANNELS; c++) {
            if (c == SPIN) {
                continue;
            }
            float v = pose[c];
            if (Float.isNaN(v)) {
                continue;
            }
            acc[c] = Mth.lerp(w, acc[c], v);
        }
    }

    private static void react(float[] acc, int kind, float t, boolean leftMain) {
        float bump = Mth.sin(Mth.PI * Mth.clamp(t / 0.7F, 0.0F, 1.0F));
        int x = leftMain ? LX : RX, y = leftMain ? LY : RY, item = leftMain ? LITEM : RITEM;
        float side = leftMain ? -1.0F : 1.0F;
        switch (kind) {
            case CombatAnimPayload.PARRY -> {
                acc[y] += 0.55F * bump * side;
                acc[x] -= 0.25F * bump;
                acc[item] += 0.4F * bump;
                acc[TWIST] += 0.25F * bump * side;
            }
            case CombatAnimPayload.BLOCK -> {
                bump = Mth.sin(Mth.PI * Mth.clamp(t / 0.6F, 0.0F, 1.0F));
                acc[RX] += 0.35F * bump;
                acc[LX] += 0.25F * bump;
                acc[LEAN] -= 0.12F * bump;
            }
            default -> { // the guard is broken: arms flung wide, a stagger back
                float w = smooth(Mth.clamp(t / 0.12F, 0.0F, 1.0F)) * (1.0F - smooth(Mth.clamp((t - 0.6F) / 0.4F, 0.0F, 1.0F)));
                float[] flung = {-0.35F, 0.75F, 0.55F, -0.35F, -0.75F, -0.55F, 0.0F, -0.2F, 0.25F, -0.1F, 0.0F, 0.0F, 0.0F};
                blend(acc, flung, w, true);
            }
        }
    }

    /** How this player's weapon turns in the hand right now (a quaternion x, y, z, w about the fist), or null for not at all. */
    public static float[] itemTurn(LivingEntity entity, HumanoidArm arm) {
        float[] t = TURNS.get(entity.getId());
        if (t == null) {
            return null;
        }
        int o = arm == HumanoidArm.RIGHT ? 0 : 4;
        return t[o + 3] > 0.99999F ? null : new float[] {t[o], t[o + 1], t[o + 2], t[o + 3]};
    }

    /** A whole-body turn for spinning attacks. */
    static float spin(Entity e, float partial) {
        Attack a = ATTACKS.get(e.getId());
        if (a == null) {
            return 0.0F;
        }
        float p = a.progress(e.tickCount + partial);
        if (p < 0.0F || p >= 1.0F) {
            return 0.0F;
        }
        float[] pose = sample(CombatClips.get(a.clip).body(), remap(p, a.upswing), a.mirrored, new float[6]);
        return pose[SPIN];
    }

    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        float spin = spin(player, event.getPartialTick());
        if (spin != 0.0F) {
            PoseStack pose = event.getPoseStack();
            pose.mulPose(Axis.YP.rotation(spin));
        }
    }

    // ------------------------------------------------------------------ first person

    /**
     * The hand's motion on screen for one side (offset x, y, z, turns about x, y, z and a roll, in degrees), or
     * null if the fight isn't moving that hand.
     */
    public static float[] firstPerson(Player player, HumanoidArm side, float now) {
        int id = player.getId();
        boolean mainSide = side == player.getMainArm();
        float[] out = null;
        Style style = style(player);

        Guard g = GUARDS.get(id);
        float gw = g == null ? 0.0F : weight(g, now);
        if (gw > 0.0F && (mainSide || style == Style.FISTS)) {
            out = add(out, mirrorView(CombatClips.guardView(style), side), gw);
        }

        Attack a = ATTACKS.get(id);
        if (a != null) {
            float p = a.progress(now);
            CombatClips.Data d = CombatClips.get(a.clip);
            boolean left = d.leftFist() != a.mirrored;
            HumanoidArm moving = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
            if (p >= 0.0F && p < 1.0F && moving == side) {
                float[] v = sampleView(d.view(), remap(p, a.upswing));
                // the bearing's swings run wider or tighter (sideways sweep and reach, not where the blade points)
                float k = BodyMotion.bearing(player).viewScale();
                v[0] *= k;
                v[1] *= k;
                v[2] *= k;
                v[4] *= k;
                v[5] *= k;
                out = add(out, mirrorView(v, side), 1.0F);
            }
        }

        Reaction r = REACTIONS.get(id);
        if (r != null && mainSide) {
            float t = (now - r.start) / r.length();
            if (t >= 0.0F && t < 1.0F) {
                float bump = Mth.sin(Mth.PI * Mth.clamp(t / 0.7F, 0.0F, 1.0F));
                float[] v = switch (r.kind) {
                    case CombatAnimPayload.PARRY -> new float[] {0.06F * bump, 0.04F * bump, 0, 0, -10 * bump, -20 * bump, 0};
                    case CombatAnimPayload.BLOCK -> new float[] {0, -0.04F * bump, 0.08F * bump, 10 * bump, 0, 0, 0};
                    default -> {
                        float w = smooth(Mth.clamp(t / 0.12F, 0.0F, 1.0F)) * (1.0F - smooth(Mth.clamp((t - 0.6F) / 0.4F, 0.0F, 1.0F)));
                        yield new float[] {0.15F * w, -0.35F * w, 0.1F * w, 30 * w, -20 * w, -40 * w, 0};
                    }
                };
                out = add(out, mirrorView(v, side), 1.0F);
            }
        }
        return out;
    }

    /** Whether the fight is moving either hand in first person right now. */
    public static boolean anyFirstPerson(Player player, float now) {
        return firstPerson(player, HumanoidArm.RIGHT, now) != null || firstPerson(player, HumanoidArm.LEFT, now) != null;
    }

    private static float[] add(float[] base, float[] v, float w) {
        float[] out = base == null ? new float[7] : base;
        for (int i = 0; i < 7; i++) {
            out[i] += v[i] * w;
        }
        return out;
    }

    private static float[] mirrorView(float[] v, HumanoidArm side) {
        if (side == HumanoidArm.RIGHT) {
            return v;
        }
        return new float[] {-v[0], v[1], v[2], v[3], -v[4], -v[5], -v[6]};
    }

    // ------------------------------------------------------------------ keyframes

    /** Stretches time so the blow (authored at 0.5) lands at this attack's own moment. */
    static float remap(float p, float upswing) {
        return p < upswing ? 0.5F * p / upswing : 0.5F + 0.5F * (p - upswing) / (1.0F - upswing);
    }

    /** One moment of a clip, mirrored for the left hand, with the stance filled in. */
    static float[] sample(float[][] keys, float t, boolean mirrored, float[] stance) {
        float[] out = new float[CHANNELS];
        float[] a = keys[0], b = keys[keys.length - 1];
        float f = 0.0F;
        if (t <= keys[0][0]) {
            b = keys[0];
        } else {
            for (int i = 1; i < keys.length; i++) {
                if (t <= keys[i][0]) {
                    a = keys[i - 1];
                    b = keys[i];
                    f = smooth(Mth.clamp((t - a[0]) / Math.max(1.0E-4F, b[0] - a[0]), 0.0F, 1.0F));
                    break;
                }
                a = keys[i];
                b = keys[i];
            }
        }
        float[] ka = mirrored ? mirror(slice(a)) : slice(a);
        float[] kb = mirrored ? mirror(slice(b)) : slice(b);
        for (int c = 0; c < CHANNELS; c++) {
            float x = ka[c], y = kb[c];
            if (c < 6) {
                if (x == S) {
                    x = stance[c];
                }
                if (y == S) {
                    y = stance[c];
                }
            }
            out[c] = Mth.lerp(f, x, y);
        }
        return out;
    }

    private static float[] slice(float[] key) {
        float[] out = new float[CHANNELS];
        System.arraycopy(key, 1, out, 0, CHANNELS);
        return out;
    }

    /** The same pose for the other side: arms and legs swap, turns to the side reverse. */
    static float[] mirror(float[] c) {
        float[] m = c.clone();
        m[RX] = c[LX];
        m[RY] = neg(c[LY]);
        m[RZ] = neg(c[LZ]);
        m[LX] = c[RX];
        m[LY] = neg(c[RY]);
        m[LZ] = neg(c[RZ]);
        m[TWIST] = -c[TWIST];
        m[RLEG] = c[LLEG];
        m[LLEG] = c[RLEG];
        m[RITEM] = c[LITEM];
        m[LITEM] = c[RITEM];
        m[SPIN] = -c[SPIN];
        return m;
    }

    private static float neg(float v) {
        return v == S || Float.isNaN(v) ? v : -v;
    }

    static float[] sampleView(float[][] keys, float t) {
        float[] out = new float[7];
        for (int i = 1; i < keys.length; i++) {
            if (t <= keys[i][0] || i == keys.length - 1) {
                float[] a = keys[i - 1], b = keys[i];
                float f = smooth(Mth.clamp((t - a[0]) / Math.max(1.0E-4F, b[0] - a[0]), 0.0F, 1.0F));
                for (int c = 0; c < 7; c++) {
                    out[c] = Mth.lerp(f, a[c + 1], b[c + 1]);
                }
                return out;
            }
        }
        return out;
    }

    private static void set(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }

    static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
