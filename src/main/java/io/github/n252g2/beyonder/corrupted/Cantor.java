package io.github.n252g2.beyonder.corrupted;

import java.util.EnumSet;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A choir singer with its eyes sewn shut and its jaw hanging to its chest. It keeps its distance, and
 * when it has you in sight it draws breath and screams: a blast down a straight line that hurts,
 * throws back and leaves you reeling. Up close it is weak.
 */
public class Cantor extends CorruptedMob {
    /** Wind-up before the scream leaves (the skill animation is longer). */
    static final int SCREAM_WINDUP = 18;
    public static final double REACH = 18.0;
    private static final DustParticleOptions BREATH = new DustParticleOptions(new Vector3f(0.75F, 0.12F, 0.1F), 1.6F);

    private int screamCooldown = 40;
    private int screamIn;
    private Vec3 aim = Vec3.ZERO;

    public Cantor(EntityType<? extends Cantor> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected boolean melee() {
        return false;
    }

    @Override
    protected void addGoals() {
        goalSelector.addGoal(3, new KeepDistance());
    }

    @Override
    public int skillTicks() {
        return 30;
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (screamIn > 0) {
            if (target != null) {
                aim = chest(target);
            }
            if (--screamIn == 0) {
                scream(aim);
            }
            return;
        }
        if (screamCooldown > 0) {
            screamCooldown--;
            return;
        }
        if (target != null && distanceToSqr(target) < REACH * REACH && hasLineOfSight(target)) {
            drawBreath(target);
        }
    }

    /** Starts the scream: it stands, throws its head back and breathes in. */
    public void drawBreath(LivingEntity target) {
        screamIn = SCREAM_WINDUP;
        busy = SCREAM_WINDUP + 8;
        screamCooldown = 90 + random.nextInt(40);
        aim = chest(target);
        playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.5F);
        showSkill();
    }

    /** The scream leaves: everything along the line to 'at' (and on past it, to its full reach) is struck. */
    public int scream(Vec3 at) {
        Vec3 from = getEyePosition();
        Vec3 dir = at.subtract(from);
        if (dir.lengthSqr() < 1.0E-4) {
            return 0;
        }
        dir = dir.normalize();
        Vec3 to = from.add(dir.scale(REACH));
        int hit = 0;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), this::isFoe)) {
            if (e.getBoundingBox().inflate(0.6).clip(from, to).isEmpty()) {
                continue;
            }
            e.hurt(damageSources().mobAttack(this), 7.0F);
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), this);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), this);
            e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 0.9, 0.25, dir.z * 0.9));
            e.hurtMarked = true;
            hit++;
        }
        for (double d = 1.0; d < REACH; d += 0.6) {
            Vec3 p = from.add(dir.scale(d));
            serverLevel().sendParticles(BREATH, p.x, p.y, p.z, 2, 0.15 + d * 0.02, 0.15 + d * 0.02, 0.15 + d * 0.02, 0.0);
            if ((int) (d / 0.6) % 4 == 0) {
                serverLevel().sendParticles(ParticleTypes.NOTE, p.x, p.y + 0.3, p.z, 1, 0.2, 0.2, 0.2, random.nextDouble());
            }
        }
        playSound(SoundEvents.GHAST_SCREAM, 2.5F, 0.55F);
        return hit;
    }

    @Override
    protected float voice() {
        return 0.7F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    /** Stays between 7 and 14 blocks from its quarry: comes closer when far, backs off when near. */
    private final class KeepDistance extends Goal {
        private int repath;

        KeepDistance() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) {
                return;
            }
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (--repath > 0) {
                return;
            }
            repath = 10;
            double d = distanceTo(t);
            if (d > 14.0 || !hasLineOfSight(t)) {
                getNavigation().moveTo(t, 1.0);
            } else if (d < 7.0) {
                Vec3 away = DefaultRandomPos.getPosAway(Cantor.this, 10, 4, t.position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.15);
                }
            } else {
                getNavigation().stop();
            }
        }
    }
}
