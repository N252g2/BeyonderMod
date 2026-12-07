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
import io.github.n252g2.beyonder.core.Traits;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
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

/**
 * The Criminal pathway (Abyss), Sequence 9 so far. A Criminal is a little stronger and quicker than
 * a mortal and fights dirty: Dirty Trick throws grit in a foe's eyes, blinding and slowing it and
 * making it lose track of you. Tricking a monster and then finishing it while it can't see are their
 * acts.
 */
public final class CriminalPathway implements PathwayPowers {
    /** Criminal: landing a dirty trick on a hostile creature. */
    public static final Act TRICK = Act.of("dirty_trick", Pathway.CRIMINAL, 9, 1.5F);
    /** Criminal: finishing a creature you tricked. */
    public static final Act OUTLAW = Act.of("outlaw", Pathway.CRIMINAL, 9, 4.0F);

    /** Creatures tricked, and until when the kill counts. */
    private static final Map<UUID, Long> TRICKED = new ConcurrentHashMap<>();

    public static final DirtyTrick DIRTY_TRICK = Abilities.register(new DirtyTrick());

    private CriminalPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.CRIMINAL, new CriminalPathway());
        NeoForge.EVENT_BUS.addListener(CriminalPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.ATTACK_DAMAGE, 1.0), Traits.percent(Attributes.MOVEMENT_SPEED, 0.03));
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
            level.sendParticles(ParticleTypes.ASH, foe.getX(), foe.getEyeY(), foe.getZ(), 30, 0.3, 0.2, 0.3, 0.05);
            level.playSound(null, foe.getX(), foe.getY(), foe.getZ(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (foe instanceof Enemy) {
                Acting.perform(player, TRICK);
            }
            return true;
        }
    }
}
