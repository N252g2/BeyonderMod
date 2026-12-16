package io.github.n252g2.beyonder.net;

import io.github.n252g2.beyonder.brewing.Brewing;
import io.github.n252g2.beyonder.combat.Combat;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.AbilityBar;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.item.RevolverItem;
import io.github.n252g2.beyonder.social.Social;
import io.github.n252g2.beyonder.stats.Stamina;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers Beyonder's packets. */
public final class BeyonderNetwork {
    private BeyonderNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(BeyonderSyncPayload.TYPE, BeyonderSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(SocialSnapshotPayload.TYPE, SocialSnapshotPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToServer(SocialActionPayload.TYPE, SocialActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Social.act(player, payload);
                    }
                }));
        registrar.playToClient(AbilityBarPayload.TYPE, AbilityBarPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToServer(AbilityBarActionPayload.TYPE, AbilityBarActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        AbilityBar.act(player, payload.action(), payload.slot(), payload.other(),
                                payload.ability());
                    }
                }));
        registrar.playToClient(StatsSyncPayload.TYPE, StatsSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToServer(SwingPayload.TYPE, SwingPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Stamina.swingAtNothing(player);
                    }
                }));
        registrar.playToServer(SetBearingPayload.TYPE, SetBearingPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Characters.setBearing(player, payload.bearing());
                    }
                }));
        registrar.playToServer(CombatActionPayload.TYPE, CombatActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Combat.act(player, payload);
                    }
                }));
        registrar.playToServer(StrikePayload.TYPE, StrikePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Combat.strike(player, payload.combo(), payload.offhand(), payload.targets());
                    }
                }));
        registrar.playToClient(CombatAnimPayload.TYPE, CombatAnimPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(CityInfoPayload.TYPE, CityInfoPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(SpiritMarkerPayload.TYPE, SpiritMarkerPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(PotionVisionPayload.TYPE, PotionVisionPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(CharacterSyncPayload.TYPE, CharacterSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToServer(CreateCharacterPayload.TYPE, CreateCharacterPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Characters.create(player, payload);
                    }
                }));
        registrar.playToClient(BrewStartPayload.TYPE, BrewStartPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(TarotPayload.TYPE, TarotPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(GrayFogPayload.TYPE, GrayFogPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToServer(BrewResultPayload.TYPE, BrewResultPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Brewing.finish(player, payload.nonce(), payload.quality());
                    }
                }));
        registrar.playToServer(SpiritVisionPayload.TYPE, SpiritVisionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Beyonders.setSpiritVision(player, payload.active());
                    }
                }));
        registrar.playToServer(UseAbilityPayload.TYPE, UseAbilityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    Ability ability = Abilities.byId(payload.ability());
                    if (ability != null && context.player() instanceof ServerPlayer player) {
                        Abilities.use(player, ability);
                    }
                }));
        registrar.playToClient(EquipStatePayload.TYPE, EquipStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ClientInbox.accept(payload);
                    // our own drawn state drives which slot is the main hand on this client
                    net.minecraft.world.entity.player.Player self = context.player();
                    if (self != null && self.getId() == payload.entityId()) {
                        var d = Equipment.get(self);
                        if (d.drawn() != payload.drawn()) {
                            d.setDrawn(payload.drawn(), self.getInventory().selected);
                        }
                        d.setClothesOverArmour(payload.clothesOverArmour());
                    }
                }));
        registrar.playToClient(PlayerAnimPayload.TYPE, PlayerAnimPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToClient(VfxPayload.TYPE, VfxPayload.STREAM_CODEC,
                (payload, context) -> ClientInbox.accept(payload));
        registrar.playToServer(EquipActionPayload.TYPE, EquipActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        EquipmentRules.action(player, payload.action());
                    }
                }));
        registrar.playToServer(GunActionPayload.TYPE, GunActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ItemStack gun = player.getMainHandItem();
                        // guns only work drawn from the weapon slot
                        if (gun.getItem() instanceof RevolverItem && Equipment.isDrawn(player)) {
                            if (payload.action() == GunActionPayload.FIRE) {
                                RevolverItem.fire(player, gun);
                            } else if (payload.action() == GunActionPayload.RELOAD) {
                                RevolverItem.reload(player, gun);
                            }
                        }
                    }
                }));
    }
}
