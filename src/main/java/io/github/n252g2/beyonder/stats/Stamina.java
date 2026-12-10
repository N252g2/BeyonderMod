package io.github.n252g2.beyonder.stats;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Balance;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.net.ClientInbox;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Stamina: a pool (20, plus 0.5 for each Stamina level) that every swing of a weapon draws on, more for
 * heavier weapons: fists 1, blades 2, staves 2.5, greatswords, axes and maces 4 (server config
 * 'stamina'). It comes back a quarter of the pool a second, a second after the last swing. Swinging
 * with too little left empties it and leaves the player winded: attacks come half as fast (and the arm
 * swings slower) until it's back to 30%.
 */
public final class Stamina {
    static final ResourceLocation WINDED_ID = Beyonder.id("winded");

    private Stamina() {}

    public static float max(Player player) {
        return (float) player.getAttributeValue(StatAttributes.MAX_STAMINA);
    }

    /** What one swing of this item costs. */
    public static float cost(ItemStack stack) {
        if (stack.isEmpty()) {
            return Balance.swingCost(Equipment.Kind.FISTS, false, true);
        }
        Item item = stack.getItem();
        boolean tool = item instanceof DiggerItem && !(item instanceof AxeItem);
        boolean weapon = Equipment.isWeapon(stack) || item instanceof AxeItem;
        return Balance.swingCost(Equipment.Kind.of(stack), tool, weapon);
    }

    /** A swing: at something (an attack) or at nothing. Hits on blocks (mining) cost nothing. */
    static void swing(ServerPlayer player, boolean hit) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        StatsData data = PlayerStats.get(player);
        long now = player.level().getGameTime();
        if (!hit && now - data.lastSwing < 3) {
            return; // a flood of empty swings counts as one every few ticks
        }
        data.lastSwing = now;
        float cost = cost(player.getMainHandItem());
        if (cost <= 0.0F) {
            return;
        }
        float before = data.stamina() < 0.0F ? max(player) : data.stamina();
        float spent = Math.min(before, cost);
        data.setStamina(Math.max(0.0F, before - cost));
        data.lastSpend = now;
        if (before < cost) {
            data.setWinded(true);
            winded(player, true);
        }
        if (spent > 0.0F) {
            PlayerStats.train(player, Stat.STAMINA, spent * Balance.trainStamina());
        }
    }

    /** A swing at nothing, as the client reports it. */
    public static void swingAtNothing(ServerPlayer player) {
        if (Characters.created(player) && player.isAlive()) {
            swing(player, false);
        }
    }

    /** Every tick: stamina comes back after a pause; being winded ends once there's enough. */
    static void tick(ServerPlayer player) {
        StatsData data = PlayerStats.get(player);
        float max = max(player);
        if (data.stamina() < 0.0F || player.isCreative() || player.isSpectator()) {
            data.setStamina(max);
            data.setWinded(false);
        }
        long now = player.level().getGameTime();
        float stamina = Math.min(data.stamina(), max);
        if (stamina < max && now - data.lastSpend >= Balance.staminaRegenDelay()) {
            stamina = Math.min(max, stamina + max * Balance.staminaRegen() / 20.0F);
        }
        data.setStamina(stamina);
        if (data.winded() && stamina >= max * Balance.windedUntil()) {
            data.setWinded(false);
        }
        winded(player, data.winded());
    }

    /** Winded: attacks come slower (attack speed cut to the server's 'windedSpeed'). */
    static void winded(Player player, boolean winded) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) {
            return;
        }
        AttributeModifier current = speed.getModifier(WINDED_ID);
        double want = Balance.windedSpeed() - 1.0;
        if (!winded) {
            if (current != null) {
                speed.removeModifier(WINDED_ID);
            }
        } else if (current == null || current.amount() != want) {
            speed.removeModifier(WINDED_ID);
            speed.addTransientModifier(new AttributeModifier(WINDED_ID, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Whether this entity's arm should swing slowly: a winded player (on a client, only our own). */
    public static boolean slowSwing(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (player.level().isClientSide) {
            return player.isLocalPlayer() && ClientInbox.stats().winded();
        }
        return PlayerStats.get(player).winded();
    }
}
