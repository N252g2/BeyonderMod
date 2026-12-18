package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Emote;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * Hold G: a ring of your powers appears. Point at one with the mouse and let go of G to choose it (or
 * press its number, 1 to 8). The game keeps running underneath.
 *
 * <p>The ring holds at most eight powers, so each keeps a readable slice. More than that are spread
 * over pages, grouped by pathway (your own first, with Spirit Vision): whole pathways share a page
 * while they fit, a pathway with more than eight powers gets pages of its own. Scroll, or press the
 * arrow keys, to turn the page; the dots under the ring show where you are. The wheel opens on the page
 * holding the power you have chosen.
 */
public class AbilityWheelScreen extends Screen {
    private static final int RING_INNER = 40;
    private static final int RING_OUTER = 104;
    private static final int PER_PAGE = 8;
    private static final int PLATE_W = 190, PLATE_H = 30;

    private static final int SLICE = 0xC0141018;
    private static final int SLICE_HOVER = 0xE04A3A1C;
    private static final int EDGE = 0xFF8A7140;
    private static final int GOLD = 0xFFD8B25A;
    private static final int TEXT = 0xFFE6DCC6;
    private static final int MUTED = 0xFF9A9080;

    /** CI screenshots only: keep the wheel open though no key is held. */
    static boolean pinned;
    /** The page last looked at, for when no power is chosen yet. */
    private static int lastPage;

    private final List<WheelEntry> entries;
    private final List<Page> pages = new ArrayList<>();
    private int page;
    private int hovered = -1;
    // where the wheel was drawn this frame (screen coordinates), and how big
    private int cx, cy;
    private float scale = 1.0F;

    /** One slot on the wheel: an ability, or the Spirit Vision toggle. Text is already translated. */
    public record WheelEntry(String name, String detail, Ability ability, boolean spiritVision) {}

    /** A page of the wheel: up to eight powers, and the pathways they come from. */
    private record Page(List<WheelEntry> entries, List<Pathway> pathways) {}

    /** The key held to keep the wheel open; what choosing a slot does; whether pages go by pathway. */
    private final KeyMapping hold;
    private final Consumer<WheelEntry> chooser;
    private final boolean byPathway;

    public AbilityWheelScreen(List<WheelEntry> entries) {
        this(Component.translatable("screen.beyonder.wheel"), entries, AbilityKeys.NEXT, AbilityKeys::choose, true);
    }

    /** The emote wheel (hold H): the gestures of core.Emote, made in your bearing's manner. */
    public static AbilityWheelScreen emotes() {
        List<WheelEntry> list = new ArrayList<>();
        for (Emote e : Emote.values()) {
            list.add(new WheelEntry(Component.translatable(e.key()).getString(), "/emote " + e.id(), null, false));
        }
        return new AbilityWheelScreen(Component.translatable("screen.beyonder.emotes"), list, EmoteKeys.WHEEL, EmoteKeys::choose, false);
    }

    private AbilityWheelScreen(Component title, List<WheelEntry> entries, KeyMapping hold, Consumer<WheelEntry> chooser, boolean byPathway) {
        super(title);
        this.entries = entries;
        this.hold = hold;
        this.chooser = chooser;
        this.byPathway = byPathway;
        paginate();
        page = pages.isEmpty() ? 0 : Math.floorMod(lastPage, pages.size());
        Minecraft mc = Minecraft.getInstance();
        Ability chosen = mc.player == null ? null : AbilityKeys.current(mc.player);
        for (int i = 0; i < pages.size() && chosen != null; i++) {
            for (WheelEntry e : pages.get(i).entries()) {
                if (e.ability() == chosen) {
                    page = i;
                }
            }
        }
    }

    // ------------------------------------------------------------------ pages

    private static Pathway own() {
        Minecraft mc = Minecraft.getInstance();
        BeyonderSyncPayload self = mc.player == null ? null : ClientInbox.get(mc.player.getId());
        return self == null ? Pathway.NONE : Pathway.byId(self.pathway());
    }

