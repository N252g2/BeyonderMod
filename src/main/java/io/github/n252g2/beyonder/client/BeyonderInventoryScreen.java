package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentMenuSlot;
import io.github.n252g2.beyonder.net.EquipActionPayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Beyonder inventory: clothing on the left (beside the vanilla armour column), the character in
 * the middle with the sidearm, main weapon and ammo pouch under the crafting grid, and accessories,
 * the Sealed Artifact and the potion belt on the right. Vanilla's slots keep their places, so the
 * bag, hotbar, armour and crafting work as always.
 */
public class BeyonderInventoryScreen extends AbstractContainerScreen<InventoryMenu> {
    private static final int BG = 0xF0141019, PANEL = 0xF01C1622, BRASS = 0xFF8A7140, GOLD = 0xFFD8B25A,
            TEXT = 0xFFE6DCC6, MUTED = 0xFF9A9080, SLOT_DARK = 0xFF0C0A10, SLOT_LIGHT = 0xFF3A3040;
    // panels relative to leftPos/topPos: {x0, y0, x1, y1}
    private static final int[] LEFT = {-50, 0, -2, 84};
    private static final int[] RIGHT = {178, 0, 228, 88};

    private final Player player;
    private float spin = -18.0F;
    private boolean spinning;
    private Button clothesButton;

    public BeyonderInventoryScreen(Player player) {
        super(player.inventoryMenu, player.getInventory(), Component.translatable("container.inventory"));
        this.player = player;
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 97;
    }

    @Override
    protected void init() {
        super.init();
        clothesButton = addRenderableWidget(Button.builder(clothesLabel(), b -> {
                    var d = Equipment.get(player);
                    d.setClothesOverArmour(!d.clothesOverArmour()); // predicted; the server confirms
                    b.setMessage(clothesLabel());
                    PacketDistributor.sendToServer(new EquipActionPayload(EquipActionPayload.TOGGLE_CLOTHES));
                })
                .bounds(leftPos + LEFT[0], topPos + LEFT[3] + 3, LEFT[2] - LEFT[0], 14)
                .tooltip(Tooltip.create(Component.translatable("screen.beyonder.inventory.clothes_over_armour.tooltip")))
                .build());
    }

