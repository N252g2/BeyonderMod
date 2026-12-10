package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.net.SwingPayload;
import io.github.n252g2.beyonder.stats.PlayerStats;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The client's side of the trained stats: swings at nothing, and the field of view while sprinting. */
final class StatsClient {
    private StatsClient() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(StatsClient::onSwingAtNothing);
        NeoForge.EVENT_BUS.addListener(StatsClient::onFov);
    }

    /** A swing that hits nothing still spends stamina; the server only hears of it from us. */
    private static void onSwingAtNothing(PlayerInteractEvent.LeftClickEmpty event) {
        Player player = event.getEntity();
        if (player == Minecraft.getInstance().player && !player.isCreative() && !player.isSpectator()) {
            PacketDistributor.sendToServer(new SwingPayload());
        }
    }

    /**
     * Agility makes sprinting faster, and Minecraft widens the view with speed; take that extra widening
     * back out, so a fast runner sees the world as everyone else does when sprinting.
     */
    private static void onFov(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        double bonus = PlayerStats.sprintBonus(player);
        if (bonus <= 0.0 || player.getAbilities().getWalkingSpeed() <= 0.0F) {
            return;
        }
        double walk = player.getAbilities().getWalkingSpeed();
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double without = speed / (1.0 + bonus);
        float correction = (float) ((without / walk + 1.0) / (speed / walk + 1.0));
        event.setNewFovModifier(event.getNewFovModifier() * correction);
    }
}
