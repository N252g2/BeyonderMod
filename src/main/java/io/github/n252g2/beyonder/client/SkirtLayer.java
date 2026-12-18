package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.n252g2.beyonder.item.ClothingItem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws skirts and the skirts of dresses as real cloth: {@link SkirtCloth#PANELS} panels round the waist,
 * each in two hinged pieces, swung by each character's own {@link SkirtCloth}. The panels hang from the
 * bottom of the torso and turn and lean with it. Their texture is the piece's "_skirt" texture (a 16x16
 * made by tools/gen_clothing.py: upper piece on rows 0-5, lower piece with the hem on rows 7-13), and a
 * dyed piece draws its trim and its dyed cloth separately like the rest of the clothes.
 */
public final class SkirtLayer {
    private SkirtLayer() {}

    private static final Map<LivingEntity, SkirtCloth> CLOTH = new WeakHashMap<>();
    /** The panels' widths at rest: a little wider than the gap between them, so they overlap. */
    static final float UPPER_WIDTH = 2.7F, LOWER_WIDTH = 3.8F;
    private static ModelPart upper, lower;

    private static void build() {
        if (upper != null) {
            return;
        }
        MeshDefinition mesh = new MeshDefinition();
        float uw = UPPER_WIDTH, lw = LOWER_WIDTH;
        mesh.getRoot().addOrReplaceChild("upper", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-uw / 2, 0.0F, -0.25F, uw, SkirtCloth.UPPER, 0.5F), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("lower", CubeListBuilder.create().texOffs(0, 7)
                .addBox(-lw / 2, 0.0F, -0.25F, lw, SkirtCloth.LOWER, 0.5F), PartPose.ZERO);
        ModelPart root = LayerDefinition.create(mesh, 16, 16).bakeRoot();
        upper = root.getChild("upper");
        lower = root.getChild("lower");
    }

    /** The cloth that swings this character's skirt (made the first time they're seen in one). */
    public static SkirtCloth cloth(LivingEntity entity, float rest) {
        SkirtCloth c = CLOTH.computeIfAbsent(entity, e -> new SkirtCloth(rest));
        c.rest = rest;
        return c;
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, LivingEntity entity,
            HumanoidModel<?> model, ClothingItem item, int dye, float partialTick, float ageInTicks) {
        build();
        SkirtCloth cloth = cloth(entity, item.skirtRest());
        Vec3 at = entity.getPosition(partialTick);
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        cloth.update(ageInTicks, at.x, at.y, at.z, bodyYaw, model.rightLeg.xRot, model.leftLeg.xRot);

        ResourceLocation plain = item.skirtTexture("");
        pose.pushPose();
        model.body.translateAndRotate(pose);
        pose.translate(0.0F, 12.0F / 16.0F, 0.0F); // the waist: the bottom of the torso
        for (int i = 0; i < SkirtCloth.PANELS; i++) {
            float a = SkirtCloth.angle(i);
            float r = 1.0F + (i % 2) * 0.012F; // every other panel a hair further out, so overlaps never flicker
            pose.pushPose();
            // the player model faces -Z with its right side at -X
            pose.translate(-SkirtCloth.WAIST_X * Mth.sin(a) * r / 16.0F, 0.0F, -SkirtCloth.WAIST_Z * Mth.cos(a) * r / 16.0F);
            pose.mulPose(Axis.YP.rotation(a));
            pose.mulPose(Axis.XP.rotation(-cloth.up[i]));
            // as the skirt flares its rim grows, so each panel widens to keep meeting its neighbours
            float outUpper = SkirtCloth.UPPER * Mth.sin(cloth.up[i]);
            float outLower = outUpper + SkirtCloth.LOWER * Mth.sin(cloth.up[i] + cloth.low[i]);
            pose.pushPose();
            pose.scale(widen(a, outUpper, UPPER_WIDTH), 1.0F, 1.0F);
            draw(upper, pose, buffers, light, overlay, item, dye, plain);
            pose.popPose();
            pose.translate(0.0F, SkirtCloth.UPPER / 16.0F, 0.0F);
            pose.mulPose(Axis.XP.rotation(-cloth.low[i]));
            pose.scale(widen(a, outLower, LOWER_WIDTH), 1.0F, 1.0F);
            draw(lower, pose, buffers, light, overlay, item, dye, plain);
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * How much wider a panel at this angle must be to reach its neighbours when its far edge has swung
     * this far out (pixels): its share of the waist's ellipse, plus its share of the swing, with overlap.
     */
    static float widen(float angle, float out, float width) {
        float step = Mth.TWO_PI / SkirtCloth.PANELS;
        float waist = Mth.sqrt(Mth.square(SkirtCloth.WAIST_X * Mth.cos(angle)) + Mth.square(SkirtCloth.WAIST_Z * Mth.sin(angle)));
        float need = step * (waist + Math.max(0.0F, out)) * 1.15F;
        return Math.max(1.0F, need / width);
    }

    private static void draw(ModelPart part, PoseStack pose, MultiBufferSource buffers, int light, int overlay, ClothingItem item,
            int dye, ResourceLocation plain) {
        if (dye == -1) {
            part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(plain)), light, overlay);
        } else {
            part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(item.skirtTexture("_trim"))), light, overlay);
            part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(item.skirtTexture("_dye"))), light, overlay, dye);
        }
    }
}
