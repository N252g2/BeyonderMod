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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Arbiter pathway (Justiciar), Sequences 9 and 8 so far. An Arbiter carries authority: iron golems
 * never turn on them, they are hard to knock down, and Halt freezes the troublemakers around them
 * for a moment. Halting hostile creatures and defeating those that attack others are their acts.
 *
 * <p>Sheriff (8): sturdier, and Jurisdiction claims the ground around them for a minute: within it hostile creatures are weakened and slowed, and people are harder to hurt. Keeping the peace is the act: every hostile felled within their jurisdiction, by anyone; Halt still counts.
 */
public final class ArbiterPathway implements PathwayPowers {
    /** Arbiter: halting at least one hostile creature. */
    public static final Act HALT = Act.of("halt", Pathway.ARBITER, 9, 2.0F);
    /** Arbiter: defeating a creature that was attacking someone else (a person, a villager, a golem). */
    public static final Act JUDGE = Act.of("judge", Pathway.ARBITER, 9, 5.0F);
    /** Sheriff: a hostile creature felled within your jurisdiction. */
    public static final Act KEEP_PEACE = Act.of("keep_peace", Pathway.ARBITER, 8, 3.0F);
    /** Sheriff: halting hostiles, still. */
    public static final Act HALT_SHERIFF = Act.of("halt_sheriff", Pathway.ARBITER, 8, 1.5F);

    /** A claimed jurisdiction: where, how far, and until when. */
    record Jurisdiction(ResourceKey<Level> dimension, Vec3 center, long until) {
        boolean holds(Level level, Vec3 at) {
            return level.dimension() == dimension && level.getGameTime() < until && at.distanceToSqr(center) <= RADIUS * RADIUS;
        }
    }

    static final double RADIUS = 12.0;
    static final Map<UUID, Jurisdiction> JURISDICTIONS = new ConcurrentHashMap<>();

    public static final Halt HALT_ABILITY = Abilities.register(new Halt());
    public static final JurisdictionAbility JURISDICTION = Abilities.register(new JurisdictionAbility());

    private ArbiterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.ARBITER, new ArbiterPathway());
        NeoForge.EVENT_BUS.addListener(ArbiterPathway::onPeaceDeath);
        NeoForge.EVENT_BUS.addListener(ArbiterPathway::onTarget);
        NeoForge.EVENT_BUS.addListener(ArbiterPathway::onDeath);
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        Jurisdiction j = JURISDICTIONS.get(player.getUUID());
        if (j != null) {
            if (player.level().getGameTime() >= j.until()) {
                JURISDICTIONS.remove(player.getUUID());
            } else if (player.level().dimension() == j.dimension()) {
                ServerLevel level = player.serverLevel();
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(j.center(), j.center()).inflate(RADIUS),
                        e -> e.isAlive() && j.holds(level, e.position()))) {
                    if (e instanceof Enemy) {
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, true));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, true));
                    } else if (e instanceof Player) {
                        e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, true));
                    }
                }
                if (level.getGameTime() % 100 < 20) {
                    Vfx.of(player, Vfx.Kind.HALT, j.center(), new Vec3(RADIUS, 0.0, 0.0));
                }
            }
        }
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        boolean sheriff = data.sequence() <= 8;
        return List.of(Traits.add(Attributes.MAX_HEALTH, sheriff ? 4.0 : 2.0), Traits.add(Attributes.KNOCKBACK_RESISTANCE, sheriff ? 0.15 : 0.1));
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
                Acting.perform(player, HALT_SHERIFF);
            }
            return true;
        }
    }

    private static void onPeaceDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Enemy) || !(dead.level() instanceof ServerLevel level)) {
            return;
        }
        for (Map.Entry<UUID, Jurisdiction> e : JURISDICTIONS.entrySet()) {
            if (e.getValue().holds(level, dead.position())
                    && level.getServer().getPlayerList().getPlayer(e.getKey()) instanceof ServerPlayer sheriff) {
                Acting.perform(sheriff, KEEP_PEACE);
            }
        }
    }

    /** Sheriff, Sequence 8: claims the ground around you for a minute: hostiles in it are weakened and slowed, people shielded. */
    public static final class JurisdictionAbility extends Ability {
        static final int TICKS = 1200;

        JurisdictionAbility() {
            super("jurisdiction", Pathway.ARBITER, 8, 12.0F, 1200, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            JURISDICTIONS.put(player.getUUID(), new Jurisdiction(level.dimension(), player.position(), level.getGameTime() + TICKS));
            Vfx.of(player, Vfx.Kind.HALT, player.position(), new Vec3(RADIUS, 0.0, 0.0));
            Vfx.of(player, Vfx.Kind.PILLAR, player.position());
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 0.8F);
            notice(player, "message.beyonder.jurisdiction");
            return true;
        }
    }
}
