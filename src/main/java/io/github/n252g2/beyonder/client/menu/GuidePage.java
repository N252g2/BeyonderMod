package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.client.AbilityKeys;
import io.github.n252g2.beyonder.client.EquipmentClient;
import io.github.n252g2.beyonder.client.SpiritVision;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** A guide: Beyonder's keys (as you have them bound) and its chat commands. */
public final class GuidePage extends MenuPage {
    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.guide");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int col = w / 2;
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.guide.keys"), x, y + 2, MenuStyle.BRASS_HI);
        int ly = y + 16;
        Object[][] keys = {
            {mc.options.keyPlayerList, "screen.beyonder.menu.guide.menu"},
            {SpiritVision.KEY, "screen.beyonder.menu.guide.vision"},
            {AbilityKeys.NEXT, "screen.beyonder.menu.guide.wheel"},
            {AbilityKeys.USE, "screen.beyonder.menu.guide.use"},
            {EquipmentClient.DRAW, "screen.beyonder.menu.guide.draw"},
            {EquipmentClient.SWAP, "screen.beyonder.menu.guide.swap"},
            {EquipmentClient.BELT[0], "screen.beyonder.menu.guide.belt"},
            {EquipmentClient.BELT[1], "screen.beyonder.menu.guide.belt"},
            {EquipmentClient.BELT[2], "screen.beyonder.menu.guide.belt"},
        };
        for (Object[] k : keys) {
            KeyMapping key = (KeyMapping) k[0];
            Component name = key.getTranslatedKeyMessage();
            g.fill(x, ly - 1, x + 40, ly + 9, 0x60402A1C);
            MenuStyle.text(g, name, x + 20 - MenuStyle.font().width(name) / 2, ly, MenuStyle.BRASS_HI);
            MenuStyle.text(g, Component.translatable((String) k[1]), x + 46, ly, MenuStyle.PARCHMENT);
            ly += 13;
        }
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.guide.commands"), x + col, y + 2, MenuStyle.BRASS_HI);
        int cy = y + 16;
        String[][] commands = {
            {"/p <message>", "screen.beyonder.menu.guide.party_chat"},
            {"/c <message>", "screen.beyonder.menu.guide.company_chat"},
            {"/friend add <name>", "screen.beyonder.menu.guide.friend"},
            {"/party invite <name>", "screen.beyonder.menu.guide.party"},
            {"/company create <tag> <name>", "screen.beyonder.menu.guide.company"},
            {"/beyonder status", "screen.beyonder.menu.guide.status"},
        };
        for (String[] c : commands) {
            MenuStyle.text(g, c[0], x + col, cy, MenuStyle.BRASS_HI);
            cy = MenuStyle.paragraph(g, Component.translatable(c[1]), x + col + 6, cy + 10, col - 12, MenuStyle.PARCHMENT) + 4;
        }
    }
}
