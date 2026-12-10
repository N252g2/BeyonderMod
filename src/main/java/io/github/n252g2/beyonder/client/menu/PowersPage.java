package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.client.AbilityKeys;
import io.github.n252g2.beyonder.client.AbilitySlots;
import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.AbilityKind;
import io.github.n252g2.beyonder.net.AbilityBarActionPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Your powers, and the ability bar they go on (keys 1 to 9). Drag an attack, defence or healing power
 * onto a slot (or click it, then click the slot); drag between slots to swap them, off the bar (or
 * right-click a slot) to empty one. Utility powers are listed too: they live on the wheel (hold G).
 */
public final class PowersPage extends MenuPage {
    private int scroll, contentHeight;
    // the bar's slots this frame
    private int slotX, slotY, cell, gap;
    // the list's rows this frame: power and y
    private final List<Object[]> rows = new ArrayList<>();
    private int listTop, listBottom;

    private String picked;       // clicked in the list, waiting for a slot
    private String dragging;     // being dragged (from the list or a slot)
    private int dragFrom = -1;   // the slot it was dragged from, or -1 from the list
    private double pressX, pressY;
    private boolean moved;

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.powers");
    }

    private int slotAt(double mx, double my) {
        if (my < slotY || my >= slotY + cell) {
            return -1;
        }
        for (int i = 0; i < 9; i++) {
            int sx = slotX + i * (cell + gap);
            if (mx >= sx && mx < sx + cell) {
                return i;
            }
        }
        return -1;
    }

    private Ability rowAt(double mx, double my) {
        if (my < listTop || my >= listBottom || mx < x || mx >= x + w) {
            return null;
        }
        for (Object[] r : rows) {
            int ry = (int) r[1];
            if (my >= ry && my < ry + 18) {
                return (Ability) r[0];
            }
        }
        return null;
    }

    private static void act(String action, int slot, int other, String id) {
        PacketDistributor.sendToServer(new AbilityBarActionPayload(action, slot, other, id == null ? "" : id));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var font = MenuStyle.font();
        var bar = ClientInbox.abilityBar();
        List<Ability> mine = AbilityKeys.available(mc.player);

        // the bar
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.powers.bar"), x, y + 2, MenuStyle.BRASS_HI);
        gap = 3;
        cell = Math.max(18, Math.min(26, (w - 8 * gap) / 9));
        slotX = x;
        slotY = y + 14;
        int hoveredSlot = slotAt(mouseX, mouseY);
        for (int i = 0; i < 9; i++) {
            int sx = slotX + i * (cell + gap);
            boolean target = (dragging != null || picked != null) && i == hoveredSlot;
            g.fill(sx, slotY, sx + cell, slotY + cell, target ? 0xFF6E5A34 : 0xFF0C0A10);
            g.fill(sx + 1, slotY + 1, sx + cell, slotY + cell, i == hoveredSlot ? 0xFF2A2230 : 0xFF1E1924);
            String id = bar.get(i);
            Ability a = id.isEmpty() ? null : Abilities.byId(id);
            if (a != null && !(dragFrom == i && moved)) {
                AbilitySlots.draw(g, font, a, sx + 1, slotY + 1, cell - 2);
            }
            String key = mc.options.keyHotbarSlots[i].getTranslatedKeyMessage().getString();
            g.pose().pushPose();
            g.pose().translate(sx + 2, slotY + 2, 200);
            g.pose().scale(0.6F, 0.6F, 1.0F);
            g.drawString(font, key.length() > 2 ? key.substring(0, 2) : key, 0, 0, a == null ? 0xFF5A5048 : MenuStyle.FADED, true);
            g.pose().popPose();
        }

        // what's under the pointer, or how to use the page
        Ability hovered = hoveredSlot >= 0 ? (bar.get(hoveredSlot).isEmpty() ? null : Abilities.byId(bar.get(hoveredSlot))) : rowAt(mouseX, mouseY);
        Component info;
        int infoColour = MenuStyle.FADED;
        if (hovered != null) {
            info = describe(hovered);
            infoColour = MenuStyle.PARCHMENT;
        } else if (picked != null && Abilities.byId(picked) != null) {
            info = Component.translatable("screen.beyonder.menu.powers.picked", Abilities.byId(picked).displayName());
            infoColour = MenuStyle.BRASS_HI;
        } else if (!AbilityKeys.usesBar(mc.player)) {
            info = Component.translatable("screen.beyonder.menu.powers.creative");
        } else {
            info = Component.translatable("screen.beyonder.menu.powers.hint");
        }
        int iy = MenuStyle.paragraph(g, info, x, slotY + cell + 4, w - 4, infoColour);
        MenuStyle.rule(g, x, iy + 2, w);

        // the powers, by kind
        listTop = iy + 6;
        listBottom = y + h;
        rows.clear();
        scroll = Math.max(0, Math.min(scroll, contentHeight - (listBottom - listTop)));
        g.enableScissor(x, listTop, x + w, listBottom);
        int ly = listTop - scroll;
        if (mine.isEmpty()) {
            ly = MenuStyle.paragraph(g, Component.translatable("screen.beyonder.menu.powers.none"), x, ly + 2, w - 6, MenuStyle.FADED);
        }
        for (AbilityKind kind : AbilityKind.values()) {
            List<Ability> list = mine.stream().filter(a -> a.kind() == kind).toList();
            if (list.isEmpty()) {
                continue;
            }
            AbilitySlots.glyph(g, kind, x, ly + 1, 1, kind.colour());
            Component heading = kind.onBar() ? kind.title()
                    : Component.translatable("screen.beyonder.menu.powers.wheel", kind.title(), AbilityKeys.NEXT.getTranslatedKeyMessage());
            MenuStyle.text(g, heading, x + 11, ly, kind.colour());
            ly += 12;
            for (Ability a : list) {
                boolean onBar = bar.slots().contains(a.id());
                boolean isPicked = a.id().equals(picked);
                boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ly && mouseY < ly + 18 && mouseY >= listTop && mouseY < listBottom;
                if (isPicked || hover) {
                    g.fill(x, ly, x + w - 4, ly + 18, isPicked ? 0x60806030 : 0x30402A1C);
                }
                g.fill(x + 2, ly + 1, x + 18, ly + 17, 0xFF0C0A10);
                AbilitySlots.draw(g, font, a, x + 2, ly + 1, 16);
                int colour = kind.onBar() ? MenuStyle.PARCHMENT : 0xFFB8A888;
                MenuStyle.text(g, a.displayName(), x + 24, ly + 5, colour);
                String right = onBar ? Component.translatable("screen.beyonder.menu.powers.on_bar", bar.slots().indexOf(a.id()) + 1).getString()
                        : cost(a);
                MenuStyle.text(g, right, x + w - 6 - font.width(right), ly + 5, onBar ? MenuStyle.BRASS_HI : MenuStyle.FADED);
                rows.add(new Object[] {a, ly});
                ly += 19;
            }
            ly += 6;
        }
        g.disableScissor();
        contentHeight = ly + scroll - listTop;
        int view = listBottom - listTop;
        if (contentHeight > view) {
            int thumb = Math.max(10, view * view / contentHeight);
            int ty = listTop + (view - thumb) * scroll / Math.max(1, contentHeight - view);
            g.fill(x + w - 2, ty, x + w, ty + thumb, MenuStyle.BRASS);
        }

        // the power being dragged follows the pointer
        if (dragging != null && moved && Abilities.byId(dragging) != null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.fill(mouseX - 9, mouseY - 9, mouseX + 9, mouseY + 9, 0xE00C0A10);
            AbilitySlots.draw(g, font, Abilities.byId(dragging), mouseX - 8, mouseY - 8, 16);
            g.pose().popPose();
        }
    }

    private static String cost(Ability a) {
        float seconds = a.cooldownTicks() / 20.0F;
        String cd = seconds == Math.round(seconds) ? String.valueOf(Math.round(seconds)) : String.format(Locale.ROOT, "%.1f", seconds);
        return Component.translatable("screen.beyonder.menu.cost", Math.round(a.cost()), cd).getString();
    }

    private static Component describe(Ability a) {
        return Component.translatable("screen.beyonder.menu.powers.describe", a.displayName(), a.kind().title(), cost(a));
    }

    // ------------------------------------------------------------------ dragging

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        var bar = ClientInbox.abilityBar();
        int slot = slotAt(mx, my);
        if (slot >= 0) {
            if (button == 1) {
                act("clear", slot, -1, "");
                return true;
            }
            if (picked != null) {
                act("set", slot, -1, picked);
                picked = null;
                return true;
            }
            if (!bar.get(slot).isEmpty()) {
                dragging = bar.get(slot);
                dragFrom = slot;
                pressX = mx;
                pressY = my;
                moved = false;
            }
            return true;
        }
        Ability row = rowAt(mx, my);
        if (row != null && button == 0) {
            if (!row.kind().onBar()) {
                picked = null;
                return true;
            }
            dragging = row.id();
            dragFrom = -1;
            pressX = mx;
            pressY = my;
            moved = false;
            picked = row.id().equals(picked) ? null : row.id();
            return true;
        }
        picked = null;
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null && (Math.abs(mx - pressX) > 3 || Math.abs(my - pressY) > 3)) {
            moved = true;
            return true;
        }
        return dragging != null;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging == null) {
            return false;
        }
        if (moved) {
            int slot = slotAt(mx, my);
            if (slot >= 0) {
                if (dragFrom >= 0) {
                    if (slot != dragFrom) {
                        act("swap", dragFrom, slot, "");
                    }
                } else {
                    act("set", slot, -1, dragging);
                }
            } else if (dragFrom >= 0) {
                act("clear", dragFrom, -1, ""); // dragged off the bar
            }
            picked = null;
        }
        dragging = null;
        dragFrom = -1;
        moved = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (mx < x || mx >= x + w || my < listTop || my >= listBottom) {
            return false;
        }
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 20);
        return true;
    }
}
