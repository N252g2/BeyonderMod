package io.github.n252g2.beyonder.client.corrupted;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the Corrupted: the painted texture, then their eyes, lanterns and glowing pits full-bright on top. */
public final class CorruptedRenderers {
    private CorruptedRenderers() {}

    static final ModelLayerLocation LAMPLIGHTER = layer("hollow_lamplighter");
    static final ModelLayerLocation HOUND = layer("ossuary_hound");
    static final ModelLayerLocation PENITENT = layer("flayed_penitent");
    static final ModelLayerLocation MATRON = layer("brood_matron");
    static final ModelLayerLocation BROODLING = layer("broodling");
    static final ModelLayerLocation GORGED = layer("gorged");
    static final ModelLayerLocation KITE = layer("carrion_kite");
    static final ModelLayerLocation FITTED = layer("the_fitted");
    static final ModelLayerLocation CANTOR = layer("cantor");
    static final ModelLayerLocation CRAWLER = layer("gloam_crawler");
    static final ModelLayerLocation WIDOW = layer("mirror_widow");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Beyonder.id(name), "main");
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(CorruptedRenderers::onLayers);
        modBus.addListener(CorruptedRenderers::onRenderers);
    }

    private static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAMPLIGHTER, CorruptedMeshes::hollowLamplighter);
        event.registerLayerDefinition(HOUND, CorruptedMeshes::ossuaryHound);
        event.registerLayerDefinition(PENITENT, CorruptedMeshes::flayedPenitent);
        event.registerLayerDefinition(MATRON, CorruptedMeshes::broodMatron);
        event.registerLayerDefinition(BROODLING, CorruptedMeshes::broodling);
        event.registerLayerDefinition(GORGED, CorruptedMeshes::gorged);
        event.registerLayerDefinition(KITE, CorruptedMeshes::carrionKite);
        event.registerLayerDefinition(FITTED, CorruptedMeshes::theFitted);
        event.registerLayerDefinition(CANTOR, CorruptedMeshes::cantor);
        event.registerLayerDefinition(CRAWLER, CorruptedMeshes::gloamCrawler);
        event.registerLayerDefinition(WIDOW, CorruptedMeshes::mirrorWidow);
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Corrupted.HOLLOW_LAMPLIGHTER.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Lamplighter(ctx.bakeLayer(LAMPLIGHTER)), "hollow_lamplighter", 0.6F, 1.0F));
        event.registerEntityRenderer(Corrupted.OSSUARY_HOUND.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Hound(ctx.bakeLayer(HOUND)), "ossuary_hound", 0.7F, 1.0F));
        event.registerEntityRenderer(Corrupted.FLAYED_PENITENT.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Penitent(ctx.bakeLayer(PENITENT)), "flayed_penitent", 0.6F, 1.0F));
        event.registerEntityRenderer(Corrupted.BROOD_MATRON.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Matron(ctx.bakeLayer(MATRON)), "brood_matron", 1.3F, 1.0F));
        event.registerEntityRenderer(Corrupted.BROODLING.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Brood(ctx.bakeLayer(BROODLING)), "broodling", 0.4F, 1.0F));
        event.registerEntityRenderer(Corrupted.GORGED.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Gorged(ctx.bakeLayer(GORGED)), "gorged", 1.2F, 1.3F));
        event.registerEntityRenderer(Corrupted.CARRION_KITE.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Kite(ctx.bakeLayer(KITE)), "carrion_kite", 0.5F, 1.0F));
        event.registerEntityRenderer(Corrupted.THE_FITTED.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Fitted(ctx.bakeLayer(FITTED)), "the_fitted", 0.6F, 1.0F));
        event.registerEntityRenderer(Corrupted.CANTOR.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Singer(ctx.bakeLayer(CANTOR)), "cantor", 0.6F, 1.0F));
        event.registerEntityRenderer(Corrupted.GLOAM_CRAWLER.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Crawler(ctx.bakeLayer(CRAWLER)), "gloam_crawler", 0.9F, 1.0F));
        event.registerEntityRenderer(Corrupted.MIRROR_WIDOW.get(),
                ctx -> new Renderer<>(ctx, new CorruptedModels.Widow(ctx.bakeLayer(WIDOW)), "mirror_widow", 0.7F, 1.0F));
    }

    /** One renderer for every kind: its texture, its glow sheet, its size. */
    static final class Renderer<T extends CorruptedMob> extends MobRenderer<T, CorruptedModel<T>> {
        private final ResourceLocation texture;
        private final float scale;

        Renderer(EntityRendererProvider.Context ctx, CorruptedModel<T> model, String name, float shadow, float scale) {
            super(ctx, model, shadow * scale);
            this.texture = Beyonder.id("textures/entity/corrupted/" + name + ".png");
            this.scale = scale;
            RenderType glow = RenderType.eyes(Beyonder.id("textures/entity/corrupted/" + name + "_glow.png"));
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return glow;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            model.fade = entity.fade();
            super.render(entity, yaw, partialTick, pose, buffers, light);
            model.fade = 1.0F;
        }

        @Override
        protected RenderType getRenderType(T entity, boolean visible, boolean translucent, boolean glowing) {
            if (visible && entity.fade() < 1.0F) {
                return RenderType.entityTranslucent(texture);
            }
            return super.getRenderType(entity, visible, translucent, glowing);
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            if (scale != 1.0F) {
                pose.scale(scale, scale, scale);
            }
        }
    }
}
