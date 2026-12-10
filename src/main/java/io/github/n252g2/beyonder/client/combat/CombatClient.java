package io.github.n252g2.beyonder.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.combat.Clip;
import io.github.n252g2.beyonder.combat.CombatRegistry;
import io.github.n252g2.beyonder.combat.CombatTargets;
import io.github.n252g2.beyonder.combat.Moveset;
import io.github.n252g2.beyonder.combat.Movesets;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.mixin.ItemInHandRendererInvoker;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.CombatActionPayload;
import io.github.n252g2.beyonder.net.CombatAnimPayload;
import io.github.n252g2.beyonder.net.StrikePayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * This player's side of melee combat, Better Combat style: left click (or hold it) swings the drawn
 * weapon through its combo, the swing lands part-way through and hits everything its arc passes
 * through, and you move slower mid-swing. Right click holds the guard up; raising it just as a
 * blow arrives parries it. Mining and vanilla hits are off while a melee weapon is drawn (sheathe it to
 * dig). The hands in first person are posed by the swing.
 */
public final class CombatClient {
    // the swing in progress
    private static boolean attacking;
    private static boolean struck = true;
    private static int combo;
    private static int current;
    private static boolean currentOffhand;
    private static Moveset moveset;
    private static Moveset.Attack attack;
    private static int startTick;
    private static int duration = 10;
    private static int impactTick;
    private static int lastEnd = -1000;
    private static boolean queued;
    // the guard
    private static boolean guarding;
    private static int lockedUntil = -1;
    /** For the CI tour: the guard stays up without the button held. */
    private static boolean testHold;

    private CombatClient() {}

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    // ------------------------------------------------------------------ input

