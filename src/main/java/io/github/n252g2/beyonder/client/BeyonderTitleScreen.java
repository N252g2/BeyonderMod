package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.Beyonder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ModListScreen;

/**
 * Beyonder's own title screen, in place of Minecraft's: a painted night over Tingen under the red
 * moon (tools/gen_title.py paints the layers). The layers drift apart as the mouse moves; the moon's
 * glow breathes, clouds and two banks of fog slide past, windows and the gas lamp flicker, smoke rises
 * from the chimney pots, embers drift, and now and then a crow crosses the sky. On the left, the
 * brass logo over a slowly turning clock-sigil, a line of whispered flavour, and the menu. Everything
 * fades in on first open. Turn it off in the client settings for the vanilla screen.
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

    private final Random random = new Random();
    private final long opened = Util.getMillis();
    private final boolean firstTime = !shownBefore;
    private Component splash;
    private float parallaxX, parallaxY;
    private long lastFrame = opened;
    private final List<float[]> embers = new ArrayList<>();
    private final List<float[]> smoke = new ArrayList<>();
    private float smokeTimer;
    private float crowAt = 6.0F + new Random().nextFloat() * 6.0F;
    private float crowY;

    public BeyonderTitleScreen() {
        super(Component.translatable("narrator.screen.title"));
        shownBefore = true;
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
        }
        int x = 30;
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

        Component credits = Component.translatable("title.credits");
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
        return 26 + Math.round(logoWidth() * 210.0F / 901.0F) + 6;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float dt = Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        float t = time();

        // the mouse pulls the layers apart a little
        float tx = width > 0 ? (mouseX / (float) width - 0.5F) * 2.0F : 0.0F;
        float ty = height > 0 ? (mouseY / (float) height - 0.5F) * 2.0F : 0.0F;
        float k = 1.0F - (float) Math.exp(-dt * 2.5);
        parallaxX += (tx - parallaxX) * k;
        parallaxY += (ty - parallaxY) * k;

        float scale = Math.max(width / (float) VIEW_W, height / (float) VIEW_H);
        g.fill(0, 0, width, height, 0xFF06060C);
        g.pose().pushPose();
        g.pose().translate((width - VIEW_W * scale) / 2.0F, (height - VIEW_H * scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        layer(g, "sky", LW, LH, 0.12F, 0.0F, 0.0F, 1.0F);
        // the moon: it rises a little as the screen first opens, and its glow breathes
        float rise = firstTime ? (1.0F - ease(t / 4.0F)) * 26.0F : 0.0F;
        additive(true);
        layerAt(g, "moon_glow", 420, 420, 0.2F, PAD + 476 - 210, PAD + 122 - 210 + rise, 0.78F + 0.22F * Mth.sin(t * 0.7F));
        additive(false);
        layerAt(g, "moon", 112, 112, 0.2F, PAD + 476 - 56, PAD + 122 - 56 + rise, 1.0F);
        scrolling(g, "clouds", 200, 0.28F, PAD + 40, t * 3.0F, 1.0F);
        crow(g, t, dt);
        layer(g, "far", LW, LH, 0.4F, 0.0F, 0.0F, 1.0F);
        flicker(g, "windows_far_a", 0.4F, t, 0.3F);
        flicker(g, "windows_far_b", 0.4F, t, 1.7F);
        scrolling(g, "fog_far", LH, 0.5F, 0.0F, t * 4.5F, 0.95F);
        layer(g, "mid", LW, LH, 0.62F, 0.0F, 0.0F, 1.0F);
        flicker(g, "windows_mid_a", 0.62F, t, 2.9F);
        flicker(g, "windows_mid_b", 0.62F, t, 4.1F);
        layer(g, "clock", LW, LH, 0.62F, 0.0F, 0.0F, 1.0F);
        scrolling(g, "fog_near", LH, 0.78F, 0.0F, -t * 6.0F, 0.9F);
        layer(g, "near", LW, LH, 1.0F, 0.0F, 0.0F, 1.0F);
        float lamp = 0.82F + 0.1F * Mth.sin(t * 11.0F) + 0.08F * Mth.sin(t * 23.7F + 1.3F);
        additive(true);
        layer(g, "lamp_glow", LW, LH, 1.0F, 0.0F, 0.0F, lamp);
        additive(false);
        smoke(g, dt);
        g.blit(tex("vignette"), 0, 0, 0, 0, VIEW_W, VIEW_H, VIEW_W, VIEW_H);
        embers(g, dt);
        g.pose().popPose();

        logo(g, t);
        footer(g);

        // fade in from black
        float fade = 1.0F - ease(t / (firstTime ? 1.8F : 0.5F));
        if (fade > 0.0F) {
            g.fill(0, 0, width, height, (Math.round(fade * 255) << 24));
        }
    }

    private void additive(boolean on) {
        if (on) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Where a layer at this depth sits: shifted against the mouse, more the nearer it is. */
    private float offX(float depth) {
        return -PAD - parallaxX * PAD * 0.9F * depth;
    }

    private float offY(float depth) {
        return -PAD - parallaxY * PAD * 0.5F * depth;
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

    /** Now and then a crow flaps across the sky, behind the city. */
    private void crow(GuiGraphics g, float t, float dt) {
        float flight = t - crowAt;
        if (flight < 0.0F) {
            crowY = 60.0F + random.nextFloat() * 70.0F;
            return;
        }
        float x = VIEW_W + 20.0F - flight * 46.0F;
        if (x < -30.0F) {
            crowAt = t + 14.0F + random.nextFloat() * 12.0F;
            return;
        }
        float y = crowY + Mth.sin(flight * 1.7F) * 6.0F;
        int frame = ((int) (flight * 7.0F)) % 2;
        g.pose().pushPose();
        g.pose().translate(offX(0.3F) + PAD + x, offY(0.3F) + PAD + y, 0.0F);
        g.blit(tex("crow"), 0, 0, frame * 12, 0, 12, 8, 24, 8);
        g.pose().popPose();
    }

    private void logo(GuiGraphics g, float t) {
        float appear = ease((t - (firstTime ? 0.6F : 0.0F)) / 1.4F);
        if (appear <= 0.0F) {
            return;
        }
        int lw = logoWidth();
        int lh = Math.round(lw * 210.0F / 901.0F);
        int lx = 26, ly = 26 + Math.round((1.0F - appear) * 8.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // the turning clock-sigil behind the name
        Minecraft.getInstance().getTextureManager().getTexture(tex("sigil")).setFilter(true, false);
        float sigil = lw * 0.9F;
        g.pose().pushPose();
        g.pose().translate(lx + lw / 2.0F, ly + lh * 0.42F, 0.0F);
        g.pose().mulPose(Axis.ZP.rotation(t * 0.035F));
        g.pose().scale(sigil / 512.0F, sigil / 512.0F, 1.0F);
        g.setColor(1.0F, 1.0F, 1.0F, 0.13F * appear);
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
        float shimmer = Math.max(0.0F, Mth.sin(t * 0.55F)) * 0.22F;
        if (shimmer > 0.01F) {
            additive(true);
            g.setColor(1.0F, 0.9F, 0.7F, shimmer * appear);
            g.blit(tex("logo"), 0, 0, 0, 0, 901, 210, 901, 210);
            additive(false);
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
        // a whispered line under it
        float s = ease((t - (firstTime ? 1.4F : 0.2F)) / 1.2F) * (0.75F + 0.25F * Mth.sin(t * 1.3F));
        if (s > 0.02F) {
            g.drawString(font, splash, lx + 6, ly + lh + 8, (Math.round(s * 255) << 24) | 0xC9A86A, true);
        }
    }

    private void footer(GuiGraphics g) {
        String version = ModList.get().getModContainerById(Beyonder.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        Component line = Component.translatable("title.beyonder.version", version, SharedConstants.getCurrentVersion().getName());
        g.drawString(font, line, 4, height - 12, 0x8C8070, false);
    }
}
