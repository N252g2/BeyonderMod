package io.github.n252g2.beyonder.mixin;

import io.github.n252g2.beyonder.client.MenuTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu screens: brass titles, and the night over Tingen instead of the panorama (see MenuTheme). */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow
    @Final
    @Mutable
    protected Component title;

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void beyonder$styleTitle(Component title, CallbackInfo ci) {
        this.title = MenuTheme.title((Screen) (Object) this, this.title);
    }

    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true, require = 0)
    private void beyonder$tingenBackdrop(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
        if (MenuTheme.backdrop(graphics, this.width, this.height)) {
            ci.cancel();
        }
    }
}
