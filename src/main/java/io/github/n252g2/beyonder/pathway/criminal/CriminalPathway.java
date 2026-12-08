package io.github.n252g2.beyonder.pathway.criminal;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.Timed;
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Criminal pathway (Abyss), Sequences 9 and 8 so far. A Criminal is a little stronger and quicker than
 * a mortal and fights dirty: Dirty Trick throws grit in a foe's eyes, blinding and slowing it and
 * making it lose track of you. Tricking a monster and then finishing it while it can't see are their
 * acts.
 *
 * <p>Unwinged Angel (8): hardier and crueller, and Bloodlust makes every blow they land for ten seconds heal them for a quarter of its harm. Cruelty is the act: felling hostile creatures in Bloodlust; dirty tricks still count a little.
 */
public final class CriminalPathway implements PathwayPowers {
    /** Criminal: landing a dirty trick on a hostile creature. */
    public static final Act TRICK = Act.of("dirty_trick", Pathway.CRIMINAL, 9, 1.5F);
    /** Criminal: finishing a creature you tricked. */
    public static final Act OUTLAW = Act.of("outlaw", Pathway.CRIMINAL, 9, 4.0F);
    /** Unwinged Angel: a hostile creature felled in Bloodlust. */
    public static final Act CRUEL = Act.of("cruel_kill", Pathway.CRIMINAL, 8, 3.0F);
    /** Unwinged Angel: a dirty trick, still. */
    public static final Act TRICK_ANGEL = Act.of("dirty_trick_angel", Pathway.CRIMINAL, 8, 1.0F);

    /** Who is in Bloodlust, and until when. */
    static final Timed.Flag BLOODLUST = new Timed.Flag();
    /** The share of the harm they deal that heals them in Bloodlust. */
    static final float DRAIN = 0.25F;

    /** Creatures tricked, and until when the kill counts. */
    private static final Map<UUID, Long> TRICKED = new ConcurrentHashMap<>();

    public static final DirtyTrick DIRTY_TRICK = Abilities.register(new DirtyTrick());
    public static final Bloodlust BLOODLUST_ABILITY = Abilities.register(new Bloodlust());

    private CriminalPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.CRIMINAL, new CriminalPathway());
        NeoForge.EVENT_BUS.addListener(CriminalPathway::onBloodlustHurt);
        NeoForge.EVENT_BUS.addListener(CriminalPathway::onBloodlustDeath);
        NeoForge.EVENT_BUS.addListener(CriminalPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean angel = data.sequence() <= 8;
        return List.of(Traits.add(Attributes.ATTACK_DAMAGE, angel ? 2.0 : 1.0), Traits.percent(Attributes.MOVEMENT_SPEED, angel ? 0.04 : 0.03),
                Traits.add(Attributes.MAX_HEALTH, angel ? 2.0 : 0.0));
    }

    private static void onDeath(LivingDeathEvent event) {
        Long until = TRICKED.remove(event.getEntity().getUUID());
        if (until != null && event.getSource().getEntity() instanceof ServerPlayer player
                && player.level().getGameTime() <= until && Beyonders.has(player, Pathway.CRIMINAL, 9)) {
            Acting.perform(player, OUTLAW);
        }
    }

    /** Criminal, Sequence 9: grit in a foe's eyes: it is blinded and slowed and loses track of you. */
    public static final class DirtyTrick extends Ability {
        static final double REACH = 5.0;
        static final int TICKS = 60;

        DirtyTrick() {
            super("dirty_trick", Pathway.CRIMINAL, 9, 5.0F, 120, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity foe = target(player, REACH);
            if (foe == null) {
                notice(player, "message.beyonder.dirty_trick.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, TICKS, 0));
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TICKS, 1));
            if (foe instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            long now = player.level().getGameTime();
            if (TRICKED.size() > 256) {
                TRICKED.values().removeIf(t -> t < now);
            }
            TRICKED.put(foe.getUUID(), now + 100);
            ServerLevel level = player.serverLevel();
            Vfx.of(player, Vfx.Kind.GRIT, foe.getEyePosition(), foe.getEyePosition().subtract(player.getEyePosition()));
            level.playSound(null, foe.getX(), foe.getY(), foe.getZ(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (foe instanceof Enemy) {
                Acting.perform(player, TRICK);
                Acting.perform(player, TRICK_ANGEL);
            }
            return true;
        }
    }

    private static void onBloodlustHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player
                && event.getEntity() != player && BLOODLUST.on(player)) {
            player.heal(event.getAmount() * DRAIN);
        }
    }

    private static void onBloodlustDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy && BLOODLUST.on(player)) {
            Acting.perform(player, CRUEL);
        }
    }

    /** Unwinged Angel, Sequence 8: for ten seconds you hit harder, and every blow heals you for a quarter of its harm. */
    public static final class Bloodlust extends Ability {
        static final int TICKS = 200;

        Bloodlust() {
            super("bloodlust", Pathway.CRIMINAL, 8, 8.0F, 500, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            BLOODLUST.set(player, TICKS);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, TICKS, 0));
            Vfx.of(player, Vfx.Kind.RAGE, player.position());
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_AMBIENT,
                    SoundSource.PLAYERS, 0.5F, 1.6F);
            return true;
        }
    }
}
