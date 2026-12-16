package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.Beyonder;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Beyonder's loading screens: while connecting, loading terrain, preparing a world or saving, the night
 * train to Tingen crosses a stone viaduct over the river under the red moon (tools/gen_loading.py paints
 * it). The train holds the middle of the view and the world rushes past it in layers: the skyline and the
 * far bank slowly, the river and the arches faster, telegraph poles whipping by in front. Its wheels turn
 * and its rods drive, steam chuffs from the cylinders, smoke streams back from the funnel with sparks, the
 * carriages dip over the rail joints and the headlamp lights the way. A cutting from the evening paper
 * carries a tip that changes every few seconds; the status and a brass progress bar sit at the bottom
 * right. One scene runs on across a whole join (connecting, then terrain), so the train doesn't restart.
 * Turn it off in the client settings for Minecraft's own screens.
 */
public final class LoadingScene {
    private static final int VIEW_W = 640, VIEW_H = 360;
    private static final float SPEED = 84.0F; // how fast the viaduct goes by, in view pixels a second
    private static final int RAIL_Y = 246, TRAIN_RAIL = 60, TRAIN_X = 150, TRAIN_W = 344, TRAIN_H = 64;
    private static final float MOON_X = 132, MOON_Y = 96;
    private static final ResourceLocation FONT = Beyonder.id("title");
    private static final ResourceLocation FONT_ITALIC = Beyonder.id("title_italic");
    private static final float TIP_SECONDS = 9.0F;
    private static final String[][] TIPS = {
        {"screen.beyonder.loading.tip.0.head", "screen.beyonder.loading.tip.0.body"},
        {"screen.beyonder.loading.tip.1.head", "screen.beyonder.loading.tip.1.body"},
        {"screen.beyonder.loading.tip.2.head", "screen.beyonder.loading.tip.2.body"},
        {"screen.beyonder.loading.tip.3.head", "screen.beyonder.loading.tip.3.body"},
        {"screen.beyonder.loading.tip.4.head", "screen.beyonder.loading.tip.4.body"},
        {"screen.beyonder.loading.tip.5.head", "screen.beyonder.loading.tip.5.body"},
        {"screen.beyonder.loading.tip.6.head", "screen.beyonder.loading.tip.6.body"},
        {"screen.beyonder.loading.tip.7.head", "screen.beyonder.loading.tip.7.body"},
        {"screen.beyonder.loading.tip.8.head", "screen.beyonder.loading.tip.8.body"},
        {"screen.beyonder.loading.tip.9.head", "screen.beyonder.loading.tip.9.body"},
        {"screen.beyonder.loading.tip.10.head", "screen.beyonder.loading.tip.10.body"},
        {"screen.beyonder.loading.tip.11.head", "screen.beyonder.loading.tip.11.body"},
        {"screen.beyonder.loading.tip.12.head", "screen.beyonder.loading.tip.12.body"},
        {"screen.beyonder.loading.tip.13.head", "screen.beyonder.loading.tip.13.body"},
        {"screen.beyonder.loading.tip.14.head", "screen.beyonder.loading.tip.14.body"},
        {"screen.beyonder.loading.tip.15.head", "screen.beyonder.loading.tip.15.body"},
    };
    // the train's vehicles in its texture (from, to) and where its wheels turn (x in the texture, big or not)
    private static final int[][] VEHICLES = {{0, 64}, {64, 130}, {130, 196}, {196, 238}, {238, TRAIN_W}};
    private static final int[] SMALL_WHEELS = {7, 16, 46, 55, 73, 82, 112, 121, 139, 148, 178, 187, 206, 218, 230, 252, 316};
    private static final int[] BIG_WHEELS = {278, 296};
    private static final int BIG_R = 9, SMALL_R = 5, CRANK = 5;

    private static final Random RANDOM = new Random();
    private static final List<float[]> SMOKE = new ArrayList<>();
    private static final List<float[]> STEAM = new ArrayList<>();
    private static final List<float[]> SPARKS = new ArrayList<>();
    private static long started = -1L, lastFrame;
    private static float smokeTimer;
    private static int lastQuarter, tip;
    private static float tipStart;
    private static boolean additive;

