package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.client.MenuTheme;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** The Tab menu's shared look: ink panels, brass rules, Fell headings, bars and dots. */
public final class MenuStyle {
    public static final int INK = 0xF0120D16, INK_LIGHT = 0xFF1E1722, BRASS = 0xFF96743A, BRASS_HI = 0xFFE8C068,
            PARCHMENT = 0xFFEBDDBD, FADED = 0xFF8C8070, RED = 0xFFC04848, GREEN = 0xFF7CC07A, BLUE = 0xFF7AA8D8;

    private MenuStyle() {
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    public static Component title(Component c) {
        return c.copy().withStyle(Style.EMPTY.withFont(MenuTheme.TITLE_FONT));
    }

    public static Component menu(Component c) {
        return c.copy().withStyle(Style.EMPTY.withFont(MenuTheme.MENU_FONT));
    }

    /** A framed ink panel with a brass border. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, INK);
        g.fill(x, y, x + w, y + 1, BRASS);
        g.fill(x, y + h - 1, x + w, y + h, BRASS);
        g.fill(x, y, x + 1, y + h, BRASS);
        g.fill(x + w - 1, y, x + w, y + h, BRASS);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x40E8C068);
    }

    /** A thin inset box for lists and readouts. */
    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0x90060409);
        g.fill(x, y, x + w, y + 1, 0x60000000);
        g.fill(x, y + h - 1, x + w, y + h, 0x305A4428);
    }

    public static void rule(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 1, BRASS);
        g.fill(x + w / 2 - 2, y - 1, x + w / 2 + 2, y + 2, BRASS_HI);
    }

    public static void heading(GuiGraphics g, Component text, int x, int y) {
        g.drawString(font(), title(text), x, y, BRASS_HI, true);
    }

    public static void text(GuiGraphics g, Component text, int x, int y, int colour) {
        g.drawString(font(), text, x, y, colour, false);
    }

    public static void text(GuiGraphics g, String text, int x, int y, int colour) {
        g.drawString(font(), text, x, y, colour, false);
    }

    /** Wrapped text; returns the y below it. */
    public static int paragraph(GuiGraphics g, Component text, int x, int y, int width, int colour) {
        List<FormattedCharSequence> lines = font().split(text, width);
        for (FormattedCharSequence line : lines) {
            g.drawString(font(), line, x, y, colour, false);
            y += 10;
        }
        return y;
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int colour) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3A2C1C);
        g.fill(x, y, x + w, y + h, 0xFF0A080C);
        int fw = Math.round(w * Math.max(0.0F, Math.min(1.0F, fraction)));
        g.fill(x, y, x + fw, y + h, colour);
        if (h > 2) {
            g.fill(x, y, x + fw, y + 1, 0x40FFFFFF);
        }
    }

    /** A small diamond (online dots, markers, list bullets). */
    public static void diamond(GuiGraphics g, int cx, int cy, int r, int colour) {
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, colour);
        }
    }
}
