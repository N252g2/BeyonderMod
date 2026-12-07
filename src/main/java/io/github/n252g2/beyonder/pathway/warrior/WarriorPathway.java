package io.github.n252g2.beyonder.pathway.warrior;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Warrior pathway (Twilight Giant), Sequence 9 so far. A Warrior is stronger, tougher and
 * steadier on their feet than any mortal, and Cleaving Blow sweeps their weapon through everything
 * in front of them. Defeating hostile creatures up close is their act; tougher foes count more.
 */
public final class WarriorPathway implements PathwayPowers {
    /** Warrior: defeating a hostile creature in melee. */
    public static final Act FIGHT = Act.of("melee", Pathway.WARRIOR, 9, 2.0F);
    /** Warrior: defeating a strong hostile creature (40 health or more) in melee. */
    public static final Act DUEL = Act.of("duel", Pathway.WARRIOR, 9, 5.0F);

    public static final CleavingBlow CLEAVING_BLOW = Abilities.register(new CleavingBlow());

    private WarriorPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.WARRIOR, new WarriorPathway());
        NeoForge.EVENT_BUS.addListener(WarriorPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.add(Attributes.ATTACK_DAMAGE, 1.0), Traits.add(Attributes.MAX_HEALTH, 4.0),
                Traits.add(Attributes.KNOCKBACK_RESISTANCE, 0.1));
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player
                && event.getEntity() instanceof Enemy && Beyonders.has(player, Pathway.WARRIOR, 9)) {
            Acting.perform(player, event.getEntity().getMaxHealth() >= 40.0F ? DUEL : FIGHT);
        }
    }

    /** Warrior, Sequence 9: a sweeping blow that strikes everything in front of you. Needs a weapon in hand. */
    public static final class CleavingBlow extends Ability {
        static final double REACH = 3.8;
        static final float SHARE = 0.8F;

        CleavingBlow() {
            super("cleaving_blow", Pathway.WARRIOR, 9, 6.0F, 80, PlayerAnim.CAST_OTHER);
        }

        /** Whether a cleave from this player would strike that creature. */
        public static boolean inArc(ServerPlayer player, LivingEntity e) {
            if (e == player || !e.isAlive() || e.isAlliedTo(player) || e instanceof AbstractVillager
                    || e instanceof TamableAnimal t && t.isOwnedBy(player)) {
                return false;
            }
            Vec3 look = new Vec3(player.getLookAngle().x, 0.0, player.getLookAngle().z).normalize();
            Vec3 to = new Vec3(e.getX() - player.getX(), 0.0, e.getZ() - player.getZ());
            return to.length() <= REACH && (to.length() < 0.5 || to.normalize().dot(look) > 0.35);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            if (damage < 4.0) {
                notice(player, "message.beyonder.cleave.no_weapon");
                return false;
            }
            ServerLevel level = player.serverLevel();
            List<LivingEntity> struck = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH, 1.0, REACH),
                    e -> inArc(player, e));
            if (struck.isEmpty()) {
                notice(player, "message.beyonder.cleave.nothing");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            Vec3 look = new Vec3(player.getLookAngle().x, 0.0, player.getLookAngle().z).normalize();
            for (LivingEntity e : struck) {
                e.hurt(player.damageSources().playerAttack(player), (float) (damage * SHARE));
                e.knockback(0.6, -look.x, -look.z);
            }
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + look.x * 1.5, player.getY(0.6),
                    player.getZ() + look.z * 1.5, 3, 0.6, 0.1, 0.6, 0.0);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
            return true;
        }
    }
}
