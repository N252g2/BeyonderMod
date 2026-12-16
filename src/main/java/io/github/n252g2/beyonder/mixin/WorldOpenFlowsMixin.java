package io.github.n252g2.beyonder.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Beyonder's worlds hold a dimension of its own (the space above the gray fog), which the game would
 * otherwise flag as "experimental settings" and ask about backups before opening or making a world.
 * In this pack that dimension is part of the game, so the question is skipped.
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {
    @Redirect(method = "openWorldCheckWorldStemCompatibility", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
    private Lifecycle beyonder$stableWorld(WorldData data) {
        return Lifecycle.stable();
    }

    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true, require = 0)
    private static Lifecycle beyonder$stableCreation(Lifecycle lifecycle) {
        return Lifecycle.stable();
    }
}