    private void paginate() {
        if (!byPathway) {
            for (int i = 0; i < entries.size(); i += PER_PAGE) {
                pages.add(new Page(List.copyOf(entries.subList(i, Math.min(entries.size(), i + PER_PAGE))), List.of(Pathway.NONE)));
            }
            return;
        }
        Pathway own = own();
        Map<Pathway, List<WheelEntry>> groups = new LinkedHashMap<>();
        groups.put(own, new ArrayList<>()); // your own pathway (and Spirit Vision) first
        for (WheelEntry e : entries) {
            Pathway p = e.ability() == null ? own : e.ability().pathway();
            groups.computeIfAbsent(p, k -> new ArrayList<>()).add(e);
        }
        List<WheelEntry> current = new ArrayList<>();
        List<Pathway> currentPathways = new ArrayList<>();
        for (Map.Entry<Pathway, List<WheelEntry>> g : groups.entrySet()) {
            List<WheelEntry> list = g.getValue();
            if (list.isEmpty()) {
                continue;
            }
            if (list.size() > PER_PAGE) { // a big pathway: pages of its own
                flush(current, currentPathways);
                for (int i = 0; i < list.size(); i += PER_PAGE) {
                    pages.add(new Page(List.copyOf(list.subList(i, Math.min(list.size(), i + PER_PAGE))), List.of(g.getKey())));
                }
                continue;
            }
            if (current.size() + list.size() > PER_PAGE) {
                flush(current, currentPathways);
            }
            current.addAll(list);
            currentPathways.add(g.getKey());
        }
        flush(current, currentPathways);
    }

    private void flush(List<WheelEntry> current, List<Pathway> pathways) {
        if (!current.isEmpty()) {
            pages.add(new Page(List.copyOf(current), List.copyOf(pathways)));
        }
        current.clear();
        pathways.clear();
    }

    private void turn(int by) {
        if (pages.size() > 1) {
            page = Math.floorMod(page + by, pages.size());
            lastPage = page;
            hovered = -1;
        }
    }

    private List<WheelEntry> shown() {
        return pages.isEmpty() ? List.of() : pages.get(page).entries();
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // No blur or dimming: the world stays visible behind the wheel.
    }

