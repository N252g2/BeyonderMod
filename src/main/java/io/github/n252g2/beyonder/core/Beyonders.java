package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.item.StaffItem;
import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.PotionVisionPayload;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server-side rules shared by every pathway: Spirituality, Spirit Vision, advancing with potions,
 * and losing control. Digestion by acting is in {@link Acting}; each pathway's own powers are in
 * its powers class (see {@link PathwayPowers}).
 */
public final class Beyonders {
    public static final ResourceKey<DamageType> LOST_CONTROL =
            ResourceKey.create(Registries.DAMAGE_TYPE, Beyonder.id("lost_control"));

    private static final Set<UUID> SPIRIT_VISION = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, List<Pending>> PENDING = new ConcurrentHashMap<>();
    private static final Map<Pathway, PathwayPowers> POWERS = new EnumMap<>(Pathway.class);

    private record Pending(long at, Runnable action) {}

    private Beyonders() {}

    public static void registerPowers(Pathway pathway, PathwayPowers powers) {
        POWERS.put(pathway, powers);
    }

    public static BeyonderData get(Player player) {
        return player.getData(BeyonderAttachments.BEYONDER);
    }

    /** True if the player is a Beyonder of this pathway at this Sequence or further along. */
    public static boolean has(Player player, Pathway pathway, int atMost) {
        BeyonderData d = get(player);
        return d.pathway() == pathway && d.sequence() <= atMost;
    }

    public static boolean hasSpiritVision(Player player) {
        return SPIRIT_VISION.contains(player.getUUID());
    }

    /**
     * Shows a message to a player: in chat, or above the hotbar if {@code actionBar}. Does nothing for
     * a player with no connection (game-test players).
     */
    public static void tell(ServerPlayer player, Component message, boolean actionBar) {
        if (player.connection != null) {
            player.displayClientMessage(message, actionBar);
        }
    }

    /** Creative and spectator players pay nothing and can't lose control. */
    public static boolean free(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    // ---------------------------------------------------------------- sync

    /** Everything about a player's Beyonder state, for the player themselves. */
    public static BeyonderSyncPayload payload(Player player) {
        BeyonderData d = get(player);
        return new BeyonderSyncPayload(player.getId(), d.pathway().id(), d.sequence(), d.spirituality(),
                d.maxSpirituality(), 0.0F, d.lossOfControl(), hasSpiritVision(player), d.corrupted(), // digestion is never shown: only a Seer's reading hints at it
                d.trialLives(), d.corruption());
    }

    /** What others may know: the pathway and Sequence their halo shows, whether Spirit Vision is open, and whether they are a monster. */
    public static BeyonderSyncPayload publicPayload(Player player) {
        BeyonderData d = get(player);
        return new BeyonderSyncPayload(player.getId(), d.pathway().id(), d.sequence(), 0.0F, 0.0F, 0.0F, 0.0F,
                hasSpiritVision(player), d.corrupted(), 0, 0.0F);
    }

    /** Sends the player's state to them, and the public part to everyone who can see them (for halos). */
    public static void sync(ServerPlayer player) {
        if (player.connection == null) {
            return; // not connected (yet, or a game-test player): nothing to tell
        }
        PacketDistributor.sendToPlayer(player, payload(player));
        PacketDistributor.sendToPlayersTrackingEntity(player, publicPayload(player));
    }

    // ---------------------------------------------------------------- spirituality

    /** Spends Spirituality; returns false (and says so) if there is not enough. Free in creative. */
    public static boolean trySpend(ServerPlayer player, float amount) {
        if (free(player)) {
            return true;
        }
        BeyonderData d = get(player);
        if (d.spirituality() < amount) {
            tell(player, Component.translatable("message.beyonder.spirituality.low")
                    .withStyle(ChatFormatting.DARK_PURPLE), true);
            return false;
        }
        d.setSpirituality(d.spirituality() - amount);
        sync(player);
        return true;
    }

    public static void setSpiritVision(ServerPlayer player, boolean active) {
        BeyonderData d = get(player);
        if (active && !free(player)) {
            if (!d.pathway().hasSpiritVision(d.sequence())) {
                tell(player, Component.translatable("message.beyonder.spirit_vision.none")
                        .withStyle(ChatFormatting.GRAY), true);
                active = false;
            } else if (d.spirituality() < 2.0F) {
                tell(player, Component.translatable("message.beyonder.spirit_vision.low")
                        .withStyle(ChatFormatting.DARK_PURPLE), true);
                active = false;
            }
        }
        if (active) {
            SPIRIT_VISION.add(player.getUUID());
        } else {
            SPIRIT_VISION.remove(player.getUUID());
        }
        sync(player);
    }

    public static void forget(Player player) {
        SPIRIT_VISION.remove(player.getUUID());
        Acting.forget(player);
    }

    // ---------------------------------------------------------------- loss of control

    public static void addLossOfControl(ServerPlayer player, float amount) {
        if (free(player) || get(player).corrupted()) {
            return; // a monster has nothing left to lose
        }
        BeyonderData d = get(player);
        d.setLossOfControl(d.lossOfControl() + amount);
        if (d.lossOfControl() >= 100.0F) {
            loseControl(player);
        } else {
            sync(player);
        }
    }

    private static void loseControl(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vfx.play(level, Vfx.Kind.LOST, player.position().add(0.0, 1.0, 0.0), 0x9A1020, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.5F);
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(LOST_CONTROL));
        player.hurt(source, Float.MAX_VALUE);
    }

