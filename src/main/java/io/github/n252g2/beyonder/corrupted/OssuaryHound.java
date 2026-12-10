package io.github.n252g2.beyonder.corrupted;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A skinless hound that wears its bones outside. They run in twos and threes and pounce from a distance. */
public class OssuaryHound extends CorruptedMob {
    private int pounceCooldown = 40;

    public OssuaryHound(EntityType<? extends OssuaryHound> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public int swingTicks() {
        return 8;
    }

    @Override
    public int skillTicks() {
        return 16;
    }

    @Override
    protected double chaseSpeed() {
        return 1.15;
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (pounceCooldown > 0) {
            pounceCooldown--;
            return;
        }
        if (target == null || !onGround()) {
            return;
        }
        double d = distanceToSqr(target);
        if (d < 3.0 * 3.0 || d > 8.0 * 8.0 || !hasLineOfSight(target)) {
            return;
        }
        pounce(target);
        pounceCooldown = 60 + random.nextInt(40);
    }

    /** Leaps at the target. */
    public void pounce(LivingEntity target) {
        Vec3 to = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        double reach = Math.min(1.25, 0.25 + to.length() * 0.14);
        to = to.normalize().scale(reach);
        setDeltaMovement(to.x, 0.48, to.z);
        hasImpulse = true;
        lookAt(target, 360.0F, 360.0F);
        playSound(SoundEvents.WOLF_GROWL, 1.0F, 0.6F);
        showSkill();
    }

    @Override
    protected float voice() {
        return 0.68F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.SKELETON_STEP;
    }
}
