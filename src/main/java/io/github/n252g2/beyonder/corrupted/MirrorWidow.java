package io.github.n252g2.beyonder.corrupted;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A widow in mourning whose face is a cracked mirror, a shard of glass in each hand. Wound her and she
 * may slip away, leaving reflections of herself to fight you: pale copies that shatter at a touch and
 * fade on their own.
 */
public class MirrorWidow extends CorruptedMob {
    private static final EntityDataAccessor<Boolean> REFLECTION = SynchedEntityData.defineId(MirrorWidow.class, EntityDataSerializers.BOOLEAN);
    /** How long a reflection lasts, in ticks. */
    public static final int REFLECTION_LIFE = 200;

    private int splitCooldown = 40;

    public MirrorWidow(EntityType<? extends MirrorWidow> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 34.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(REFLECTION, false);
    }

    public boolean isReflection() {
        return entityData.get(REFLECTION);
    }

    /** Makes this one a reflection: one touch breaks it, it hits softly, drops nothing and fades. */
    public void makeReflection() {
        entityData.set(REFLECTION, true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(1.0);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(2.0);
        setHealth(1.0F);
        xpReward = 0;
    }

    @Override
    public float fade() {
        return isReflection() ? 0.5F : 1.0F;
    }

    @Override
    public int skillTicks() {
        return 16;
    }

    @Override
    protected void skills(@Nullable LivingEntity target) {
        if (splitCooldown > 0) {
            splitCooldown--;
        }
        if (isReflection() && tickCount > REFLECTION_LIFE) {
            shatter();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isReflection() && !isInvulnerableTo(source)) {
            shatter();
            return true;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && !isReflection() && isAlive() && splitCooldown == 0 && random.nextFloat() < 0.45F) {
            split(source.getEntity() instanceof LivingEntity l ? l : getTarget());
        }
        return hurt;
    }

    /** Leaves two reflections where she stood and steps away. Returns how many were made. */
    public int split(@Nullable LivingEntity target) {
        splitCooldown = 160;
        Vec3 at = position();
        int made = 0;
        for (int i = 0; i < 2; i++) {
            MirrorWidow r = Corrupted.MIRROR_WIDOW.get().create(level());
            if (r == null) {
                break;
            }
            double a = random.nextDouble() * Math.PI * 2;
            r.moveTo(at.x + Math.cos(a) * 1.2, at.y, at.z + Math.sin(a) * 1.2, getYRot(), 0.0F);
            r.makeReflection();
            if (target != null) {
                r.setTarget(target);
            }
            level().addFreshEntity(r);
            made++;
        }
        glass(at);
        for (int i = 0; i < 10; i++) {
            if (randomTeleport(at.x + (random.nextDouble() - 0.5) * 12.0, at.y + 1.0, at.z + (random.nextDouble() - 0.5) * 12.0, false)) {
                break;
            }
        }
        playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4F, 0.8F);
        showSkill();
        return made;
    }

    /** A reflection breaks. */
    public void shatter() {
        glass(position());
        playSound(SoundEvents.GLASS_BREAK, 1.0F, 1.2F);
        discard();
    }

    private void glass(Vec3 at) {
        serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                at.x, at.y + 1.3, at.z, 40, 0.4, 0.8, 0.4, 0.1);
    }

    @Override
    protected boolean shouldDropLoot() {
        return !isReflection() && super.shouldDropLoot();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && isReflection()) {
            shatter();      // a reflection breaks on the blow it lands
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Reflection", isReflection());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Reflection")) {
            makeReflection();
        }
    }

    @Override
    protected float voice() {
        return isReflection() ? 1.2F : 0.8F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }
}
