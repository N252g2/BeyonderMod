package io.github.n252g2.beyonder.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a combat strike land at full strength: its timing is the moveset's, not vanilla's cooldown. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("attackStrengthTicker")
    void beyonder$setAttackStrengthTicker(int ticks);
}
