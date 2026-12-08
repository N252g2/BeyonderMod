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
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Warrior pathway (Twilight Giant), Sequences 9 and 8 so far. A Warrior is stronger, tougher and
 * steadier on their feet than any mortal, and Cleaving Blow sweeps their weapon through everything
 * in front of them. Defeating hostile creatures up close is their act; tougher foes count more.
 *
 * <p>Pugilist (8): tougher still, and Iron Fist lands a bare-handed blow that throws a creature back and leaves it reeling. Fighting with bare hands is the act; knocking something out with Iron Fist counts most.
 */
public final class WarriorPathway implements PathwayPowers {
    /** Warrior: defeating a hostile creature in melee. */
    public static final Act FIGHT = Act.of("melee", Pathway.WARRIOR, 9, 2.0F);
    /** Warrior: defeating a strong hostile creature (40 health or more) in melee. */
    public static final Act DUEL = Act.of("duel", Pathway.WARRIOR, 9, 5.0F);
    /** Pugilist: a hostile creature defeated with bare hands. */
    public static final Act BRAWL = Act.of("brawl", Pathway.WARRIOR, 8, 2.5F);
    /** Pugilist: a creature knocked out by Iron Fist. */
    public static final Act KNOCKOUT = Act.of("knockout", Pathway.WARRIOR, 8, 4.0F);

    public static final CleavingBlow CLEAVING_BLOW = Abilities.register(new CleavingBlow());
    public static final IronFist IRON_FIST = Abilities.register(new IronFist());

    private WarriorPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.WARRIOR, new WarriorPathway());
        NeoForge.EVENT_BUS.addListener(WarriorPathway::onDeath);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean pugilist = data.sequence() <= 8;
        return List.of(Traits.add(Attributes.ATTACK_DAMAGE, pugilist ? 2.0 : 1.0), Traits.add(Attributes.MAX_HEALTH, pugilist ? 6.0 : 4.0),
                Traits.add(Attributes.KNOCKBACK_RESISTANCE, pugilist ? 0.15 : 0.1));
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player
                && event.getEntity() instanceof Enemy && Beyonders.has(player, Pathway.WARRIOR, 9)) {
            Acting.perform(player, event.getEntity().getMaxHealth() >= 40.0F ? DUEL : FIGHT);
            if (Ability.barehanded(player)) {
                Acting.perform(player, BRAWL);
            }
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
                Vfx.of(player, Vfx.Kind.HIT, e.position().add(0.0, e.getBbHeight() * 0.6, 0.0), look);
            }
            Vfx.of(player, Vfx.Kind.SLASH, player.position().add(0.0, 1.1, 0.0), look);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
            return true;
        }
    }

    /** Pugilist, Sequence 8: a bare-handed blow that throws a creature back and leaves it reeling. */
    public static final class IronFist extends Ability {
        static final double REACH = 3.5;

        IronFist() {
            super("iron_fist", Pathway.WARRIOR, 8, 6.0F, 100, PlayerAnim.CAST_OTHER);
        }

        /** How hard an Iron Fist from this player lands. */
        public static float damage(ServerPlayer player) {
            return (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2.0 + 4.0);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!barehanded(player)) {
                notice(player, "message.beyonder.iron_fist.hands_full");
                return false;
            }
            LivingEntity e = target(player, REACH);
            if (e == null || e.isAlliedTo(player)) {
                notice(player, "message.beyonder.iron_fist.none");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            Vec3 look = player.getLookAngle();
            e.hurt(player.damageSources().playerAttack(player), damage(player));
            e.knockback(1.4, -look.x, -look.z);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
            Vfx.of(player, Vfx.Kind.HIT, e.position().add(0.0, e.getBbHeight() * 0.6, 0.0), look);
            Vfx.of(player, Vfx.Kind.SMASH, e.position(), new Vec3(1.5, 0.0, 0.0));
            player.serverLevel().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 0.6F);
            if (!e.isAlive()) {
                Acting.perform(player, KNOCKOUT);
            }
            return true;
        }
    }
}