    /** Before vanilla reads the keys: left clicks become swings while a melee weapon is drawn. */
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = mc();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            reset();
            return;
        }
        if (!Movesets.active(player)) {
            if (attacking) {
                cancelSwing(player, false);
            }
            if (guarding) {
                lower(player);
            }
            return;
        }
        if (mc.screen == null) {
            while (mc.options.keyAttack.consumeClick()) {
                press(player);
            }
        }
    }

    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = mc();
        if (mc.level == null) {
            CombatAnimator.clear();
            return;
        }
        LocalPlayer player = mc.player;
        CombatAnimPayload p;
        while ((p = ClientInbox.pollCombat()) != null) {
            if (player != null && p.entityId() == player.getId()) {
                if (p.kind() == CombatAnimPayload.STOP) {
                    cancelSwing(player, false); // our swing was parried
                    continue;
                }
                if (p.kind() == CombatAnimPayload.GUARD_BREAK) {
                    guarding = false;
                    lockedUntil = player.tickCount + Balance.guardBreakTicks();
                }
            }
            CombatAnimator.accept(mc.level, p);
        }
        CombatAnimator.tick(mc.level);
        if (player == null) {
            return;
        }
        int now = player.tickCount;
        if (attacking) {
            int t = now - startTick;
            if (attack.clip() == Clip.LUNGE && t == Math.max(0, impactTick - 3) && player.onGround()) {
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(player.getDeltaMovement().add(look.x * 0.55, 0.0, look.z * 0.55));
            }
            if (!struck && t >= impactTick) {
                strike(player);
            }
            if (t >= duration) {
                attacking = false;
                lastEnd = now;
                combo++;
                if ((queued || holding(mc)) && Movesets.active(player)) {
                    begin(player);
                }
                queued = false;
            }
        } else if (holding(mc) && Movesets.active(player) && !guarding) {
            begin(player);
        }
        if (guarding && !testHold && (!mc.options.keyUse.isDown() || mc.screen != null || !Movesets.canGuard(player))) {
            lower(player);
        }
    }

    private static boolean holding(Minecraft mc) {
        return mc.screen == null && mc.options.keyAttack.isDown() && mc.mouseHandler.isMouseGrabbed();
    }

    private static void press(LocalPlayer player) {
        if (attacking) {
            if (player.tickCount - startTick >= duration * 0.55F) {
                queued = true; // pressed late in a swing: the next follows straight on
            }
            return;
        }
        if (!guarding) {
            begin(player);
        }
    }

    /** No mining and no vanilla hits with a melee weapon out; right click guards. */
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = mc();
        LocalPlayer player = mc.player;
        if (player == null || !Movesets.active(player)) {
            return;
        }
        if (event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        if (!event.isUseItem() || !Movesets.canGuard(player)) {
            return;
        }
        HitResult hit = mc.hitResult;
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            boolean fight = hit == null || hit.getType() == HitResult.Type.MISS
                    || (hit instanceof EntityHitResult e && (e.getEntity() instanceof Enemy || e.getEntity() instanceof Player));
            if (!fight && !guarding) {
                return; // doors, chests and people first; if nothing comes of it, the off hand's turn raises the guard
            }
        } else if (!guarding && hit != null && hit.getType() == HitResult.Type.BLOCK && !player.getOffhandItem().isEmpty()
                && !Equipment.isWeapon(player.getOffhandItem())) {
            return; // a torch or a block in the off hand still goes down where you look
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        raise(player);
    }

    /** Slower on your feet mid-swing (by the weapon), and slower still behind a guard. */
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        float k = 1.0F;
        if (attacking && moveset != null) {
            k = moveset.moveSpeed();
        }
        if (guarding) {
            k = Math.min(k, 0.45F);
            player.setSprinting(false);
        }
        if (k < 1.0F) {
            event.getInput().forwardImpulse *= k;
            event.getInput().leftImpulse *= k;
        }
    }

    // ------------------------------------------------------------------ swinging

    private static void begin(LocalPlayer player) {
        if (player.isUsingItem() || player.hasEffect(CombatRegistry.STAGGERED) || guarding) {
            return;
        }
        int now = player.tickCount;
        if (now - lastEnd > Movesets.comboReset(duration)) {
            combo = 0;
        }
        boolean offhand = Movesets.offhandStep(player, combo);
        ItemStack weapon = Movesets.weapon(player, offhand);
        Moveset m = Movesets.of(weapon);
        if (m == null) {
            return;
        }
        moveset = m;
        attack = m.attack(Movesets.handStep(player, combo));
        duration = Movesets.duration(player, offhand);
        impactTick = Math.max(1, Math.round(duration * attack.upswing()));
        startTick = now;
        struck = false;
        attacking = true;
        current = combo;
        currentOffhand = offhand;
        boolean mirrored = offhand ^ (player.getMainArm() == HumanoidArm.LEFT);
        CombatAnimator.startAttack(player, attack.clip(), mirrored, duration, attack.upswing());
        PacketDistributor.sendToServer(new CombatActionPayload(CombatActionPayload.START, combo, offhand));
    }

    private static void strike(LocalPlayer player) {
        struck = true;
        Entity aimed = mc().hitResult instanceof EntityHitResult e ? e.getEntity() : null;
        List<Entity> targets = CombatTargets.find(player, moveset, attack, aimed);
        int[] ids = new int[targets.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = targets.get(i).getId();
        }
        PacketDistributor.sendToServer(new StrikePayload(current, currentOffhand, ids));
        player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), CombatRegistry.swish(attack.swish()),
                SoundSource.PLAYERS, 0.8F, 0.9F + player.getRandom().nextFloat() * 0.2F, false);
    }

    private static void cancelSwing(LocalPlayer player, boolean feint) {
        if (feint && attacking && !struck) {
            PacketDistributor.sendToServer(new CombatActionPayload(CombatActionPayload.FEINT, current, currentOffhand));
        }
        attacking = false;
        struck = true;
        queued = false;
        combo = 0;
        CombatAnimator.stop(player);
    }

    // ------------------------------------------------------------------ the guard

    private static void raise(LocalPlayer player) {
        if (guarding || player.tickCount < lockedUntil || player.hasEffect(CombatRegistry.STAGGERED)) {
            return;
        }
        if (attacking) {
            if (struck) {
                return; // mid follow-through; the held button raises it once the swing ends
            }
            cancelSwing(player, true); // a feint, straight into the guard
        }
        guarding = true;
        CombatAnimator.guard(player, true);
        PacketDistributor.sendToServer(new CombatActionPayload(CombatActionPayload.GUARD_ON, 0, false));
    }

    private static void lower(LocalPlayer player) {
        guarding = false;
        CombatAnimator.guard(player, false);
        PacketDistributor.sendToServer(new CombatActionPayload(CombatActionPayload.GUARD_OFF, 0, false));
    }

    private static void reset() {
        attacking = false;
        struck = true;
        guarding = false;
        queued = false;
        combo = 0;
        lastEnd = -1000;
        lockedUntil = -1;
    }

    public static boolean attacking() {
        return attacking;
    }

    public static boolean guarding() {
        return guarding;
    }

    // ------------------------------------------------------------------ for the CI screenshot tour

    /** Starts a given step of the combo now, as a click would. */
    public static void testSwing(LocalPlayer player, int step) {
        attacking = false;
        lastEnd = player.tickCount;
        combo = step;
        begin(player);
    }

    public static void testGuard(LocalPlayer player, boolean up) {
        testHold = up;
        if (up) {
            raise(player);
        } else if (guarding) {
            lower(player);
        }
    }

    // ------------------------------------------------------------------ first person

    /**
     * Draws a hand posed by the fight, in place of vanilla's (returns false to leave it to vanilla).
     * Bare fists show both hands while they're busy.
     */
    public static boolean renderHand(RenderHandEvent event) {
        Minecraft mc = mc();
        LocalPlayer player = mc.player;
        if (player == null || !Movesets.active(player)) {
            return false;
        }
        float partial = event.getPartialTick();
        float now = player.tickCount + partial;
        HumanoidArm side = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        ItemInHandRendererInvoker hands = (ItemInHandRendererInvoker) mc.gameRenderer.itemInHandRenderer;
        PoseStack pose = event.getPoseStack();
        if (event.getHand() == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()) {
            float[] main = CombatAnimator.firstPerson(player, side, now);
            float[] other = CombatAnimator.firstPerson(player, side.getOpposite(), now);
            if (main == null && other == null) {
                return false;
            }
            event.setCanceled(true);
            if (player.isInvisible()) {
                return true;
            }
            arm(hands, event, side, main);
            if (other != null && player.getOffhandItem().isEmpty()) {
                arm(hands, event, side.getOpposite(), other);
            }
            return true;
        }
        float[] tf = CombatAnimator.firstPerson(player, side, now);
        if (tf == null) {
            return false;
        }
        event.setCanceled(true);
        pose.pushPose();
        transform(pose, side, tf);
        Quaternionf turn = standardHold(player, event.getItemStack(), side);
        if (turn != null) {
            float k = side == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            pose.translate(0.6F * k, -0.58F, -0.74F);
            pose.mulPose(turn);
            pose.translate(-0.6F * k, 0.58F, 0.74F);
        }
        hands.beyonder$renderArmWithItem(player, partial, event.getInterpolatedPitch(), event.getHand(), 0.0F, event.getItemStack(),
                event.getEquipProgress(), pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
        return true;
    }

    private static void arm(ItemInHandRendererInvoker hands, RenderHandEvent event, HumanoidArm side, float[] tf) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        if (tf != null) {
            transform(pose, side, tf);
        }
        hands.beyonder$renderPlayerArm(pose, event.getMultiBufferSource(), event.getPackedLight(), event.getEquipProgress(), 0.0F, side);
        pose.popPose();
    }

    /**
     * The swings are authored for Beyonder's own weapon models, held tip up and a little towards the
     * view, flat to the screen. A flat item drawn the vanilla way (a sword or mace sprite, held on the
     * diagonal) is turned into that hold first, about the grip, so it swings the same. Null when the
     * item is already held that way.
     */
    private static Quaternionf standardHold(LocalPlayer player, ItemStack stack, HumanoidArm side) {
        if (stack.isEmpty()) {
            return null;
        }
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, 0);
        ItemTransform held = model.getTransforms().getTransform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        Vector3f r = held.rotation;
        if (Math.abs(r.y() - 90.0F) < 1.0F) {
            return null;
        }
        float d = Mth.DEG_TO_RAD;
        Matrix3f item = new Matrix3f().rotationXYZ(r.x() * d, r.y() * d, r.z() * d);
        Matrix3f standard = new Matrix3f().rotationXYZ(20.0F * d, 90.0F * d, 0.0F);
        Matrix3f from = basis(item, new Vector3f(1.0F, 1.0F, 0.0F).normalize(), new Vector3f(0.0F, 0.0F, 1.0F));
        Matrix3f to = basis(standard, new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f(0.0F, 0.0F, 1.0F));
        Matrix3f c = to.mul(from.transpose(new Matrix3f()), new Matrix3f());
        if (side == HumanoidArm.LEFT) {
            Matrix3f m = new Matrix3f().scaling(-1.0F, 1.0F, 1.0F);
            c = m.mul(c, new Matrix3f()).mul(m);
        }
        return c.getNormalizedRotation(new Quaternionf());
    }

    /** A frame from a held item's blade direction and the normal of its flat side. */
    private static Matrix3f basis(Matrix3f hold, Vector3f blade, Vector3f flat) {
        Vector3f x = hold.transform(new Vector3f(blade));
        Vector3f y = hold.transform(new Vector3f(flat));
        Vector3f z = x.cross(y, new Vector3f());
        return new Matrix3f().setColumn(0, x).setColumn(1, y).setColumn(2, z);
    }

    /** Offsets the hand, then turns it about the grip (and rolls the weapon about its length). */
    private static void transform(PoseStack pose, HumanoidArm side, float[] tf) {
        float k = side == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float px = 0.6F * k, py = -0.58F, pz = -0.74F;
        pose.translate(tf[0], tf[1], tf[2]);
        pose.translate(px, py, pz);
        pose.mulPose(Axis.YP.rotationDegrees(tf[4]));
        pose.mulPose(Axis.XP.rotationDegrees(tf[3]));
        pose.mulPose(Axis.ZP.rotationDegrees(tf[5]));
        pose.mulPose(Axis.YP.rotationDegrees(tf[6]));
        pose.translate(-px, -py, -pz);
    }
}
