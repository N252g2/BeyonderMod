package io.github.n252g2.beyonder.corrupted;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Crow wings, a long bare neck and a beaked skull. Kites hunt in flocks under the open sky, circling
 * high and dropping on their quarry in a dive.
 */
public class CarrionKite extends CorruptedMob {
    private int diveCooldown = 40;
    private int diving;

    public CarrionKite(EntityType<? extends CarrionKite> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.7)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected Goal wander() {
        return new WaterAvoidingRandomFlyingGoal(this, 1.0);
    }

    @Override
    public int swingTicks() {
        return 8;
    }

    @Override
    public int skillTicks() {
        return 20;
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (diving > 0) {
            diving--;
            if (target == null) {
                diving = 0;
                return;
            }
            Vec3 to = chest(target).subtract(position());
            setDeltaMovement(to.normalize().scale(0.95));
            lookAt(target, 360.0F, 360.0F);
            if (to.lengthSqr() < 1.7 * 1.7) {
                doHurtTarget(target);
                setDeltaMovement(getDeltaMovement().multiply(-0.4, 0.0, -0.4).add(0.0, 0.7, 0.0));
                diving = 0;
            }
            return;
        }
        if (diveCooldown > 0) {
            diveCooldown--;
            return;
        }
        if (target != null && getY() > target.getY() + 2.5 && distanceToSqr(target) < 14.0 * 14.0 && hasLineOfSight(target)) {
            dive();
        }
    }

    /** Folds its wings and drops on the target. */
    public void dive() {
        diving = 30;
        diveCooldown = 70 + random.nextInt(50);
        playSound(SoundEvents.PHANTOM_SWOOP, 1.2F, 0.7F);
        showSkill();
    }

    public boolean isDiving() {
        return diving > 0;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected float voice() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.PARROT_FLY;
    }
}
