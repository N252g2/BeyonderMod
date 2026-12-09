package io.github.n252g2.beyonder.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A menu line on the Beyonder title screen: parchment text in a period serif that slides in after
 * the ones above it. Hovered or focused, it turns gold, steps right behind a small brass diamond,
 * and a dark band and a brass rule draw out under it.
 */
final class TitleButton extends AbstractButton {
    static final int HEIGHT = 18;
    private static final int PARCHMENT = 0xD9CBA8;
    private static final int GOLD = 0xF3D27E;
    private static final int MUTED = 0x7C7264;

    private final Runnable action;
    private final long appearAt;
    private float hover;
    private long last = Util.getMillis();

    TitleButton(int x, int y, int width, Component label, long appearAt, Runnable action) {
        super(x, y, width, HEIGHT, label);
        this.action = action;
        this.appearAt = appearAt;
    }

    @Override
    public void onPress() {
        action.run();
    }

    /** 0..1: how far it has slid in. */
    private float appear() {
        float t = Mth.clamp((Util.getMillis() - appearAt) / 450.0F, 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float appear = appear();
        if (appear <= 0.0F) {
            return;
        }
        long now = Util.getMillis();
        float dt = Math.min(0.1F, (now - last) / 1000.0F);
        last = now;
        boolean hot = active && (isHovered() || isFocused());
        hover += ((hot ? 1.0F : 0.0F) - hover) * (1.0F - (float) Math.exp(-dt * 14.0));

        Font font = Minecraft.getInstance().font;
        int x = getX() + Math.round((1.0F - appear) * -28.0F + hover * 6.0F);
        int y = getY();
        int a = Math.round(appear * 255.0F);

        // a dark band that fades out to the right
        if (hover > 0.01F) {
            int band = Math.round(getWidth() * (0.4F + 0.6F * hover));
            for (int i = 0; i < band; i += 4) {
                float fade = 1.0F - i / (float) band;
                int alpha = Math.round(150 * hover * fade * appear);
                g.fill(getX() - 6 + i, y, getX() - 6 + Math.min(band, i + 4), y + HEIGHT, (alpha << 24) | 0x0A0610);
            }
        }
        // the brass diamond
        if (hover > 0.05F) {
            int dx = x - 2;
            int dy = y + HEIGHT / 2;
            int col = ((Math.round(hover * appear * 255)) << 24) | 0xC89A48;
            g.fill(dx - 1, dy - 3, dx + 1, dy + 3, col);
            g.fill(dx - 3, dy - 1, dx + 3, dy + 1, col);
        }
        int rgb = !active ? MUTED : lerp(PARCHMENT, GOLD, hover);
        int textX = x + 6;
        g.drawString(font, getMessage(), textX, y + 4, (a << 24) | rgb, true);
        // the brass rule drawing out beneath
        int w = font.width(getMessage());
        int rule = Math.round(w * hover);
        if (rule > 0) {
            g.fill(textX, y + HEIGHT - 3, textX + rule, y + HEIGHT - 2, ((Math.round(200 * appear)) << 24) | 0xA8823C);
        }
    }

    private static int lerp(int c1, int c2, float t) {
        int r = Math.round(Mth.lerp(t, (c1 >> 16) & 0xFF, (c2 >> 16) & 0xFF));
        int gg = Math.round(Mth.lerp(t, (c1 >> 8) & 0xFF, (c2 >> 8) & 0xFF));
        int b = Math.round(Mth.lerp(t, c1 & 0xFF, c2 & 0xFF));
        return (r << 16) | (gg << 8) | b;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
