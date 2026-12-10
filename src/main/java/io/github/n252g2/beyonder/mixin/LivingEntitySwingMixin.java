package io.github.n252g2.beyonder.mixin;

import io.github.n252g2.beyonder.stats.Stamina;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A winded player's arm swings slower, to match their slower attacks. */
@Mixin(LivingEntity.class)
abstract class LivingEntitySwingMixin {
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void beyonder$windedSwing(CallbackInfoReturnable<Integer> cir) {
        if (Stamina.slowSwing((LivingEntity) (Object) this)) {
            cir.setReturnValue(Math.round(cir.getReturnValue() * 1.6F));
        }
    }
}
