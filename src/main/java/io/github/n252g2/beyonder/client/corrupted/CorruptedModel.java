package io.github.n252g2.beyonder.client.corrupted;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import java.util.Map;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A Corrupted's model: the generated mesh (see {@link CorruptedMeshes}) animated by hand. Every frame
 * starts from the rest pose, then each kind adds its walk, idle, swing and skill on top.
 */
public abstract class CorruptedModel<T extends CorruptedMob> extends HierarchicalModel<T> {
    protected static final float PI = Mth.PI;
    private final ModelPart root;
    private final Map<String, ModelPart> parts;
    /** How solid the creature being drawn is (set by the renderer each frame; a reflection is see-through and cold). */
    float fade = 1.0F;

    protected CorruptedModel(ModelPart root, Map<String, ModelPart> parts) {
        this.root = root;
        this.parts = parts;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** A part by its name in tools/corrupted/models.py. */
    protected ModelPart p(String name) {
        ModelPart part = parts.get(name);
        if (part == null) {
            throw new IllegalStateException("no part named " + name);
        }
        return part;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        if (fade < 1.0F) {
            int a = (int) (((color >>> 24) & 0xFF) * fade);
            int r = (int) (((color >> 16) & 0xFF) * 0.8F);
            int g = (int) (((color >> 8) & 0xFF) * 0.9F);
            color = (a << 24) | (r << 16) | (g << 8) | (color & 0xFF);
        }
        super.renderToBuffer(pose, buffer, light, overlay, color);
    }

    @Override
    public final void setupAnim(T e, float walk, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        animate(e, walk, Math.min(1.0F, amount), age, yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD);
    }

    /**
     * Poses the model on top of its rest pose: walk and amount are the limb swing and how strongly,
     * age is in ticks (with the partial tick), yaw and pitch are the head's look in radians.
     */
    protected abstract void animate(T e, float walk, float amount, float age, float yaw, float pitch);

    // ----------------------------------------------------------------------------------------- curves

    static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** A wind-up: rises to 1 by 'peak', then lets go quickly. 0 outside an animation (p < 0). */
    static float windup(float p, float peak) {
        if (p < 0.0F) {
            return 0.0F;
        }
        return p < peak ? ease(p / peak) : Math.max(0.0F, 1.0F - (p - peak) / 0.12F);
    }

    /** The blow after a wind-up: snaps to 1 just after 'peak', then eases back to 0 by the end. */
    static float follow(float p, float peak) {
        if (p < peak) {
            return 0.0F;
        }
        float k = p - peak;
        return k < 0.08F ? k / 0.08F : 1.0F - ease((k - 0.08F) / Math.max(0.01F, 1.0F - peak - 0.08F));
    }

    /** Up and down once over an animation. */
    static float bump(float p) {
        return p < 0.0F ? 0.0F : Mth.sin(p * PI);
    }

    /** A small shiver that comes and goes. */
    static float twitch(float age, float seed) {
        float gate = Mth.sin(age * 0.023F + seed) > 0.93F ? 1.0F : 0.0F;
        return gate * Mth.sin(age * 2.7F + seed) * 0.12F;
    }
}
