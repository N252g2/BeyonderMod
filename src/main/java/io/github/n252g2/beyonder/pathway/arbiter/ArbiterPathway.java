package io.github.n252g2.beyonder.pathway.arbiter;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Arbiter pathway (Justiciar), Sequence 9 so far. An Arbiter carries authority: iron golems
 * never turn on them, they are hard to knock down, and Halt freezes the troublemakers around them
 * for a moment. Halting hostile creatures and defeating those that attack others are their acts.
 */
public final class ArbiterPathway implements PathwayPowers {
    /** Arbiter: halting at least one hostile creature. */
    public static final Act HALT = Act.of("halt", Pathway.ARBITER, 9, 2.0F);
    /** Arbiter: defeating a creature that was attacking someone else (a person, a villager, a golem). */
    public static final Act JUDGE = Act.of("judge", Pathway.ARBITER, 9, 5.0F);

    public static final Halt HALT_ABILITY = Abilities.register(new Halt());

    private ArbiterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.ARBITER, new ArbiterPathway());
        NeoForge.EVENT_BUS.addListener(ArbiterPathway::onTarget);
        NeoForge.EVENT_BUS.addListener(ArbiterPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.MAX_HEALTH, 2.0), Traits.add(Attributes.KNOCKBACK_RESISTANCE, 0.1));
    }

    /** Iron golems keep the peace with an Arbiter. */
    private static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof IronGolem && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                && Beyonders.has(player, Pathway.ARBITER, 9)) {
            event.setCanceled(true);
        }
    }

    /** Whether a creature was attacking someone other than its killer: a person, a villager or a golem. */
    public static boolean wasAttackingOthers(LivingEntity dead, Player killer) {
        LivingEntity victim = dead instanceof Mob mob ? mob.getTarget() : null;
        return victim != null && victim != killer
                && (victim instanceof Player || victim instanceof AbstractVillager || victim instanceof IronGolem);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && wasAttackingOthers(event.getEntity(), player)
                && Beyonders.has(player, Pathway.ARBITER, 9)) {
            Acting.perform(player, JUDGE);
        }
    }

    /** Arbiter, Sequence 9: hostile creatures (and people) around you are held almost still for a moment. */
    public static final class Halt extends Ability {
        static final double RADIUS = 8.0;

        Halt() {
            super("halt", Pathway.ARBITER, 9, 8.0F, 300, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            ServerLevel level = player.serverLevel();
            List<LivingEntity> held = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                    e -> e != player && e.isAlive() && (e instanceof Enemy || e instanceof Player p && !p.isSpectator() && !p.isCreative()));
            if (held.isEmpty()) {
                notice(player, "message.beyonder.halt.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            int hostiles = 0;
            for (LivingEntity e : held) {
                boolean person = e instanceof Player;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, person ? 30 : 50, person ? 1 : 4));
                if (e instanceof Mob mob) {
                    mob.getNavigation().stop();
                }
                if (e instanceof Enemy) {
                    hostiles++;
                }
                Vfx.of(player, Vfx.Kind.PILLAR, e.position());
            }
            Vfx.of(player, Vfx.Kind.HALT, player.position(), new Vec3(RADIUS, 0.0, 0.0));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (hostiles > 0) {
                Acting.perform(player, HALT);
            }
            return true;
        }
    }
}
