package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.client.combat.CombatAnimator;
import io.github.n252g2.beyonder.client.combat.CombatClient;
import io.github.n252g2.beyonder.client.combat.DodgeKey;
import io.github.n252g2.beyonder.client.corrupted.CorruptedRenderers;
import io.github.n252g2.beyonder.client.map.ExploredMap;
import io.github.n252g2.beyonder.client.menu.BeyonderMenuScreen;
import io.github.n252g2.beyonder.client.vfx.GrayFogShaders;
import io.github.n252g2.beyonder.client.vfx.VfxClient;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.item.CharacteristicItem;
import io.github.n252g2.beyonder.item.ClothingItem;
import io.github.n252g2.beyonder.item.SwordCaneItem;
import io.github.n252g2.beyonder.npc.TownsfolkSpawner;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client entry point: the Tingen atmosphere, the color grade and Spirit Vision. */
@Mod(value = Beyonder.MODID, dist = Dist.CLIENT)
public class BeyonderClient {
    public BeyonderClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        modBus.addListener(BeyonderClient::onRegisterKeys);
        modBus.addListener(BeyonderClient::onRegisterReloadListeners);
        modBus.addListener(BeyonderClient::onRegisterGuiLayers);
        modBus.addListener(BeyonderClient::onRegisterExtensions);
        modBus.addListener(BeyonderClient::onClientSetup);
        modBus.addListener(VfxClient::onRegisterProviders);
        // Beyonder characteristics glow in their pathway's colour
        modBus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((stack, tint) -> tint == 0 ? CharacteristicItem.tint(stack) : -1,
                BeyonderItems.CHARACTERISTIC.get()));
        // dyed clothes: the cloth layer (tint 1) takes the dye
        modBus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((stack, tint) -> tint == 1 ? ClothingItem.dye(stack) : -1,
                BeyonderItems.CLOTHING.stream().map(d -> (ItemLike) d.get()).toArray(ItemLike[]::new)));
        CorruptedRenderers.register(modBus);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(TownsfolkSpawner.TYPE.get(), CharacterRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(GrayFog.VESSEL.get(), CharacterRenderer::new);
            e.registerEntityRenderer(GrayFog.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        });
        GrayFogClient.register(modBus);
        GrayFogShaders.register(modBus);

        NeoForge.EVENT_BUS.addListener(TingenAtmosphere::onRenderFog);
        NeoForge.EVENT_BUS.addListener(TingenAtmosphere::onFogColor);
        NeoForge.EVENT_BUS.addListener(GradingRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(SpiritVision::onClientTick);
        NeoForge.EVENT_BUS.addListener(AbilityKeys::onClientTick);
        NeoForge.EVENT_BUS.addListener(EmoteKeys::onClientTick);
        NeoForge.EVENT_BUS.addListener(DodgeKey::onClientTick);
        NeoForge.EVENT_BUS.addListener(AbilityKeys::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(PotionVision::onClientTick);
        NeoForge.EVENT_BUS.addListener(PotionVision::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(PotionVision::onComputeFov);
        NeoForge.EVENT_BUS.addListener(TingenAmbience::onClientTick);
        NeoForge.EVENT_BUS.addListener(Madness::onClientTick);
        NeoForge.EVENT_BUS.addListener(TarotScreen::onClientTick);
        NeoForge.EVENT_BUS.addListener(BeyonderTitleScreen::onOpening);
        NeoForge.EVENT_BUS.addListener(BeyonderTitleScreen::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(LoadingScene::onRender);
        NeoForge.EVENT_BUS.addListener(LoadingScene::onInit);
        NeoForge.EVENT_BUS.addListener(MenuTheme::onScreenInit);
        NeoForge.EVENT_BUS.addListener(BeyonderMenuScreen::onClientTick);
        NeoForge.EVENT_BUS.addListener(BeyonderMenuScreen::onRenderLayer);
        NeoForge.EVENT_BUS.addListener(ExploredMap::onClientTick);
        NeoForge.EVENT_BUS.addListener(ExploredMap::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(SpiritVision::onComputeFov);
        NeoForge.EVENT_BUS.addListener(SpiritVision::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(SpiritRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(SpiritMarkers::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(SpiritMarkers::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(GunClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(BrewingScreen::onClientTick);
        NeoForge.EVENT_BUS.addListener(CharacterCreatorScreen::onClientTick);
        NeoForge.EVENT_BUS.addListener(NameTags::onRenderNameTag);
        NeoForge.EVENT_BUS.addListener(GunClient::onInteraction);
        NeoForge.EVENT_BUS.addListener(GunClient::onComputeFov);
        NeoForge.EVENT_BUS.addListener(GunClient::onRenderLayer);
        NeoForge.EVENT_BUS.addListener(EquipmentClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(BeyonderHotbar::onRenderLayer);
        StatsClient.register();
        NeoForge.EVENT_BUS.addListener(EquipmentClient::onScreenOpening);
        NeoForge.EVENT_BUS.addListener(EquipmentClient::onInteraction);
        NeoForge.EVENT_BUS.addListener(EquipmentClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(PlayerAnimator::onClientTick);
        NeoForge.EVENT_BUS.addListener(BodyMotion::onClientTick);
        NeoForge.EVENT_BUS.addListener(Faces::onChat);
        NeoForge.EVENT_BUS.addListener(BodyMotion::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, RenderLivingEvent.Pre.class, BodyMotion::onRenderLiving);
        NeoForge.EVENT_BUS.addListener(CombatClient::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(CombatClient::onClientTickPost);
        NeoForge.EVENT_BUS.addListener(CombatClient::onInteraction);
        NeoForge.EVENT_BUS.addListener(CombatClient::onMovementInput);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderLivingEvent.Pre.class, CombatAnimator::onRenderLiving);
        NeoForge.EVENT_BUS.addListener(VfxClient::onClientTick);
        if (SelfTest.ENABLED) {
            NeoForge.EVENT_BUS.addListener(SelfTest::onClientTick);
        }
        modBus.addListener(BeyonderClient::onAddLayers);
        modBus.addListener(ClothingLayer::registerDefinitions);
        modBus.addListener(ClothingLayer::addLayers);
        NeoForge.EVENT_BUS.addListener(ClothingLayer::onRenderArm);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(SpiritVision.KEY);
        event.register(AbilityKeys.USE);
        event.register(AbilityKeys.NEXT);
        event.register(EmoteKeys.WHEEL);
        event.register(DodgeKey.DODGE);
        event.register(EquipmentClient.DRAW);
        event.register(EquipmentClient.SWAP);
        for (var key : EquipmentClient.BELT) {
            event.register(key);
        }
    }

    /** Sheathed weapons are drawn on both player models (wide and slim). */
    @SuppressWarnings("unchecked")
    private static void onAddLayers(net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers event) {
        for (net.minecraft.client.resources.PlayerSkin.Model model : event.getSkins()) {
            if (event.getSkin(model) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer) {
                renderer.addLayer(new SheathLayer(renderer));
            }
        }
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Beyonder.id("beyonder_hud"), BeyonderHud::render);
        event.registerAboveAll(Beyonder.id("gun_hud"), GunClient::renderHud);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, Beyonder.id("hotbar"), BeyonderHotbar::render);
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.FOOD_LEVEL, Beyonder.id("stamina"), BeyonderHotbar::renderVanillaStamina);
    }

    private static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        // The sword cane swaps to its drawn-blade model.
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(BeyonderItems.SWORD_CANE.get(),
                Beyonder.id("drawn"), (stack, level, entity, seed) ->
                        SwordCaneItem.isDrawn(stack) ? 1.0F : 0.0F));
        // Dyed clothes swap to a model of trim and cloth layers (the cloth tinted with the dye).
        event.enqueueWork(() -> BeyonderItems.CLOTHING.forEach(c -> net.minecraft.client.renderer.item.ItemProperties.register(c.get(),
                Beyonder.id("dyed"), (stack, level, entity, seed) -> ClothingItem.dye(stack) == -1 ? 0.0F : 1.0F)));
    }

    private static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(GunClient.EXTENSIONS, BeyonderItems.REVOLVER.get(), BeyonderItems.DEATH_KNELL.get(), BeyonderItems.RIFLE.get());
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        // Shaders are resources: rebuild the post chain after F3+T or a resource pack change.
        event.registerReloadListener((ResourceManagerReloadListener) resourceManager -> GradingRenderer.reset());
        // Character skins are built from resource parts: rebuild them too.
        event.registerReloadListener((ResourceManagerReloadListener) resourceManager -> CharacterSkins.reset());
    }
}
