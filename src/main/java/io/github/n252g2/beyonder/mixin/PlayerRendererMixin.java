package io.github.n252g2.beyonder.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.client.PlayerAnimator;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Once the game has turned a player to face their way, the whole body's sway, bob and lean (anim.Pose's root). */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("TAIL"))
    private void beyonder$root(AbstractClientPlayer player, PoseStack pose, float bob, float bodyYaw, float partial, float scale,
            CallbackInfo ci) {
        PlayerAnimator.root(player, pose, scale);
    }
}
