package io.github.n252g2.beyonder.corrupted;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A pale woman rooted in a mound of pitted pods. She barely moves; her pods split and send Broodlings
 * scuttling out (never more than six about her), and anyone who comes close is met with a burst of
 * spores that poisons and blinds.
 */
public class BroodMatron extends CorruptedMob {
    public static final int MAX_BROOD = 6;
    private static final DustParticleOptions SPORE = new DustParticleOptions(new Vector3f(0.78F, 0.55F, 0.6F), 1.4F);

    private int broodCooldown = 80;
    private int sporeCooldown = 60;

    public BroodMatron(EntityType<? extends BroodMatron> type, Level level) {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public int swingTicks() {
        return 16;
    }

    @Override
    public int skillTicks() {
        return 24;
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (broodCooldown > 0) {
            broodCooldown--;
        }
        if (sporeCooldown > 0) {
            sporeCooldown--;
        }
        if (target == null) {
            return;
        }
        double d = distanceToSqr(target);
        if (sporeCooldown == 0 && d < 4.5 * 4.5) {
            sporeBurst();
            sporeCooldown = 160 + random.nextInt(60);
        } else if (broodCooldown == 0 && d < 16.0 * 16.0 && brood() < MAX_BROOD) {
            hatch(target, 2);
            broodCooldown = 160 + random.nextInt(80);
        }
    }

    /** How many Broodlings are about her. */
    public int brood() {
        return level().getEntitiesOfClass(Broodling.class, getBoundingBox().inflate(24.0)).size();
    }

    /** Splits pods: up to n Broodlings, set on the target. */
    public int hatch(@Nullable LivingEntity target, int n) {
        int made = 0;
        for (int i = 0; i < n && brood() < MAX_BROOD; i++) {
            Broodling b = Corrupted.BROODLING.get().create(level());
            if (b == null) {
                break;
            }
            double a = random.nextDouble() * Math.PI * 2;
            b.moveTo(getX() + Math.cos(a) * 1.4, getY() + 0.4, getZ() + Math.sin(a) * 1.4, random.nextFloat() * 360.0F, 0.0F);
            b.finalizeSpawn(serverLevel(), level().getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            b.setDeltaMovement(Math.cos(a) * 0.25, 0.35, Math.sin(a) * 0.25);
            if (target != null) {
                b.setTarget(target);
            }
            level().addFreshEntity(b);
            serverLevel().sendParticles(SPORE, b.getX(), b.getY() + 0.3, b.getZ(), 12, 0.3, 0.2, 0.3, 0.0);
            made++;
        }
        if (made > 0) {
            playSound(SoundEvents.TURTLE_EGG_CRACK, 1.2F, 0.6F);
            showSkill();
        }
        return made;
    }

    /** A cloud of spores: everyone close (and in sight) is poisoned and blinded. */
    public int sporeBurst() {
        int hit = 0;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0, 2.0, 5.0), this::isFoe)) {
            if (e.distanceToSqr(this) > 6.0 * 6.0 || !hasLineOfSight(e)) {
                continue;
            }
            e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0), this);
            hit++;
        }
        serverLevel().sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.2, getZ(), 80, 2.4, 1.0, 2.4, 0.02);
        serverLevel().sendParticles(SPORE, getX(), getY() + 1.4, getZ(), 40, 2.0, 0.8, 2.0, 0.0);
        playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.5F, 0.5F);
        showSkill();
        return hit;
    }

    @Override
    protected float voice() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITCH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITCH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITCH_DEATH;
    }

    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.SLIME_SQUISH;
    }
}
