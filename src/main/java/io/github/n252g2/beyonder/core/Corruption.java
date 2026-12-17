package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.server.BeyonderLoot;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Death and corruption. Every Beyonder has one trial life: the first death is survived (with a warning).
 * Dying again, or losing control at any time, corrupts them: they rise where they fell as a monster and
 * play as it, bigger and stronger, kin to every hostile creature, unable to drink potions, brew or trade,
 * until another player brings them down; then they are human again, two Sequences lower on their
 * pathway (never past Sequence 9; see {@link Balance#freedFallBack}). Trial lives come back only when an admin sends a life
 * wave ({@code /beyonder lifewave}), which reaches players who are offline when they next log in.
 *
 * <p>Corruption has its own path. A monster earns corruption by surviving (more under the crimson moon)
 * and by hunting: players most, villagers and iron golems some, anything else a little. Corruption climbs
 * through five ranks, each making the monster form stronger and leaving a gift that stays for good, even
 * once they are human again:
 * <ol>
 *   <li>Tainted: two more hearts' worth of health (one heart = 2).</li>
 *   <li>Defiled: blows heal you for a tenth of the harm they do.</li>
 *   <li>Twisted: hostile creatures lose interest in you from more than eight blocks away; a little stronger.</li>
 *   <li>Abomination: tougher still, and under the crimson moon you hit harder and move quicker.</li>
 *   <li>Calamity: once a day a blow that would kill you leaves you standing.</li>
 * </ol>
 */
public final class Corruption {
    /** Corruption needed for ranks 1 to 5. */
    static final float[] RANKS = {20.0F, 60.0F, 150.0F, 300.0F, 600.0F};
    public static final int TOP_RANK = RANKS.length;
    /** Rank names (lang keys), 0 = none yet. */
    static final List<String> RANK_KEYS = List.of("corruption.beyonder.rank.0", "corruption.beyonder.rank.1",
            "corruption.beyonder.rank.2", "corruption.beyonder.rank.3", "corruption.beyonder.rank.4",
            "corruption.beyonder.rank.5");
    /** What each rank leaves behind for good (lang keys), index = rank. */
    static final List<String> GIFT_KEYS = List.of("message.beyonder.corruption.gift.0", "message.beyonder.corruption.gift.1",
            "message.beyonder.corruption.gift.2", "message.beyonder.corruption.gift.3", "message.beyonder.corruption.gift.4",
            "message.beyonder.corruption.gift.5");
    /** Corruption for a kill made as a monster. */
    static final float FOR_PLAYER = 25.0F;
    static final float FOR_VILLAGER = 5.0F;
    static final float FOR_CREATURE = 1.0F;
    /** Defiled: the share of melee harm that heals. */
    static final float DRAIN = 0.1F;
    /** Twisted: hostile creatures further than this lose interest. */
    static final double UNNOTICED = 8.0;
    /** Calamity: how often a killing blow is shrugged off (ticks). */
    static final int UNDYING_TICKS = 24000;
    static final Timed.Flag UNDYING = new Timed.Flag();

    private Corruption() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LivingDeathEvent.class, Corruption::onUndying);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDeathEvent.class, Corruption::onDeath);
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, Corruption::onKill);
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, Corruption::onDrain);
        NeoForge.EVENT_BUS.addListener(LivingChangeTargetEvent.class, Corruption::onTarget);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, PlayerEvent.PlayerRespawnEvent.class, Corruption::onRespawn);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, Corruption::onLogin);
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, Corruption::onInteract);
    }

    // ---------------------------------------------------------------- ranks

    /** The corruption rank (0 to 5) a total reaches. */
    public static int rank(float corruption) {
        int r = 0;
        for (float at : RANKS) {
            if (corruption >= at) {
                r++;
            }
        }
        return r;
    }

    /** Corruption needed for the next rank, or -1 at the top. */
    public static float nextRankAt(int rank) {
        return rank >= TOP_RANK ? -1.0F : RANKS[rank];
    }

    /** The gift a rank leaves (rank 0: none yet). */
    public static Component gift(int rank) {
        return Component.translatable(GIFT_KEYS.get(Math.max(0, Math.min(rank, GIFT_KEYS.size() - 1))));
    }

    public static Component rankName(int rank) {
        return Component.translatable(RANK_KEYS.get(Math.max(0, Math.min(TOP_RANK, rank))));
    }

    // ---------------------------------------------------------------- what a death does

    public enum Outcome {
        /** Nothing: a mortal, or someone exempt. */
        NONE,
        /** The trial life is spent; they come back as they were. */
        TRIAL,
        /** Corruption takes them: they rise as a monster. */
        CORRUPTED,
        /** A monster that died to anything but another player rises again. */
        STILL_MONSTER,
        /** A monster brought down by another player: human again. */
        FREED
    }

    /** What a death means for this Beyonder. Losing control skips the trial life. */
    public static Outcome decide(BeyonderData d, boolean lostControl, boolean killedByPlayer) {
        if (d.corrupted()) {
            return killedByPlayer ? Outcome.FREED : Outcome.STILL_MONSTER;
        }
        if (!d.isBeyonder()) {
            return Outcome.NONE;
        }
        if (lostControl) {
            return Outcome.CORRUPTED;
        }
        return d.trialLives() > 0 ? Outcome.TRIAL : Outcome.CORRUPTED;
    }

    /** Applies an outcome to the data (what happens on respawn is marked as pending). */
    public static void apply(BeyonderData d, Outcome outcome) {
        switch (outcome) {
            case TRIAL -> d.setTrialLives(d.trialLives() - 1);
            case CORRUPTED -> {
                d.setCorrupted(true);
                d.setLossOfControl(0.0F);
                d.setPending(BeyonderData.PENDING_RISE);
            }
            case FREED -> d.setPending(BeyonderData.PENDING_FREED);
            default -> { }
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || Beyonders.free(player)) {
            return;
        }
        BeyonderData d = Beyonders.get(player);
        DamageSource source = event.getSource();
        boolean byPlayer = source.getEntity() instanceof ServerPlayer killer && killer != player;
        Outcome outcome = decide(d, source.is(Beyonders.LOST_CONTROL), byPlayer);
        apply(d, outcome);
        MinecraftServer server = player.getServer();
        switch (outcome) {
            case TRIAL -> player.sendSystemMessage(Component.translatable("message.beyonder.trial_spent")
                    .withStyle(ChatFormatting.GOLD));
            case CORRUPTED -> broadcast(server, Component.translatable("message.beyonder.corrupted.broadcast", player.getDisplayName())
                    .withStyle(ChatFormatting.DARK_RED));
            case FREED -> {
                broadcast(server, Component.translatable("message.beyonder.freed.broadcast", player.getDisplayName(),
                        source.getEntity().getDisplayName()).withStyle(ChatFormatting.GOLD));
                Characteristics.shed(player, d, Balance.freedFallBack()); // the Sequences they'll lose stay behind
            }
            default -> { }
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isEndConquered()) {
            return;
        }
        BeyonderData d = Beyonders.get(player);
        int pending = d.pending();
        d.setPending(BeyonderData.PENDING_NONE);
        if (pending == BeyonderData.PENDING_RISE) {
            rise(player);
        } else if (pending == BeyonderData.PENDING_FREED) {
            free(player, Balance.freedFallBack());
        }
        Beyonders.secondTick(player);
        if (d.corrupted()) {
            player.setHealth(player.getMaxHealth());
        }
        Beyonders.sync(player);
    }

    /** The monster rises where they fell (if that spot is safe). */
    static void rise(ServerPlayer player) {
        GlobalPos at = player.getLastDeathLocation().orElse(null);
        MinecraftServer server = player.getServer();
        if (at != null && server != null) {
            ServerLevel level = server.getLevel(at.dimension());
            if (level != null && safe(level, at.pos())) {
                player.teleportTo(level, at.pos().getX() + 0.5, at.pos().getY(), at.pos().getZ() + 0.5, player.getYRot(), player.getXRot());
            }
        }
        transformed(player);
        player.sendSystemMessage(Component.translatable("message.beyonder.corrupted.self").withStyle(ChatFormatting.DARK_RED));
    }

    private static void transformed(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vfx.play(level, Vfx.Kind.LOST, player.position().add(0.0, 1.0, 0.0), 0x9A1020, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static boolean safe(ServerLevel level, BlockPos pos) {
        return pos.getY() > level.getMinBuildHeight() + 1 && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty();
    }

    /** The Sequence a Beyonder falls back to: {@code fallBack} Sequences lower, never past Sequence 9. */
    public static int fallBackTo(int sequence, int fallBack) {
        return Math.min(9, sequence + Math.max(0, fallBack));
    }

    /**
     * Human again: the monster is gone and they fall back {@code fallBack} Sequences on their pathway
     * (never past 9; digestion starts over); the corruption and its gifts stay.
     */
    public static void free(ServerPlayer player, int fallBack) {
        BeyonderData d = Beyonders.get(player);
        d.setCorrupted(false);
        d.setLossOfControl(0.0F);
        int from = d.sequence();
        if (d.isBeyonder() && fallBack > 0) {
            d.become(d.pathway(), fallBackTo(from, fallBack));
            Beyonders.setSpiritVision(player, false);
        }
        Component rank = rankName(rank(d.corruption()));
        player.sendSystemMessage((d.isBeyonder() && d.sequence() != from
                ? Component.translatable("message.beyonder.freed.self", d.sequence(), d.pathway().sequenceName(d.sequence()), rank)
                : Component.translatable("message.beyonder.freed.self_kept", rank)).withStyle(ChatFormatting.GOLD));
    }

    /** Turns a player into a monster on the spot (admins; tests). */
    public static void corruptNow(ServerPlayer player) {
        BeyonderData d = Beyonders.get(player);
        d.setCorrupted(true);
        d.setLossOfControl(0.0F);
        transformed(player);
        Beyonders.secondTick(player);
        player.setHealth(player.getMaxHealth());
        Beyonders.sync(player);
    }

    // ---------------------------------------------------------------- earning corruption

    /** Once a second (from {@link Beyonders#secondTick}): a monster earns corruption by surviving. */
    static void everySecond(ServerPlayer player, BeyonderData d) {
        if (d.corrupted() && player.isAlive()) {
            float perSecond = Balance.corruptionPerMinute() / 60.0F;
            earn(player, d, BeyonderLoot.isCrimsonNight(player.level()) ? perSecond * 2.0F : perSecond);
        }
    }

    /** Adds corruption; tells the player when they reach a new rank. */
    public static void earn(ServerPlayer player, BeyonderData d, float amount) {
        int before = rank(d.corruption());
        d.setCorruption(d.corruption() + amount);
        int after = rank(d.corruption());
        if (after > before) {
            player.sendSystemMessage(Component.translatable("message.beyonder.corruption.rank", rankName(after),
                    Component.translatable(GIFT_KEYS.get(after))).withStyle(ChatFormatting.DARK_RED));
            Vfx.of(player, Vfx.Kind.RAGE, player.position());
            Beyonders.sync(player);
        }
    }

    private static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || event.getEntity() == killer) {
            return;
        }
        BeyonderData d = Beyonders.get(killer);
        if (!d.corrupted()) {
            return;
        }
        LivingEntity dead = event.getEntity();
        float amount = dead instanceof ServerPlayer ? FOR_PLAYER
                : dead instanceof AbstractVillager || dead instanceof IronGolem ? FOR_VILLAGER : FOR_CREATURE;
        earn(killer, d, amount);
        Beyonders.sync(killer);
    }

    // ---------------------------------------------------------------- the monster's body and the gifts

    /** Traits from corruption: the monster's body while corrupted, and the gifts of each rank always. */
    public static List<Traits.Trait> traits(ServerPlayer player, BeyonderData d) {
        List<Traits.Trait> list = new ArrayList<>();
        int rank = rank(d.corruption());
        if (d.corrupted()) {
            list.add(Traits.add(Attributes.MAX_HEALTH, 20.0 + 4.0 * rank));
            list.add(Traits.add(Attributes.ATTACK_DAMAGE, 4.0 + rank));
            list.add(Traits.percent(Attributes.MOVEMENT_SPEED, 0.10));
            list.add(Traits.add(Attributes.KNOCKBACK_RESISTANCE, 0.3));
            list.add(Traits.add(Attributes.SCALE, 0.2 + 0.04 * rank));
        }
        if (rank >= 1) {
            list.add(Traits.add(Attributes.MAX_HEALTH, 2.0));
        }
        if (rank >= 3) {
            list.add(Traits.add(Attributes.ATTACK_DAMAGE, 1.0));
        }
        if (rank >= 4) {
            list.add(Traits.add(Attributes.MAX_HEALTH, 2.0));
            if (BeyonderLoot.isCrimsonNight(player.level())) {
                list.add(Traits.add(Attributes.ATTACK_DAMAGE, 2.0));
                list.add(Traits.percent(Attributes.MOVEMENT_SPEED, 0.10));
            }
        }
        return list;
    }

    /** Defiled and up: melee blows heal a little. */
    private static void onDrain(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player
                && event.getEntity() != player && rank(Beyonders.get(player).corruption()) >= 2) {
            player.heal(event.getAmount() * DRAIN);
        }
    }

    /** Monsters are kin to hostile creatures; Twisted and up slip their notice from afar. */
    private static void onTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof ServerPlayer player) || !(event.getEntity() instanceof Enemy)) {
            return;
        }
        BeyonderData d = Beyonders.get(player);
        if (d.corrupted() || rank(d.corruption()) >= 3 && event.getEntity().distanceToSqr(player) > UNNOTICED * UNNOTICED) {
            event.setCanceled(true);
        }
    }

    /** Calamity: once a day a killing blow leaves you standing (not losing control, not the void or /kill). */
    private static void onUndying(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || rank(Beyonders.get(player).corruption()) < TOP_RANK
                || UNDYING.on(player) || event.getSource().is(Beyonders.LOST_CONTROL)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setCanceled(true);
        UNDYING.set(player, UNDYING_TICKS);
        player.setHealth(4.0F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        Vfx.of(player, Vfx.Kind.RAGE, player.position());
        player.displayClientMessage(Component.translatable("message.beyonder.corruption.undying").withStyle(ChatFormatting.DARK_RED), true);
    }

    /** Monsters can't trade. */
    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof AbstractVillager && event.getEntity() instanceof ServerPlayer player
                && Beyonders.get(player).corrupted()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            player.displayClientMessage(Component.translatable("message.beyonder.corrupted.no_trade").withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    /** Whether a player is a monster right now (for the checks in drinking, brewing and acting). */
    public static boolean isMonster(ServerPlayer player) {
        return Beyonders.get(player).corrupted();
    }

    // ---------------------------------------------------------------- life waves

    /** Gives a trial life back if a life wave has passed since this player last had one. */
    public static boolean catchUp(BeyonderData d, int wave) {
        if (d.lifeWave() >= wave) {
            return false;
        }
        d.setLifeWave(wave);
        d.setTrialLives(Math.max(1, d.trialLives()));
        return true;
    }

    /** An admin's life wave: every Beyonder's trial life comes back (offline players get it when they log in). */
    public static int lifeWave(MinecraftServer server) {
        LifeWaves waves = LifeWaves.get(server);
        waves.wave++;
        waves.setDirty();
        broadcast(server, Component.translatable("message.beyonder.life_wave").withStyle(ChatFormatting.GOLD));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            catchUp(Beyonders.get(player), waves.wave);
            Beyonders.sync(player);
        }
        return waves.wave;
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            BeyonderData d = Beyonders.get(player);
            int had = d.trialLives();
            if (catchUp(d, LifeWaves.get(player.getServer()).wave) && had == 0) {
                player.sendSystemMessage(Component.translatable("message.beyonder.life_wave.missed").withStyle(ChatFormatting.GOLD));
            }
            Beyonders.sync(player);
        }
    }

    private static void broadcast(MinecraftServer server, Component message) {
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(message, false);
        }
    }

    /** How many life waves admins have sent (saved with the world). */
    static final class LifeWaves extends SavedData {
        private static final String ID = "beyonder_life_waves";
        int wave;

        static LifeWaves get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(LifeWaves::new, LifeWaves::load, null), ID);
        }

        private static LifeWaves load(CompoundTag tag, HolderLookup.Provider registries) {
            LifeWaves w = new LifeWaves();
            w.wave = tag.getInt("Wave");
            return w;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Wave", wave);
            return tag;
        }
    }
}
