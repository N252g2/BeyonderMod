package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * The sky above the gray fog: a starry nebula in teal, blue, violet and rose over an endless sea of
 * fog (an original painting, tools/grayfog/paint.py), wrapped round the camera on a sphere and turning
 * very slowly. Breathes a little brighter and dimmer.
 */
final class GrayFogSky {
    static final ResourceLocation TEXTURE = Beyonder.id("textures/environment/gray_fog_sky.png");
    /** How fast the heavens turn (degrees a tick) and how much they breathe. */
    static final float TURN = 0.0015F, BREATH = 0.08F, BRIGHTNESS = 1.3F;
    private static VertexBuffer sphere;
    private static boolean filtered;

    private GrayFogSky() {}

    private static VertexBuffer build() {
        int stacks = 32, slices = 64;
        float r = 100.0F;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks, v1 = (float) (i + 1) / stacks;
            float lat0 = Mth.HALF_PI - v0 * Mth.PI, lat1 = Mth.HALF_PI - v1 * Mth.PI;
            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices, u1 = (float) (j + 1) / slices;
                float lon0 = u0 * Mth.TWO_PI, lon1 = u1 * Mth.TWO_PI;
                vertex(b, r, lat0, lon0, u0, v0);
                vertex(b, r, lat1, lon0, u0, v1);
                vertex(b, r, lat1, lon1, u1, v1);
                vertex(b, r, lat0, lon1, u1, v0);
            }
        }
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(b.buildOrThrow());
        VertexBuffer.unbind();
        return buffer;
    }

    private static void vertex(BufferBuilder b, float r, float lat, float lon, float u, float v) {
        b.addVertex(r * Mth.cos(lat) * Mth.cos(lon), r * Mth.sin(lat), r * Mth.cos(lat) * Mth.sin(lon)).setUv(u, v);
    }

    static void render(Matrix4f view, Matrix4f projection, float time) {
        if (sphere == null) {
            sphere = build();
        }
        if (!filtered) {
            Minecraft.getInstance().getTextureManager().getTexture(TEXTURE).setFilter(true, false);
            filtered = true;
        }
        float glow = BRIGHTNESS * (1.0F - BREATH * 0.5F + BREATH * 0.5F * Mth.sin(time * 0.01F));
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShaderColor(glow, glow, glow, 1.0F);
        Matrix4f m = new Matrix4f(view).rotateY(time * TURN * Mth.DEG_TO_RAD);
        sphere.bind();
        sphere.drawWithShader(m, projection, RenderSystem.getShader());
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }
}
