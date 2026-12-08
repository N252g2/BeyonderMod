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
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Bard pathway (Sun), Sequences 9 and 8 so far. A Bard's song gives courage: Song of Courage
 * strengthens the Bard and every ally in earshot and weakens the undead. Slightly hardier than
 * mortals. Singing for others is their act; a song with no one to hear it counts for nothing.
 *
 * <p>Light Suppliant (8): Holy Light calls a pillar of sunlight down where they point, searing the undead and burning them, and stinging any other hostile caught in it. Purging the undead is the act; singing still counts.
 */
public final class BardPathway implements PathwayPowers {
    /** Bard: singing for at least one ally. */
    public static final Act SING = Act.of("song", Pathway.BARD, 9, 5.0F);
    /** Light Suppliant: searing the undead with Holy Light. */
    public static final Act HOLY_LIGHT = Act.of("holy_light", Pathway.BARD, 8, 2.0F);
    /** Light Suppliant: an undead creature destroyed by Holy Light. */
    public static final Act PURGE = Act.of("purge", Pathway.BARD, 8, 4.0F);
    /** Light Suppliant: singing, still. */
    public static final Act HYMN = Act.of("hymn", Pathway.BARD, 8, 2.0F);

    public static final SongOfCourage SONG_OF_COURAGE = Abilities.register(new SongOfCourage());
    public static final HolyLight HOLY_LIGHT_ABILITY = Abilities.register(new HolyLight());

    private BardPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.BARD, new BardPathway());
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.MAX_HEALTH, data.sequence() <= 8 ? 4.0 : 2.0));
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
                    Vfx.of(player, Vfx.Kind.PILLAR, e.position());
                    listeners++;
                } else if (e.getType().is(EntityTypeTags.UNDEAD)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
                }
            }
            Vfx.of(player, Vfx.Kind.SONG, player.position());
            for (float pitch : new float[] {0.84F, 1.06F, 1.26F}) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_HARP.value(),
                        SoundSource.PLAYERS, 1.0F, pitch);
            }
            if (listeners > 0) {
                Acting.perform(player, SING);
                Acting.perform(player, HYMN);
            } else {
                notice(player, "message.beyonder.song.alone");
            }
            return true;
        }
    }

    /** Light Suppliant, Sequence 8: a pillar of sunlight where you point; it sears the undead and stings other hostiles. */
    public static final class HolyLight extends Ability {
        static final double RANGE = 24.0;
        static final double RADIUS = 2.5;
        static final float UNDEAD_DAMAGE = 9.0F;
        static final float OTHER_DAMAGE = 3.0F;

        HolyLight() {
            super("holy_light", Pathway.BARD, 8, 10.0F, 160, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            Vec3 at = reach(player, RANGE);
            List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(RADIUS, 3.0, RADIUS),
                    e -> e != player && e.isAlive() && (e.getType().is(EntityTypeTags.UNDEAD) || e instanceof Enemy));
            int undead = 0;
            int purged = 0;
            for (LivingEntity e : caught) {
                boolean dead = e.getType().is(EntityTypeTags.UNDEAD);
                e.hurt(player.damageSources().indirectMagic(player, player), dead ? UNDEAD_DAMAGE : OTHER_DAMAGE);
                if (dead) {
                    e.igniteForSeconds(4.0F);
                    undead++;
                    if (!e.isAlive()) {
                        purged++;
                    }
                }
                Vfx.of(player, Vfx.Kind.HIT, e.position().add(0.0, e.getBbHeight() * 0.6, 0.0), new Vec3(0.0, -1.0, 0.0));
            }
            for (int i = 0; i < 3; i++) {
                Vfx.of(player, Vfx.Kind.PILLAR, at.add((i - 1) * 0.6, 0.0, ((i * 7) % 3 - 1) * 0.6));
            }
            Vfx.of(player, Vfx.Kind.HALT, at, new Vec3(RADIUS, 0.0, 0.0));
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
            if (undead > 0) {
                Acting.perform(player, HOLY_LIGHT);
            }
            for (int i = 0; i < purged; i++) {
                Acting.perform(player, PURGE);
            }
            return true;
        }
    }
}
