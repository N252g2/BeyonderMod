package io.github.n252g2.beyonder.mixin;

import io.github.n252g2.beyonder.client.GrayFogClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The colour of that rim: cyan for card holders, a faint red for The Fool (client only). */
@Mixin(Entity.class)
public abstract class EntityGlowColourMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void beyonder$veiledColour(CallbackInfoReturnable<Integer> cir) {
        Integer colour = GrayFogClient.outlineColour((Entity) (Object) this);
        if (colour != null) {
            cir.setReturnValue(colour);
        }
    }
}
