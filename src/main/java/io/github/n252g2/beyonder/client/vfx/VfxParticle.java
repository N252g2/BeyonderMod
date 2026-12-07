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
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One piece of an effect: a sprite drawn facing the camera, stretched along its flight (a streak),
 * or lying in a plane (a ring on the ground, a magic circle, a sword-arc). Light pieces are drawn
 * additively and full bright, so they glow; smoke, cards and leaves are drawn as they are. Size,
 * colour and fade follow the piece's life. Built by {@link Fx}.
 */
public class VfxParticle extends TextureSheetParticle {
    /** Light: added to what lies behind it, never darkening it. */
    public static final ParticleRenderType ADDITIVE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "beyonder:additive";
        }
    };

    private static final int FULL_BRIGHT = 0xF000F0;
    /**
     * Full block light, one step under full sky light. Beyonder Shaders reads exactly this as "a solid thing
     * shown unshaded" (cards, paper) and full-bright as "light", which it adds rather than lays over.
     */
    private static final int UNSHADED = 0xE000F0;

    private final Fx fx;
    private final SpriteSet frames;
    private float planeAngle;
    private float oPlaneAngle;

    VfxParticle(ClientLevel level, Fx fx) {
        super(level, fx.x, fx.y, fx.z);
        this.fx = fx;
        this.xd = fx.vx;
        this.yd = fx.vy;
        this.zd = fx.vz;
        this.lifetime = fx.life + fx.delay;
        this.gravity = fx.gravity;
        this.friction = fx.drag;
        this.hasPhysics = fx.physics;
        this.roll = fx.roll;
        this.oRoll = fx.roll;
        this.planeAngle = fx.planeAngle;
        this.oPlaneAngle = fx.planeAngle;
        this.frames = fx.animate ? fx.sprites : null;
        this.pickSprite(fx.sprites);
        // physical pieces collide as small things; the rest get a box their size, so they aren't culled early
        float box = fx.physics ? 0.1F : Math.max(0.2F, Math.max(fx.sizeFrom, fx.sizeTo) * 2.0F);
        this.setSize(box, box);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.oPlaneAngle = this.planeAngle;
        if (this.age >= fx.delay) {
            super.tick();
            this.roll += fx.spin;
            this.planeAngle += fx.planeSpin;
            if (frames != null) {
                this.setSprite(frames.get(this.age - fx.delay, fx.life));
            }
        } else {
            this.age++;
        }
    }

    /**
     * Light is added to the scene, except under an Iris shader pack: Iris draws particle types it
     * doesn't know as opaque, so there light uses ordinary blending (Beyonder Shaders makes it glow).
     */
    @Override
    public ParticleRenderType getRenderType() {
        return fx.additive && !VfxClient.shadersOn() ? ADDITIVE : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        if (fx.lit) {
            return super.getLightColor(partialTick);
        }
        return fx.additive || !VfxClient.shadersOn() ? FULL_BRIGHT : UNSHADED;
    }

    /** 0..1 through the visible part of the life. */
    private float progress(float partialTick) {
        return Mth.clamp((this.age - fx.delay + partialTick) / Math.max(1, fx.life), 0.0F, 1.0F);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        if (this.age < fx.delay) {
            return;
        }
        float t = progress(partialTick);
        float grow = fx.easeOut ? 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t) : t; // fast start, slow end
        float size = Mth.lerp(grow, fx.sizeFrom, fx.sizeTo);
        float in = fx.fadeIn <= 0 ? 1.0F : Mth.clamp((this.age - fx.delay + partialTick) / fx.fadeIn, 0.0F, 1.0F);
        float out = t < fx.fadeOutFrom ? 1.0F : 1.0F - (t - fx.fadeOutFrom) / (1.0F - fx.fadeOutFrom);
        float a = fx.alpha * in * out * out;
        if (a <= 0.004F || size <= 0.0F) {
            return;
        }
        float r = Mth.lerp(t, fx.r, fx.r2);
        float g = Mth.lerp(t, fx.g, fx.g2);
        float b = Mth.lerp(t, fx.b, fx.b2);
        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x);
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y);
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z);
        int light = getLightColor(partialTick);
        float u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();

        switch (fx.shape) {
            case STREAK -> {
                Vector3f axis = fx.axis != null ? new Vector3f(fx.axis) : new Vector3f((float) xd, (float) yd, (float) zd);
                float speed = axis.length();
                if (speed < 1.0E-4F) {
                    axis.set(0.0F, 1.0F, 0.0F);
                    speed = 0.0F;
                } else {
                    axis.div(speed);
                }
                float half = size + (fx.axis != null ? 0.0F : speed * fx.stretch);
                Vector3f toCam = new Vector3f(px, py, pz);
                Vector3f side = new Vector3f(axis).cross(toCam);
                if (side.lengthSquared() < 1.0E-6F) {
                    side.set(1.0F, 0.0F, 0.0F);
                }
                side.normalize().mul(half * fx.width);
                axis.mul(half);
                // the spark sprite lies along u: its length follows the axis
                quad(buffer, px, py, pz, side, axis, u0, u1, v0, v1, r, g, b, a, light, false);
            }
            case PLANE -> {
                Vector3f right = new Vector3f(fx.right);
                Vector3f up = new Vector3f(fx.up);
                float angle = Mth.lerp(partialTick, oPlaneAngle, planeAngle);
                if (angle != 0.0F) {
                    Vector3f normal = new Vector3f(right).cross(up).normalize();
                    Quaternionf q = new Quaternionf().fromAxisAngleRad(normal, angle);
                    right.rotate(q);
                    up.rotate(q);
                }
                right.mul(size);
                up.mul(size);
                quad(buffer, px, py, pz, up, right, u0, u1, v0, v1, r, g, b, a, light, true);
            }
            default -> {
                Quaternionf q = new Quaternionf(camera.rotation());
                float roll = Mth.lerp(partialTick, this.oRoll, this.roll);
                if (roll != 0.0F) {
                    q.rotateZ(roll);
                }
                Vector3f up = new Vector3f(0.0F, size, 0.0F).rotate(q);
                Vector3f right = new Vector3f(size, 0.0F, 0.0F).rotate(q);
                quad(buffer, px, py, pz, up, right, u0, u1, v0, v1, r, g, b, a, light, false);
            }
        }
    }

    /**
     * A quad round a centre: {@code along} runs from the texture's bottom to its top (for a streak,
     * from its tail to its head along u), {@code across} from its left to its right.
     */
    private static void quad(VertexConsumer buffer, float x, float y, float z, Vector3f along, Vector3f across,
            float u0, float u1, float v0, float v1, float r, float g, float b, float a, int light, boolean twoSided) {
        float[][] corners = {
                {x + along.x + across.x, y + along.y + across.y, z + along.z + across.z, u1, v0},
                {x + along.x - across.x, y + along.y - across.y, z + along.z - across.z, u0, v0},
                {x - along.x - across.x, y - along.y - across.y, z - along.z - across.z, u0, v1},
                {x - along.x + across.x, y - along.y + across.y, z - along.z + across.z, u1, v1},
        };
        for (float[] c : corners) {
            buffer.addVertex(c[0], c[1], c[2]).setUv(c[3], c[4]).setColor(r, g, b, a).setLight(light);
        }
        if (twoSided) {
            for (int i = 3; i >= 0; i--) {
                float[] c = corners[i];
                buffer.addVertex(c[0], c[1], c[2]).setUv(c[3], c[4]).setColor(r, g, b, a).setLight(light);
            }
        }
    }
}
