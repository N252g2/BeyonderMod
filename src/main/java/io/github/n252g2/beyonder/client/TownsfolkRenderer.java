package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.npc.Townsfolk;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a passer-by just as a player's character is drawn: the same skin built from their look (face
 * and all, see {@link Faces}), the wide or slim model by build, and the same body animations in their
 * bearing's manner ({@link BodyMotion}, {@link PlayerAnimator}).
 */
public class TownsfolkRenderer extends LivingEntityRenderer<Townsfolk, PlayerModel<Townsfolk>> {
    private final PlayerModel<Townsfolk> wide, slim;

    public TownsfolkRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(Townsfolk entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model = Appearance.slim(entity.look()) ? slim : wide;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Townsfolk entity) {
        ResourceLocation texture = CharacterSkins.texture(entity.look(), Faces.code(entity));
        return texture != null ? texture : DefaultPlayerSkin.getDefaultTexture();
    }

    @Override
    protected void scale(Townsfolk entity, PoseStack pose, float partialTick) {
        pose.scale(0.9375F, 0.9375F, 0.9375F); // a player's size
    }

    @Override
    protected void setupRotations(Townsfolk entity, PoseStack pose, float bob, float bodyYaw, float partialTick, float scale) {
        super.setupRotations(entity, pose, bob, bodyYaw, partialTick, scale);
        PlayerAnimator.root(entity, pose, scale);
    }

    @Override
    protected boolean shouldShowName(Townsfolk entity) {
        return false;
    }
}
