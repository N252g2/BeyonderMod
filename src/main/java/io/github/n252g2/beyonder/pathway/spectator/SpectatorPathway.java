package io.github.n252g2.beyonder.pathway.spectator;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * The Spectator pathway (Visionary), Sequences 9 and 8 so far. A Spectator watches without taking part:
 * Read Mind tells what a creature feels and how hurt it is, and their Spirit Vision shows the living.
 * Watching (crouched, eyes on a living thing that isn't after you) and reading minds are their acts.
 *
 * <p>Telepathist (8): Sense Malice hears every hostile mind within thirty blocks that is turned toward you, and makes each one glow. Listening to minds is the act: sensing malice, and Read Mind still counts.
 */
public final class SpectatorPathway implements PathwayPowers {
    /** Spectator: watching a living thing, per second. */
    public static final Act WATCH = Act.steady("watch", Pathway.SPECTATOR, 9, 0.12F);
    /** Spectator: reading a mind. */
    public static final Act READ = Act.of("read_mind", Pathway.SPECTATOR, 9, 2.0F);
    /** Telepathist: sensing the hostile minds turned toward you. */
    public static final Act SENSE = Act.of("sense_malice", Pathway.SPECTATOR, 8, 2.0F);
    /** Telepathist: reading a mind, still. */
    public static final Act READ_DEEP = Act.of("read_mind_deep", Pathway.SPECTATOR, 8, 1.5F);

    public static final ReadMind READ_MIND = Abilities.register(new ReadMind());
    public static final SenseMalice SENSE_MALICE = Abilities.register(new SenseMalice());

    private SpectatorPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SPECTATOR, new SpectatorPathway());
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        if (!player.isShiftKeyDown()) {
            return;
        }
        LivingEntity seen = Ability.target(player, 24.0);
        boolean watched = seen instanceof Player || seen instanceof Mob;
        if (watched && !(seen instanceof Mob m && m.getTarget() == player)) {
            Acting.perform(player, WATCH);
        }
    }

    /** What a creature feels, as far as a Spectator can tell (a key under message.beyonder.mood). */
    public static String mood(LivingEntity seen, Player watcher) {
        if (seen instanceof Player) {
            return "guarded";
        }
        if (!(seen instanceof Mob mob)) {
            return "empty";
        }
        if (mob.getTarget() == watcher) {
            return "hostile";
        }
        if (mob.getTarget() != null) {
            return "hunting";
        }
        if (mob.getLastHurtByMob() != null) {
            return "afraid";
        }
        if (mob instanceof Enemy) {
            return "restless";
        }
        return mob instanceof Animal animal && animal.isInLove() ? "content" : "calm";
    }

    /** How hurt it is, in words (a key under message.beyonder.health). */
    public static String health(LivingEntity seen) {
        float f = seen.getHealth() / Math.max(1.0F, seen.getMaxHealth());
        return f > 0.95F ? "unhurt" : f > 0.6F ? "scratched" : f > 0.25F ? "wounded" : "dying";
    }

    /** Spectator, Sequence 9: reads the feelings and the hurt of whatever you look at. */
    public static final class ReadMind extends Ability {
        static final double RANGE = 24.0;

        ReadMind() {
            super("read_mind", Pathway.SPECTATOR, 9, 4.0F, 40, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity seen = target(player, RANGE);
            if (seen == null) {
                notice(player, "message.beyonder.read_mind.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            Beyonders.tell(player, Component.translatable("message.beyonder.read_mind", seen.getDisplayName(),
                    Component.translatable("message.beyonder.mood." + mood(seen, player)),
                    Component.translatable("message.beyonder.health." + health(seen))).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            Vfx.of(player, Vfx.Kind.DIVINE, player.getEyePosition(), player.getLookAngle());
            Vfx.of(player, Vfx.Kind.MIND, seen.position().add(0.0, seen.getBbHeight() + 0.6, 0.0));
            Acting.perform(player, READ);
            Acting.perform(player, READ_DEEP);
            return true;
        }
    }

    /** Telepathist, Sequence 8: hears the hostile minds within thirty blocks that are turned toward you, and makes each glow. */
    public static final class SenseMalice extends Ability {
        static final double RADIUS = 32.0;
        static final int GLOW_TICKS = 200;

        SenseMalice() {
            super("sense_malice", Pathway.SPECTATOR, 8, 6.0F, 300, PlayerAnim.CAST_DIVINE);
        }

        /** Whether a creature's mind is turned toward this player: hunting them, or hostile and watching them. */
        public static boolean malicious(ServerPlayer player, Mob m) {
            return m.getTarget() == player || m instanceof Enemy && m.hasLineOfSight(player);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            List<Mob> minds = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS),
                    m -> m.isAlive() && m.distanceToSqr(player) <= RADIUS * RADIUS && malicious(player, m));
            for (Mob m : minds) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS, 0));
            }
            Vfx.of(player, Vfx.Kind.MIND, player.position().add(0.0, player.getBbHeight() + 0.5, 0.0));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                    SoundSource.PLAYERS, 0.8F, 0.7F);
            if (minds.isEmpty()) {
                notice(player, "message.beyonder.sense_malice.none");
                return true;
            }
            notice(player, "message.beyonder.sense_malice", minds.size());
            Acting.perform(player, SENSE);
            return true;
        }
    }
}
