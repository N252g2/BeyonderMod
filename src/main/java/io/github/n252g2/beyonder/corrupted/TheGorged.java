package io.github.n252g2.beyonder.corrupted;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A hunched glutton whose belly has become a mouth. It only walks under the crimson moon. It hits like a
 * falling wall, and when its quarry closes in it raises both fists and brings them down: everything
 * nearby is hurt and thrown back. Fought under a boss bar.
 */
public class TheGorged extends CorruptedMob {
    /** Wind-up before the fists land (the skill animation is longer). */
    static final int SLAM_WINDUP = 16;
    public static final double SLAM_RADIUS = 6.0;

    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int slamCooldown = 60;
    private int slamIn;

    public TheGorged(EntityType<? extends TheGorged> type, Level level) {
        super(type, level);
        xpReward = 60;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public int swingTicks() {
        return 16;
    }

    @Override
    public int skillTicks() {
        return 30;
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        bar.setProgress(getHealth() / getMaxHealth());
        if (slamIn > 0) {
            if (--slamIn == 0) {
                slam();
            }
            return;
        }
        if (slamCooldown > 0) {
            slamCooldown--;
            return;
        }
        if (target != null && onGround() && distanceToSqr(target) < 5.0 * 5.0) {
            raiseFists();
        }
    }

    /** Starts the slam: fists up, a roar, then they come down. */
    public void raiseFists() {
        slamIn = SLAM_WINDUP;
        busy = SLAM_WINDUP + 8;
        slamCooldown = 120 + random.nextInt(60);
        playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
        showSkill();
    }

    /** The fists land: everything around is hurt (less further out) and thrown back. */
    public int slam() {
        int hit = 0;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_RADIUS, 2.0, SLAM_RADIUS), this::isFoe)) {
            double d = e.distanceTo(this);
            if (d > SLAM_RADIUS) {
                continue;
            }
            float falloff = (float) (1.0 - d / (SLAM_RADIUS + 2.0));
            e.hurt(damageSources().mobAttack(this), 12.0F * falloff);
            Vec3 away = e.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(away.x * 1.4 * falloff, 0.55 * falloff + 0.15, away.z * 1.4 * falloff));
            e.hurtMarked = true;
            hit++;
        }
        BlockState ground = level().getBlockState(blockPosition().below());
        if (ground.isAir()) {
            ground = Blocks.DIRT.defaultBlockState();
        }
        Vec3 front = position().add(getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(1.6));
        serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), front.x, getY() + 0.1, front.z, 140, 2.6, 0.1, 2.6, 0.25);
        serverLevel().sendParticles(ParticleTypes.EXPLOSION, front.x, getY() + 0.4, front.z, 3, 1.2, 0.1, 1.2, 0.0);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.55F);
        return hit;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (hasCustomName()) {
            bar.setName(getDisplayName());
        }
    }

    @Override
    protected float voice() {
        return 0.62F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.RAVAGER_STEP;
    }
}
