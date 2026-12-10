package io.github.n252g2.beyonder.corrupted;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A hunched penitent in a robe of its own skin, every fold of it an eye. It throws a meat hook on a
 * chain to drag its quarry in, and its bone scythe leaves wounds that keep bleeding.
 */
public class FlayedPenitent extends CorruptedMob {
    /** How long the hook takes to fly after the throw starts (the skill animation is longer). */
    static final int HOOK_WINDUP = 12;
    private static final DustParticleOptions CHAIN = new DustParticleOptions(new Vector3f(0.36F, 0.33F, 0.34F), 1.0F);

    private int hookCooldown = 60;
    private int hookIn;

    public FlayedPenitent(EntityType<? extends FlayedPenitent> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    public int swingTicks() {
        return 14;
    }

    @Override
    public int skillTicks() {
        return 22;
    }

    @Override
    protected void afterHit(LivingEntity target) {
        bleed(target, this);
    }

    /** Opens (or deepens, up to three times) a bleeding wound. */
    public static void bleed(LivingEntity target, LivingEntity source) {
        MobEffectInstance now = target.getEffect(Corrupted.BLEEDING);
        int level = now == null ? 0 : Math.min(2, now.getAmplifier() + 1);
        target.addEffect(new MobEffectInstance(Corrupted.BLEEDING, 120, level), source);
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (hookIn > 0) {
            if (--hookIn == 0 && target != null) {
                hook(target);
            }
            return;
        }
        if (hookCooldown > 0) {
            hookCooldown--;
            return;
        }
        if (target == null) {
            return;
        }
        double d = distanceToSqr(target);
        if (d < 4.0 * 4.0 || d > 12.0 * 12.0 || !hasLineOfSight(target)) {
            return;
        }
        throwHook();
    }

    /** Starts the throw: a wind-up, then the hook flies. */
    public void throwHook() {
        hookIn = HOOK_WINDUP;
        busy = HOOK_WINDUP + 6;
        hookCooldown = 140 + random.nextInt(60);
        playSound(SoundEvents.CHAIN_HIT, 1.0F, 0.6F);
        showSkill();
    }

    /** The hook lands: the target is dragged in (if it can still be seen and reached). */
    public boolean hook(LivingEntity target) {
        if (!target.isAlive() || distanceToSqr(target) > 14.0 * 14.0 || !hasLineOfSight(target)) {
            return false;
        }
        Vec3 from = position().add(0.0, getBbHeight() * 0.55, 0.0);
        Vec3 to = chest(target);
        for (int i = 1; i < 14; i++) {
            Vec3 p = from.lerp(to, i / 14.0);
            serverLevel().sendParticles(CHAIN, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        Vec3 pull = from.subtract(to).normalize();
        target.setDeltaMovement(pull.x * 1.3, 0.32 + Math.max(0.0, pull.y) * 0.3, pull.z * 1.3);
        target.hurtMarked = true;
        target.hurt(damageSources().mobAttack(this), 2.0F);
        playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 1.2F, 0.55F);
        return true;
    }

    @Override
    protected float voice() {
        return 0.7F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HUSK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HUSK_DEATH;
    }
}
