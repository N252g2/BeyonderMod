package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.StatsSyncPayload;
import io.github.n252g2.beyonder.stats.Stat;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Strength, Stamina, Fortitude and Agility: each one's level, how far to the next, what it gives now and
 * how it's trained; and the stamina pool as it stands. Two columns of cards when the page is wide
 * enough, one when it isn't (the wheel scrolls it then).
 */
public final class StatsPage extends MenuPage {
    private int scroll, contentHeight;

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.stats");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        StatsSyncPayload s = ClientInbox.stats();
        var font = MenuStyle.font();
        scroll = Math.max(0, Math.min(scroll, contentHeight - h));
        g.enableScissor(x, y, x + w, y + h);
        int top = y + 2 - scroll;

        // stamina now, then a line on how stats grow
        Component staminaNow = Component.translatable("screen.beyonder.menu.stats.stamina_now", Math.round(s.stamina()), Math.round(s.maxStamina()));
        MenuStyle.text(g, staminaNow, x, top, MenuStyle.PARCHMENT);
        int bx = x + font.width(staminaNow) + 8;
        int bw = Math.max(30, Math.min(140, x + w - bx - 4));
        MenuStyle.bar(g, bx, top + 1, bw, 5, s.maxStamina() <= 0 ? 0 : s.stamina() / s.maxStamina(), s.winded() ? 0xFF9A7A3A : Stat.STAMINA.colour());
        int ly = top + 12;
        if (s.winded()) {
            ly = MenuStyle.paragraph(g, Component.translatable("screen.beyonder.menu.stats.winded"), x, ly, w - 6, 0xFFD8A050);
        }
        ly = MenuStyle.paragraph(g, Component.translatable("screen.beyonder.menu.stats.intro"), x, ly + 2, w - 6, MenuStyle.FADED) + 6;

        // the four cards
        boolean twoColumns = w >= 380;
        int cardW = twoColumns ? (w - 8) / 2 : w - 6;
        int[] colY = {ly, ly};
        for (Stat stat : Stat.values()) {
            int col = twoColumns ? stat.ordinal() % 2 : 0;
            int cx = x + col * (cardW + 8);
            int cy = twoColumns ? colY[col] : colY[0];
            int end = card(g, s, stat, cx, cy, cardW);
            if (twoColumns) {
                colY[col] = end + 6;
            } else {
                colY[0] = end + 6;
            }
        }
        g.disableScissor();
        contentHeight = Math.max(colY[0], colY[1]) + scroll - y;
        if (contentHeight > h) {
            int thumb = Math.max(10, h * h / contentHeight);
            int ty = y + (h - thumb) * scroll / Math.max(1, contentHeight - h);
            g.fill(x + w - 2, ty, x + w, ty + thumb, MenuStyle.BRASS);
        }
    }

    /** One stat: its name and level, the bar to the next level, what it gives and how it grows. */
    private int card(GuiGraphics g, StatsSyncPayload s, Stat stat, int cx, int cy, int cw) {
        var font = MenuStyle.font();
        int i = stat.ordinal();
        int level = s.level(i);
        float per = i < s.perLevel().length ? s.perLevel()[i] : 0.0F;
        float progress = i < s.progress().length ? s.progress()[i] : 0.0F;
        boolean top = level >= s.maxLevel();

        // measure first, so the card's backing can be drawn under it
        Component bonus = bonus(stat, level, per, s);
        Component how = Component.translatable("screen.beyonder.menu.stats.train." + stat.id());
        int textW = cw - 12;
        int lines = font.split(bonus, textW).size() + font.split(how, textW).size();
        int height = 30 + lines * 10 + 4;
        g.fill(cx, cy, cx + cw, cy + height, 0x40402A1C);
        g.fill(cx, cy, cx + 2, cy + height, stat.colour());

        MenuStyle.heading(g, stat.title(), cx + 8, cy + 3);
        Component lvl = top ? Component.translatable("screen.beyonder.menu.stats.mastered", level)
                : Component.translatable("screen.beyonder.menu.stats.level", level, s.maxLevel());
        MenuStyle.text(g, lvl, cx + cw - 4 - font.width(lvl), cy + 5, top ? MenuStyle.BRASS_HI : MenuStyle.PARCHMENT);
        MenuStyle.bar(g, cx + 8, cy + 18, cw - 14, 4, top ? 1.0F : progress, stat.colour());
        int ly = MenuStyle.paragraph(g, bonus, cx + 8, cy + 26, textW, MenuStyle.PARCHMENT);
        ly = MenuStyle.paragraph(g, how, cx + 8, ly, textW, MenuStyle.FADED);
        return cy + height;
    }

    /** What the stat gives at this level, in its own terms. */
    private static Component bonus(Stat stat, int level, float per, StatsSyncPayload s) {
        float total = level * per;
        return switch (stat) {
            case STRENGTH -> Component.translatable("screen.beyonder.menu.stats.bonus.strength", fmt(total));
            case STAMINA -> Component.translatable("screen.beyonder.menu.stats.bonus.stamina", fmt(total), Math.round(s.maxStamina()));
            case FORTITUDE -> Component.translatable("screen.beyonder.menu.stats.bonus.fortitude", fmt(total), fmt(total / 2.0F));
            case AGILITY -> Component.translatable("screen.beyonder.menu.stats.bonus.agility", fmt(total * 100.0F));
        };
    }

    /** 2.4, 12, 0.5: one decimal at most, none when whole. */
    private static String fmt(float v) {
        float r = Math.round(v * 10.0F) / 10.0F;
        return r == Math.round(r) ? String.valueOf(Math.round(r)) : String.format(Locale.ROOT, "%.1f", r);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (!inside(mx, my)) {
            return false;
        }
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 20);
        return true;
    }
}
