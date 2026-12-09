package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Beyonder's look for Minecraft's own menus and settings screens (and other mods' screens made of the
 * same widgets). The frames of buttons, sliders, fields, checkboxes, tabs, scroll bars and the menu and
 * list backgrounds are vanilla sprites the mod's resources replace (tools/gen_menu_theme.py). This class
 * adds what resources can't: IM Fell lettering on every widget's label (AbstractWidgetMixin) in parchment
 * ink (AbstractButtonMixin), brass titles on the game's own screens (ScreenMixin), and, outside a world,
 * the title screen's night over Tingen in place of the panorama, which the game then blurs and veils.
 */
public final class MenuTheme {
    public static final ResourceLocation MENU_FONT = Beyonder.id("menu");
    public static final ResourceLocation TITLE_FONT = Beyonder.id("title");
    private static final int PARCHMENT = 0xEBDDBD, PARCHMENT_FADED = 0x7E7466, BRASS_TITLE = 0xE6CC8E;
    private static final int PAD = BeyonderTitleScreen.PAD, LW = BeyonderTitleScreen.LW, LH = BeyonderTitleScreen.LH;

    private MenuTheme() {
    }

    public static boolean enabled() {
        return ClientConfig.bool(ClientConfig.MENU_THEME, true);
    }

    /** A widget's label in the menu lettering (left as it is if it already chose a font). */
    public static Component label(Component message) {
        if (!enabled() || message == null || message.getStyle().getFont() != Style.DEFAULT_FONT) {
            return message;
        }
        return message.copy().withStyle(Style.EMPTY.withFont(MENU_FONT));
    }

    /** Parchment for a button's label instead of white, faded when it can't be pressed. */
    public static int buttonColour(int colour) {
        if (!enabled()) {
            return colour;
        }
        int rgb = colour & 0xFFFFFF;
        int alpha = colour & 0xFF000000;
        if (rgb == 0xFFFFFF) {
            return alpha | PARCHMENT;
        }
        if (rgb == 0xA0A0A0) {
            return alpha | PARCHMENT_FADED;
        }
        return colour;
    }

    /** Brass lettering for the titles of the game's own menu screens (not inventories or chat). */
    public static Component title(Screen screen, Component title) {
        if (!enabled() || title == null || title.getString().isEmpty() || screen instanceof AbstractContainerScreen<?>
                || screen instanceof ChatScreen || title.getStyle().getFont() != Style.DEFAULT_FONT) {
            return title;
        }
        String name = screen.getClass().getName();
        if (!name.startsWith("net.minecraft.") && !name.startsWith("net.neoforged.") && !name.startsWith("com.mojang.")) {
            return title;
        }
        return title.copy().withStyle(Style.EMPTY.withFont(TITLE_FONT).withColor(BRASS_TITLE));
    }

    /**
     * Some screens letter their title from a constant rather than their own (Options does), so after a
     * screen is laid out its title line is found among its widgets and given the brass lettering too,
     * widened and kept centred.
     */
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        Component title = screen.getTitle();
        if (!enabled() || title == null || !TITLE_FONT.equals(title.getStyle().getFont())) {
            return;
        }
        String text = title.getString();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof StringWidget w && w.getMessage().getString().equals(text)
                    && w.getMessage().getStyle().getFont().equals(Style.DEFAULT_FONT)) {
                int centre = w.getX() + w.getWidth() / 2;
                int width = Minecraft.getInstance().font.width(title);
                w.setMessage(title);
                w.setWidth(width);
                w.setX(centre - width / 2);
            }
        }
    }

    /**
     * The painted night over Tingen, drifting slowly, behind a menu outside a world. Returns false (and
     * draws nothing) when the theme is off, so the panorama shows instead.
     */
    public static boolean backdrop(GuiGraphics g, int width, int height) {
        if (!enabled()) {
            return false;
        }
        float t = (Util.getMillis() % 3_600_000L) / 1000.0F;
        float camX = 0.6F * Mth.sin(t * 0.04F), camY = 0.4F * Mth.sin(t * 0.031F + 1.0F);
        float scale = Math.max(width / 640.0F, height / 360.0F);
        g.fill(0, 0, width, height, 0xFF06060C);
        g.pose().pushPose();
        g.pose().translate((width - 640.0F * scale) / 2.0F, (height - 360.0F * scale) / 2.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        layer(g, "sky", LW, LH, 0.12F, camX, camY, 0, 0, 1.0F, false);
        layer(g, "moon_glow", 420, 420, 0.2F, camX, camY, PAD + 476 - 210, PAD + 122 - 210, 0.85F, true);
        layer(g, "moon", 112, 112, 0.2F, camX, camY, PAD + 476 - 56, PAD + 122 - 56, 1.0F, false);
        float clouds = -Mth.positiveModulo(t * 4.0F, (float) LW);
        layer(g, "clouds", LW, 200, 0.28F, camX, camY, clouds, PAD + 40, 1.0F, false);
        layer(g, "clouds", LW, 200, 0.28F, camX, camY, clouds + LW, PAD + 40, 1.0F, false);
        layer(g, "far", LW, LH, 0.4F, camX, camY, 0, 0, 1.0F, false);
        layer(g, "windows_far_a", LW, LH, 0.4F, camX, camY, 0, 0, 0.85F, false);
        layer(g, "mid", LW, LH, 0.62F, camX, camY, 0, 0, 1.0F, false);
        layer(g, "windows_mid_a", LW, LH, 0.62F, camX, camY, 0, 0, 0.85F, false);
        layer(g, "windows_mid_b", LW, LH, 0.62F, camX, camY, 0, 0, 0.6F, false);
        layer(g, "clock", LW, LH, 0.62F, camX, camY, 0, 0, 1.0F, false);
        float fog = -Mth.positiveModulo(t * 7.0F, (float) LW);
        layer(g, "fog_near", LW, LH, 0.78F, camX, camY, fog, 0, 0.9F, false);
        layer(g, "fog_near", LW, LH, 0.78F, camX, camY, fog + LW, 0, 0.9F, false);
        layer(g, "near", LW, LH, 1.0F, camX, camY, 0, 0, 1.0F, false);
        layer(g, "lamp_glow", LW, LH, 1.0F, camX, camY, 0, 0, 0.8F + 0.1F * Mth.sin(t * 11.0F), true);
        g.pose().popPose();
        RenderSystem.defaultBlendFunc();
        return true;
    }

    private static void layer(GuiGraphics g, String name, int w, int h, float depth, float camX, float camY, float x, float y,
            float alpha, boolean additive) {
        g.pose().pushPose();
        g.pose().translate(-PAD - camX * PAD * 0.9F * depth + x, -PAD - camY * PAD * 0.5F * depth + y, 0.0F);
        RenderSystem.enableBlend();
        if (additive) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(Beyonder.id("textures/gui/title/" + name + ".png"), 0, 0, 0, 0, w, h, w, h);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }
}