    private LoadingScene() {
    }

    private static ResourceLocation tex(String name) {
        return Beyonder.id("textures/gui/loading/" + name + ".png");
    }

    private static ResourceLocation titleTex(String name) {
        return Beyonder.id("textures/gui/title/" + name + ".png");
    }

    static boolean handles(Screen screen) {
        return (screen instanceof ConnectScreen || screen instanceof ReceivingLevelScreen || screen instanceof LevelLoadingScreen
                || screen instanceof GenericMessageScreen) && ClientConfig.bool(ClientConfig.LOADING_SCREEN, true)
                && !(screen instanceof ReceivingLevelScreen && GrayFogClient.covering()); // a mind going up or down: no train
    }

    /** Draws the scene in place of the loading screen (its buttons are drawn on top). */
    static void onRender(ScreenEvent.Render.Pre event) {
        Screen screen = event.getScreen();
        if (!handles(screen)) {
            return;
        }
        event.setCanceled(true);
        GuiGraphics g = event.getGuiGraphics();
        render(g, screen);
        for (GuiEventListener child : screen.children()) {
            // only buttons: the screen's own text (a boxed message on some screens) is what the status shows
            if (child instanceof AbstractButton b) {
                b.render(g, event.getMouseX(), event.getMouseY(), event.getPartialTick());
            }
        }
    }

