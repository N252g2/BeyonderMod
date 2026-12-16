package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.BodyAnimator;
import io.github.n252g2.beyonder.anim.Motion;
import io.github.n252g2.beyonder.anim.Pose;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.net.CharacterSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.npc.Lookalike;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Feeds every player in view to the body animator: each client tick it reads what they're doing
 * into their {@link Motion}, and just before a player is drawn it works out their {@link Pose} for
 * that frame, which the model (PlayerAnimator) and the renderer (PlayerRendererMixin) then use.
 *
 * <p>The character creator and the Tab menu's character page show a stand-in that walks or runs on
 * the spot so a bearing can be seen in motion.</p>
 */
public final class BodyMotion {
    private static final Map<Integer, Motion> MOTIONS = new HashMap<>();
    private static final Map<Integer, Pose> FRAMES = new HashMap<>();
    private static final Map<Integer, Motion.State> STATES = new HashMap<>();

    /** The preview's stand-in: 0 standing, 1 walking, 2 running. */
    public static final int STAND = 0, WALK = 1, RUN = 2;
    private static final Motion PREVIEW = new Motion(1);
    private static int previewGait = STAND;
    private static int previewBearing = -1;
    private static boolean drawingPreview;
    private static long previewTicks;

    private BodyMotion() {}

    // ------------------------------------------------------------------ settings

    public static boolean enabled() {
        try {
            return ClientConfig.PLAYER_ANIMATIONS.get();
        } catch (IllegalStateException e) {
            return true; // config not loaded yet
        }
    }

