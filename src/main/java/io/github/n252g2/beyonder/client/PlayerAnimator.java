package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.Motion;
import io.github.n252g2.beyonder.anim.Pose;
import io.github.n252g2.beyonder.anim.Rig;
import io.github.n252g2.beyonder.client.combat.CombatAnimator;
import io.github.n252g2.beyonder.core.Emote;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.Equipment.Kind;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.EquipStatePayload;
import io.github.n252g2.beyonder.net.PlayerAnimPayload;
import io.github.n252g2.beyonder.npc.Lookalike;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Procedural body animation for players, in layers over the game's own pose each frame: the body
 * (standing, walking, swimming and the rest, in the character's bearing: see anim.BodyAnimator), a
 * combat stance while weapons are drawn (the fight itself is combat.CombatAnimator's), drawing and
 * sheathing, gun handling (recoil, reload) and ability casting.
 *
 * <p>Other players' weapon animations arrive from the server; this player's own start locally the
 * moment the key is pressed.</p>
 */
public final class PlayerAnimator {
    /** A running animation: what, its variant, and when it started (in the entity's tick count). */
    private record Active(PlayerAnim anim, int variant, float start, int ticks) {
        float progress(float now) {
            return Mth.clamp((now - start) / ticks, 0.0F, 1.0F);
        }
    }

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();

    /** Six angles: right arm x, y, z, then left arm x, y, z. NaN leaves that angle alone. */
    private static final float N = Float.NaN;

    private PlayerAnimator() {}

    // ------------------------------------------------------------------ bookkeeping

    public static void start(Entity player, PlayerAnim anim, int variant) {
        ACTIVE.put(player.getId(), new Active(anim, variant, player.tickCount, anim.ticks(variant)));
    }

    /** Progress 0-1 of a running animation of this kind, or -1. */
    public static float progress(Entity player, PlayerAnim anim, float partialTick) {
        Active a = ACTIVE.get(player.getId());
        if (a == null || a.anim != anim) {
            return -1.0F;
        }
        float p = a.progress(player.tickCount + partialTick);
        return p >= 1.0F ? -1.0F : p;
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ACTIVE.clear();
            return;
        }
        PlayerAnimPayload p;
        while ((p = ClientInbox.pollAnim()) != null) {
            Entity e = mc.level.getEntity(p.entityId());
            PlayerAnim anim = PlayerAnim.byId(p.anim());
            if (e != null && anim == PlayerAnim.EMOTE) {
                Emote emote = Emote.byId(p.variant());
                Motion m = e instanceof LivingEntity living ? BodyMotion.of(living) : null;
                if (emote != null && m != null) {
                    m.play(emote.fidget(BodyMotion.bearing((LivingEntity) e)));
                }
            } else if (e != null && anim != null) {
                start(e, anim, p.variant());
            }
        }
        ACTIVE.entrySet().removeIf(en -> {
            Entity e = mc.level.getEntity(en.getKey());
            return e == null || e.tickCount - en.getValue().start > en.getValue().ticks + 2;
        });
    }

    // ------------------------------------------------------------------ what a player has drawn

    static boolean drawn(Player player) {
        if (player.isLocalPlayer()) {
            return Equipment.isDrawn(player);
        }
        EquipStatePayload s = ClientInbox.equipment(player.getId());
        return s != null && s.drawn();
    }

    /** The main weapon, whether drawn or on the body. */
    static ItemStack weapon(Player player) {
        if (player.isLocalPlayer()) {
            return Equipment.item(player, Equipment.Slot.WEAPON);
        }
        EquipStatePayload s = ClientInbox.equipment(player.getId());
        return s == null ? ItemStack.EMPTY : s.item(EquipStatePayload.WEAPON);
    }

    // ------------------------------------------------------------------ posing (called from the model)

    private static final float[][] PARTS = new float[6][6];
    private static final Pose FOOTED = new Pose();

    public static void pose(HumanoidModel<?> model, LivingEntity entity, float limbSwing, float limbAmount, float ageInTicks) {
        if (entity instanceof Lookalike) {
            passerBy(model, entity, ageInTicks);
            return;
        }
        if (!(entity instanceof AbstractClientPlayer player)) {
            return;
        }
        // the game puts every other part back each frame itself, but not these
        model.head.x = 0.0F;
        model.head.z = 0.0F;
        model.body.x = 0.0F;
        model.body.z = 0.0F;
        if (ageInTicks == 0.0F) {
            return; // 0 = the first-person arm, which poses itself
        }
        float now = ageInTicks;
        Active active = ACTIVE.get(player.getId());
        float p = active == null ? 1.0F : active.progress(now);
        if (active != null && p >= 1.0F) {
            active = null;
        }
        boolean drawn = drawn(player);
        Kind kind = Kind.of(drawn ? player.getMainHandItem() : weapon(player));
        boolean using = player.isUsingItem();
        Bearing bearing = BodyMotion.bearing(player);
        boolean lying = player.isVisuallySwimming() || player.isFallFlying() || player.isSleeping() || player.isPassenger();
        float stanceW = 0.0F;
        if (drawn && !using && !lying) {
            stanceW = player.isSprinting() ? 0.45F : 1.0F;
            if (active != null && active.anim == PlayerAnim.DRAW) {
                stanceW *= smooth(Mth.clamp((p - 0.55F) / 0.45F, 0.0F, 1.0F));
            }
        }

        // 0. the body itself: how it stands, walks, breathes and everything else (anim.BodyAnimator)
        body(model, player, kind, bearing, stanceW);
        if (lying) {
            model.hat.copyFrom(model.head);
            return;
        }

        // 1. the stance while drawn (arms keep a little of the walk's swing)
        float[] stance = stance(kind, player.getOffhandItem(), bearing);
        if (stanceW > 0.0F) {
            Motion.State st = BodyMotion.state(player);
            float sway = st != null ? Mth.cos(st.phase) * 0.12F * st.walk : Mth.cos(limbSwing * 0.6662F) * 0.12F * limbAmount;
            float[] held = stance.clone();
            held[0] += sway;
            held[3] -= sway;
            held[1] += model.body.yRot; // arms turn with the torso
            held[4] += model.body.yRot;
            blend(model, held, stanceW);
        }

        // 2. the fight: guard, swings and their jolts, full body (see combat.CombatAnimator)
        CombatAnimator.pose(model, player, now, stance, drawn && !using, bearing);

        // 3. the running animation on top
        if (active != null) {
            float env = envelope(active.anim, p);
            Kind drawnKind = Kind.values()[Mth.clamp(active.variant, 0, Kind.values().length - 1)];
            float[] target = switch (active.anim) {
                case DRAW -> draw(drawnKind, p, stance(drawnKind, player.getOffhandItem(), bearing), bearing);
                case SHEATHE -> draw(drawnKind, 1.0F - p, stance(drawnKind, player.getOffhandItem(), bearing), bearing);
                case SWAP -> keys(p, new float[][] {
                        {0.0F, -0.6F, -0.3F, 0.0F, -0.6F, 0.3F, 0.0F},
                        {0.5F, -0.7F, -0.9F, 0.0F, -0.7F, 0.9F, 0.0F},
                        {1.0F, -0.6F, -0.3F, 0.0F, -0.6F, 0.3F, 0.0F}});
                case RECOIL -> null;
                case RELOAD -> reload(p, active.ticks);
                case CAST -> cast(active.variant, p);
                case DRINK -> new float[] {-1.95F, -0.55F, 0.0F, N, N, N};
                case EMOTE -> null; // played by the body animator as a fidget
                case DODGE -> new float[] {-0.35F, 0.0F, 0.85F, -0.35F, 0.0F, -0.85F}; // arms thrown out for balance
            };
            if (active.anim == PlayerAnim.RECOIL) {
                float kick = (1.0F - p) * (1.0F - p) * 0.45F;
                model.rightArm.xRot -= kick;
                if (using) {
                    model.leftArm.xRot -= kick;
                }
            } else if (target != null) {
                blend(model, target, env);
            }
            if (active.anim == PlayerAnim.DRINK) {
                model.head.xRot = Mth.lerp(env, model.head.xRot, model.head.xRot - 0.35F);
            }
        }
        model.hat.copyFrom(model.head);
    }

    /**
     * Lays the body animator's pose for this frame over the game's: torso, head, legs, and each arm
     * the game isn't busy with itself (a drawn bow, a raised shield, a swing). A drawn weapon's
     * footing (how the bearing stands with it) settles in while standing still.
     */
    /** A passer-by in the streets: the body layer alone, in their bearing's manner (they carry no weapons). */
    private static void passerBy(HumanoidModel<?> model, LivingEntity townsfolk, float ageInTicks) {
        model.head.x = 0.0F;
        model.head.z = 0.0F;
        model.body.x = 0.0F;
        model.body.z = 0.0F;
        if (ageInTicks == 0.0F) {
            return;
        }
        body(model, townsfolk, Kind.of(ItemStack.EMPTY), BodyMotion.bearing(townsfolk), 0.0F);
        model.hat.copyFrom(model.head);
    }

    private static void body(HumanoidModel<?> model, LivingEntity player, Kind kind, Bearing bearing, float stanceW) {
        Pose pose = BodyMotion.frame(player);
        Motion.State s = BodyMotion.state(player);
        if (pose == null || s == null) {
            return;
        }
        float extraLean = 0.0F, extraTwist = model.attackTime > 0.0F ? model.body.yRot : 0.0F; // keep the game's swing of the shoulders
        if (stanceW > 0.0F) {
            float w = stanceW * (1.0F - s.walk) * (1.0F - s.air);
            float[] f = bearing.footing(kind.ordinal());
            FOOTED.copyFrom(pose);
            FOOTED.rightLeg[0] += (f[0] - FOOTED.rightLeg[0]) * w;
            FOOTED.leftLeg[0] += (f[1] - FOOTED.leftLeg[0]) * w;
            FOOTED.rightLeg[2] += (f[2] - FOOTED.rightLeg[2]) * w;
            FOOTED.leftLeg[2] += (-f[2] - FOOTED.leftLeg[2]) * w;
            extraTwist += f[3] * w;
            extraLean += (f[4] - bearing.lean) * w;
            pose = FOOTED;
        }
        Rig.solve(pose, s.sneak, model.head.yRot, model.head.xRot, extraLean, extraTwist, PARTS);
        put(model.head, PARTS[Rig.HEAD], true);
        put(model.body, PARTS[Rig.BODY], true);
        HumanoidArm swinging = null;
        if (model.attackTime > 0.0F) {
            swinging = player.swingingArm == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        }
        put(model.rightArm, PARTS[Rig.RIGHT_ARM], !busy(model.rightArmPose) && swinging != HumanoidArm.RIGHT);
        put(model.leftArm, PARTS[Rig.LEFT_ARM], !busy(model.leftArmPose) && swinging != HumanoidArm.LEFT);
        if (pose.legs) {
            put(model.rightLeg, PARTS[Rig.RIGHT_LEG], true);
            put(model.leftLeg, PARTS[Rig.LEFT_LEG], true);
        }
    }

    /** Whether the game is holding this arm in a pose of its own (a drawn bow, a raised shield, a spyglass). */
    private static boolean busy(HumanoidModel.ArmPose pose) {
        return pose != HumanoidModel.ArmPose.EMPTY && pose != HumanoidModel.ArmPose.ITEM;
    }

    private static void put(ModelPart part, float[] v, boolean turn) {
        part.x = v[0];
        part.y = v[1];
        part.z = v[2];
        if (turn) {
            part.xRot = v[3];
            part.yRot = v[4];
            part.zRot = v[5];
        }
    }

    /** The whole body's sway, bob and lean about the feet (and its turn to face a ladder), after the game has turned it. */
    public static void root(LivingEntity player, PoseStack stack, float scale) {
        Pose p = BodyMotion.frame(player);
        if (p == null || player.isSleeping() || player.isFallFlying() || player.isVisuallySwimming()) {
            return;
        }
        if (p.rootYaw != 0.0F) {
            stack.mulPose(Axis.YP.rotationDegrees(-p.rootYaw));
        }
        stack.translate(p.rootX * scale, p.rootY * scale, -p.rootZ * scale);
        if (p.rootPitch != 0.0F) {
            stack.mulPose(Axis.XP.rotation(-p.rootPitch));
        }
        if (p.rootRoll != 0.0F) {
            stack.mulPose(Axis.ZP.rotation(-p.rootRoll));
        }
    }

    /** Puts both shoulders where the torso now is (after a fight has turned or leant it further). */
    public static void placeArms(HumanoidModel<?> model) {
        float[] at = new float[3];
        Rig.shoulder(model.body.x, model.body.y, model.body.z, model.body.xRot, model.body.yRot, true, at);
        model.rightArm.x = at[0];
        model.rightArm.y = at[1];
        model.rightArm.z = at[2];
        Rig.shoulder(model.body.x, model.body.y, model.body.z, model.body.xRot, model.body.yRot, false, at);
        model.leftArm.x = at[0];
        model.leftArm.y = at[1];
        model.leftArm.z = at[2];
    }

    // ------------------------------------------------------------------ poses

    /** The ready stance for each weapon in this bearing's manner; a gun or blade in the off hand changes the left arm. */
    static float[] stance(Kind kind, ItemStack offhand, Bearing bearing) {
        float[] s = Bearing.baseStance(kind.ordinal());
        Kind side = Kind.of(offhand);
        if (!offhand.isEmpty() && Equipment.isWeapon(offhand) && kind != Kind.HEAVY && kind != Kind.STAFF) {
            if (side == Kind.GUN) {
                s[3] = -0.55F; s[4] = 0.1F; s[5] = -0.05F;
            } else if (side == Kind.BLADE) {
                s[3] = -0.7F; s[4] = 0.25F; s[5] = -0.05F;
            }
        }
        return bearing.stance(kind.ordinal(), s, offhand.isEmpty());
    }

    /**
     * Drawing, from rest to the weapon's sheath to the stance (sheathing runs it backwards).
     * Blades sit on the left hip, guns in a holster on the right hip, heavy weapons and staves on the back.
     */
    static float[] draw(Kind kind, float t, float[] stance, Bearing bearing) {
        if (bearing == Bearing.GENTLEMAN && kind == Kind.BLADE) {
            // drawn with a fencer's salute: the hilt to the lips, then the point swept down and out
            return keys(t, new float[][] {
                    {0.0F, 0.0F, 0.0F, 0.05F, 0.0F, 0.0F, -0.05F},
                    {0.3F, -0.3F, -0.95F, -0.15F, stance[3], stance[4], stance[5]},
                    {0.55F, -2.25F, -0.45F, 0.05F, stance[3], stance[4], stance[5]},
                    {0.75F, -0.95F, 0.4F, 0.15F, stance[3], stance[4], stance[5]},
                    {1.0F, stance[0], stance[1], stance[2], stance[3], stance[4], stance[5]}});
        }
        return switch (kind) {
            case BLADE -> keys(t, new float[][] {
                    {0.0F, 0.0F, 0.0F, 0.05F, 0.0F, 0.0F, -0.05F},
                    {0.35F, -0.3F, -0.95F, -0.15F, -0.2F, 0.1F, -0.1F},
                    {0.7F, -1.9F, -0.25F, 0.2F, -0.3F, 0.2F, -0.1F},
                    {1.0F, stance[0], stance[1], stance[2], stance[3], stance[4], stance[5]}});
            case GUN -> keys(t, new float[][] {
                    {0.0F, 0.0F, 0.0F, 0.05F, 0.0F, 0.0F, -0.05F},
                    {0.35F, 0.3F, 0.05F, 0.12F, 0.0F, 0.0F, -0.05F},
                    {0.65F, -0.95F, -0.1F, 0.05F, -0.15F, 0.1F, -0.05F},
                    {1.0F, stance[0], stance[1], stance[2], stance[3], stance[4], stance[5]}});
            case FISTS -> keys(t, new float[][] {
                    {0.0F, 0.0F, 0.0F, 0.05F, 0.0F, 0.0F, -0.05F},
                    {0.5F, -1.5F, -0.6F, 0.0F, -1.5F, 0.6F, 0.0F},
                    {1.0F, stance[0], stance[1], stance[2], stance[3], stance[4], stance[5]}});
            default -> keys(t, new float[][] {      // over the shoulder
                    {0.0F, 0.0F, 0.0F, 0.05F, 0.0F, 0.0F, -0.05F},
                    {0.4F, -2.9F, -0.35F, -0.2F, -0.2F, 0.1F, -0.1F},
                    {0.7F, -1.6F, -0.3F, 0.0F, -0.8F, 0.4F, 0.0F},
                    {1.0F, stance[0], stance[1], stance[2], stance[3], stance[4], stance[5]}});
        };
    }

    /** Swing the cylinder out, thumb rounds in, snap it shut. */
    static float[] reload(float t, int ticks) {
        float thumb = t > 0.2F && t < 0.8F ? Mth.sin(t * Mth.PI * 10.0F) * 0.08F : 0.0F;
        return keys(t, new float[][] {
                {0.0F, -1.1F, -0.2F, 0.0F, -0.3F, 0.15F, 0.0F},
                {0.15F, -1.0F, -0.6F, 0.0F, -1.1F + thumb, 0.55F, 0.0F},
                {0.85F, -1.0F, -0.6F, 0.0F, -1.15F + thumb, 0.6F, 0.0F},
                {1.0F, -1.1F, -0.2F, 0.0F, -0.3F, 0.15F, 0.0F}});
    }

    static float[] cast(int variant, float t) {
        return switch (variant) {
            case PlayerAnim.CAST_CARD -> keys(t, new float[][] {   // a flick from across the chest
                    {0.0F, -1.2F, -0.9F, 0.0F, N, N, N},
                    {0.35F, -1.3F, -1.0F, 0.0F, N, N, N},
                    {0.55F, -1.55F, 0.65F, 0.2F, N, N, N},
                    {1.0F, -1.4F, 0.5F, 0.1F, N, N, N}});
            case PlayerAnim.CAST_AIR_BULLET -> keys(t, new float[][] { // a finger pointed like a pistol
                    {0.0F, -1.45F, -0.05F, 0.0F, -0.35F, 0.2F, 0.0F},
                    {0.45F, -1.57F, -0.05F, 0.0F, -0.35F, 0.2F, 0.0F},
                    {0.55F, -1.85F, -0.05F, 0.0F, -0.35F, 0.2F, 0.0F},
                    {1.0F, -1.57F, -0.05F, 0.0F, -0.35F, 0.2F, 0.0F}});
            case PlayerAnim.CAST_FLAME -> keys(t, new float[][] {  // arms swept back, then flung up
                    {0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F},
                    {0.3F, 0.7F, 0.0F, 0.15F, 0.7F, 0.0F, -0.15F},
                    {0.6F, -2.6F, 0.0F, 0.45F, -2.6F, 0.0F, -0.45F},
                    {1.0F, -2.4F, 0.0F, 0.4F, -2.4F, 0.0F, -0.4F}});
            case PlayerAnim.CAST_PAPER -> new float[] {-1.2F, -0.75F, 0.0F, -1.2F, 0.75F, 0.0F}; // arms crossed
            case PlayerAnim.CAST_DIVINE -> new float[] {-1.0F, -0.3F, 0.0F, -0.9F, 0.3F, 0.0F}; // hands held out together
            default -> new float[] {-2.0F, -0.2F, 0.1F, N, N, N};
        };
    }

    // ------------------------------------------------------------------ helpers

    /** Fade in and out so animations meet the pose around them smoothly. */
    private static float envelope(PlayerAnim anim, float p) {
        return switch (anim) {
            case DRAW -> 1.0F - smooth(Mth.clamp((p - 0.8F) / 0.2F, 0.0F, 1.0F)); // the stance takes over
            case SHEATHE -> 1.0F - smooth(Mth.clamp((p - 0.75F) / 0.25F, 0.0F, 1.0F));
            default -> smooth(Mth.clamp(p / 0.15F, 0.0F, 1.0F)) * (1.0F - smooth(Mth.clamp((p - 0.8F) / 0.2F, 0.0F, 1.0F)));
        };
    }

    /** Interpolates keyframes {t, rx, ry, rz, lx, ly, lz} with an ease between each. */
    static float[] keys(float t, float[][] frames) {
        float[] out = new float[6];
        if (t <= frames[0][0]) {
            System.arraycopy(frames[0], 1, out, 0, 6);
            return out;
        }
        for (int i = 1; i < frames.length; i++) {
            if (t <= frames[i][0] || i == frames.length - 1) {
                float[] a = frames[i - 1], b = frames[i];
                float f = smooth(Mth.clamp((t - a[0]) / Math.max(1.0E-4F, b[0] - a[0]), 0.0F, 1.0F));
                for (int k = 0; k < 6; k++) {
                    float x = a[k + 1], y = b[k + 1];
                    out[k] = Float.isNaN(x) || Float.isNaN(y) ? (Float.isNaN(y) ? N : y) : Mth.lerp(f, x, y);
                }
                return out;
            }
        }
        System.arraycopy(frames[frames.length - 1], 1, out, 0, 6);
        return out;
    }

    private static void blend(HumanoidModel<?> model, float[] pose, float w) {
        if (w <= 0.0F) {
            return;
        }
        set(model.rightArm, pose[0], pose[1], pose[2], w);
        set(model.leftArm, pose[3], pose[4], pose[5], w);
    }

    private static void set(ModelPart part, float x, float y, float z, float w) {
        if (!Float.isNaN(x)) {
            part.xRot = Mth.lerp(w, part.xRot, x);
        }
        if (!Float.isNaN(y)) {
            part.yRot = Mth.lerp(w, part.yRot, y);
        }
        if (!Float.isNaN(z)) {
            part.zRot = Mth.lerp(w, part.zRot, z);
        }
    }

    static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
