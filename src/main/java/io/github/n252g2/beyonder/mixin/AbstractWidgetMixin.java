package io.github.n252g2.beyonder.mixin;

import io.github.n252g2.beyonder.client.MenuTheme;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Widgets' labels (buttons, sliders, cycle buttons) in the menu lettering (see MenuTheme). */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {
    @ModifyArg(method = "renderScrollingString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractWidget;renderScrollingString"
                    + "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIII)V"),
            index = 2, require = 0)
    private Component beyonder$menuLettering(Component message) {
        return MenuTheme.label(message);
    }
}
