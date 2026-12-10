package io.github.n252g2.beyonder.corrupted;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A stilt-tall lamplighter with a lantern burning in its ribs. Its long arms reach further than they
 * should, and when its quarry looks away it is simply somewhere else: a step behind them.
 */
public class HollowLamplighter extends CorruptedMob {
    private int blinkCooldown = 60;

    public HollowLamplighter(EntityType<? extends HollowLamplighter> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public int swingTicks() {
        return 12;
    }

    @Override
    public int skillTicks() {
        return 14;
    }

    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(0.6, 0.0, 0.6);   // those arms
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (blinkCooldown > 0) {
            blinkCooldown--;
            return;
        }
        if (target == null) {
            return;
        }
        double d = distanceToSqr(target);
        if (d < 5.0 * 5.0 || d > 28.0 * 28.0 || watchedBy(target, this)) {
            return;
        }
        blinkCooldown = blinkBehind(target) ? 120 + random.nextInt(80) : 20;
    }

    /** Whether a creature is looking this way and could see it. */
    public static boolean watchedBy(LivingEntity watcher, Entity seen) {
        Vec3 look = watcher.getViewVector(1.0F).normalize();
        Vec3 to = seen.getEyePosition().subtract(watcher.getEyePosition()).normalize();
        return look.dot(to) > 0.45 && watcher.hasLineOfSight(seen);
    }

    /** Steps out of the dark a pace behind the target. */
    public boolean blinkBehind(LivingEntity target) {
        Vec3 from = position();
        Vec3 behind = target.getViewVector(1.0F).multiply(1.0, 0.0, 1.0);
        behind = behind.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : behind.normalize().scale(-2.5);
        for (int i = 0; i < 8; i++) {
            double x = target.getX() + behind.x + (random.nextDouble() - 0.5) * 2.0;
            double z = target.getZ() + behind.z + (random.nextDouble() - 0.5) * 2.0;
            if (randomTeleport(x, target.getY() + 1.0, z, false)) {
                serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y + 1.6, from.z, 24, 0.3, 0.9, 0.3, 0.02);
                serverLevel().sendParticles(ParticleTypes.SOUL, from.x, from.y + 1.2, from.z, 8, 0.3, 0.6, 0.3, 0.02);
                serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.6, getZ(), 16, 0.3, 0.9, 0.3, 0.01);
                level().playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 0.6F, 0.45F);
                playSound(SoundEvents.SOUL_ESCAPE.value(), 1.4F, 0.6F);
                lookAt(target, 360.0F, 360.0F);
                showSkill();
                return true;
            }
        }
        return false;
    }

    @Override
    protected float voice() {
        return 0.55F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.STRAY_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STRAY_DEATH;
    }

    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.CHAIN_STEP;
    }
}
