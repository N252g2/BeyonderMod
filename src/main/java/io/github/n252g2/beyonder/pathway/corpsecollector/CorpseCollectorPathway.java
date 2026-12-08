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
import io.github.n252g2.beyonder.core.Timed;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Corpse Collector pathway (Death), Sequences 9 and 8 so far. The undead pay a Corpse Collector no heed
 * until struck, corpse-sickness (hunger) can't take hold of them, and Lay to Rest burns the undead
 * with the cold of the grave. Putting the restless dead back to rest is their act; Lay to Rest
 * counts most.
 *
 * <p>Gravedigger (8): Bury drags the undead around them back toward the earth: held almost still and wounded by the cold of the grave. Putting the dead back in the ground is the act; finishing something they buried counts most.
 */
public final class CorpseCollectorPathway implements PathwayPowers {
    /** Corpse Collector: an undead creature finished by Lay to Rest. */
    public static final Act REST = Act.of("lay_to_rest", Pathway.CORPSE_COLLECTOR, 9, 4.0F);
    /** Corpse Collector: an undead creature defeated any other way. */
    public static final Act COLLECT = Act.of("collect", Pathway.CORPSE_COLLECTOR, 9, 1.5F);
    /** Gravedigger: dragging the undead back toward the grave. */
    public static final Act BURY = Act.of("bury", Pathway.CORPSE_COLLECTOR, 8, 2.5F);
    /** Gravedigger: an undead creature defeated while buried. */
    public static final Act GRAVE_REST = Act.of("grave_rest", Pathway.CORPSE_COLLECTOR, 8, 4.0F);
    /** Gravedigger: any other undead creature defeated. */
    public static final Act GRAVE_COLLECT = Act.of("grave_collect", Pathway.CORPSE_COLLECTOR, 8, 1.5F);

    /** The undead a Gravedigger buried, and until when. */
    static final Timed.Flag BURIED = new Timed.Flag();

    public static final LayToRest LAY_TO_REST = Abilities.register(new LayToRest());
    public static final Bury BURY_ABILITY = Abilities.register(new Bury());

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
            Acting.perform(player, BURIED.on(event.getEntity()) ? GRAVE_REST : GRAVE_COLLECT);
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
            Vfx.lineOf(player, Vfx.Kind.SOUL, hand(player), target.position());
            target.hurt(player.damageSources().indirectMagic(player, player), DAMAGE);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.0F, 0.4F);
            return true;
        }
    }

    /** Gravedigger, Sequence 8: the undead around you are dragged toward the grave: held almost still, and chilled. */
    public static final class Bury extends Ability {
        static final double RADIUS = 6.0;
        static final float DAMAGE = 4.0F;
        static final int TICKS = 100;

        Bury() {
            super("bury", Pathway.CORPSE_COLLECTOR, 8, 10.0F, 300, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            ServerLevel level = player.serverLevel();
            List<LivingEntity> dead = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                    e -> e.isAlive() && e.getType().is(EntityTypeTags.UNDEAD) && e.distanceToSqr(player) <= RADIUS * RADIUS);
            if (dead.isEmpty()) {
                notice(player, "message.beyonder.bury.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            for (LivingEntity e : dead) {
                BURIED.set(e, TICKS + 40);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TICKS, 3));
                e.hurt(player.damageSources().indirectMagic(player, player), DAMAGE);
                if (e instanceof Mob m) {
                    m.getNavigation().stop();
                }
                Vfx.of(player, Vfx.Kind.SMASH, e.position(), new Vec3(1.2, 0.0, 0.0));
                Vfx.lineOf(player, Vfx.Kind.SOUL, e.position().add(0.0, e.getBbHeight(), 0.0), e.position());
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
            Acting.perform(player, BURY);
            return true;
        }
    }
}
