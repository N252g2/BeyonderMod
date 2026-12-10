package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Appearance.Slot;
import io.github.n252g2.beyonder.core.Background;
import io.github.n252g2.beyonder.net.CharacterSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.CreateCharacterPayload;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Character creation, shown on first join: a live preview on the left (drag it to turn the
 * character), and on the right a name, the look (one row per choice with arrows), and a background with
 * its story and perks. Nothing else can happen until the character is made.
 */
public class CharacterCreatorScreen extends Screen {
    private static final Pattern NAME = Pattern.compile("[A-Za-z][A-Za-z'\\-]*( [A-Za-z][A-Za-z'\\-]*){0,2}");
    private static final int GOLD = 0xFFD8B25A, BRASS = 0xFF8A7140, TEXT = 0xFFE6DCC6, MUTED = 0xFF9A9080, RED = 0xFFE0604A;

    private final int[] appearance;
    private int background;
    private EditBox nameBox;
    private Button begin, gait;
    private Component problem;
    private boolean waiting;
    private int versionAtSubmit;
    /** How far the preview is turned (degrees); dragged with the mouse. */
    private float spin = -22.0F;
    private boolean spinning;

    public CharacterCreatorScreen() {
        super(Component.translatable("screen.beyonder.creator"));
        this.appearance = Appearance.random(RandomSource.create());
        CharacterSkins.setPreview(appearance);
        BodyMotion.previewBearing(Appearance.bearing(appearance));
    }

