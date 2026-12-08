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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Assassin pathway (Demoness), Sequences 9 and 8 so far. An Assassin is light (falls hurt less) and
 * quick, strikes half again as hard from behind or at something that isn't watching them, and can
 * Vanish from sight. Defeating creatures with such a blow is their act; kills made unseen count too.
 *
 * <p>Instigator (8): Instigate turns a hostile creature on the nearest other one, and that one on it, for fifteen seconds, and neither will come after them meanwhile. Sowing discord is the act; a creature felled by one they set against it counts most.
 */
public final class AssassinPathway implements PathwayPowers {
    /** Assassin: a creature finished by a blow from behind or unawares. */
    public static final Act ASSASSINATE = Act.of("backstab", Pathway.ASSASSIN, 9, 5.0F);
    /** Assassin: a creature defeated while you are invisible. */
    public static final Act UNSEEN = Act.of("unseen_kill", Pathway.ASSASSIN, 9, 2.0F);
    /** Instigator: setting two hostile creatures against each other. */
    public static final Act INSTIGATE = Act.of("instigate", Pathway.ASSASSIN, 8, 2.0F);
    /** Instigator: a creature felled by one you set against it. */
    public static final Act DISCORD = Act.of("discord_kill", Pathway.ASSASSIN, 8, 4.0F);

    /** Creatures set against each other, and who set them. */
    static final Timed.Link INSTIGATED = new Timed.Link();

    /** How much harder a blow from behind lands. */
    static final float BACKSTAB = 1.5F;

    /** Creatures recently struck from behind, and when. */
    private static final Map<UUID, Long> STABBED = new ConcurrentHashMap<>();

    public static final Vanish VANISH = Abilities.register(new Vanish());
    public static final Instigate INSTIGATE_ABILITY = Abilities.register(new Instigate());

    private AssassinPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.ASSASSIN, new AssassinPathway());
        NeoForge.EVENT_BUS.addListener(AssassinPathway::onInstigatedTarget);
        NeoForge.EVENT_BUS.addListener(AssassinPathway::onDiscordDeath);
        NeoForge.EVENT_BUS.addListener(AssassinPathway::onHurt);
        NeoForge.EVENT_BUS.addListener(AssassinPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean instigator = data.sequence() <= 8;
        return List.of(Traits.add(Attributes.SAFE_FALL_DISTANCE, instigator ? 4.0 : 3.0),
                Traits.percent(Attributes.MOVEMENT_SPEED, instigator ? 0.06 : 0.04));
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
        Vfx.of(player, Vfx.Kind.BACKSTAB, victim.position().add(0.0, victim.getBbHeight() * 0.6, 0.0), player.getLookAngle());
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
            Vfx.of(player, Vfx.Kind.VANISH, player.position().add(0.0, 1.0, 0.0));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            return true;
        }
    }

    private static void onInstigatedTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && INSTIGATED.is(event.getEntity(), player)) {
            event.setCanceled(true);
        }
    }

    private static void onDiscordDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Mob killer && event.getEntity().level() instanceof ServerLevel level) {
            UUID who = INSTIGATED.other(killer);
            if (who != null && level.getServer().getPlayerList().getPlayer(who) instanceof ServerPlayer player) {
                Acting.perform(player, DISCORD);
            }
        }
    }

    /** Instigator, Sequence 8: sets a hostile creature and the nearest other one against each other for fifteen seconds. */
    public static final class Instigate extends Ability {
        static final double RANGE = 16.0;
        static final double REACH = 12.0;
        static final int TICKS = 300;

        Instigate() {
            super("instigate", Pathway.ASSASSIN, 8, 8.0F, 300, PlayerAnim.CAST_OTHER);
        }

        /** The hostile creature nearest to this one, other than itself, or null. */
        public static Mob rival(Mob first) {
            Mob best = null;
            double bestDistance = REACH * REACH;
            for (Mob m : first.level().getEntitiesOfClass(Mob.class, first.getBoundingBox().inflate(REACH),
                    m -> m != first && m.isAlive() && m instanceof Enemy)) {
                double d = m.distanceToSqr(first);
                if (d < bestDistance) {
                    best = m;
                    bestDistance = d;
                }
            }
            return best;
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity seen = target(player, RANGE);
            if (!(seen instanceof Mob first) || !(seen instanceof Enemy)) {
                notice(player, "message.beyonder.instigate.none");
                return false;
            }
            Mob second = rival(first);
            if (second == null) {
                notice(player, "message.beyonder.instigate.alone");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            first.setTarget(second);
            second.setTarget(first);
            first.setLastHurtByMob(second);
            second.setLastHurtByMob(first);
            INSTIGATED.set(first, player, TICKS);
            INSTIGATED.set(second, player, TICKS);
            for (Mob m : List.of(first, second)) {
                Vfx.of(player, Vfx.Kind.MIND, m.position().add(0.0, m.getBbHeight() + 0.6, 0.0));
            }
            Vfx.lineOf(player, Vfx.Kind.PILFER, first.position().add(0.0, first.getBbHeight() * 0.7, 0.0),
                    second.position().add(0.0, second.getBbHeight() * 0.7, 0.0));
            player.serverLevel().playSound(null, first.getX(), first.getY(), first.getZ(), SoundEvents.EVOKER_PREPARE_WOLOLO,
                    SoundSource.PLAYERS, 0.7F, 1.4F);
            Acting.perform(player, INSTIGATE);
            return true;
        }
    }
}
