package io.github.n252g2.beyonder.pathway.assassin;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Assassin pathway (Demoness), Sequence 9 so far. An Assassin is light (falls hurt less) and
 * quick, strikes half again as hard from behind or at something that isn't watching them, and can
 * Vanish from sight. Defeating creatures with such a blow is their act; kills made unseen count too.
 */
public final class AssassinPathway implements PathwayPowers {
    /** Assassin: a creature finished by a blow from behind or unawares. */
    public static final Act ASSASSINATE = Act.of("backstab", Pathway.ASSASSIN, 9, 5.0F);
    /** Assassin: a creature defeated while you are invisible. */
    public static final Act UNSEEN = Act.of("unseen_kill", Pathway.ASSASSIN, 9, 2.0F);

    /** How much harder a blow from behind lands. */
    static final float BACKSTAB = 1.5F;

    /** Creatures recently struck from behind, and when. */
    private static final Map<UUID, Long> STABBED = new ConcurrentHashMap<>();

    public static final Vanish VANISH = Abilities.register(new Vanish());

    private AssassinPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.ASSASSIN, new AssassinPathway());
        NeoForge.EVENT_BUS.addListener(AssassinPathway::onHurt);
        NeoForge.EVENT_BUS.addListener(AssassinPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.SAFE_FALL_DISTANCE, 3.0), Traits.percent(Attributes.MOVEMENT_SPEED, 0.04));
    }

    /** Whether this blow catches the victim from behind or unawares. */
    public static boolean unawares(LivingEntity victim, Player attacker) {
        Vec3 facing = new Vec3(victim.getLookAngle().x, 0.0, victim.getLookAngle().z);
        Vec3 toAttacker = new Vec3(attacker.getX() - victim.getX(), 0.0, attacker.getZ() - victim.getZ());
        boolean behind = facing.lengthSqr() > 1.0E-4 && toAttacker.lengthSqr() > 1.0E-4
                && facing.normalize().dot(toAttacker.normalize()) < -0.3;
        boolean unwatched = victim instanceof Mob mob && mob.getTarget() != attacker;
        return behind || unwatched;
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player
                || !Beyonders.has(player, Pathway.ASSASSIN, 9) || !unawares(event.getEntity(), player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        event.setAmount(event.getAmount() * BACKSTAB);
        long now = player.level().getGameTime();
        if (STABBED.size() > 256) {
            STABBED.values().removeIf(t -> now - t > 200);
        }
        STABBED.put(victim.getUUID(), now);
        player.serverLevel().sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.2, 0.3, 0.2, 0.2);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !Beyonders.has(player, Pathway.ASSASSIN, 9)) {
            return;
        }
        Long stabbed = STABBED.remove(event.getEntity().getUUID());
        if (stabbed != null && player.level().getGameTime() - stabbed <= 10) {
            Acting.perform(player, ASSASSINATE);
        } else if (player.hasEffect(MobEffects.INVISIBILITY)) {
            Acting.perform(player, UNSEEN);
        }
    }

    /** Assassin, Sequence 9: become invisible for a few seconds; whatever was hunting you loses you. */
    public static final class Vanish extends Ability {
        static final int TICKS = 100;

        Vanish() {
            super("vanish", Pathway.ASSASSIN, 9, 10.0F, 400, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, TICKS, 0, false, false, true));
            for (Mob m : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16.0), x -> x.getTarget() == player)) {
                m.setTarget(null);
            }
            burst(level, player.position(), ParticleTypes.LARGE_SMOKE);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            return true;
        }
    }
}
