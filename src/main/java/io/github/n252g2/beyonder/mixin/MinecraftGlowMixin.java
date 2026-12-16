package io.github.n252g2.beyonder.mixin;

import io.github.n252g2.beyonder.client.GrayFogClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Above the gray fog, every veiled figure is drawn with a rim of cyan light (the outline glow). */
@Mixin(Minecraft.class)
public abstract class MinecraftGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void beyonder$veiledGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (GrayFogClient.outlined(entity)) {
            cir.setReturnValue(true);
        }
    }
}