    @Override
    public void tick() {
        // If G was released while the screen missed the key event, choose and close anyway.
        if (pinned) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int key = hold.getKey().getValue();
        if (hold.getKey().getType() == InputConstants.Type.KEYSYM
                && !InputConstants.isKeyDown(mc.getWindow().getWindow(), key)) {
            chooseAndClose();
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (hold.matches(keyCode, scanCode)) {
            chooseAndClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_UP) {
            turn(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_DOWN) {
            turn(1);
            return true;
        }
        // the hotbar keys (1 to 8 unless rebound) pick a slot straight away
        var slots = Minecraft.getInstance().options.keyHotbarSlots;
        for (int i = 0; i < Math.min(PER_PAGE, slots.length); i++) {
            if (slots[i].matches(keyCode, scanCode)) {
                if (i < shown().size()) {
                    hovered = i;
                    chooseAndClose();
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0) {
            turn(scrollY > 0 ? -1 : 1);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (pages.size() > 1) {
            // the arrows either side of the page's title turn the page
            float plateTop = cy + (RING_OUTER + 8) * scale;
            if (mouseY >= plateTop && mouseY <= plateTop + 14 * scale) {
                float left = cx - PLATE_W / 2.0F * scale, right = cx + PLATE_W / 2.0F * scale;
                if (mouseX >= left && mouseX <= left + 22 * scale) {
                    turn(-1);
                    return true;
                }
                if (mouseX >= right - 22 * scale && mouseX <= right) {
                    turn(1);
                    return true;
                }
            }
        }
        chooseAndClose();
        return true;
    }

    private void chooseAndClose() {
        List<WheelEntry> list = shown();
        if (hovered >= 0 && hovered < list.size()) {
            chooser.accept(list.get(hovered));
        }
        onClose();
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        List<WheelEntry> list = shown();
        int n = list.size();
        if (n == 0) {
            g.drawCenteredString(font, Component.translatable("screen.beyonder.wheel.empty"), width / 2, height / 2, MUTED);
            return;
        }
        boolean paged = pages.size() > 1;
        // the wheel (and the page plate under it) shrink to fit a short screen; the wheel sits a little
        // high so the plate clears the hotbar, with the screen's middle (where the pointer starts) still
        // inside the hub
        int below = RING_OUTER + 2 + (paged ? 10 + PLATE_H : 0);
        scale = Mth.clamp(Math.min((height / 2.0F - 6) / (below - 14), (width / 2.0F - 6) / (PLATE_W / 2.0F + 10)), 0.5F, 1.0F);
        scale = Math.min(scale, (height / 2.0F - 6) / (RING_OUTER + 2 + 14));
        cx = width / 2;
        cy = height / 2 - (paged ? Math.round(14 * scale) : 0);

        // which slice is the mouse pointing at? Slices start at the top and go clockwise; the hub picks nothing
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        hovered = -1;
        if (dx * dx + dy * dy > (RING_INNER * scale) * (RING_INNER * scale)) {
            double angle = Math.atan2(dx, -dy);
            if (angle < 0) {
                angle += Math.PI * 2;
            }
            double slice = Math.PI * 2 / n;
            hovered = Math.floorMod((int) Math.floor((angle + slice / 2) / slice), n);
        }

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-cx, -cy, 0);
        drawRing(g, cx, cy, list);

        // labels around the ring, wrapped to the width of their slice
        double slice = Math.PI * 2 / n;
        double mid = (RING_INNER + RING_OUTER) / 2.0;
        int wrap = (int) Mth.clamp(2 * Math.PI * mid / n - 10, 44, 104);
        Ability chosen = minecraft.player == null ? null : AbilityKeys.current(minecraft.player);
        for (int i = 0; i < n; i++) {
            double a = i * slice;
            int lx = cx + (int) Math.round(Math.sin(a) * mid);
            int ly = cy - (int) Math.round(Math.cos(a) * mid);
            WheelEntry e = list.get(i);
            int colour = i == hovered ? GOLD : TEXT;
            List<FormattedCharSequence> lines = font.split(Component.literal(e.name()), wrap);
            int top = ly - lines.size() * 5;
            ResourceLocation icon = e.ability() == null ? null : AbilitySlots.icon(e.ability());
            if (icon != null) { // the power's icon over its name, the two centred together in the slice
                int iconY = ly - (18 + lines.size() * 10) / 2;
                g.blit(icon, lx - 8, iconY, 0.0F, 0.0F, 16, 16, 16, 16);
                top = iconY + 18;
            }
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, lx - font.width(line) / 2, top, colour, true);
                top += 10;
            }
            // the slot's number, by the rim
            int nx = cx + (int) Math.round(Math.sin(a) * (RING_OUTER - 8));
            int ny = cy - (int) Math.round(Math.cos(a) * (RING_OUTER - 8));
            String number = String.valueOf(i + 1);
            g.drawString(font, number, nx - font.width(number) / 2, ny - 4, e.ability() != null && e.ability() == chosen ? GOLD : 0xFF6E665A, false);
        }

        // the hub: what you are about to pick, or how to pick
        WheelEntry focus = hovered >= 0 ? list.get(hovered) : null;
        if (focus != null) {
            List<FormattedCharSequence> name = font.split(Component.literal(focus.name()), RING_INNER * 2 - 8);
            int ty = cy - (name.size() * 10 + 10) / 2;
            for (FormattedCharSequence line : name) {
                g.drawString(font, line, cx - font.width(line) / 2, ty, GOLD, true);
                ty += 10;
            }
            g.drawCenteredString(font, focus.detail(), cx, ty, MUTED);
        } else {
            g.drawCenteredString(font, Component.translatable("screen.beyonder.wheel.point"), cx, cy - 8, MUTED);
            g.drawCenteredString(font, Component.translatable("screen.beyonder.wheel.release", hold.getTranslatedKeyMessage()),
                    cx, cy + 3, MUTED);
        }

        if (paged) {
            plate(g);
        }
        g.pose().popPose();
    }

    /** Under the ring: the page's pathways between two arrows, and a dot for every page. */
    private void plate(GuiGraphics g) {
        int x0 = cx - PLATE_W / 2, y0 = cy + RING_OUTER + 8;
        g.fill(x0, y0, x0 + PLATE_W, y0 + PLATE_H, 0xD0141018);
        g.fill(x0, y0, x0 + PLATE_W, y0 + 1, EDGE);
        g.fill(x0, y0 + PLATE_H - 1, x0 + PLATE_W, y0 + PLATE_H, EDGE);
        g.fill(x0, y0, x0 + 1, y0 + PLATE_H, EDGE);
        g.fill(x0 + PLATE_W - 1, y0, x0 + PLATE_W, y0 + PLATE_H, EDGE);
        g.drawString(font, "‹", x0 + 8, y0 + 4, GOLD, false);
        g.drawString(font, "›", x0 + PLATE_W - 8 - font.width("›"), y0 + 4, GOLD, false);

        StringBuilder title = new StringBuilder();
        for (Pathway p : pages.get(page).pathways()) {
            if (p == Pathway.NONE) {
                continue;
            }
            title.append(title.length() == 0 ? "" : " · ").append(p.displayName().getString());
        }
        String text = title.length() == 0 ? getTitle().getString() : title.toString();
        int room = PLATE_W - 40;
        if (font.width(text) > room) {
            text = font.plainSubstrByWidth(text, room - font.width("…")).stripTrailing() + "…";
        }
        g.drawCenteredString(font, text, cx, y0 + 4, TEXT);

        int count = pages.size();
        if (count <= 20) {
            int gap = 7, dx = cx - (count - 1) * gap / 2;
            for (int i = 0; i < count; i++) {
                int x = dx + i * gap, y = y0 + 20;
                g.fill(x - 1, y - 1, x + 2, y + 2, i == page ? GOLD : 0xFF4A4038);
            }
        } else {
            g.drawCenteredString(font, (page + 1) + " / " + count, cx, y0 + 17, MUTED);
        }
    }

    /** Ring slices as triangles, a band of each power's pathway colour at the rim, and brass edges. */
    private void drawRing(GuiGraphics g, int cx, int cy, List<WheelEntry> list) {
        int n = list.size();
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        Pathway own = own();
        double slice = Math.PI * 2 / n;
        int steps = Math.max(6, 48 / n);
        double gap = n == 1 ? 0.0 : 0.025;
        for (int i = 0; i < n; i++) {
            WheelEntry e = list.get(i);
            Pathway p = e.ability() == null ? own : e.ability().pathway();
            int band = 0xA0000000 | (p == Pathway.NONE ? 0x9AB8E0 : p.color() & 0xFFFFFF);
            int colour = i == hovered ? SLICE_HOVER : SLICE;
            double start = i * slice - slice / 2 + gap;
            double end = i * slice + slice / 2 - gap;
            for (int s = 0; s < steps; s++) {
                double a0 = Mth.lerp(s / (double) steps, start, end);
                double a1 = Mth.lerp((s + 1) / (double) steps, start, end);
                quad(buf, m, cx, cy, a0, a1, RING_INNER, RING_OUTER - 3, colour);
                quad(buf, m, cx, cy, a0, a1, RING_OUTER - 3, RING_OUTER, band);
                quad(buf, m, cx, cy, a0, a1, RING_OUTER, RING_OUTER + 2, i == hovered ? GOLD : EDGE);
            }
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder buf, Matrix4f m, int cx, int cy, double a0, double a1,
                             int r0, int r1, int colour) {
        float ix0 = (float) (cx + Math.sin(a0) * r0), iy0 = (float) (cy - Math.cos(a0) * r0);
        float ix1 = (float) (cx + Math.sin(a1) * r0), iy1 = (float) (cy - Math.cos(a1) * r0);
        float ox0 = (float) (cx + Math.sin(a0) * r1), oy0 = (float) (cy - Math.cos(a0) * r1);
        float ox1 = (float) (cx + Math.sin(a1) * r1), oy1 = (float) (cy - Math.cos(a1) * r1);
        int a = (colour >>> 24) & 0xFF, r = (colour >> 16) & 0xFF, gr = (colour >> 8) & 0xFF, b = colour & 0xFF;
        buf.addVertex(m, ix0, iy0, 0).setColor(r, gr, b, a);
        buf.addVertex(m, ox0, oy0, 0).setColor(r, gr, b, a);
        buf.addVertex(m, ox1, oy1, 0).setColor(r, gr, b, a);
        buf.addVertex(m, ix0, iy0, 0).setColor(r, gr, b, a);
        buf.addVertex(m, ox1, oy1, 0).setColor(r, gr, b, a);
        buf.addVertex(m, ix1, iy1, 0).setColor(r, gr, b, a);
    }
}
