package io.github.n252g2.beyonder.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.n252g2.beyonder.client.EquipmentClient;
import io.github.n252g2.beyonder.client.combat.CombatAnimator;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sheathed sidearms stay on the body, and hands are empty while reaching for a sheath. In a fight the
 * weapon also turns in the hand (a thrust points the blade along the arm), around the fist.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void beyonder$hideSheathed(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
            PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (EquipmentClient.hideInHand(entity, stack, arm, 0.0F)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/ArmedModel;translateToHand(Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            shift = At.Shift.AFTER))
    private void beyonder$turnInHand(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
            PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        float turn = CombatAnimator.itemTurn(entity, arm);
        if (turn != 0.0F) {
            pose.translate(0.0F, 0.625F, -0.0625F);
            pose.mulPose(com.mojang.math.Axis.XP.rotation(turn));
            pose.translate(0.0F, -0.625F, 0.0625F);
        }
    }
}
