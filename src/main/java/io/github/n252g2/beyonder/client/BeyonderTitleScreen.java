package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.Beyonder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ModListScreen;

/**
 * Beyonder's own title screen, in place of Minecraft's: a painted night over Tingen under the red
 * moon (tools/gen_title.py paints the layers), always moving. The camera drifts and breathes on its
 * own and the layers part as the mouse moves; the moon's glow breathes and clouds cross it; two banks
 * of fog roll past; rain slants down in passing showers; now and then lightning forks behind the city
 * and thunder follows; windows and the gas lamp flicker, moths circle the lamp, smoke rises from the
 * chimney pots, embers drift, the cathedral clock keeps real time, flocks of crows cross the sky, and
 * the watcher on the ridge stands with his coat and scarf blowing in the wind. On the left, the brass
 * logo (a glint runs across it) over two clock-sigils turning against each other, a whispered line
 * that writes itself out, and the menu sliding in. On first open the camera pushes in from black as
 * the moon rises and the first lightning breaks. Turn it off in the client settings for the vanilla
 * screen.
 */
public final class BeyonderTitleScreen extends Screen {
    static final int VIEW_W = 640, VIEW_H = 360, PAD = 24;
    static final int LW = VIEW_W + 2 * PAD, LH = VIEW_H + 2 * PAD;
    private static final ResourceLocation FONT = Beyonder.id("title");
    private static final ResourceLocation FONT_ITALIC = Beyonder.id("title_italic");
    private static final List<String> SPLASHES = List.of("title.beyonder.splash.0", "title.beyonder.splash.1",
            "title.beyonder.splash.2", "title.beyonder.splash.3", "title.beyonder.splash.4", "title.beyonder.splash.5",
            "title.beyonder.splash.6", "title.beyonder.splash.7", "title.beyonder.splash.8", "title.beyonder.splash.9");
    private static boolean shownBefore;
    // where things stand, in layer coordinates (which include the padding); tools/gen_title.py paints them there
    private static final float MOON_X = PAD + 476, MOON_Y = PAD + 122;
    private static final float CLOCK_X = PAD + 229.5F, CLOCK_Y = PAD + 156.5F;
    private static final float LAMP_X = PAD + 318, LAMP_Y = PAD + 262;
    private static final float WATCHER_X = PAD + 470, WATCHER_Y = PAD + 180;
    private static final int WATCHER_W = 40, WATCHER_H = 80, WATCHER_FRAMES = 6;

    private final Random random = new Random();
    private final long opened = Util.getMillis();
    private final boolean firstTime = !shownBefore;
    private Component splash;
    private float parallaxX, parallaxY;
    private long lastFrame = opened;
    private final List<float[]> embers = new ArrayList<>();
    private final List<float[]> smoke = new ArrayList<>();
    private float smokeTimer;
    private float camX, camY;
    private final List<float[]> crows = new ArrayList<>();
    private float flockAt;
    private final List<float[]> rain = new ArrayList<>();
    private float watcherFrame;
    private float flashAt, flashStart = -1.0F, thunderAt = -1.0F;
    private final List<float[]> bolt = new ArrayList<>();
    private String splashText;
    private boolean additive;

    public BeyonderTitleScreen() {
        super(Component.translatable("narrator.screen.title"));
        shownBefore = true;
        flockAt = 2.5F + random.nextFloat() * 3.0F;
        flashAt = firstTime ? 2.4F : 6.0F + random.nextFloat() * 8.0F;
    }

    /** Plays the opening again next time the screen opens (the VFX check photographs it). */
    static void replayIntro() {
        shownBefore = false;
    }

    private static ResourceLocation tex(String name) {
        return Beyonder.id("textures/gui/title/" + name + ".png");
    }

    static Component styled(String key, ResourceLocation font) {
        return Component.translatable(key).withStyle(Style.EMPTY.withFont(font));
    }

