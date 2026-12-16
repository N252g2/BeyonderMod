package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.client.vfx.GrayFogMist;
import io.github.n252g2.beyonder.fog.FogPalace;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.GrayFogPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The space above the gray fog as a player sees it. Its sky is the fog's own gray (no sun, no clouds),
 * its depth a light haze, and its mist particles ({@link GrayFogMist}). The journey: the mist swirls up
 * around a card holder as the world greys and narrows (crimson-tinged when The Fool summons), until it
 * closes over their eyes; above, it parts to show the palace. Going back, it closes again, and they wake
 * in their body with a blink (or a red jolt when torn back by a blow). Up there, everyone wears a veil of
 * mist and light and is named only by their card.
 */
public final class GrayFogClient {
    /** The look of the space's depth haze and void (the mist itself is in GrayFogMist). */
    static final float FOG_R = 0.07F, FOG_G = 0.19F, FOG_B = 0.23F, HAZE_NEAR = 16.0F, HAZE_FAR = 115.0F;
    static final int ARRIVE_TICKS = 50, WAKE_TICKS = 44;
    static final ResourceLocation VEIL = Beyonder.id("textures/entity/veiled.png");
    static final ResourceLocation FOOL_VEIL = Beyonder.id("textures/entity/veiled_fool.png");

    private static final Map<UUID, Integer> TITLES = new HashMap<>();
    private static int phase = GrayFogPayload.TITLES, age, length = 1;
    private static int arrive = -1, wake = -1, cover;
    private static boolean torn, summoned;
    private static ResourceKey<Level> lastDim;

