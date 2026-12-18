package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.client.AbilityKeys;
import io.github.n252g2.beyonder.client.EquipmentClient;
import io.github.n252g2.beyonder.client.SpiritVision;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A guide: Beyonder's keys (as you have them bound) and its chat commands. Side by side when the page is
 * wide enough, one under the other when it isn't; the wheel scrolls it.
 */
public final class GuidePage extends MenuPage {
    private int scroll, contentHeight;

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.guide");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean twoColumns = w >= 400;
        int colW = twoColumns ? (w - 12) / 2 : w - 8;
        scroll = Math.max(0, Math.min(scroll, contentHeight - h));
        g.enableScissor(x, y, x + w, y + h);
        int top = y + 2 - scroll;

        // the keys
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.guide.keys"), x, top, MenuStyle.BRASS_HI);
        int ly = top + 14;
        KeyMapping[] slots = mc.options.keyHotbarSlots;
        Object[][] keys = {
            {new KeyMapping[] {mc.options.keyPlayerList}, "screen.beyonder.menu.guide.menu"},
            {Component.empty().append(slots[0].getTranslatedKeyMessage()).append("–").append(slots[8].getTranslatedKeyMessage()),
                "screen.beyonder.menu.guide.bar"},
            {Component.translatable("screen.beyonder.menu.guide.scroll_key"), "screen.beyonder.menu.guide.pouch"},
            {new KeyMapping[] {SpiritVision.KEY}, "screen.beyonder.menu.guide.vision"},
            {new KeyMapping[] {AbilityKeys.NEXT}, "screen.beyonder.menu.guide.wheel"},
            {new KeyMapping[] {AbilityKeys.USE}, "screen.beyonder.menu.guide.use"},
            {new KeyMapping[] {EquipmentClient.DRAW}, "screen.beyonder.menu.guide.draw"},
            {new KeyMapping[] {EquipmentClient.SWAP}, "screen.beyonder.menu.guide.swap"},
            {EquipmentClient.BELT, "screen.beyonder.menu.guide.belt"},
        };
        var font = MenuStyle.font();
        int boxW = 40;
        for (Object[] k : keys) {
            boxW = Math.max(boxW, font.width(keyName(k[0])) + 10);
        }
        for (Object[] k : keys) {
            Component name = keyName(k[0]);
            g.fill(x, ly - 1, x + boxW, ly + 9, 0x60402A1C);
            MenuStyle.text(g, name, x + (boxW - font.width(name)) / 2, ly, MenuStyle.BRASS_HI);
            int end = MenuStyle.paragraph(g, Component.translatable((String) k[1]), x + boxW + 6, ly, colW - boxW - 6, MenuStyle.PARCHMENT);
            ly = Math.max(ly + 13, end + 3);
        }

        // the chat commands
        int cx = twoColumns ? x + colW + 12 : x;
        int cy = twoColumns ? top : ly + 8;
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.guide.commands"), cx, cy, MenuStyle.BRASS_HI);
        cy += 14;
        String[][] commands = {
            {"/p <message>", "screen.beyonder.menu.guide.party_chat"},
            {"/c <message>", "screen.beyonder.menu.guide.company_chat"},
            {"/friend add <name>", "screen.beyonder.menu.guide.friend"},
            {"/party invite <name>", "screen.beyonder.menu.guide.party"},
            {"/company create <tag> <name>", "screen.beyonder.menu.guide.company"},
            {"/beyonder status", "screen.beyonder.menu.guide.status"},
            {"/beyonder fog honorific <card>", "screen.beyonder.menu.guide.honorific"},
            {"/emote <name>", "screen.beyonder.menu.guide.emote"},
            {"Left Alt", "screen.beyonder.menu.guide.dodge"},
        };
        for (String[] c : commands) {
            MenuStyle.text(g, c[0], cx, cy, MenuStyle.BRASS_HI);
            cy = MenuStyle.paragraph(g, Component.translatable(c[1]), cx + 6, cy + 10, colW - 6, MenuStyle.PARCHMENT) + 4;
        }
        g.disableScissor();

        contentHeight = Math.max(ly, cy) + scroll - y;
        if (contentHeight > h) {
            int thumb = Math.max(10, h * h / contentHeight);
            int ty = y + (h - thumb) * scroll / Math.max(1, contentHeight - h);
            g.fill(x + w - 2, ty, x + w, ty + thumb, MenuStyle.BRASS);
        }
    }

    private static Component keyName(Object key) {
        return key instanceof Component c ? c : keyNames((KeyMapping[]) key);
    }

    /** One key's name, or several joined ("Z  B  N"). */
    private static Component keyNames(KeyMapping[] keys) {
        var out = Component.empty();
        for (int i = 0; i < keys.length; i++) {
            if (i > 0) {
                out.append("  ");
            }
            out.append(keys[i].getTranslatedKeyMessage());
        }
        return out;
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