    /** What a body says about how it carries itself (the creator's choice while it's open; a passer-by's own). */
    public static Bearing bearing(LivingEntity entity) {
        if (entity instanceof Lookalike l) {
            return Bearing.of(Appearance.bearing(l.look()));
        }
        if (!(entity instanceof Player player)) {
            return Bearing.NATURAL;
        }
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && previewBearing >= 0) {
            return Bearing.of(previewBearing);
        }
        CharacterSyncPayload c = ClientInbox.character(player.getId());
        if (c == null || !c.created()) {
            return Bearing.NATURAL;
        }
        return Bearing.of(Appearance.bearing(c.appearance()));
    }

    /** While the creator or the character page is open: the bearing being tried on (-1 for none). */
    public static void previewBearing(int bearing) {
        previewBearing = bearing;
    }

    public static void previewGait(int gait) {
        previewGait = Mth.clamp(gait, STAND, RUN);
    }

    public static int previewGait() {
        return previewGait;
    }

    /** Wrapped round drawing the local player in a screen, so the drawing uses the stand-in. */
    public static void drawingPreview(boolean on) {
        drawingPreview = on;
    }

    // ------------------------------------------------------------------ each tick

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            MOTIONS.clear();
            FRAMES.clear();
            STATES.clear();
            return;
        }
        for (Player player : mc.level.players()) {
            Motion m = MOTIONS.computeIfAbsent(player.getId(), id -> new Motion(id * 31L + 7));
            read(m, player);
            Consumer<Motion> driver = DRIVERS.get(player.getId());
            if (driver != null) {
                driver.accept(m);
            }
            m.tick(bearing(player));
            Faces.tick(mc, player, m);
        }
        // passers-by in the streets move just the same
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Lookalike && e instanceof LivingEntity t) {
                Motion m = MOTIONS.computeIfAbsent(t.getId(), id -> new Motion(id * 31L + 7));
                read(m, t);
                m.tick(bearing(t));
                Faces.tick(mc, t, m);
            }
        }
        MOTIONS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        Faces.forget(id -> !MOTIONS.containsKey(id));
        DRIVERS.keySet().removeIf(id -> !MOTIONS.containsKey(id));
        FRAMES.keySet().removeIf(id -> !MOTIONS.containsKey(id));
        STATES.keySet().removeIf(id -> !MOTIONS.containsKey(id));

        // the stand-in walks on the spot in a straight line
        if (mc.player != null) {
            previewTicks++;
            readStill(PREVIEW, mc.player);
            float speed = previewGait == RUN ? 0.2806F : previewGait == WALK ? 0.2158F : 0.0F;
            PREVIEW.sprinting = previewGait == RUN;
            PREVIEW.x = 0;
            PREVIEW.z = 0;
            PREVIEW.nudge(0.0, 0.0, speed);
            PREVIEW.bodyYaw = 0;
            PREVIEW.eagerness = 4.0F;
            PREVIEW.tick(bearing(mc.player));
        }
    }

    private static final Map<Integer, Consumer<Motion>> DRIVERS = new HashMap<>();

    /** CI tours: says what a stand-in is doing (after the game's own reading each tick); null lets it be. */
    static void drive(Player player, Consumer<Motion> driver) {
        if (driver == null) {
            DRIVERS.remove(player.getId());
        } else {
            DRIVERS.put(player.getId(), driver);
        }
    }

    /** The motion that drives this player now (the creator's stand-in while it's drawn). */
    public static Motion of(LivingEntity player) {
        if (drawingPreview && player == Minecraft.getInstance().player) {
            return PREVIEW;
        }
        return MOTIONS.get(player.getId());
    }

    /** Ahead of drawing a player: their pose for this frame. */
    static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity player = event.getEntity();
        if (!(player instanceof AbstractClientPlayer) && !(player instanceof Lookalike)) {
            return;
        }
        if (!enabled()) {
            FRAMES.remove(player.getId());
            return;
        }
        Motion m = of(player);
        if (m == null) {
            FRAMES.remove(player.getId());
            return;
        }
        float partial = event.getPartialTick();
        Motion.State s = m.sample(partial);
        Pose p = FRAMES.computeIfAbsent(player.getId(), id -> new Pose());
        BodyAnimator.animate(s, bearing(player), player.tickCount + partial + (drawingPreview ? previewTicks : 0), p);
        Motion.State copy = STATES.computeIfAbsent(player.getId(), id -> new Motion.State());
        copy.copyFrom(s);
    }

    /** This frame's pose for a player, or null to leave them to the game. */
    public static Pose frame(LivingEntity player) {
        return enabled() ? FRAMES.get(player.getId()) : null;
    }

    /** The state behind {@link #frame}. */
    public static Motion.State state(LivingEntity player) {
        return STATES.get(player.getId());
    }

    // ------------------------------------------------------------------ first person

    private static final Pose VIEW = new Pose();
    private static long frameCount, viewFrame = -1;

    static void onRenderFrame(RenderFrameEvent.Pre event) {
        frameCount++;
    }

    /**
     * The first-person hands' sway (offset x, y, z in blocks, then turns in degrees), the first time
     * it's asked for in a frame; null after that (both hands share one sway) or when there's none.
     */
    public static float[] handSway(Player player, float partial) {
        if (viewFrame == frameCount || !enabled()) {
            return null;
        }
        viewFrame = frameCount;
        Motion m = MOTIONS.get(player.getId());
        if (m == null) {
            return null;
        }
        BodyAnimator.animate(m.sample(partial), bearing(player), player.tickCount + partial, VIEW);
        return VIEW.view;
    }

    // ------------------------------------------------------------------ reading a player

    private static void read(Motion m, LivingEntity player) {
        m.x = player.getX();
        m.y = player.getY();
        m.z = player.getZ();
        m.bodyYaw = player.yBodyRot;
        m.headYaw = Mth.wrapDegrees(player.yHeadRot - player.yBodyRot);
        m.headPitch = player.getXRot();
        m.onGround = player.onGround();
        m.inWater = player.isInWater();
        m.swimming = player.isVisuallySwimming();
        m.crawling = player.isVisuallyCrawling();
        m.climbing = player.onClimbable() && !player.onGround();
        m.sneaking = player.isCrouching();
        m.sprinting = player.isSprinting();
        m.flying = player.isFallFlying();
        m.sleeping = player.isSleeping();
        m.leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        float eyes = Math.max(0.5F, player.getEyeHeight() - 0.15F);
        m.water = Mth.clamp((float) player.getFluidHeight(FluidTags.WATER) / eyes, 0.0F, 1.0F);
        Entity vehicle = player.getVehicle();
        if (vehicle == null) {
            m.vehicle = Motion.ON_FOOT;
            m.vehicleSpeed = 0;
        } else {
            m.vehicle = vehicle instanceof AbstractHorse || vehicle instanceof Camel ? Motion.HORSE
                    : vehicle instanceof Boat ? Motion.BOAT : vehicle instanceof AbstractMinecart ? Motion.CART : Motion.SEAT;
            m.vehicleSpeed = (float) Math.sqrt(Mth.square(vehicle.getX() - vehicle.xo) + Mth.square(vehicle.getZ() - vehicle.zo));
        }
        m.hurtTime = player.hurtTime;
        m.use = Motion.NO_USE;
        if (player.isUsingItem()) {
            UseAnim anim = player.getUseItem().getUseAnimation();
            m.use = anim == UseAnim.EAT ? Motion.EAT : anim == UseAnim.DRINK ? Motion.DRINK : Motion.NO_USE;
            boolean mainHand = player.getUsedItemHand() == InteractionHand.MAIN_HAND;
            m.useRight = mainHand == (player.getMainArm() == HumanoidArm.RIGHT);
        }
        ItemStack main = player.getMainHandItem(), off = player.getOffhandItem();
        boolean rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        m.rightHand = hand(rightMain ? main : off);
        m.leftHand = hand(rightMain ? off : main);
        m.mainId = main.isEmpty() ? 0 : main.getItem().hashCode() * 31
                + (player == Minecraft.getInstance().player ? Minecraft.getInstance().player.getInventory().selected : 0);
        m.ladderTurn = Float.NaN;
        if (m.climbing) {
            BlockPos at = player.blockPosition();
            BlockState state = player.level().getBlockState(at);
            if (state.getBlock() instanceof LadderBlock) {
                float face = state.getValue(LadderBlock.FACING).getOpposite().toYRot();
                m.ladderTurn = Mth.clamp(Mth.wrapDegrees(face - player.yBodyRot), -100.0F, 100.0F);
            }
        }
        m.drawn = player instanceof Player p && PlayerAnimator.drawn(p);
    }

    /** The stand-in: the local player's hands and hurts, but standing on even ground. */
    private static void readStill(Motion m, Player player) {
        m.y = 0;
        m.headYaw = 0;
        m.headPitch = 0;
        m.onGround = true;
        m.inWater = m.swimming = m.crawling = m.climbing = m.sneaking = m.flying = m.sleeping = false;
        m.water = 0;
        m.vehicle = Motion.ON_FOOT;
        m.hurtTime = 0;
        m.use = Motion.NO_USE;
        m.leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        ItemStack main = player.getMainHandItem(), off = player.getOffhandItem();
        boolean rightMain = !m.leftHanded;
        m.rightHand = hand(rightMain ? main : off);
        m.leftHand = hand(rightMain ? off : main);
        m.drawn = false;
    }

    private static int hand(ItemStack stack) {
        if (stack.isEmpty()) {
            return Motion.EMPTY;
        }
        if (stack.getItem() instanceof BlockItem bi) {
            if (bi.getBlock() instanceof BaseTorchBlock) {
                return Motion.TORCH;
            }
            if (bi.getBlock() instanceof LanternBlock) {
                return Motion.LANTERN;
            }
        }
        return Motion.ITEM;
    }
}
