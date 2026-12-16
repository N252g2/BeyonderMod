package io.github.n252g2.beyonder.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A piece of the gray fog: a soft puff of mist (blended) or a glowing ember (added light). Drawn with
 * the soft mist shader (no ragged cut-off at its edges) and without writing depth, so puffs melt into
 * each other and never hide what's behind them by a hard line; it fades in and out, grows a little,
 * turns slowly, and thins away as the camera comes into it. Under an Iris shader pack (which draws
 * unknown particle types opaque) it falls back to the ordinary translucent sheet.
 */
public class FogParticle extends TextureSheetParticle {
    static final ParticleRenderType SOFT = type(false);
    static final ParticleRenderType GLOW = type(true);

    private static ParticleRenderType type(boolean additive) {
        return new ParticleRenderType() {
            @Override
            public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
                RenderSystem.depthMask(false);
                RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
                RenderSystem.enableBlend();
                if (additive) {
                    RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                } else {
                    RenderSystem.defaultBlendFunc();
                }
                if (GrayFogShaders.mist != null) {
                    RenderSystem.setShader(() -> GrayFogShaders.mist);
                }
                return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            }

            @Override
            public String toString() {
                return additive ? "beyonder:fog_glow" : "beyonder:fog_soft";
            }
        };
    }

    private final boolean glow;
    private final float peak, sizeFrom, sizeTo, spin, pulse, phase;
    private final int fadeIn;

    /**
     * @param size  half-width at birth, in blocks; {@code grow} multiplies it by the end of its life
     * @param pulse how much an ember's light breathes (0 none)
     */
    FogParticle(ClientLevel level, SpriteSet sprites, Vec3 at, Vec3 vel, int rgb, float alpha, float size, float grow, int life,
            boolean glow, float pulse, RandomSource r) {
        super(level, at.x, at.y, at.z);
        this.xd = vel.x;
        this.yd = vel.y;
        this.zd = vel.z;
        this.friction = 1.0F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = life;
        this.rCol = (rgb >> 16 & 255) / 255.0F;
        this.gCol = (rgb >> 8 & 255) / 255.0F;
        this.bCol = (rgb & 255) / 255.0F;
        this.peak = alpha;
        this.alpha = 0.0F;
        this.glow = glow;
        this.sizeFrom = size;
        this.sizeTo = size * grow;
        this.spin = (r.nextFloat() - 0.5F) * 0.004F;
        this.roll = r.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.pulse = pulse;
        this.phase = r.nextFloat() * Mth.TWO_PI;
        this.fadeIn = Math.max(4, life / 5);
        this.pickSprite(sprites);
        float box = Math.max(0.2F, sizeTo * 2.0F); // a box its full size, so a big soft puff isn't culled while it still shows
        this.setSize(box, box);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        super.tick();
        this.roll += spin;
    }

    @Override
    public float getQuadSize(float partial) {
        return Mth.lerp((age + partial) / lifetime, sizeFrom, sizeTo);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        float t = (age + partial) / lifetime;
        float a = Math.min(1.0F, (age + partial) / fadeIn) * (t > 0.55F ? 1.0F - (t - 0.55F) / 0.45F : 1.0F);
        if (pulse > 0.0F) {
            a *= 1.0F - pulse + pulse * (0.5F + 0.5F * Mth.sin((age + partial) * 0.12F + phase));
        }
        // thin away as the camera comes into it, rather than filling the screen with one flat sprite
        Vec3 cam = camera.getPosition();
        double d = Math.sqrt(Mth.square(Mth.lerp(partial, xo, x) - cam.x) + Mth.square(Mth.lerp(partial, yo, y) - cam.y)
                + Mth.square(Mth.lerp(partial, zo, z) - cam.z));
        a *= Mth.clamp((float) (d - 0.4) / (getQuadSize(partial) * 1.1F + 0.5F), 0.0F, 1.0F);
        this.alpha = peak * Math.max(0.0F, a);
        if (this.alpha > 0.003F) {
            super.render(buffer, camera, partial);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return VfxClient.shadersOn() ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT : glow ? GLOW : SOFT;
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }
}