    private GrayFogClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GrayFogClient::onEffects);
        NeoForge.EVENT_BUS.addListener(GrayFogClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(GrayFogClient::onRenderFog);
        NeoForge.EVENT_BUS.addListener(GrayFogClient::onFogColor);
        NeoForge.EVENT_BUS.addListener(GrayFogClient::onFov);
        NeoForge.EVENT_BUS.addListener(GrayFogClient::onRenderGui);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, GrayFogClient::onScreenRender);
        NeoForge.EVENT_BUS.addListener(GrayFogClient::onRenderLevel);
    }

    private static final String[] NUMERALS = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII",
            "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX", "XXI"};
    /** How near a card's name must be to show, and how big it is. */
    static final double PLACARD_RANGE = 22.0;
    static final float PLACARD_SCALE = 0.01F;

    /** Each card's numeral and name, floating over the table in front of its seat, facing whoever looks. */
    private static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !above(mc)) { // before the mist, so it can't hide them
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        for (int a = 0; a < NUMERALS.length; a++) {
            Vec3 at = FogPalace.placard(a);
            double d = at.distanceTo(cam);
            if (d > PLACARD_RANGE || d < 1.7) {
                continue; // too far to read, or right under the sitter's nose
            }
            int alpha = Math.max(8, (int) (Mth.clamp((PLACARD_RANGE - d) / 6.0, 0.0, 1.0) * 255.0));
            Component text = Component.literal(NUMERALS[a] + "  ").withColor(0xC8A060).append(GrayFog.card(a).copy().withColor(0xEDE0C0));
            pose.pushPose();
            pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(PLACARD_SCALE, -PLACARD_SCALE, PLACARD_SCALE);
            font.drawInBatch(text, -font.width(text) / 2.0F, 0.0F, alpha << 24 | 0xFFFFFF, true, pose.last().pose(), buffers,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void onEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(Beyonder.id("gray_fog"), new Effects());
    }

    /** No sun, moon or clouds: a starry nebula over a sea of fog (GrayFogSky), and a cool teal cast on everything unlit. */
    static final class Effects extends DimensionSpecialEffects {
        Effects() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f view, Camera camera, Matrix4f projection,
                boolean foggy, Runnable setupFog) {
            GrayFogSky.render(view, projection, ticks + partialTick);
            return true;
        }

        @Override
        public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float flicker, float skyLight,
                int blockLight, int sky, Vector3f colors) {
            float warm = blockLight / 15.0F; // candlelight stays warm; the rest takes the fog's teal
            colors.set(colors.x * (0.6F + 0.4F * warm), colors.y * (0.86F + 0.14F * warm), colors.z * (0.98F + 0.02F * warm));
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return new Vec3(FOG_R, FOG_G, FOG_B);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
    }

    // ------------------------------------------------------------------ who's who up there

    static boolean above(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == GrayFog.LEVEL;
    }

    /** Whether this figure is veiled (everyone above the fog). */
    public static boolean veiled(Entity e) {
        return e instanceof Player && e.level().dimension() == GrayFog.LEVEL;
    }

    /** Whether to draw this figure's cyan rim: every veiled figure, but not your own body seen from inside it. */
    public static boolean outlined(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        return veiled(e) && !(e == mc.player && mc.options.getCameraType().isFirstPerson());
    }

    /** The rim's colour: cyan, or a dim red for The Fool; null for anyone not veiled. */
    public static Integer outlineColour(Entity e) {
        if (!veiled(e)) {
            return null;
        }
        Integer arcana = TITLES.get(e.getUUID());
        return arcana != null && arcana == GrayFog.FOOL ? 0xB83A44 : 0x5ED6E6;
    }

    /** A veiled figure's look: mist and light (The Fool's darker and denser). */
    static PlayerSkin veil(Player player) {
        Integer arcana = TITLES.get(player.getUUID());
        return new PlayerSkin(arcana != null && arcana == GrayFog.FOOL ? FOOL_VEIL : VEIL, null, null, null, PlayerSkin.Model.WIDE, true);
    }

    /** The name a veiled figure goes by: their card, or a nameless presence. */
    static Component title(Player player) {
        if (!veiled(player)) {
            return null;
        }
        Integer arcana = TITLES.get(player.getUUID());
        return arcana == null || arcana < 0 ? Component.translatable("hud.beyonder.gray_fog.presence").withStyle(ChatFormatting.GRAY)
                : GrayFog.card(arcana).copy().withStyle(ChatFormatting.GOLD);
    }

    // ------------------------------------------------------------------ the journey

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static void accept(GrayFogPayload p) {
        switch (p.phase()) {
            case GrayFogPayload.TITLES -> {
                TITLES.clear();
                TITLES.putAll(p.titles());
            }
            case GrayFogPayload.RISING, GrayFogPayload.SUMMONED -> {
                phase = p.phase();
                summoned = p.phase() == GrayFogPayload.SUMMONED;
                age = 0;
                length = Math.max(1, p.ticks());
                play(SoundEvents.PORTAL_TRIGGER, 0.55F, 0.22F);
                play(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5F, 0.8F);
            }
            case GrayFogPayload.LEAVING -> {
                phase = p.phase();
                age = 0;
                length = Math.max(1, p.ticks());
                play(SoundEvents.BEACON_DEACTIVATE, 0.5F, 0.7F);
            }
            case GrayFogPayload.WAKING, GrayFogPayload.TORN -> {
                torn = p.phase() == GrayFogPayload.TORN;
                phase = GrayFogPayload.TITLES;
                cover = 80; // the screen stays dark through the change of place
                if (torn) {
                    play(SoundEvents.GLASS_BREAK, 0.5F, 0.9F);
                }
            }
            case GrayFogPayload.CANCELLED -> {
                phase = GrayFogPayload.TITLES;
                play(SoundEvents.AMETHYST_BLOCK_BREAK, 0.6F, 0.6F);
            }
            default -> {}
        }
    }

    private static float density() {
        return ClientConfig.number(ClientConfig.GRAY_FOG_MIST, 1.0F);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        GrayFogPayload p;
        while ((p = ClientInbox.pollFog()) != null) {
            accept(p);
        }
        if (cover > 0) {
            cover--;
        }
        if (mc.level == null || mc.player == null) {
            return;
        }
        ResourceKey<Level> dim = mc.level.dimension();
        if (lastDim != null && dim != lastDim) {
            if (dim == GrayFog.LEVEL) {
                arrive = 0;
                phase = GrayFogPayload.TITLES;
                cover = 0;
                play(SoundEvents.BEACON_ACTIVATE, 0.5F, 0.8F);
                play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.0F);
            } else if (lastDim == GrayFog.LEVEL) {
                wake = 0;
                cover = 0;
                TITLES.clear();
                play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.7F);
            }
        }
        lastDim = dim;
        if (mc.isPaused()) {
            return;
        }
        boolean journey = phase == GrayFogPayload.RISING || phase == GrayFogPayload.SUMMONED || phase == GrayFogPayload.LEAVING;
        if (journey && ++age > length + 60) {
            phase = GrayFogPayload.TITLES; // the server never moved us: let it go
        }
        if (arrive >= 0 && ++arrive > ARRIVE_TICKS) {
            arrive = -1;
        }
        if (wake >= 0 && ++wake > WAKE_TICKS) {
            wake = -1;
            torn = false;
        }
        if (dim == GrayFog.LEVEL) {
            GrayFogMist.ambient(mc, density());
            GrayFogMist.veils(mc, TITLES);
            if (arrive >= 0 && arrive < 30) {
                GrayFogMist.parting(mc, arrive / 30.0F);
            }
            if (phase == GrayFogPayload.LEAVING) {
                GrayFogMist.closing(mc, progress(0.0F));
            }
        } else if (phase == GrayFogPayload.RISING || phase == GrayFogPayload.SUMMONED) {
            GrayFogMist.rising(mc, progress(0.0F), summoned);
        }
        if (wake >= 0 && wake < 24) {
            GrayFogMist.waking(mc, wake / 24.0F);
        }
    }

    private static float progress(float partial) {
        return Mth.clamp((age + partial) / length, 0.0F, 1.0F);
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float rise(float partial) {
        return phase == GrayFogPayload.RISING || phase == GrayFogPayload.SUMMONED ? progress(partial) : 0.0F;
    }

    private static float leaving(float partial) {
        return phase == GrayFogPayload.LEAVING ? progress(partial) : 0.0F;
    }

    /** 1 at the moment of arrival, easing to 0. */
    private static float arriving(float partial) {
        return arrive < 0 ? 0.0F : 1.0F - smooth((arrive + partial) / ARRIVE_TICKS);
    }

    /** Whether the screen is (to be) covered: the last of the rising, the change of place, waking's first dark. */
    static boolean covering() {
        return cover > 0 || rise(0.0F) >= 0.98F || leaving(0.0F) >= 0.98F;
    }

    // ------------------------------------------------------------------ how it looks

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = (float) event.getPartialTick();
        float near = event.getNearPlaneDistance(), far = event.getFarPlaneDistance();
        boolean changed = false;
        if (above(mc)) {
            near = Math.min(near, HAZE_NEAR);
            far = Math.min(far, HAZE_FAR);
            float a = arriving(partial), l = smooth(leaving(partial));
            far = Mth.lerp(Math.max(a, l), far, 3.0F);
            near = Mth.lerp(Math.max(a, l), near, 0.0F);
            changed = true;
        } else {
            float r = smooth(rise(partial));
            float w = wake < 0 ? 0.0F : 1.0F - smooth((wake + partial) / WAKE_TICKS);
            float k = Math.max(r, w);
            if (k > 0.0F) {
                far = Mth.lerp(k, far, 2.5F);
                near = Mth.lerp(k, near, 0.0F);
                changed = true;
            }
        }
        if (changed) {
            event.setNearPlaneDistance(near);
            event.setFarPlaneDistance(far);
            event.setCanceled(true);
        }
    }

    private static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (above(mc)) {
            event.setRed(FOG_R);
            event.setGreen(FOG_G);
            event.setBlue(FOG_B);
            return;
        }
        float r = smooth(rise((float) event.getPartialTick()));
        if (r > 0.0F) {
            float tr = summoned ? 0.32F : FOG_R, tg = summoned ? 0.08F : FOG_G, tb = summoned ? 0.12F : FOG_B;
            event.setRed(Mth.lerp(r, event.getRed(), tr));
            event.setGreen(Mth.lerp(r, event.getGreen(), tg));
            event.setBlue(Mth.lerp(r, event.getBlue(), tb));
        }
    }

    private static void onFov(ViewportEvent.ComputeFov event) {
        float partial = (float) event.getPartialTick();
        float narrow = smooth(Math.max(rise(partial), leaving(partial)));
        float wide = arriving(partial);
        if (narrow > 0.0F || wide > 0.0F) {
            event.setFOV(event.getFOV() * (1.0 - 0.18 * narrow + 0.12 * wide));
        }
    }

    /** The veil over the eyes: grey (or crimson-grey for a summons) closing as the mist rises, lifting on arrival; dark on waking. */
    private static int overlay(float partial) {
        if (cover > 0) {
            return 0xFF000000; // between the word to go and the change of place
        }
        float r = rise(partial), l = leaving(partial), a = arriving(partial);
        if (r > 0.0F) {
            return argb(smooth((r - 0.55F) / 0.45F), summoned ? 0x4A1820 : 0x10313A);
        }
        if (l > 0.0F) {
            return argb(smooth((l - 0.4F) / 0.6F), 0x10313A);
        }
        if (a > 0.0F) {
            return argb(smooth((a - 0.25F) / 0.75F), 0x10313A);
        }
        if (wake >= 0) {
            float t = wake + partial;
            float dark = t < 6 ? 1.0F : 1.0F - smooth((t - 6) / 16.0F);
            float blink = t > 26 && t < 32 ? Mth.sin((t - 26) / 6.0F * Mth.PI) * 0.85F : 0.0F;
            float alpha = Math.max(dark, blink);
            if (torn && t < 20) {
                return argb(Math.max(alpha, 0.75F * (1.0F - t / 20.0F)), t < 10 ? 0x7A0E0E : 0x000000);
            }
            return argb(alpha, 0x000000);
        }
        return 0;
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        return a <= 0 ? 0 : a << 24 | rgb & 0xFFFFFF;
    }

    static final ResourceLocation VIGNETTE = Beyonder.id("textures/gui/gray_fog_vignette.png");

    private static void onRenderGui(RenderGuiEvent.Post event) {
        if (above(Minecraft.getInstance())) {
            // the edges of sight darken, as in a dream
            int w = event.getGuiGraphics().guiWidth(), h = event.getGuiGraphics().guiHeight();
            RenderSystem.enableBlend();
            event.getGuiGraphics().blit(VIGNETTE, 0, 0, w, h, 0.0F, 0.0F, 256, 256, 256, 256);
            RenderSystem.disableBlend();
        }
        int colour = overlay(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (colour != 0) {
            event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), colour);
        }
    }

    /** While the place changes, the screen stays the veil's colour instead of showing the loading scene. */
    private static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof ReceivingLevelScreen && covering()) {
            int colour = cover > 0 ? 0xFF000000 : summoned && rise(0.0F) > 0.0F ? 0xFF4A1820 : 0xFF10313A;
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, colour);
            event.setCanceled(true);
        }
    }
}