    /** Opens the creator whenever the server says this player's character isn't made yet. */
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        CharacterSyncPayload self = ClientInbox.character(mc.player.getId());
        if (self != null && !self.created() && !(mc.screen instanceof CharacterCreatorScreen)
                && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) {
            mc.setScreen(new CharacterCreatorScreen());
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ layout
    //
    // The preview on the left, the choices in a column on the right, Randomise and Begin along the
    // bottom. Everything is sized from the screen (so it suits any GUI scale); when the choices are
    // taller than the room between the title and the buttons, the column scrolls.

    private int previewX0, previewX1, colX, colW, labelW, viewTop, viewBottom, rowH, scroll, contentHeight;
    /** The column's widgets with their place in it (y from the column's top). */
    private final java.util.List<net.minecraft.client.gui.components.AbstractWidget> scrolled = new java.util.ArrayList<>();
    private final java.util.Map<net.minecraft.client.gui.components.AbstractWidget, Integer> scrolledY = new java.util.HashMap<>();

    private <T extends net.minecraft.client.gui.components.AbstractWidget> T inColumn(T widget, int y) {
        addWidget(widget);
        scrolled.add(widget);
        scrolledY.put(widget, y);
        return widget;
    }

    @Override
    protected void init() {
        scrolled.clear();
        scrolledY.clear();
        int margin = width < 420 ? 6 : 12;
        int gap = width < 420 ? 8 : 16;
        colW = Math.min(250, Math.max(190, (width - 2 * margin - gap) * 3 / 5));
        int previewW = Math.min(200, width - 2 * margin - gap - colW);
        int total = previewW + gap + colW;
        previewX0 = (width - total) / 2;
        previewX1 = previewX0 + previewW;
        colX = previewX1 + gap;
        labelW = Math.min(72, colW / 3);
        // the panels fill the screen's height up to a point; on a very tall GUI they sit in the middle
        int boxH = Math.min(height - 64, 380);
        viewTop = (height - boxH - 64) / 2 + 30;
        viewBottom = viewTop + boxH;
        rowH = height < 300 ? 16 : 18;

        int y = 0;
        String keep = nameBox == null ? "" : nameBox.getValue();
        nameBox = inColumn(new EditBox(font, colX, viewTop, Math.min(170, colW), 16, Component.translatable("screen.beyonder.creator.name")), y + 10);
        nameBox.setMaxLength(24);
        nameBox.setHint(Component.translatable("screen.beyonder.creator.name_hint"));
        nameBox.setValue(keep);
        nameBox.setResponder(t -> problem = null);
        y += 32;
        for (Slot slot : Appearance.ORDER) {
            inColumn(Button.builder(Component.literal("<"), b -> step(slot, -1)).bounds(colX + labelW, 0, 16, 16).build(), y);
            inColumn(Button.builder(Component.literal(">"), b -> step(slot, 1)).bounds(colX + colW - 16, 0, 16, 16).build(), y);
            y += rowH;
        }
        y += 6;
        inColumn(Button.builder(Component.literal("<"), b -> background = Math.floorMod(background - 1, Background.values().length))
                .bounds(colX + labelW, 0, 16, 16).build(), y);
        inColumn(Button.builder(Component.literal(">"), b -> background = Math.floorMod(background + 1, Background.values().length))
                .bounds(colX + colW - 16, 0, 16, 16).build(), y);

        int buttonsW = Math.min(232, width - 2 * margin);
        int bx = (width - buttonsW) / 2;
        int randomW = (buttonsW - 6) * 100 / 226;
        addRenderableWidget(Button.builder(Component.translatable("screen.beyonder.creator.randomise"), b -> randomise())
                .bounds(bx, viewBottom + 7, randomW, 20).build());
        begin = addRenderableWidget(Button.builder(Component.translatable("screen.beyonder.creator.begin"), b -> submit())
                .bounds(bx + randomW + 6, viewBottom + 7, buttonsW - randomW - 6, 20).build());
        // under the character: see the bearing standing, walking or running
        int gaitW = Math.min(84, previewX1 - previewX0 - 8);
        gait = addRenderableWidget(Button.builder(gaitLabel(), b -> {
            BodyMotion.previewGait((BodyMotion.previewGait() + 1) % 3);
            b.setMessage(gaitLabel());
        }).bounds((previewX0 + previewX1 - gaitW) / 2, viewTop + 15, gaitW, 14).build());
        setInitialFocus(nameBox);
    }

    /** Puts the column's widgets where the scroll says, and shows only those in view. */
    private void placeColumn(boolean clickable, double mouseY) {
        int view = viewBottom - viewTop;
        scroll = Math.max(0, Math.min(scroll, contentHeight - view));
        boolean mouseIn = mouseY >= viewTop && mouseY < viewBottom;
        for (var w : scrolled) {
            int y = viewTop + scrolledY.get(w) - scroll;
            w.setY(y);
            boolean seen = y + w.getHeight() > viewTop && y < viewBottom;
            w.visible = seen && (!clickable || mouseIn);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (mx >= colX - 4 && mx < colX + colW + 8 && my >= viewTop && my < viewBottom) {
            scroll -= (int) Math.signum(scrollY) * 20;
            placeColumn(false, my);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    private void step(Slot slot, int dir) {
        int i = slot.ordinal();
        appearance[i] = Math.floorMod(appearance[i] + dir, slot.count());
        CharacterSkins.setPreview(appearance);
        BodyMotion.previewBearing(Appearance.bearing(appearance));
    }

    /** CI tours: tries a bearing on, as stepping its row would. */
    void testBearing(int bearing) {
        appearance[Slot.BEARING.ordinal()] = bearing;
        CharacterSkins.setPreview(appearance);
        BodyMotion.previewBearing(bearing);
    }

    private void randomise() {
        int[] r = Appearance.random(RandomSource.create());
        r[Appearance.Slot.BEARING.ordinal()] = Appearance.bearing(appearance); // randomising the look keeps the chosen bearing
        System.arraycopy(r, 0, appearance, 0, appearance.length);
        CharacterSkins.setPreview(appearance);
        BodyMotion.previewBearing(Appearance.bearing(appearance));
    }

    private void submit() {
        String name = nameBox.getValue().trim().replaceAll("\\s+", " ");
        if (name.length() < 2 || name.length() > 24) {
            problem = Component.translatable("screen.beyonder.creator.name_length");
            return;
        }
        if (!NAME.matcher(name).matches()) {
            problem = Component.translatable("screen.beyonder.creator.name_letters");
            return;
        }
        waiting = true;
        versionAtSubmit = ClientInbox.characterVersion();
        PacketDistributor.sendToServer(new CreateCharacterPayload(name, Background.values()[background].id(), appearance.clone()));
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        CharacterSyncPayload self = ClientInbox.character(mc.player.getId());
        if (self != null && self.created()) {
            mc.setScreen(null);
            return;
        }
        if (waiting && ClientInbox.characterVersion() != versionAtSubmit) {
            waiting = false;
            problem = Component.translatable("screen.beyonder.creator.name_refused");
        }
        begin.active = !waiting;
        begin.setMessage(waiting ? Component.literal("…") : Component.translatable("screen.beyonder.creator.begin"));
    }

    @Override
    public void removed() {
        CharacterSkins.setPreview(null);
        BodyMotion.previewBearing(-1);
        BodyMotion.previewGait(BodyMotion.STAND);
        super.removed();
    }

    private static Component gaitLabel() {
        return Component.translatable(switch (BodyMotion.previewGait()) {
            case BodyMotion.WALK -> "screen.beyonder.creator.gait.walk";
            case BodyMotion.RUN -> "screen.beyonder.creator.gait.run";
            default -> "screen.beyonder.creator.gait.stand";
        });
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, width, height, 0xF0100C16, 0xF0181220);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        placeColumn(false, mouseY);
        if (gait != null) {
            gait.setMessage(gaitLabel());
        }
        super.render(g, mouseX, mouseY, partial);

        g.drawCenteredString(font, getTitle(), width / 2, viewTop - 20, GOLD);
        g.fill(width / 2 - 70, viewTop - 8, width / 2 + 70, viewTop - 7, BRASS);

        // the character, facing us (drag to turn)
        int px0 = previewX0, px1 = previewX1, pBottom = viewBottom;
        g.fill(px0, viewTop, px1, pBottom, 0x60000000);
        g.fill(px0, viewTop, px1, viewTop + 1, BRASS);
        g.fill(px0, pBottom - 1, px1, pBottom, BRASS);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            // below the stand/walk/run button, above the bearing's line and the name
            int top = viewTop + 30, bottom = pBottom - 36;
            int size = Math.max(20, Math.min(80, Math.min((bottom - top - 8) / 2, (px1 - px0) / 2 - 4)));
            renderPreview(g, px0, top, px1, bottom, size, mc.player);
        }
        g.drawCenteredString(font, Component.translatable("screen.beyonder.creator.drag"), (px0 + px1) / 2, viewTop + 4, 0xFF6E665A);
        Component shown = nameBox.getValue().isBlank() ? Component.translatable("screen.beyonder.creator.unnamed")
                : Component.literal(nameBox.getValue().trim());
        g.drawCenteredString(font, shown, (px0 + px1) / 2, pBottom - 13, TEXT);
        Component manner = Component.translatable("screen.beyonder.bearing.hint." + Appearance.bearing(appearance));
        List<FormattedCharSequence> lines = font.split(manner, px1 - px0 - 8);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawCenteredString(font, lines.get(i), (px0 + px1) / 2, pBottom - 35 + i * 10, 0xFF8A806E);
        }

        // the column: name, the look, the background and its story; scrolls when it runs long
        g.enableScissor(colX - 2, viewTop, colX + colW + 1, viewBottom);
        int top = viewTop - scroll;
        g.drawString(font, Component.translatable("screen.beyonder.creator.name"), colX, top, MUTED, false);
        int y = top + 32;
        int valueX = colX + labelW + 16, valueW = colW - labelW - 32;
        for (Slot slot : Appearance.ORDER) {
            g.drawString(font, trim(slot.label(), labelW - 4), colX, y + 4, MUTED, false);
            g.drawCenteredString(font, trim(slot.option(Appearance.get(appearance, slot)), valueW - 4), valueX + valueW / 2, y + 4, TEXT);
            y += rowH;
        }
        y += 6;
        Background bg = Background.values()[background];
        g.drawString(font, trim(Component.translatable("screen.beyonder.creator.background"), labelW - 4), colX, y + 4, MUTED, false);
        g.drawCenteredString(font, trim(bg.title(), valueW - 4), valueX + valueW / 2, y + 4, GOLD);
        y += 22;
        for (FormattedCharSequence line : font.split(bg.story().copy().withStyle(s -> s.withItalic(true)), colW)) {
            g.drawString(font, line, colX, y, 0xFFB8AE9A, false);
            y += 10;
        }
        y += 3;
        for (Component perk : bg.perks()) {
            for (FormattedCharSequence line : font.split(Component.literal("• ").append(perk), colW)) {
                g.drawString(font, line, colX, y, 0xFF9BD08C, false);
                y += 10;
            }
        }
        contentHeight = y + scroll - viewTop + 4;
        for (var w : scrolled) {
            w.render(g, mouseY >= viewTop && mouseY < viewBottom ? mouseX : -1, mouseY, partial);
        }
        g.disableScissor();
        int view = viewBottom - viewTop;
        if (contentHeight > view) { // a thin brass scroll bar beside the column
            int thumb = Math.max(12, view * view / contentHeight);
            int ty = viewTop + (view - thumb) * scroll / Math.max(1, contentHeight - view);
            g.fill(colX + colW + 3, viewTop, colX + colW + 4, viewBottom, 0x405A4428);
            g.fill(colX + colW + 2, ty, colX + colW + 5, ty + thumb, BRASS);
        }

        if (problem != null) {
            int pw = Math.min(width - 8, font.width(problem) + 8);
            g.fill((width - pw) / 2, viewBottom - 13, (width + pw) / 2, viewBottom - 1, 0xE0100C16);
            g.drawCenteredString(font, problem, width / 2, viewBottom - 11, RED);
        }
    }

    /** A label cut to a width, ending in an ellipsis. */
    private Component trim(Component text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        String s = font.plainSubstrByWidth(text.getString(), Math.max(0, width - font.width("…"))).stripTrailing() + "…";
        return Component.literal(s).withStyle(text.getStyle());
    }

    private void renderPreview(GuiGraphics g, int x0, int y0, int x1, int y1, int size, LivingEntity e) {
        PlayerPreview.render(g, x0, y0, x1, y1, size, e, spin);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        placeColumn(true, my); // the column's buttons answer only inside the column's view
        boolean handled = super.mouseClicked(mx, my, button);
        placeColumn(false, my);
        if (handled) {
            return true;
        }
        if (button == 0 && mx >= previewX0 && mx < previewX1 && my >= viewTop && my < viewBottom) {
            spinning = true;
            return true;
        }
        return false;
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
        spinning = false;
        return super.mouseReleased(mx, my, button);
    }
}
