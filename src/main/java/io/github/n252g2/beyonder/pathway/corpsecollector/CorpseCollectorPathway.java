package io.github.n252g2.beyonder.pathway.corpsecollector;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Corpse Collector pathway (Death), Sequence 9 so far. The undead pay a Corpse Collector no heed
 * until struck, corpse-sickness (hunger) can't take hold of them, and Lay to Rest burns the undead
 * with the cold of the grave. Putting the restless dead back to rest is their act; Lay to Rest
 * counts most.
 */
public final class CorpseCollectorPathway implements PathwayPowers {
    /** Corpse Collector: an undead creature finished by Lay to Rest. */
    public static final Act REST = Act.of("lay_to_rest", Pathway.CORPSE_COLLECTOR, 9, 4.0F);
    /** Corpse Collector: an undead creature defeated any other way. */
    public static final Act COLLECT = Act.of("collect", Pathway.CORPSE_COLLECTOR, 9, 1.5F);

    public static final LayToRest LAY_TO_REST = Abilities.register(new LayToRest());

    private CorpseCollectorPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.CORPSE_COLLECTOR, new CorpseCollectorPathway());
        NeoForge.EVENT_BUS.addListener(CorpseCollectorPathway::onTarget);
        NeoForge.EVENT_BUS.addListener(CorpseCollectorPathway::onDeath);
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        if (player.hasEffect(MobEffects.HUNGER)) {
            player.removeEffect(MobEffects.HUNGER);
        }
    }

    /** The undead ignore a Corpse Collector unless they have been struck by them. */
    private static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && event.getEntity().getType().is(EntityTypeTags.UNDEAD)
                && event.getEntity().getLastHurtByMob() != player && Beyonders.has(player, Pathway.CORPSE_COLLECTOR, 9)) {
            event.setCanceled(true);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity().getType().is(EntityTypeTags.UNDEAD)
                && Beyonders.has(player, Pathway.CORPSE_COLLECTOR, 9)) {
            Acting.perform(player, event.getSource().is(DamageTypes.INDIRECT_MAGIC) ? REST : COLLECT);
        }
    }

    /** Corpse Collector, Sequence 9: lays an undead creature to rest with the cold of the grave. */
    public static final class LayToRest extends Ability {
        static final double RANGE = 16.0;
        static final float DAMAGE = 7.0F;

        LayToRest() {
            super("lay_to_rest", Pathway.CORPSE_COLLECTOR, 9, 8.0F, 100, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity target = target(player, RANGE);
            if (target == null || !target.getType().is(EntityTypeTags.UNDEAD)) {
                notice(player, "message.beyonder.lay_to_rest.not_undead");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            trail(player, RANGE, ParticleTypes.SOUL);
            target.hurt(player.damageSources().indirectMagic(player, player), DAMAGE);
            burst(level, target.position(), ParticleTypes.SCULK_SOUL);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.0F, 0.4F);
            return true;
        }
    }
}
