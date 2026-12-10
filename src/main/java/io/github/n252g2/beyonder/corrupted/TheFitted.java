package io.github.n252g2.beyonder.corrupted;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A dressmaker's dummy on a three-legged stand, a pincushion for a head and scissors for a hand. It
 * never moves while anyone is looking at it, and it is quick when no one is. Its cuts pin you in place.
 */
public class TheFitted extends CorruptedMob {
    private static final EntityDataAccessor<Boolean> WATCHED = SynchedEntityData.defineId(TheFitted.class, EntityDataSerializers.BOOLEAN);
    /** How far away a player's gaze still holds it. */
    public static final double GAZE = 48.0;

    public TheFitted(EntityType<? extends TheFitted> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ARMOR, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WATCHED, false);
    }

    /** Whether someone is looking at it right now (it holds perfectly still). */
    public boolean isWatched() {
        return entityData.get(WATCHED);
    }

    @Override
    protected double chaseSpeed() {
        return 1.3;
    }

    @Override
    public int swingTicks() {
        return 8;
    }

    @Override
    protected boolean frozenStill() {
        return isWatched();
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        hold(watchedByAnyone());
    }

    /** Freezes it (watched) or lets it go (unwatched). */
    public void hold(boolean watched) {
        if (watched != isWatched()) {
            entityData.set(WATCHED, watched);
            if (!watched) {
                playSound(SoundEvents.WOOD_HIT, 0.6F, 0.5F);    // a creak as it moves again
            }
        }
        if (watched) {
            busy = Math.max(busy, 2);
            getNavigation().stop();
            setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
        }
    }

    /** Whether any player who could see it is looking its way. */
    public boolean watchedByAnyone() {
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(GAZE), p -> !p.isSpectator() && p.isAlive())) {
            if (HollowLamplighter.watchedBy(p, this)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return !isWatched() && super.doHurtTarget(target);
    }

    @Override
    protected void afterHit(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
    }

    @Override
    protected float voice() {
        return 0.7F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;     // it makes no sound
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMOR_STAND_BREAK;
    }

    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.SCAFFOLDING_STEP;
    }
}