    /** Replaces Minecraft's title screen with this one (unless turned off). */
    static void onOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof TitleScreen && ClientConfig.bool(ClientConfig.TITLE_SCREEN, true)) {
            event.setNewScreen(new BeyonderTitleScreen());
        }
    }

    /** Remembers the last server joined, so the title screen can offer to go back. */
    static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        Minecraft mc = Minecraft.getInstance();
        ServerData server = mc.getCurrentServer();
        if (server != null && !mc.isLocalServer() && !server.isLan()) {
            try {
                Files.writeString(lastServerFile(mc), server.name + "\n" + server.ip + "\n", StandardCharsets.UTF_8);
            } catch (IOException e) {
                Beyonder.LOGGER.debug("Could not remember the last server", e);
            }
        }
    }

    private static Path lastServerFile(Minecraft mc) {
        return mc.gameDirectory.toPath().resolve("config").resolve("beyonder-last-server.txt");
    }

    private static String[] lastServer(Minecraft mc) {
        try {
            List<String> lines = Files.readAllLines(lastServerFile(mc), StandardCharsets.UTF_8);
            if (lines.size() >= 2 && !lines.get(1).isBlank()) {
                return new String[] {lines.get(0), lines.get(1).trim()};
            }
        } catch (IOException ignored) {
            // never joined a server yet
        }
        return null;
    }

    @Override
    protected void init() {
        if (splash == null) {
            splash = styled(SPLASHES.get(random.nextInt(SPLASHES.size())), FONT_ITALIC);
            splashText = splash.getString();
        }
        int x = margin() + 4;
        int y = logoBottom() + 34;
        int w = 150;
        long start = opened + (firstTime ? 1500L : 150L);
        int step = 0;
        String[] last = lastServer(minecraft);
        if (last != null) {
            String name = last[0].isBlank() ? last[1] : last[0];
            addRenderableWidget(new TitleButton(x, y, w, Component.translatable("title.beyonder.return", name).withStyle(Style.EMPTY.withFont(FONT)),
                    start + 90L * step++, () -> ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(last[1]),
                    new ServerData(name, last[1], ServerData.Type.OTHER), false, null)));
            y += TitleButton.HEIGHT + 4;
        }
        addRenderableWidget(new TitleButton(x, y, w, styled("menu.singleplayer", FONT), start + 90L * step++,
                () -> minecraft.setScreen(new SelectWorldScreen(this))));
        y += TitleButton.HEIGHT + 4;
        TitleButton multiplayer = addRenderableWidget(new TitleButton(x, y, w, styled("menu.multiplayer", FONT), start + 90L * step++,
                () -> minecraft.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))));
        multiplayer.active = minecraft.allowsMultiplayer();
        y += TitleButton.HEIGHT + 4;
        addRenderableWidget(new TitleButton(x, y, w, styled("menu.options", FONT), start + 90L * step++,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
        y += TitleButton.HEIGHT + 4;
        addRenderableWidget(new TitleButton(x, y, w, styled("fml.menu.mods", FONT), start + 90L * step++,
                () -> minecraft.setScreen(new ModListScreen(this))));
        y += TitleButton.HEIGHT + 4;
        addRenderableWidget(new TitleButton(x, y, w, styled("menu.quit", FONT), start + 90L * step,
                minecraft::stop));

        Component credits = Component.translatable("title.credits").withStyle(Style.EMPTY.withColor(0x8C8070));
        int cw = font.width(credits);
        addRenderableWidget(new PlainTextButton(width - cw - 4, height - 12, cw, 10, credits,
                b -> minecraft.setScreen(new CreditsAndAttributionScreen(this)), font));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Seconds since the screen opened. */
    private float time() {
        return (Util.getMillis() - opened) / 1000.0F;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    private int logoWidth() {
        return Math.min(250, Math.round(width * 0.4F));
    }

    private int logoBottom() {
        return margin() + Math.round(logoWidth() * 210.0F / 901.0F) + 6;
    }

    /** The logo's and menu's distance from the left edge: 26, down to 10 on a narrow (4:3) screen. */
    private int margin() {
        return Math.round(26 - 16 * narrowness());
    }

    /** 0 on a 16:9 screen or wider, 1 on a 4:3 one: how much the scene must make room for the menu. */
    private float narrowness() {
        float aspect = width / (float) Math.max(1, height);
        return Mth.clamp((16.0F / 9.0F - aspect) / (16.0F / 9.0F - 4.0F / 3.0F), 0.0F, 1.0F);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float dt = Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        float t = time();

        // the mouse pulls the layers apart a little, and the camera drifts slowly on its own
        float tx = width > 0 ? (mouseX / (float) width - 0.5F) * 2.0F : 0.0F;
        float ty = height > 0 ? (mouseY / (float) height - 0.5F) * 2.0F : 0.0F;
        float k = 1.0F - (float) Math.exp(-dt * 2.5);
        parallaxX += (tx - parallaxX) * k;
        parallaxY += (ty - parallaxY) * k;
        camX = Mth.clamp(parallaxX * 0.7F + 0.32F * Mth.sin(t * 0.061F) + 0.1F * Mth.sin(t * 0.17F + 2.0F), -1.0F, 1.0F);
        camY = Mth.clamp(parallaxY * 0.7F + 0.28F * Mth.sin(t * 0.043F + 1.0F), -1.0F, 1.0F);
        // a slow breath of the lens, and on first open a push in from further back
        float push = firstTime ? 0.14F * (1.0F - ease(t / 7.0F)) : 0.0F;
        float zoom = 1.0F + push + 0.03F * (0.5F - 0.5F * Mth.cos(t * 0.05F));
        float flash = flash(t);

        float scale = Math.max(width / (float) VIEW_W, height / (float) VIEW_H);
        g.fill(0, 0, width, height, 0xFF06060C);
        g.pose().pushPose();
        // on a narrower screen the scene's sides are cropped; crop less on the left, so the clock tower
        // stands clear of the menu
        float excess = VIEW_W * scale * zoom - width;
        g.pose().translate(width / 2.0F + excess * 0.3F * narrowness(), height / 2.0F, 0.0F);
        g.pose().scale(scale * zoom, scale * zoom, 1.0F);
        g.pose().translate(-VIEW_W / 2.0F, -VIEW_H / 2.0F, 0.0F);
        additive(false);

        layer(g, "sky", LW, LH, 0.12F, 0.0F, 0.0F, 1.0F);
        // the moon: it rises as the screen first opens, and its glow breathes
        float rise = firstTime ? (1.0F - ease(t / 5.0F)) * 34.0F : 0.0F;
        additive(true);
        layerAt(g, "moon_glow", 420, 420, 0.2F, MOON_X - 210, MOON_Y - 210 + rise, 0.74F + 0.26F * Mth.sin(t * 0.7F));
        additive(false);
        layerAt(g, "moon", 112, 112, 0.2F, MOON_X - 56, MOON_Y - 56 + rise, 1.0F);
        // lightning lights the sky behind the city, and the bolt forks down behind the far roofs
        if (flash > 0.0F) {
            g.fill(0, 0, VIEW_W, VIEW_H, (Math.round(flash * 120) << 24) | 0xB4A6F0);
            bolt(g, flash);
        }
        scrolling(g, "clouds", 200, 0.28F, PAD + 40, t * 6.0F, 1.0F);
        scrolling(g, "clouds", 200, 0.34F, PAD + 66, t * 11.0F + LW * 0.37F, 0.42F);
        crows(g, t, dt);
        layer(g, "far", LW, LH, 0.4F, 0.0F, 0.0F, 1.0F);
        flicker(g, "windows_far_a", 0.4F, t, 0.3F);
        flicker(g, "windows_far_b", 0.4F, t, 1.7F);
        scrolling(g, "fog_far", LH, 0.5F, 0.0F, t * 8.0F, 0.95F);
        layer(g, "mid", LW, LH, 0.62F, 0.0F, 0.0F, 1.0F);
        flicker(g, "windows_mid_a", 0.62F, t, 2.9F);
        flicker(g, "windows_mid_b", 0.62F, t, 4.1F);
        layer(g, "clock", LW, LH, 0.62F, 0.0F, 0.0F, 1.0F);
        clockHands(g);
        scrolling(g, "fog_near", LH, 0.78F, 0.0F, -t * 12.0F, 0.9F);
        layer(g, "near", LW, LH, 1.0F, 0.0F, 0.0F, 1.0F);
        watcher(g, t, dt);
        float lamp = 0.82F + 0.1F * Mth.sin(t * 11.0F) + 0.08F * Mth.sin(t * 23.7F + 1.3F);
        if (Mth.sin(t * 0.23F + 1.0F) > 0.992F) {
            lamp *= 0.25F + 0.5F * Math.abs(Mth.sin(t * 40.0F)); // the gas gutters
        }
        additive(true);
        layer(g, "lamp_glow", LW, LH, 1.0F, 0.0F, 0.0F, lamp);
        additive(false);
        moths(g, t, lamp);
        smoke(g, dt);
        g.pose().popPose();

        // in front of the scene, unmoved by the lens: rain, the vignette, embers
        g.pose().pushPose();
        g.pose().translate((width - VIEW_W * scale) / 2.0F, (height - VIEW_H * scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        rain(g, t, dt, flash);
        if (flash > 0.0F) {
            g.fill(0, 0, VIEW_W, VIEW_H, (Math.round(flash * 34) << 24) | 0x9C90D0);
        }
        blend();
        g.blit(tex("vignette"), 0, 0, 0, 0, VIEW_W, VIEW_H, VIEW_W, VIEW_H);
        embers(g, dt);
        g.pose().popPose();

        logo(g, t);
        footer(g);

        // fade in from black
        float fade = 1.0F - ease(t / (firstTime ? 2.2F : 0.5F));
        if (fade > 0.0F) {
            g.fill(0, 0, width, height, (Math.round(fade * 255) << 24));
        }
    }

    private void additive(boolean on) {
        additive = on;
        blend();
    }

    /**
     * Sets blending up for the next blit. Needed before every one: g.fill goes through a render type
     * that turns blending off again when it's done, and a blit without blending draws every pixel that
     * isn't fully clear as solid (the vignette as a black mask, the lamp's glow as a flat disc).
     */
    private void blend() {
        RenderSystem.enableBlend();
        if (additive) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Where a layer at this depth sits: shifted against the mouse, more the nearer it is. */
    private float offX(float depth) {
        return -PAD - camX * PAD * 0.9F * depth;
    }

    private float offY(float depth) {
        return -PAD - camY * PAD * 0.5F * depth;
    }

    private void layer(GuiGraphics g, String name, int w, int h, float depth, float x, float y, float alpha) {
        draw(g, tex(name), w, h, offX(depth) + x, offY(depth) + y, alpha);
    }

    /** A sprite placed in layer coordinates (which include the padding). */
    private void layerAt(GuiGraphics g, String name, int w, int h, float depth, float x, float y, float alpha) {
        draw(g, tex(name), w, h, offX(depth) + x, offY(depth) + y, alpha);
    }

    private void draw(GuiGraphics g, ResourceLocation tex, int w, int h, float x, float y, float alpha) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        blend();
        g.blit(tex, 0, 0, 0, 0, w, h, w, h);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }

    /** A strip that wraps around forever as it slides sideways. */
    private void scrolling(GuiGraphics g, String name, int h, float depth, float y, float scroll, float alpha) {
        float x0 = offX(depth) - Mth.positiveModulo(scroll, (float) LW);
        for (int i = 0; i < 3; i++) {
            draw(g, tex(name), LW, h, x0 + i * LW, offY(depth) + y, alpha);
        }
    }

    /** Lit windows that dim and brighten slowly, with now and then a quick gutter. */
    private void flicker(GuiGraphics g, String name, float depth, float t, float phase) {
        float a = 0.72F + 0.2F * Mth.sin(t * 0.45F + phase) + 0.08F * Mth.sin(t * 1.9F + phase * 3.0F);
        if (Mth.sin(t * 0.31F + phase * 7.0F) > 0.985F) {
            a *= 0.35F;
        }
        layer(g, name, LW, LH, depth, 0.0F, 0.0F, a);
    }

    /** Smoke from the chimney pots on the near roof. */
    private void smoke(GuiGraphics g, float dt) {
        smokeTimer -= dt;
        if (smokeTimer <= 0.0F) {
            smokeTimer = 0.35F;
            for (float potX : new float[] {PAD + 586, PAD + 596}) {
                smoke.add(new float[] {potX + random.nextFloat() * 3.0F, PAD + 199, 0.0F, 5.0F + random.nextFloat() * 3.0F});
            }
        }
        float ox = offX(1.0F), oy = offY(1.0F);
        for (int i = smoke.size() - 1; i >= 0; i--) {
            float[] p = smoke.get(i); // x, y, age, life
            p[2] += dt;
            if (p[2] >= p[3]) {
                smoke.remove(i);
                continue;
            }
            float life = p[2] / p[3];
            p[0] -= dt * (3.0F + 7.0F * life);
            p[1] -= dt * (7.0F - 3.0F * life);
            float size = 2.0F + life * 7.0F;
            int alpha = Math.round(110 * (1.0F - life) * Math.min(1.0F, p[2] * 3.0F));
            int x = Math.round(ox + p[0] - size / 2.0F), y = Math.round(oy + p[1] - size / 2.0F);
            g.fill(x, y, x + Math.round(size), y + Math.round(size), (alpha << 24) | 0x2A2232);
        }
    }

    /** Embers and ash drifting up through the whole view. */
    private void embers(GuiGraphics g, float dt) {
        while (embers.size() < 46) {
            embers.add(new float[] {random.nextFloat() * VIEW_W, random.nextFloat() * VIEW_H, 0.3F + random.nextFloat() * 0.7F,
                    random.nextFloat() * 6.28F});
        }
        float t = time();
        for (float[] e : embers) { // x, y, depth (speed and brightness), phase
            e[1] -= dt * 6.0F * e[2];
            e[0] += dt * (2.0F + Mth.sin(t * 0.8F + e[3]) * 3.0F) * e[2];
            if (e[1] < -4.0F || e[0] > VIEW_W + 4.0F) {
                e[0] = random.nextFloat() * VIEW_W * 0.9F;
                e[1] = VIEW_H + 4.0F;
            }
            float glow = 0.5F + 0.5F * Mth.sin(t * 2.3F + e[3] * 5.0F);
            int alpha = Math.round((60 + 120 * glow) * e[2]);
            int x = Math.round(e[0] - parallaxX * 10.0F * e[2]), y = Math.round(e[1] - parallaxY * 5.0F * e[2]);
            g.fill(x, y, x + 1, y + 1, (alpha << 24) | (e[2] > 0.7F ? 0xFF8A4A : 0xB0384A));
        }
    }

    /** Now and then a flock of crows (one to six) flaps across the sky, behind the city. */
    private void crows(GuiGraphics g, float t, float dt) {
        if (crows.isEmpty()) {
            if (t < flockAt) {
                return;
            }
            int n = 1 + random.nextInt(6);
            float y = 46.0F + random.nextFloat() * 84.0F;
            float speed = 40.0F + random.nextFloat() * 16.0F;
            for (int i = 0; i < n; i++) {
                int row = (i + 1) / 2;
                int side = i % 2 == 0 ? 1 : -1;
                // x, y, wingbeat phase, speed, size
                crows.add(new float[] {VIEW_W + 16.0F + row * 15.0F + random.nextFloat() * 6.0F, y + side * row * 7.0F + random.nextFloat() * 3.0F,
                        random.nextFloat() * 6.28F, speed * (0.94F + random.nextFloat() * 0.12F), 0.7F + random.nextFloat() * 0.35F});
            }
        }
        float ox = offX(0.3F) + PAD, oy = offY(0.3F) + PAD;
        for (int i = crows.size() - 1; i >= 0; i--) {
            float[] c = crows.get(i);
            c[0] -= dt * c[3];
            if (c[0] < -30.0F) {
                crows.remove(i);
                continue;
            }
            int frame = ((int) (t * 7.0F + c[2])) % 2;
            g.pose().pushPose();
            g.pose().translate(ox + c[0], oy + c[1] + Mth.sin(t * 1.7F + c[2]) * 4.0F, 0.0F);
            g.pose().scale(c[4], c[4], 1.0F);
            blend();
            g.blit(tex("crow"), 0, 0, frame * 12, 0, 12, 8, 24, 8);
            g.pose().popPose();
        }
        if (crows.isEmpty()) {
            flockAt = t + 9.0F + random.nextFloat() * 12.0F;
        }
    }

    /** The watcher on the ridge, his coat tails and scarf blowing; the wind gusts and eases. */
    private void watcher(GuiGraphics g, float t, float dt) {
        watcherFrame += dt * (6.0F + 3.5F * Mth.sin(t * 0.37F));
        int frame = Mth.positiveModulo((int) watcherFrame, WATCHER_FRAMES);
        g.pose().pushPose();
        g.pose().translate(offX(1.0F) + WATCHER_X, offY(1.0F) + WATCHER_Y, 0.0F);
        blend();
        g.blit(tex("watcher"), 0, 0, frame * WATCHER_W, 0, WATCHER_W, WATCHER_H, WATCHER_W * WATCHER_FRAMES, WATCHER_H);
        g.pose().popPose();
    }

    /** The cathedral clock keeps the real time; the red second hand ticks. */
    private void clockHands(GuiGraphics g) {
        LocalTime now = LocalTime.now();
        float tick = Math.min(1.0F, now.getNano() / 1.2e8F);
        float sec = now.getSecond() - 1.0F + tick + 0.08F * Mth.sin(tick * Mth.PI); // a small kick on each tick
        float min = now.getMinute() + now.getSecond() / 60.0F;
        float hour = now.getHour() % 12 + min / 60.0F;
        g.pose().pushPose();
        g.pose().translate(offX(0.62F) + CLOCK_X, offY(0.62F) + CLOCK_Y, 0.0F);
        g.pose().scale(0.25F, 0.25F, 1.0F); // quarter units, for fine hands
        hand(g, hour / 12.0F, 4, 13, 0xFF2A2018);
        hand(g, min / 60.0F, 2, 21, 0xFF2A2018);
        hand(g, sec / 60.0F, 1, 23, 0xFF9A1C24);
        g.fill(-2, -2, 2, 2, 0xFF2A2018);
        g.pose().popPose();
    }

    private static void hand(GuiGraphics g, float turn, int halfWidth, int length, int color) {
        g.pose().pushPose();
        g.pose().mulPose(Axis.ZP.rotation(turn * Mth.TWO_PI));
        g.fill(-halfWidth / 2 - halfWidth % 2, -length, halfWidth / 2 + 1, 3, color);
        g.pose().popPose();
    }

    /** Three moths circling the gas lamp. */
    private void moths(GuiGraphics g, float t, float lamp) {
        float cx = offX(1.0F) + LAMP_X, cy = offY(1.0F) + LAMP_Y - 1.0F;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        g.pose().scale(0.5F, 0.5F, 1.0F);
        for (int i = 0; i < 3; i++) {
            float a = t * (2.3F + i * 0.8F) + i * 2.1F;
            float r = 10.0F + 4.0F * Mth.sin(t * 1.3F + i);
            int x = Math.round(Mth.cos(a) * r + Mth.sin(t * 4.1F + i * 3.0F) * 3.0F);
            int y = Math.round(Mth.sin(a * 1.3F) * 8.0F + Mth.cos(t * 3.3F + i) * 2.5F);
            int alpha = Math.round(Mth.clamp(lamp, 0.2F, 1.0F) * 220);
            g.fill(x, y, x + 2, y + 1, (alpha << 24) | 0xE6D6AE);
        }
        g.pose().popPose();
    }

    /** How bright the lightning is now (0 most of the time); starts a new strike when one is due. */
    private float flash(float t) {
        if (thunderAt > 0.0F && t >= thunderAt) {
            thunderAt = -1.0F;
            Minecraft mc = Minecraft.getInstance();
            float volume = 0.2F * mc.options.getSoundSourceVolume(SoundSource.WEATHER);
            if (volume > 0.0F) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.55F + random.nextFloat() * 0.25F, volume));
            }
        }
        if (flashStart < 0.0F) {
            if (t < flashAt) {
                return 0.0F;
            }
            flashStart = t;
            thunderAt = t + 1.2F + random.nextFloat() * 1.8F;
            newBolt();
        }
        float s = t - flashStart;
        if (s > 0.9F) {
            flashStart = -1.0F;
            flashAt = t + 14.0F + random.nextFloat() * 20.0F;
            return 0.0F;
        }
        // a stroke, a second stroke, and a dying flicker
        float a = Math.max(0.0F, 1.0F - s / 0.09F) + 0.85F * Math.max(0.0F, 1.0F - Math.abs(s - 0.21F) / 0.06F)
                + 0.4F * Math.max(0.0F, 1.0F - Math.abs(s - 0.45F) / 0.14F);
        return Mth.clamp(a, 0.0F, 1.0F);
    }

    /** A forked bolt from the clouds down behind the far roofs, away from the moon. */
    private void newBolt() {
        bolt.clear();
        float x = 70.0F + random.nextFloat() * (VIEW_W - 140.0F);
        if (Math.abs(x - (MOON_X - PAD)) < 90.0F) {
            x = x < MOON_X - PAD ? x - 90.0F : x + 90.0F;
        }
        x = Mth.clamp(x, 40.0F, VIEW_W - 40.0F) + PAD;
        float y = PAD + 34.0F + random.nextFloat() * 20.0F;
        int forks = 0;
        while (y < PAD + 240.0F) { // it ends behind the far roofs
            float nx = x + (random.nextFloat() - 0.5F) * 13.0F;
            float ny = y + 6.0F + random.nextFloat() * 8.0F;
            bolt.add(new float[] {x, y, nx, ny, 1.0F});
            if (forks < 2 && random.nextFloat() < 0.22F) {
                forks++;
                float bx = nx, by = ny, dir = random.nextBoolean() ? 1.0F : -1.0F;
                for (int i = 0; i < 3 + random.nextInt(3); i++) {
                    float bnx = bx + dir * (4.0F + random.nextFloat() * 8.0F), bny = by + 5.0F + random.nextFloat() * 7.0F;
                    bolt.add(new float[] {bx, by, bnx, bny, 0.55F});
                    bx = bnx;
                    by = bny;
                }
            }
            x = nx;
            y = ny;
        }
    }

    private void bolt(GuiGraphics g, float flash) {
        float ox = offX(0.3F), oy = offY(0.3F);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0.0F);
        g.pose().scale(0.5F, 0.5F, 1.0F);
        for (float[] seg : bolt) {
            float len = Mth.sqrt((seg[2] - seg[0]) * (seg[2] - seg[0]) + (seg[3] - seg[1]) * (seg[3] - seg[1]));
            int steps = Math.max(1, Math.round(len * 2.0F));
            int glow = (Math.round(flash * seg[4] * 95) << 24) | 0xA898FF;
            int core = (Math.round(flash * seg[4] * 255) << 24) | 0xF4F0FF;
            for (int i = 0; i <= steps; i++) {
                int x = Math.round((seg[0] + (seg[2] - seg[0]) * i / steps) * 2.0F);
                int y = Math.round((seg[1] + (seg[3] - seg[1]) * i / steps) * 2.0F);
                g.fill(x - 2, y - 1, x + 3, y + 2, glow);
                g.fill(x, y, x + 1 + (seg[4] > 0.9F ? 1 : 0), y + 1, core);
            }
        }
        g.pose().popPose();
    }

    /** Thin rain slanting down on the wind, in showers that come and go; lightning catches it. */
    private void rain(GuiGraphics g, float t, float dt, float flash) {
        float shower = Mth.clamp(0.55F + 0.5F * Mth.sin(t * 0.07F - 0.6F), 0.12F, 1.0F);
        while (rain.size() < 240) {
            // x, y, depth (speed, length, brightness)
            rain.add(new float[] {random.nextFloat() * (VIEW_W + 120.0F), random.nextFloat() * VIEW_H, 0.35F + random.nextFloat() * 0.65F});
        }
        int count = Math.round(rain.size() * shower);
        g.pose().pushPose();
        g.pose().scale(0.5F, 0.5F, 1.0F);
        for (int i = 0; i < rain.size(); i++) {
            float[] d = rain.get(i);
            float speed = 170.0F + 260.0F * d[2];
            d[1] += dt * speed;
            d[0] -= dt * speed * 0.27F;
            if (d[1] > VIEW_H + 12.0F || d[0] < -12.0F) {
                d[0] = random.nextFloat() * (VIEW_W + 120.0F);
                d[1] = -14.0F - random.nextFloat() * 30.0F;
            }
            if (i >= count) {
                continue;
            }
            float len = 5.0F + 9.0F * d[2];
            int alpha = Math.min(255, Math.round((26 + 54 * d[2]) * (1.0F + 2.2F * flash)));
            int color = (alpha << 24) | 0xA9B5D2;
            int x = Math.round((d[0] - camX * 10.0F * d[2]) * 2.0F), y = Math.round(d[1] * 2.0F);
            int seg = Math.round(len * 2.0F / 3.0F);
            for (int j = 0; j < 3; j++) { // three short steps make the slant
                int sx = x + Math.round(j * seg * 0.27F);
                g.fill(sx, y - (j + 1) * seg, sx + 1, y - j * seg, color);
            }
        }
        g.pose().popPose();
    }

    private void logo(GuiGraphics g, float t) {
        float appear = ease((t - (firstTime ? 0.6F : 0.0F)) / 1.4F);
        if (appear <= 0.0F) {
            return;
        }
        int lw = logoWidth();
        int lh = Math.round(lw * 210.0F / 901.0F);
        int lx = margin(), ly = margin() + Math.round((1.0F - appear) * 8.0F);
        additive(false);
        // the turning clock-sigil behind the name
        Minecraft.getInstance().getTextureManager().getTexture(tex("sigil")).setFilter(true, false);
        float sigil = lw * 0.9F;
        g.pose().pushPose();
        g.pose().translate(lx + lw / 2.0F, ly + lh * 0.42F, 0.0F);
        g.pose().mulPose(Axis.ZP.rotation(t * 0.06F));
        g.pose().scale(sigil / 512.0F, sigil / 512.0F, 1.0F);
        g.setColor(1.0F, 1.0F, 1.0F, (0.12F + 0.03F * Mth.sin(t * 0.9F)) * appear);
        g.blit(tex("sigil"), -256, -256, 0, 0, 512, 512, 512, 512);
        // a smaller wheel inside, turning the other way like the works of a clock
        g.pose().mulPose(Axis.ZP.rotation(-t * 0.17F));
        g.pose().scale(0.58F, 0.58F, 1.0F);
        g.setColor(1.0F, 1.0F, 1.0F, 0.1F * appear);
        g.blit(tex("sigil"), -256, -256, 0, 0, 512, 512, 512, 512);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
        // the name, and now and then a slow shimmer across the brass
        Minecraft.getInstance().getTextureManager().getTexture(tex("logo")).setFilter(true, false);
        g.pose().pushPose();
        g.pose().translate(lx, ly, 0.0F);
        g.pose().scale(lw / 901.0F, lh / 210.0F, 1.0F);
        g.setColor(1.0F, 1.0F, 1.0F, appear);
        g.blit(tex("logo"), 0, 0, 0, 0, 901, 210, 901, 210);
        float shimmer = Math.max(0.0F, Mth.sin(t * 0.55F)) * 0.16F;
        if (shimmer > 0.01F) {
            additive(true);
            g.setColor(1.0F, 0.9F, 0.7F, shimmer * appear);
            g.blit(tex("logo"), 0, 0, 0, 0, 901, 210, 901, 210);
            additive(false);
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
        glint(g, t, lx, ly, lw, lh, appear);
        // a whispered line under it, writing itself out
        float since = t - (firstTime ? 1.6F : 0.2F);
        int shown = Mth.clamp((int) (since * 32.0F), 0, splashText.length());
        float s = Mth.clamp(since * 3.0F, 0.0F, 1.0F) * (0.78F + 0.22F * Mth.sin(t * 1.3F));
        if (shown > 0 && s > 0.02F) {
            g.drawString(font, Component.literal(splashText.substring(0, shown)).withStyle(Style.EMPTY.withFont(FONT_ITALIC)),
                    lx + 6, ly + lh + 8, (Math.round(s * 255) << 24) | 0xC9A86A, true);
        }
    }

    /** Every few seconds a band of light runs across the brass, left to right. */
    private void glint(GuiGraphics g, float t, int lx, int ly, int lw, int lh, float appear) {
        float period = 6.5F, sweep = 1.3F;
        float p = (t - (firstTime ? 2.2F : 0.8F)) % period;
        if (t < (firstTime ? 2.2F : 0.8F) || p > sweep) {
            return;
        }
        float centre = lx - 30.0F + (lw + 60.0F) * (p / sweep);
        additive(true);
        for (int i = -7; i <= 7; i++) {
            int x0 = Math.round(centre + i * 3.0F);
            float a = 0.75F * (float) Math.exp(-(i * i) / 12.0F) * appear;
            if (x0 + 3 < lx || x0 > lx + lw || a < 0.02F) {
                continue;
            }
            g.enableScissor(x0, ly, x0 + 3, ly + lh);
            g.pose().pushPose();
            g.pose().translate(lx, ly, 0.0F);
            g.pose().scale(lw / 901.0F, lh / 210.0F, 1.0F);
            g.setColor(1.0F, 0.92F, 0.75F, a);
            blend();
            g.blit(tex("logo"), 0, 0, 0, 0, 901, 210, 901, 210);
            g.pose().popPose();
            g.disableScissor();
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        additive(false);
    }

    private void footer(GuiGraphics g) {
        String version = ModList.get().getModContainerById(Beyonder.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        Component line = Component.translatable("title.beyonder.version", version, SharedConstants.getCurrentVersion().getName());
        // under the credits line when both won't fit side by side
        int credits = font.width(Component.translatable("title.credits"));
        boolean crowded = 4 + font.width(line) + 10 > width - credits - 4;
        g.drawString(font, line, 4, height - (crowded ? 22 : 12), 0x8C8070, false);
    }
}
