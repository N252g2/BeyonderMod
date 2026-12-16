package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.npc.Lookalike;
import io.github.n252g2.beyonder.npc.Townsfolk;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Draws something shaped like a player's character (a passer-by, a body left behind) just as a
 * character is drawn: the same skin built from its look (face and all, see {@link Faces}), the wide or
 * slim model by build, and the same body animations in its bearing's manner ({@link BodyMotion},
 * {@link PlayerAnimator}).
 */
public class CharacterRenderer<T extends Mob & Lookalike> extends LivingEntityRenderer<T, PlayerModel<T>> {
    private final PlayerModel<T> wide, slim;

    public CharacterRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model = Appearance.slim(entity.look()) ? slim : wide;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        ResourceLocation texture = CharacterSkins.texture(entity.look(), Faces.code(entity));
        return texture != null ? texture : DefaultPlayerSkin.getDefaultTexture();
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(0.9375F, 0.9375F, 0.9375F); // a player's size
    }

    @Override
    protected void setupRotations(T entity, PoseStack pose, float bob, float bodyYaw, float partialTick, float scale) {
        super.setupRotations(entity, pose, bob, bodyYaw, partialTick, scale);
        PlayerAnimator.root(entity, pose, scale);
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return !(entity instanceof Townsfolk) && super.shouldShowName(entity);
    }
}
