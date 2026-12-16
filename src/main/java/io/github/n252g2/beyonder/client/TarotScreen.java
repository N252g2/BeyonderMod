package io.github.n252g2.beyonder.client;

import com.mojang.math.Axis;
import io.github.n252g2.beyonder.client.menu.MenuStyle;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.TarotPayload;
import io.github.n252g2.beyonder.pathway.seer.Divination;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * A tarot reading laid out: three cards face down that turn over one after another (how far the potion
 * has settled, then two gifts), each with its meaning beneath. Reversed cards lie upside down. Click or Esc to
 * put them away. Card faces are drawn here, not textures: a numeral, the card's sign and its name.
 */
public class TarotScreen extends Screen {
    private static final String[] NUMERALS = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII",
            "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX", "XXI"};
    /** Each card's sign, from the font's symbols. */
    private static final String[] SIGNS = {"✧", "∞", "☽", "♀", "♔", "✠", "♥", "⚔",
            "♌", "✦", "☸", "⚖", "⚓", "☠", "⚱", "♄", "♜", "★", "☾",
            "☀", "♫", "◎"};
    private static final String[] POSITIONS = {"potion", "gift", "gift"};
    private static final int CARD_W = 62, CARD_H = 100;

    private final TarotPayload spread;
    private int age;

    public TarotScreen(TarotPayload spread) {
        super(spread.title().getString().isEmpty() ? Component.translatable("screen.beyonder.tarot") : spread.title());
        this.spread = spread;
    }

    static void onClientTick(ClientTickEvent.Post event) {
        TarotPayload next = ClientInbox.pollTarot();
        if (next != null) {
            Minecraft.getInstance().setScreen(new TarotScreen(next));
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (age > 20 * spread.cards().size() + 10) {
            onClose();
        } else {
            age = 20 * spread.cards().size() + 10; // turn them all at once
        }
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int n = spread.cards().size();
        int gap = Math.min(40, Math.max(12, (width - n * CARD_W) / (n + 1)));
        int columnW = CARD_W + gap;
        int left = (width - (n * CARD_W + (n - 1) * gap)) / 2;
        int top = Math.max(34, height / 2 - CARD_H / 2 - 44);
        int panelW = n * CARD_W + (n - 1) * gap + 48, panelBottom = Math.min(height - 28, top + CARD_H + 94);
        MenuStyle.panel(g, (width - panelW) / 2, top - 32, panelW, panelBottom - (top - 32));
        MenuStyle.heading(g, title, (width - font.width(MenuStyle.title(title))) / 2, top - 26);
        float t = age + partial;
        for (int i = 0; i < n; i++) {
            Divination.Card card = spread.cards().get(i);
            int x = left + i * columnW;
            Component position = Component.translatable("screen.beyonder.tarot." + POSITIONS[Math.min(i, POSITIONS.length - 1)]);
            g.drawString(font, position, x + (CARD_W - font.width(position)) / 2, top - 12, MenuStyle.BRASS, false);
            float turn = Mth.clamp((t - 8 - i * 20) / 10.0F, 0.0F, 1.0F); // 0 face down .. 1 face up
            float squash = Math.abs(Mth.cos(turn * Mth.PI));
            boolean faceUp = turn > 0.5F;
            g.pose().pushPose();
            g.pose().translate(x + CARD_W / 2.0F, top + CARD_H / 2.0F, 0);
            g.pose().scale(Math.max(0.02F, squash), 1.0F, 1.0F);
            if (faceUp && card.reversed()) {
                g.pose().mulPose(Axis.ZP.rotationDegrees(180));
            }
            g.pose().translate(-CARD_W / 2.0F, -CARD_H / 2.0F, 0);
            if (faceUp) {
                face(g, card.arcana());
            } else {
                back(g);
            }
            g.pose().popPose();
            if (turn >= 1.0F) {
                Component name = Component.translatable("tarot.beyonder.card." + Divination.ARCANA[card.arcana()]);
                if (card.reversed()) {
                    name = Component.translatable("screen.beyonder.tarot.reversed", name);
                }
                Component fancy = MenuStyle.title(name);
                g.drawString(font, fancy, x + (CARD_W - font.width(fancy)) / 2, top + CARD_H + 6, MenuStyle.BRASS_HI, true);
                int w = Math.min(columnW - 6, 120);
                MenuStyle.paragraph(g, card.reading(), x + CARD_W / 2 - w / 2, top + CARD_H + 20, w, MenuStyle.PARCHMENT);
            }
        }
        if (t > 20 * n + 10) {
            Component hint = Component.translatable("screen.beyonder.tarot.close");
            MenuStyle.text(g, hint, (width - font.width(hint)) / 2, panelBottom - 12, MenuStyle.FADED);
        }
    }

    private void back(GuiGraphics g) {
        MenuStyle.panel(g, 0, 0, CARD_W, CARD_H);
        g.fill(5, 5, CARD_W - 5, CARD_H - 5, 0xFF231A2A);
        for (int y = 9; y < CARD_H - 9; y += 6) {
            for (int x = 9 + (y / 6 % 2) * 3; x < CARD_W - 9; x += 6) {
                g.fill(x, y, x + 1, y + 1, 0x6096743A);
            }
        }
        MenuStyle.diamond(g, CARD_W / 2, CARD_H / 2, 9, MenuStyle.BRASS);
        MenuStyle.diamond(g, CARD_W / 2, CARD_H / 2, 5, 0xFF231A2A);
        MenuStyle.diamond(g, CARD_W / 2, CARD_H / 2, 2, MenuStyle.BRASS_HI);
    }

    private void face(GuiGraphics g, int arcana) {
        g.fill(0, 0, CARD_W, CARD_H, MenuStyle.BRASS);
        g.fill(2, 2, CARD_W - 2, CARD_H - 2, 0xFFEFE3C6);
        g.fill(5, 5, CARD_W - 5, CARD_H - 5, 0xFF2A2030);
        g.fill(6, 6, CARD_W - 6, CARD_H - 6, 0xFFE9DCBC);
        String numeral = NUMERALS[arcana];
        g.drawString(font, numeral, (CARD_W - font.width(numeral)) / 2, 10, 0xFF5A4428, false);
        g.fill(14, 21, CARD_W - 14, 22, 0x805A4428);
        g.pose().pushPose();
        g.pose().translate(CARD_W / 2.0F, CARD_H / 2.0F + 2, 0);
        g.pose().scale(3.0F, 3.0F, 1.0F);
        String sign = SIGNS[arcana];
        g.drawString(font, sign, -font.width(sign) / 2, -4, 0xFF3A2A40, false);
        g.pose().popPose();
        g.fill(14, CARD_H - 22, CARD_W - 14, CARD_H - 21, 0x805A4428);
        MenuStyle.diamond(g, CARD_W / 2, CARD_H - 13, 3, MenuStyle.BRASS);
    }
}