    private Component clothesLabel() {
        return Component.translatable(Equipment.get(player).clothesOverArmour()
                ? "screen.beyonder.inventory.clothes_over_armour.on" : "screen.beyonder.inventory.clothes_over_armour");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (minecraft != null && minecraft.gameMode != null && minecraft.gameMode.hasInfiniteItems()) {
            minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(player)); // hands over to creative
            return;
        }
        if (clothesButton != null) {
            clothesButton.setMessage(clothesLabel());
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (menu.getCarried().isEmpty() && hoveredSlot instanceof EquipmentMenuSlot slot && !slot.hasItem()) {
            g.renderComponentTooltip(font, List.of(slot.kind().label(),
                    hint(slot.kind()).copy().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            return;
        }
        if (menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.index == 45 && !hoveredSlot.hasItem()) {
            g.renderComponentTooltip(font, List.of(Component.translatable("slot.beyonder.sidearm"),
                    Component.translatable("slot.beyonder.sidearm.hint").withStyle(ChatFormatting.GRAY),
                    Component.translatable("slot.beyonder.sidearm.hint2").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
            return;
        }
        super.renderTooltip(g, mouseX, mouseY);
    }

    private static Component hint(Equipment.Slot kind) {
        return switch (kind) {
            case WEAPON -> Component.translatable("slot.beyonder.weapon.hint", EquipmentClient.DRAW.getTranslatedKeyMessage(),
                    EquipmentClient.SWAP.getTranslatedKeyMessage());
            case AMMO_1, AMMO_2 -> Component.translatable("slot.beyonder.ammo.hint");
            case BELT_1 -> Component.translatable("slot.beyonder.belt.hint", EquipmentClient.BELT[0].getTranslatedKeyMessage());
            case BELT_2 -> Component.translatable("slot.beyonder.belt.hint", EquipmentClient.BELT[1].getTranslatedKeyMessage());
            case BELT_3 -> Component.translatable("slot.beyonder.belt.hint", EquipmentClient.BELT[2].getTranslatedKeyMessage());
            case ARTIFACT -> Component.translatable("slot.beyonder.artifact.hint");
            default -> Component.translatable("slot.beyonder.clothing.hint");
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        panel(g, x, y, x + imageWidth, y + imageHeight);
        panel(g, x + LEFT[0], y + LEFT[1], x + LEFT[2], y + LEFT[3]);
        panel(g, x + RIGHT[0], y + RIGHT[1], x + RIGHT[2], y + RIGHT[3]);

        // the character, turned by dragging
        g.fill(x + 25, y + 7, x + 76, y + 78, 0xFF0A080D);
        PlayerPreview.render(g, x + 26, y + 8, x + 75, y + 77, 30, player, spin);

        // crafting arrow
        g.fill(x + 136, y + 33, x + 148, y + 35, BRASS);
        g.fill(x + 146, y + 31, x + 148, y + 37, BRASS);

        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                slotFrame(g, x + slot.x - 1, y + slot.y - 1, slot instanceof EquipmentMenuSlot || slot.index == 45);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("container.crafting"), 97, 6, MUTED, false);
        g.drawString(font, Component.translatable("screen.beyonder.inventory.clothing"), LEFT[0] + 3, -10, GOLD, false);
        g.drawString(font, Component.translatable("screen.beyonder.inventory.kit"), RIGHT[0] + 3, -10, GOLD, false);
        g.drawString(font, Component.translatable("screen.beyonder.inventory.arms"), 78, 54, MUTED, false);
        g.drawString(font, Component.translatable("screen.beyonder.inventory.ammo"), 128, 54, MUTED, false);
        // the old hotbar row is the pouch now: the mouse wheel takes what's in hand from it
        if (AbilityKeys.usesBar(minecraft.player)) {
            Component pouch = Component.translatable("screen.beyonder.inventory.pouch");
            Component scroll = Component.translatable("screen.beyonder.inventory.pouch_hint");
            g.drawString(font, pouch, -4 - font.width(pouch), 143, GOLD, false);
            g.drawString(font, scroll, -4 - font.width(scroll), 153, MUTED, false);
        }
        // the weapon keys under the Kit panel, one to a line, kept inside the screen's right edge
        String[] lines = {
            EquipmentClient.DRAW.getTranslatedKeyMessage().getString() + " draw",
            EquipmentClient.SWAP.getTranslatedKeyMessage().getString() + " swap",
            EquipmentClient.BELT[0].getTranslatedKeyMessage().getString() + " " + EquipmentClient.BELT[1].getTranslatedKeyMessage().getString()
                    + " " + EquipmentClient.BELT[2].getTranslatedKeyMessage().getString() + " belt",
        };
        int ly = RIGHT[3] + 4;
        for (String line : lines) {
            int lx = Math.min(RIGHT[0] + 2, width - leftPos - 3 - font.width(line));
            g.drawString(font, line, lx, ly, MUTED, false);
            ly += 10;
        }
    }

    private static void panel(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, PANEL);
        g.fill(x0, y0, x1, y0 + 1, BRASS);
        g.fill(x0, y1 - 1, x1, y1, BRASS);
        g.fill(x0, y0, x0 + 1, y1, BRASS);
        g.fill(x1 - 1, y0, x1, y1, BRASS);
    }

    private static void slotFrame(GuiGraphics g, int x, int y, boolean special) {
        g.fill(x, y, x + 18, y + 18, special ? 0xFF6E5A34 : SLOT_LIGHT);
        g.fill(x + 1, y + 1, x + 18, y + 18, SLOT_DARK);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF1E1924);
    }

    // ------------------------------------------------------------------ mouse

    private boolean overDoll(double mx, double my) {
        return mx >= leftPos + 26 && mx < leftPos + 75 && my >= topPos + 8 && my < topPos + 77;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && overDoll(mx, my) && hoveredSlot == null) {
            spinning = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (spinning) {
            spin -= (float) dx * 1.6F;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (spinning) {
            spinning = false;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    /** Clicks on the side panels are inside the screen (so a held item isn't thrown out). */
    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        return super.hasClickedOutside(mx, my, left, top, button)
                && !inside(mx, my, LEFT, LEFT[3] + 18) && !inside(mx, my, RIGHT, RIGHT[3] + 24);
    }

    private boolean inside(double mx, double my, int[] r, int bottom) {
        return mx >= leftPos + r[0] && mx < leftPos + r[2] && my >= topPos + r[1] - 12 && my < topPos + bottom;
    }
}
