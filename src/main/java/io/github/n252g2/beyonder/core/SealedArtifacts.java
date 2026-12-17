package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.item.CoinItem;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the worn Sealed Artifacts (the equipment's artifact slot) give, and what they take. Every artifact
 * has a grade, as the churches grade them: 0 never leaves its seal, 1 is extremely dangerous, 2 dangerous,
 * 3 mild if its rules are kept. Death Knell (a revolver, grade 2) is held, not worn; see item.DeathKnellItem.
 * <ul>
 *   <li><b>The Gambler's Last Coin</b> (grade 3): Luck II. When you're hurt, one time in {@link #COIN_TOLL}
 *   it takes a coin from your purse, the most valuable first; with none to take, your luck turns (Bad Luck
 *   for half a minute).</li>
 *   <li><b>Drowned Lantern</b> (grade 2): Night Vision and Water Breathing. It drinks your warmth: Hunger
 *   while worn.</li>
 *   <li><b>Mourning Veil</b> (grade 1): hostile creatures don't notice you beyond {@link #VEIL_UNSEEN}
 *   blocks. The dead lean close: a Beyonder's Spirituality drains, and once it's gone loss of control
 *   climbs; a mortal is struck by darkness and a little harm every so often.</li>
 * </ul>
 */
public final class SealedArtifacts {
    private SealedArtifacts() {}

    public static final int COIN_TOLL = 8;
    public static final double VEIL_UNSEEN = 4.0;
    /**
     * The veil: Spirituality drained a second beyond what comes back, loss of control a second once it's dry,
     * a mortal's harm every this many seconds.
     */
    public static final float VEIL_DRAIN = 0.5F, VEIL_LOSS = 0.3F;
    public static final int VEIL_MORTAL_EVERY = 20;
    /** Effects are topped up every second to this many ticks (Night Vision above 200 never flickers). */
    static final int KEEP = 260;

    private static final Set<UUID> LANTERN = new HashSet<>();
    private static final Set<UUID> COIN = new HashSet<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SealedArtifacts::onTick);
        NeoForge.EVENT_BUS.addListener(SealedArtifacts::onHurt);
        NeoForge.EVENT_BUS.addListener(SealedArtifacts::onTarget);
    }

    public static ItemStack worn(ServerPlayer player) {
        return Equipment.item(player, Equipment.Slot.ARTIFACT);
    }

    public static boolean wearing(ServerPlayer player, Item item) {
        return worn(player).is(item);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !player.isAlive()) {
            return;
        }
        UUID id = player.getUUID();
        // the coin
        boolean coin = wearing(player, BeyonderItems.GAMBLERS_COIN.get());
        if (coin) {
            keep(player, MobEffects.LUCK, 1);
            COIN.add(id);
        } else if (COIN.remove(id)) {
            drop(player, MobEffects.LUCK);
        }
        // the lantern
        boolean lantern = wearing(player, BeyonderItems.DROWNED_LANTERN.get());
        if (lantern) {
            keep(player, MobEffects.NIGHT_VISION, 0);
            keep(player, MobEffects.WATER_BREATHING, 0);
            keep(player, MobEffects.HUNGER, 0);
            LANTERN.add(id);
        } else if (LANTERN.remove(id)) {
            drop(player, MobEffects.NIGHT_VISION);
            drop(player, MobEffects.WATER_BREATHING);
            drop(player, MobEffects.HUNGER);
        }
        // the veil
        if (wearing(player, BeyonderItems.MOURNING_VEIL.get()) && !player.isCreative() && !player.isSpectator()) {
            veil(player);
        }
    }

    /** The veil's price, once a second. */
    public static void veil(ServerPlayer player) {
        BeyonderData d = Beyonders.get(player);
        if (d.isBeyonder()) {
            if (d.spirituality() > 0.0F) {
                // it drinks everything that comes back, and more
                d.setSpirituality(Math.max(0.0F, d.spirituality() - Balance.regenPerSecond(d.sequence()) - VEIL_DRAIN));
            } else {
                d.setLossOfControl(Math.min(100.0F, d.lossOfControl() + VEIL_LOSS));
                if (player.tickCount % 200 == 0) {
                    player.displayClientMessage(Component.translatable("message.beyonder.mourning_veil.dry").withStyle(ChatFormatting.DARK_RED), true);
                }
            }
            Beyonders.sync(player);
        } else if (player.tickCount % (VEIL_MORTAL_EVERY * 20) == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
            player.hurt(player.damageSources().magic(), 1.0F);
            player.displayClientMessage(Component.translatable("message.beyonder.mourning_veil.mortal").withStyle(ChatFormatting.DARK_GRAY), true);
        }
    }

    private static void keep(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance now = player.getEffect(effect);
        if (now == null || now.getAmplifier() <= amplifier && now.getDuration() < KEEP - 40) {
            player.addEffect(new MobEffectInstance(effect, KEEP, amplifier, true, false, true));
        }
    }

    /** Takes off what an artifact gave, but never a longer or stronger one from elsewhere (a potion). */
    private static void drop(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance now = player.getEffect(effect);
        if (now != null && now.isAmbient() && now.getDuration() <= KEEP) {
            player.removeEffect(effect);
        }
    }

    private static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F
                || !wearing(player, BeyonderItems.GAMBLERS_COIN.get()) || player.getRandom().nextInt(COIN_TOLL) != 0) {
            return;
        }
        toll(player);
    }

    /** The coin takes its due: the most valuable coin in the purse, or the wearer's luck. Returns what it took, or empty. */
    public static ItemStack toll(ServerPlayer player) {
        Inventory inv = player.getInventory();
        int best = -1;
        int worth = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof CoinItem c && c.pence() > worth) {
                best = i;
                worth = c.pence();
            }
        }
        if (best < 0) {
            player.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 600, 0));
            player.displayClientMessage(Component.translatable("message.beyonder.gamblers_coin.unlucky").withStyle(ChatFormatting.DARK_RED), true);
            return ItemStack.EMPTY;
        }
        ItemStack taken = inv.getItem(best).split(1);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.5F, 1.8F);
        player.displayClientMessage(Component.translatable("message.beyonder.gamblers_coin.toll", taken.getHoverName())
                .withStyle(ChatFormatting.GOLD), true);
        return taken;
    }

    /** Under the veil, hostile creatures don't see you from afar. */
    private static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && event.getEntity() instanceof Enemy
                && wearing(player, BeyonderItems.MOURNING_VEIL.get())
                && event.getEntity().distanceToSqr(player) > VEIL_UNSEEN * VEIL_UNSEEN) {
            event.setCanceled(true);
        }
    }
}
