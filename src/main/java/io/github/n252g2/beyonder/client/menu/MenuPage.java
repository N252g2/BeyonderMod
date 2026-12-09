package io.github.n252g2.beyonder.client.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** One page of the Tab menu. Its widgets are made again in {@link #init()} whenever the page is rebuilt. */
public abstract class MenuPage {
    protected BeyonderMenuScreen screen;
    protected int x, y, w, h;
    protected final Minecraft mc = Minecraft.getInstance();

    public abstract Component title();

    void place(BeyonderMenuScreen screen, int x, int y, int w, int h) {
        this.screen = screen;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** Adds the page's buttons and fields. */
    public void init() {
    }

    /** Draws the page under its widgets. */
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    public void tick() {
    }

    /** True when the page shows the social snapshot, so it rebuilds when a new one comes in. */
    public boolean social() {
        return false;
    }

    public boolean mouseClicked(double mx, double my, int button) {
        return false;
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        return false;
    }

    protected boolean inside(double mx, double my) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
