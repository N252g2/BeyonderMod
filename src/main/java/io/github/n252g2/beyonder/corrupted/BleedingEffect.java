package io.github.n252g2.beyonder.corrupted;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Bleeding, from the Flayed Penitent's scythe: half a heart at a time, quicker the deeper the wound
 * (every 1.5 s, 1.1 s, then 0.7 s). Armour doesn't stop it; it can kill.
 */
public class BleedingEffect extends MobEffect {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Beyonder.id("bleeding"));

    BleedingEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A0B12);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(entity.damageSources().source(DAMAGE), 1.0F);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % interval(amplifier) == 0;
    }

    /** Ticks between drops of blood. */
    public static int interval(int amplifier) {
        return Math.max(10, 30 - amplifier * 8);
    }
}
