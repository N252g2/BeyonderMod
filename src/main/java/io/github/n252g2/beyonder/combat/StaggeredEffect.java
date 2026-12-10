package io.github.n252g2.beyonder.combat;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Staggered: thrown off balance by a parry (or a broken guard). Slow, and unable to land a blow
 * until it wears off; monsters stop in their tracks.
 */
public class StaggeredEffect extends MobEffect {
    StaggeredEffect() {
        super(MobEffectCategory.HARMFUL, 0xC9C2A6);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Beyonder.id("staggered_speed"), -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, Beyonder.id("staggered_attack"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        if (entity.level() instanceof ServerLevel level && entity.tickCount % 5 == 0) {
            double a = entity.tickCount * 0.6;
            level.sendParticles(ParticleTypes.CRIT, entity.getX() + Math.cos(a) * 0.4, entity.getY() + entity.getBbHeight() + 0.25,
                    entity.getZ() + Math.sin(a) * 0.4, 1, 0, 0, 0, 0);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
