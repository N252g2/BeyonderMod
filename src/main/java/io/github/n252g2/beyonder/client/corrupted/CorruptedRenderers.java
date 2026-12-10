package io.github.n252g2.beyonder.client.corrupted;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.corrupted.CorruptedMob;
import net.minecraft.client.model.geom.ModelLayerLocation;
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
        protected void scale(T entity, PoseStack pose, float partialTick) {
            if (scale != 1.0F) {
                pose.scale(scale, scale, scale);
            }
        }
    }
}
