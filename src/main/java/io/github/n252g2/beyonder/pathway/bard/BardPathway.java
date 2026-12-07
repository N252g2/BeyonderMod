package io.github.n252g2.beyonder.pathway.bard;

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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/**
 * The Bard pathway (Sun), Sequence 9 so far. A Bard's song gives courage: Song of Courage
 * strengthens the Bard and every ally in earshot and weakens the undead. Slightly hardier than
 * mortals. Singing for others is their act; a song with no one to hear it counts for nothing.
 */
public final class BardPathway implements PathwayPowers {
    /** Bard: singing for at least one ally. */
    public static final Act SING = Act.of("song", Pathway.BARD, 9, 5.0F);

    public static final SongOfCourage SONG_OF_COURAGE = Abilities.register(new SongOfCourage());

    private BardPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.BARD, new BardPathway());
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.MAX_HEALTH, 2.0));
    }

    /** Whether a Bard's song is for this one: other people, tame animals, villagers and golems. */
    public static boolean ally(LivingEntity e, Player bard) {
        return e instanceof Player p && p != bard && !p.isSpectator()
                || e instanceof TamableAnimal t && t.isTame()
                || e instanceof AbstractVillager
                || e instanceof IronGolem;
    }

    /** Bard, Sequence 9: a song that gives you and your allies strength, and weakens the undead. */
    public static final class SongOfCourage extends Ability {
        static final double RADIUS = 10.0;
        static final int TICKS = 400;

        SongOfCourage() {
            super("song_of_courage", Pathway.BARD, 9, 12.0F, 600, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            int listeners = 0;
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, TICKS, 0));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RADIUS),
                    x -> x.isAlive() && x != player)) {
                if (ally(e, player)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, TICKS, 0));
                    level.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + e.getBbHeight() + 0.4, e.getZ(), 0,
                            player.getRandom().nextDouble(), 0.0, 0.0, 1.0);
                    listeners++;
                } else if (e.getType().is(EntityTypeTags.UNDEAD)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
                }
            }
            for (int i = 0; i < 6; i++) {
                level.sendParticles(ParticleTypes.NOTE, player.getX() + (player.getRandom().nextDouble() - 0.5) * 1.6,
                        player.getY() + 2.0 + player.getRandom().nextDouble() * 0.6,
                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 1.6, 0, i / 6.0, 0.0, 0.0, 1.0);
            }
            for (float pitch : new float[] {0.84F, 1.06F, 1.26F}) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_HARP.value(),
                        SoundSource.PLAYERS, 1.0F, pitch);
            }
            if (listeners > 0) {
                Acting.perform(player, SING);
            } else {
                notice(player, "message.beyonder.song.alone");
            }
            return true;
        }
    }
}
