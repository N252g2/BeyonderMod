package io.github.n252g2.beyonder.mixin;

import io.github.n252g2.beyonder.client.MenuTheme;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Buttons' labels in parchment ink rather than white (see MenuTheme). */
@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
    @ModifyArg(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractButton;"
            + "renderString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;I)V"), index = 2, require = 0)
    private int beyonder$parchment(int colour) {
        return MenuTheme.buttonColour(colour);
    }
}