    /** Moves the Cancel button of the connecting screen down under the status, out of the train's way. */
    static void onInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!handles(screen)) {
            return;
        }
        for (GuiEventListener child : screen.children()) {
            if (child instanceof Button b) {
                b.setWidth(100);
                b.setX(screen.width - 18 - 100);
                b.setY(screen.height - 14 - b.getHeight());
            }
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    private static void render(GuiGraphics g, Screen screen) {
        long now = Util.getMillis();
        if (started < 0L || now - lastFrame > 3000L) { // a new trip: nothing was loading a moment ago
            started = now;
            SMOKE.clear();
            STEAM.clear();
            SPARKS.clear();
            tip = RANDOM.nextInt(TIPS.length);
            tipStart = 0.0F;
            lastQuarter = 0;
        }
        float dt = Math.min(0.1F, (now - lastFrame) / 1000.0F);
        lastFrame = now;
        float t = (now - started) / 1000.0F;
        float dist = t * SPEED;

        int width = screen.width, height = screen.height;
        float scale = Math.max(width / (float) VIEW_W, height / (float) VIEW_H);
        float snap = scale * (float) Minecraft.getInstance().getWindow().getGuiScale();
        g.fill(0, 0, width, height, 0xFF06060C);
        g.pose().pushPose();
        g.pose().translate((width - VIEW_W * scale) / 2.0F, (height - VIEW_H * scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        additive(false);

        draw(g, tex("sky"), VIEW_W, VIEW_H, 0, 0, 1.0F, snap);
        additive(true);
        draw(g, titleTex("moon_glow"), 420, 420, MOON_X - 210, MOON_Y - 210, 0.75F + 0.2F * Mth.sin(t * 0.7F), snap);
        additive(false);
        draw(g, titleTex("moon"), 112, 112, MOON_X - 56, MOON_Y - 56, 1.0F, snap);
        strip(g, titleTex("clouds"), 688, 200, 4.0F, dist * 0.08F + t * 3.0F, 0.85F, snap);
        strip(g, tex("river"), VIEW_W, VIEW_H, 0.0F, dist * 0.45F, 1.0F, snap);
        reflection(g, t);
        strip(g, tex("far"), 1280, VIEW_H, 0.0F, dist * 0.06F, 1.0F, snap);
        strip(g, tex("bank"), 960, VIEW_H, 0.0F, dist * 0.22F, 1.0F, snap);
        strip(g, tex("mist"), VIEW_W, 70, 262.0F, dist * 0.6F + t * 6.0F, 0.95F, snap);
        strip(g, tex("viaduct"), VIEW_W, VIEW_H, 0.0F, dist, 1.0F, snap);
        // the headlamp lights the way ahead
        additive(true);
        draw(g, tex("beam"), 220, 90, TRAIN_X + 328, RAIL_Y - TRAIN_RAIL + 28 - 45, 0.85F + 0.15F * Mth.sin(t * 13.0F), snap);
        additive(false);
        train(g, dist, snap);
        engineWork(g, t, dist, dt);
        smoke(g, t, dt);
        strip(g, tex("near"), VIEW_W, VIEW_H, 0.0F, dist * 2.3F, 1.0F, snap);
        additive(false);
        g.blit(tex("vignette"), 0, 0, 0, 0, VIEW_W, VIEW_H, VIEW_W, VIEW_H);
        g.pose().popPose();

        clipping(g, width, height, t);
        status(g, screen, width, height, t);

        float fade = 1.0F - ease(t / 0.8F);
        if (fade > 0.0F) {
            g.fill(0, 0, width, height, Math.round(fade * 255) << 24);
        }
    }

    private static void additive(boolean on) {
        additive = on;
        blend();
    }

    /** Blending for the next blit; needed before each, since every g.fill turns blending off when it's done. */
    private static void blend() {
        RenderSystem.enableBlend();
        if (additive) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
    }

    /** A whole texture at (x, y), snapped to screen pixels so pixel art doesn't shimmer as it slides. */
    private static void draw(GuiGraphics g, ResourceLocation tex, int w, int h, float x, float y, float alpha, float snap) {
        g.pose().pushPose();
        g.pose().translate(Math.round(x * snap) / snap, Math.round(y * snap) / snap, 0.0F);
        g.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        blend();
        g.blit(tex, 0, 0, 0, 0, w, h, w, h);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }

    /** A layer that tiles sideways forever, slid left by `scroll`. */
    private static void strip(GuiGraphics g, ResourceLocation tex, int w, int h, float y, float scroll, float alpha, float snap) {
        float x = -Mth.positiveModulo(scroll, (float) w);
        for (; x < VIEW_W; x += w) {
            draw(g, tex, w, h, x, y, alpha, snap);
        }
    }

    /** The moon's broken reflection on the water, shimmering. */
    private static void reflection(GuiGraphics g, float t) {
        for (int k = 0; k < 14; k++) {
            float y = 270 + k * 5 + Mth.sin(t * 1.3F + k) * 0.8F;
            float half = 4.0F + k * 1.6F + Mth.sin(t * 2.7F + k * 1.9F) * 3.0F;
            float shift = Mth.sin(t * 1.9F + k * 0.7F) * 2.5F;
            int alpha = Math.round(Mth.clamp(110 - k * 6 + 30 * Mth.sin(t * 3.1F + k * 2.3F), 10, 160));
            int x0 = Math.round(MOON_X + shift - half), x1 = Math.round(MOON_X + shift + half);
            g.fill(x0, Math.round(y), x1, Math.round(y) + 1, (alpha << 24) | 0xD8505A);
        }
    }

    /** The carriages, tender and engine, each dipping a pixel as it rolls over a rail joint; then the wheels. */
    private static void train(GuiGraphics g, float dist, float snap) {
        float top = RAIL_Y - TRAIN_RAIL;
        for (int[] v : VEHICLES) {
            int dip = Mth.positiveModulo(dist + TRAIN_X + (v[0] + v[1]) / 2.0F, 40.0F) < 3.0F ? 1 : 0;
            g.pose().pushPose();
            g.pose().translate(TRAIN_X + v[0], top + dip, 0.0F);
            blend();
            g.blit(tex("train"), 0, 0, v[0], 0, v[1] - v[0], TRAIN_H, TRAIN_W, TRAIN_H);
            g.pose().popPose();
        }
        for (int x : SMALL_WHEELS) {
            wheel(g, "wheel_small", 10, TRAIN_X + x, RAIL_Y - SMALL_R, dist / SMALL_R);
        }
        for (int x : BIG_WHEELS) {
            wheel(g, "wheel_big", 18, TRAIN_X + x, RAIL_Y - BIG_R, dist / BIG_R);
        }
    }

    private static void wheel(GuiGraphics g, String name, int size, float cx, float cy, float turn) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        g.pose().mulPose(Axis.ZP.rotation(turn));
        blend();
        g.blit(tex(name), -size / 2, -size / 2, 0, 0, size, size, size, size);
        g.pose().popPose();
    }

    /** The coupling rod and the connecting rod driving the wheels, and steam chuffing from the cylinder. */
    private static void engineWork(GuiGraphics g, float t, float dist, float dt) {
        float a = dist / BIG_R;
        float cy = RAIL_Y - BIG_R;
        float px = Mth.cos(a) * CRANK, py = Mth.sin(a) * CRANK;
        float x1 = TRAIN_X + BIG_WHEELS[0] + px, x2 = TRAIN_X + BIG_WHEELS[1] + px, y = cy + py;
        // the crosshead slides in its guide behind the cylinder; the connecting rod runs to the front crank
        float crossX = TRAIN_X + 314 + px * 0.9F, crossY = RAIL_Y - 9;
        rod(g, x2, y, crossX, crossY, 1, 0xFF5A4A52);
        rod(g, x1 - 1, y, x2 + 1, y, 1, 0xFF7A6A70);
        g.fill(Math.round(x1) - 1, Math.round(y) - 1, Math.round(x1) + 1, Math.round(y) + 1, 0xFFB8903A);
        g.fill(Math.round(x2) - 1, Math.round(y) - 1, Math.round(x2) + 1, Math.round(y) + 1, 0xFFB8903A);
        // four chuffs to a turn of the wheels
        int quarter = Mth.floor(a / (Mth.PI / 2.0F));
        if (quarter != lastQuarter) {
            lastQuarter = quarter;
            STEAM.add(new float[] {TRAIN_X + 320, RAIL_Y - 8, 0.0F, 0.5F + RANDOM.nextFloat() * 0.3F});
        }
        for (int i = STEAM.size() - 1; i >= 0; i--) {
            float[] s = STEAM.get(i); // x, y, age, life
            s[2] += dt;
            if (s[2] >= s[3]) {
                STEAM.remove(i);
                continue;
            }
            float life = s[2] / s[3];
            s[0] -= dt * SPEED * Math.min(1.0F, s[2] * 4.0F);
            s[1] -= dt * 6.0F;
            puff(g, s[0], s[1], 4.0F + life * 10.0F, 0.85F, 0.82F, 0.86F, 0.45F * (1.0F - life));
        }
    }

    /** A straight rod between two points, `thick` view pixels wide. */
    private static void rod(GuiGraphics g, float x1, float y1, float x2, float y2, int thick, int color) {
        float len = Mth.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1));
        g.pose().pushPose();
        g.pose().translate(x1, y1, 0.0F);
        g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(y2 - y1, x2 - x1)));
        g.pose().scale(0.5F, 0.5F, 1.0F);
        g.fill(0, -thick, Math.round(len * 2.0F), thick, color);
        g.pose().popPose();
    }

    /** Smoke streaming back from the funnel (it leaves at the train's speed and slows to the still air), and sparks. */
    private static void smoke(GuiGraphics g, float t, float dt) {
        float fx = TRAIN_X + 309.5F, fy = RAIL_Y - TRAIN_RAIL + 8;
        smokeTimer -= dt;
        while (smokeTimer <= 0.0F) {
            smokeTimer += 0.055F;
            SMOKE.add(new float[] {fx + RANDOM.nextFloat() * 2.0F - 1.0F, fy, 0.0F, 3.4F + RANDOM.nextFloat() * 1.2F,
                    RANDOM.nextFloat() * 6.28F});
            if (RANDOM.nextFloat() < 0.12F) {
                SPARKS.add(new float[] {fx, fy, (RANDOM.nextFloat() - 0.7F) * 30.0F, -40.0F - RANDOM.nextFloat() * 40.0F, 0.0F,
                        0.5F + RANDOM.nextFloat() * 0.6F});
            }
        }
        for (int i = SMOKE.size() - 1; i >= 0; i--) {
            float[] s = SMOKE.get(i); // x, y, age, life, phase
            s[2] += dt;
            if (s[2] >= s[3]) {
                SMOKE.remove(i);
                continue;
            }
            float life = s[2] / s[3];
            s[0] -= dt * SPEED * (1.0F - (float) Math.exp(-s[2] * 1.6F));
            s[1] -= dt * (26.0F * (float) Math.exp(-s[2] * 0.9F) + 3.0F);
            s[1] += dt * Mth.sin(t * 1.4F + s[4]) * 3.0F;
            float size = 6.0F + life * 30.0F;
            // dark coal smoke, lit red by the moon as it thins
            float r = Mth.lerp(life, 0.34F, 0.56F), gr = Mth.lerp(life, 0.29F, 0.34F), b = Mth.lerp(life, 0.36F, 0.43F);
            puff(g, s[0], s[1], size, r, gr, b, 0.7F * (1.0F - life) * Math.min(1.0F, s[2] * 6.0F));
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().pushPose();
        g.pose().scale(0.5F, 0.5F, 1.0F);
        for (int i = SPARKS.size() - 1; i >= 0; i--) {
            float[] s = SPARKS.get(i); // x, y, vx, vy, age, life
            s[4] += dt;
            if (s[4] >= s[5]) {
                SPARKS.remove(i);
                continue;
            }
            s[2] -= dt * SPEED * 1.2F;
            s[3] += dt * 60.0F;
            s[0] += dt * s[2];
            s[1] += dt * s[3];
            float life = s[4] / s[5];
            int alpha = Math.round(255 * (1.0F - life));
            int color = life < 0.4F ? 0xFFD070 : 0xE0603A;
            int x = Math.round(s[0] * 2.0F), y = Math.round(s[1] * 2.0F);
            g.fill(x, y, x + 1, y + 1, (alpha << 24) | color);
        }
        g.pose().popPose();
    }

    private static void puff(GuiGraphics g, float x, float y, float size, float r, float gr, float b, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x - size / 2.0F, y - size / 2.0F, 0.0F);
        g.pose().scale(size / 16.0F, size / 16.0F, 1.0F);
        g.setColor(r, gr, b, alpha);
        blend();
        g.blit(tex("puff"), 0, 0, 0, 0, 16, 16, 16, 16);
        g.pose().popPose();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The cutting from the evening paper, a little askew; every few seconds it is swapped for the next. */
    private static void clipping(GuiGraphics g, int width, int height, float t) {
        float age = t - tipStart;
        if (age >= TIP_SECONDS) {
            tip = (tip + 1 + RANDOM.nextInt(TIPS.length - 1)) % TIPS.length; // never the same one twice
            tipStart = t;
            age = 0.0F;
        }
        float in = ease((age - (t < 1.0F ? 0.5F : 0.0F)) / 0.6F);
        float out = ease((age - (TIP_SECONDS - 0.5F)) / 0.5F);
        float shown = in * (1.0F - out);
        if (shown <= 0.02F) {
            return;
        }
        var font = Minecraft.getInstance().font;
        float cw = Math.min(196.0F, width * 0.33F), k = cw / 256.0F;
        float ch = 120.0F * k;
        float x = 14.0F - (1.0F - in) * 30.0F, y = height - ch - 12.0F + out * 20.0F;
        g.pose().pushPose();
        g.pose().translate(x + cw / 2.0F, y + ch / 2.0F, 0.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-1.4F));
        g.pose().translate(-cw / 2.0F, -ch / 2.0F, 0.0F);
        g.pose().scale(k, k, 1.0F);
        // a soft shadow under the paper
        g.fill(4, 5, 260, 125, (Math.round(90 * shown) << 24));
        g.setColor(1.0F, 1.0F, 1.0F, shown);
        additive(false);
        g.blit(tex("clipping"), 0, 0, 0, 0, 256, 120, 256, 120);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        int ink = (Math.max(5, Math.round(235 * shown)) << 24) | 0x2A2018;
        int faded = (Math.max(5, Math.round(200 * shown)) << 24) | 0x4A3A2A;
        Component masthead = Component.translatable("screen.beyonder.loading.masthead").withStyle(Style.EMPTY.withFont(FONT));
        text(g, masthead, 128.0F - font.width(masthead) * 0.82F / 2.0F, 9.0F, 0.82F, ink);
        Component edition = Component.translatable("screen.beyonder.loading.edition").withStyle(Style.EMPTY.withFont(FONT_ITALIC));
        text(g, edition, 128.0F - font.width(edition) * 0.7F / 2.0F, 26.0F, 0.7F, faded);
        Component head = Component.translatable(TIPS[tip][0]).withStyle(Style.EMPTY.withFont(FONT));
        float hs = Math.min(1.0F, 228.0F / Math.max(1, font.width(head)));
        text(g, head, 128.0F - font.width(head) * hs / 2.0F, 38.0F, hs, ink);
        g.fill(100, 52, 156, 53, ink);
        Component body = Component.translatable(TIPS[tip][1]).withStyle(Style.EMPTY.withFont(FONT_ITALIC));
        float bs = 1.06F;
        float line = 60.0F;
        for (FormattedCharSequence l : font.split(body, Math.round(228.0F / bs))) {
            g.pose().pushPose();
            g.pose().translate(14.0F, line, 0.0F);
            g.pose().scale(bs, bs, 1.0F);
            g.drawString(font, l, 0, 0, ink, false);
            g.pose().popPose();
            line += 12.5F;
        }
        g.pose().popPose();
    }

    private static void text(GuiGraphics g, Component c, float x, float y, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(s, s, 1.0F);
        g.drawString(Minecraft.getInstance().font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    /** What's happening, at the bottom right, over a brass bar: filled as the world loads, a sliding glint otherwise. */
    private static void status(GuiGraphics g, Screen screen, int width, int height, float t) {
        var font = Minecraft.getInstance().font;
        Component text = statusText(screen);
        int progress = progress(screen);
        if (progress >= 0) {
            text = Component.translatable("screen.beyonder.loading.percent", text, progress);
        }
        text = text.copy().withStyle(Style.EMPTY.withFont(FONT));
        boolean button = screen.children().stream().anyMatch(c -> c instanceof Button);
        int right = width - 18;
        int barW = 150;
        int barY = button ? height - 14 - 20 - 9 : height - 18;
        int textY = barY - 14;
        float appear = ease((t - 0.3F) / 0.6F);
        int alpha = Math.max(5, Math.round(255 * appear));
        g.drawString(font, text, right - font.width(text), textY, (alpha << 24) | 0xE8D8B0, true);
        int x0 = right - barW;
        g.fill(x0 - 1, barY - 1, right + 1, barY + 3, (Math.round(alpha * 0.8F) << 24) | 0x5A4428);
        g.fill(x0, barY, right, barY + 2, (Math.round(alpha * 0.85F) << 24) | 0x120C10);
        if (progress >= 0) {
            int fill = Math.round(barW * progress / 100.0F);
            g.fill(x0, barY, x0 + fill, barY + 2, (alpha << 24) | 0xB8903A);
            g.fill(x0, barY, x0 + fill, barY + 1, (alpha << 24) | 0xE8C070);
        } else {
            float p = 0.5F - 0.5F * Mth.cos(t * 1.6F);
            int c = Math.round(x0 + p * (barW - 30));
            for (int i = 0; i < 30; i++) {
                float w = 1.0F - Math.abs(i - 15) / 15.0F;
                g.fill(c + i, barY, c + i + 1, barY + 2, (Math.round(alpha * w) << 24) | 0xD8B060);
            }
        }
    }

    private static Component statusText(Screen screen) {
        if (screen instanceof ConnectScreen) {
            Object status = field(ConnectScreen.class, "status", screen);
            if (status instanceof Component c) {
                return c;
            }
        }
        if (screen instanceof LevelLoadingScreen) {
            return Component.translatable("screen.beyonder.loading.world");
        }
        if (screen instanceof ReceivingLevelScreen) {
            return Component.translatable("multiplayer.downloadingTerrain");
        }
        Component title = screen.getTitle();
        return title.getString().isEmpty() ? Component.translatable("connect.connecting") : title;
    }

    /** How far the world has loaded (0 to 100), or -1 when there's no way to tell. */
    private static int progress(Screen screen) {
        if (screen instanceof LevelLoadingScreen) {
            Object listener = field(LevelLoadingScreen.class, "progressListener", screen);
            if (listener instanceof StoringChunkProgressListener l) {
                return Mth.clamp(l.getProgress(), 0, 100);
            }
        }
        return -1;
    }

    private static Object field(Class<?> type, String name, Object owner) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