    // ---------------------------------------------------------------- potions

    /** What drinking a potion would do to this Beyonder right now (before the dice for a rushed one). */
    public enum Drink {
        /** A mortal drinks a Sequence 9 potion. */
        AWAKEN,
        /** The next Sequence of their own pathway. */
        ADVANCE,
        /** A Sequence they already passed: it only sickens. */
        PASSED,
        /** A mortal drinks a later Sequence's potion. */
        MORTAL_TOO_FAR,
        /** Another pathway's potion. */
        MIXED,
        /** More than one Sequence ahead. */
        SKIP
    }

    public static Drink judge(BeyonderData d, Pathway pathway, int sequence) {
        if (!d.isBeyonder()) {
            return sequence == 9 ? Drink.AWAKEN : Drink.MORTAL_TOO_FAR;
        }
        if (d.pathway() != pathway) {
            return Drink.MIXED;
        }
        if (sequence >= d.sequence()) {
            return Drink.PASSED;
        }
        return sequence < d.sequence() - 1 ? Drink.SKIP : Drink.ADVANCE;
    }

    /**
     * Drinking a potion starts a vision (played on the client). The outcome is decided now but lands at
     * the vision's climax, so the flash and the result arrive together. A better brew ({@code quality}
     * 0 rough … 3 perfect) is gentler on an undigested spirit: the gamble is less likely to go wrong.
     */
    public static void drinkPotion(ServerPlayer player, Pathway pathway, int sequence, int quality) {
        if (PENDING.containsKey(player.getUUID())) {
            return; // already in a vision
        }
        if (get(player).corrupted()) {
            tell(player, Component.translatable("message.beyonder.corrupted.no_potion").withStyle(ChatFormatting.DARK_RED), true);
            return;
        }
        BeyonderData d = get(player);
        Component name = pathway.sequenceName(sequence);

        int kind;
        Runnable outcome;
        switch (judge(d, pathway, sequence)) {
            case PASSED -> {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
                tell(player, Component.translatable("message.beyonder.potion.passed").withStyle(ChatFormatting.GRAY), false);
                return;
            }
            case AWAKEN -> {
                kind = PotionVisionPayload.AWAKEN;
                outcome = () -> {
                    BeyonderData now = get(player);
                    now.become(pathway, 9);
                    now.setSpirituality(now.maxSpirituality() * 0.5F);
                    awaken(player, Component.translatable("message.beyonder.potion.awaken", name, 9));
                };
            }
            case MORTAL_TOO_FAR -> {
                kind = PotionVisionPayload.FATAL;
                outcome = () -> {
                    warn(player, Component.translatable("message.beyonder.potion.mortal", sequence));
                    addLossOfControl(player, 100.0F);
                };
            }
            case MIXED -> {
                kind = PotionVisionPayload.FATAL;
                outcome = () -> {
                    warn(player, Component.translatable("message.beyonder.potion.mixed"));
                    addLossOfControl(player, 100.0F);
                };
            }
            case SKIP -> {
                kind = PotionVisionPayload.FATAL;
                outcome = () -> {
                    warn(player, Component.translatable("message.beyonder.potion.skip"));
                    addLossOfControl(player, 100.0F);
                };
            }
            default -> {
                // The next Sequence: safe when fully digested, a gamble otherwise.
                float undigested = 1.0F - d.digestion() / 100.0F;
                float risk = 1.0F + 0.15F * (1 - quality); // rough 1.15x, fine 0.85x, perfect 0.7x
                if (undigested > 0.0F && player.getRandom().nextFloat() < undigested * Balance.rushedPotionRisk() * risk) {
                    float loss = 50.0F + undigested * 60.0F;
                    kind = d.lossOfControl() + loss >= 100.0F ? PotionVisionPayload.FATAL : PotionVisionPayload.FAILURE;
                    outcome = () -> {
                        warn(player, Component.translatable("message.beyonder.potion.rushed"));
                        addLossOfControl(player, loss);
                    };
                } else {
                    kind = PotionVisionPayload.ADVANCE;
                    outcome = () -> {
                        BeyonderData now = get(player);
                        now.become(pathway, sequence);
                        now.setSpirituality(now.maxSpirituality());
                        now.setLossOfControl(now.lossOfControl() + undigested * 40.0F);
                        awaken(player, Component.translatable("message.beyonder.potion.advance", name, sequence));
                    };
                }
            }
        }

        // The ordeal: the body seizes while the vision plays.
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PotionVisionPayload.CLIMAX_TICKS + 20, 3, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, PotionVisionPayload.LENGTH_TICKS, 1, false, false));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 0.7F);
        if (player.connection != null) {
            PacketDistributor.sendToPlayer(player, new PotionVisionPayload(kind));
        }
        later(player, PotionVisionPayload.CLIMAX_TICKS, outcome);
    }

    // ---------------------------------------------------------------- delayed actions

    public static void later(ServerPlayer player, int ticks, Runnable action) {
        PENDING.computeIfAbsent(player.getUUID(), k -> new ArrayList<>())
                .add(new Pending(player.level().getGameTime() + ticks, action));
    }

    /** Called every tick for each player: runs actions that are due. */
    public static void tickPending(ServerPlayer player) {
        List<Pending> list = PENDING.get(player.getUUID());
        if (list == null) {
            return;
        }
        long now = player.level().getGameTime();
        List<Pending> due = new ArrayList<>();
        list.removeIf(p -> {
            if (p.at() <= now) {
                due.add(p);
                return true;
            }
            return false;
        });
        if (list.isEmpty()) {
            PENDING.remove(player.getUUID());
        }
        due.forEach(p -> p.action().run());
    }

    /** On logout, finish anything pending so a potion is never lost. */
    public static void flushPending(ServerPlayer player) {
        List<Pending> list = PENDING.remove(player.getUUID());
        if (list != null) {
            list.forEach(p -> p.action().run());
        }
    }

    private static void awaken(ServerPlayer player, Component message) {
        if (player.connection != null) {
            player.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        tell(player, message.copy().withStyle(ChatFormatting.GOLD), false);
        BeyonderData d = get(player);
        if (d.sequence() >= d.pathway().lowestImplemented()) {
            tell(player, d.pathway().actingHint(d.sequence()).copy().withStyle(ChatFormatting.GRAY), false);
        }
        PathwayPowers powers = POWERS.get(d.pathway());
        if (powers != null) {
            powers.onReach(player, d);
        }
        Vfx.of(player, Vfx.Kind.AWAKEN, player.position());
        sync(player);
    }

    private static void warn(ServerPlayer player, Component message) {
        tell(player, message.copy().withStyle(ChatFormatting.DARK_RED), false);
    }

    // ---------------------------------------------------------------- once per second

    public static void secondTick(ServerPlayer player) {
        BeyonderData d = get(player);
        PathwayPowers powers = POWERS.get(d.pathway());
        List<Traits.Trait> traits = new java.util.ArrayList<>(powers != null && d.isBeyonder() ? powers.traits(player, d) : List.of());
        traits.addAll(Corruption.traits(player, d));
        Traits.apply(player, traits);
        Corruption.everySecond(player, d);
        if (!d.isBeyonder()) {
            if (hasSpiritVision(player) && !free(player)) {
                setSpiritVision(player, false);
            }
            return;
        }
        boolean changed = false;

        if (hasSpiritVision(player) && !free(player)) {
            d.setSpirituality(d.spirituality() - Balance.spiritVisionDrain(d.sequence()));
            changed = true;
            if (d.spirituality() <= 0.0F) {
                SPIRIT_VISION.remove(player.getUUID());
                tell(player, Component.translatable("message.beyonder.spirit_vision.dry")
                        .withStyle(ChatFormatting.DARK_PURPLE), true);
                addLossOfControl(player, Balance.DRY_VISION_LOSS);
            }
        } else if (d.spirituality() < d.maxSpirituality()) {
            float regen = Balance.regenPerSecond(d.sequence()) * (powers != null ? powers.regenFactor(d) : 1.0F);
            if (player.getMainHandItem().getItem() instanceof StaffItem && Equipment.isDrawn(player)) {
                regen *= StaffItem.REGEN_BONUS; // the crescent staff gathers spirit
            }
            d.setSpirituality(d.spirituality() + regen);
            changed = true;
        }

        if (powers != null) {
            powers.everySecond(player, d);
        }

        if (d.lossOfControl() > 0.0F) {
            if (d.lossOfControl() >= Balance.UNSETTLED && player.getRandom().nextFloat() < 0.15F) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
                player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.8F, 0.7F);
            }
            d.setLossOfControl(d.lossOfControl() - Balance.calmPerSecond());
            changed = true;
        }
        if (changed) {
            sync(player);
        }
    }

    /** After death the madness is gone; Spirituality comes back at half. */
    public static void afterRespawn(ServerPlayer player) {
        BeyonderData d = get(player);
        d.setLossOfControl(0.0F);
        d.setSpirituality(Mth.floor(d.maxSpirituality() * 0.5F));
        SPIRIT_VISION.remove(player.getUUID());
        sync(player);
    }
}
