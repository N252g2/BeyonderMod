package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.client.ClientConfig;
import io.github.n252g2.beyonder.client.MenuTheme;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.SocialActionPayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Tab menu, in place of Minecraft's player list: a brass-and-ink book of pages down the left (the
 * skill tree, the map, friends, party, company, who is online, a guide) and Options. Tab (or Esc)
 * closes it. While it is open it asks the server for a fresh social snapshot every two seconds, and the
 * social pages rebuild their buttons when one arrives. The game keeps running underneath.
 */
public final class BeyonderMenuScreen extends Screen {
    private static int current;
    private final List<MenuPage> pages = List.of(new CharacterPage(), new StatsPage(), new PowersPage(), new MapPage(), new FriendsPage(), new PartyPage(),
            new CompanyPage(), new PlayersPage(), new GuidePage());
    private int px, py, pw, ph, rail = 100;
    private int ticks, seenSocial = -1;

    public BeyonderMenuScreen() {
        super(Component.translatable("screen.beyonder.menu.title"));
    }

    // ------------------------------------------------------------------------------------------ opening

    /** The menu open at a page (0 character, 1 stats, 2 powers, 3 map, 4 friends, 5 party, 6 company, 7 players, 8 guide). */
    public static BeyonderMenuScreen at(int page) {
        current = page;
        return new BeyonderMenuScreen();
    }

    public int pageCount() {
        return pages.size();
    }

    /** Tab opens the menu (when the setting is on); the vanilla player list never shows. */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled()) {
            return;
        }
        while (mc.options.keyPlayerList.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                mc.setScreen(new BeyonderMenuScreen());
            }
        }
    }

    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (enabled() && event.getName().equals(VanillaGuiLayers.TAB_LIST)) {
            event.setCanceled(true);
        }
    }

    static boolean enabled() {
        return ClientConfig.bool(ClientConfig.TAB_MENU, true);
    }

    // ------------------------------------------------------------------------------------------ layout

    MenuPage page() {
        return pages.get(Math.max(0, Math.min(current, pages.size() - 1)));
    }

    void select(int index) {
        current = index;
        rebuildWidgets();
    }

    /** Makes the widgets again (after scrolling a list, or when the page's data changes). */
    public void rebuild() {
        rebuildWidgets();
    }

    public <T extends GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry> T add(T widget) {
        return addRenderableWidget(widget);
    }

    public Button button(Component label, int x, int y, int w, Runnable action) {
        return add(Button.builder(label, b -> action.run()).bounds(x, y, w, 16).build());
    }

    public EditBox field(int x, int y, int w, String value, Component hint, int max, java.util.function.Consumer<String> onChange) {
        EditBox box = new EditBox(font, x, y, w, 16, hint);
        box.setMaxLength(max);
        box.setValue(value);
        box.setHint(hint.copy().withStyle(Style.EMPTY.withColor(0x6E6458)));
        box.setResponder(onChange);
        return add(box);
    }

    /** Sends something done on a social page to the server (and gets a fresh snapshot back). */
    public static void act(String action, String a, String b) {
        PacketDistributor.sendToServer(new SocialActionPayload(action, a == null ? "" : a, b == null ? "" : b));
    }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 720);
        ph = Math.min(height - 16, 400);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        // the rail is as wide as its longest name needs (narrower on small screens, so the page gets the room)
        int widest = font.width(MenuStyle.title(Component.translatable("screen.beyonder.menu.title"))) + 16;
        for (MenuPage p : pages) {
            widest = Math.max(widest, font.width(MenuStyle.menu(p.title())) + 26);
        }
        widest = Math.max(widest, font.width(MenuStyle.menu(Component.translatable("menu.options"))) + 26);
        rail = Math.max(72, Math.min(100, widest));
        int step = Math.max(14, Math.min(19, (ph - 64) / pages.size()));
        for (int i = 0; i < pages.size(); i++) {
            int index = i;
            add(new RailButton(px + 8, py + 34 + i * step, rail - 10, pages.get(i).title(), i == current, () -> select(index)));
        }
        add(new RailButton(px + 8, py + ph - 26, rail - 10, Component.translatable("menu.options"), false,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
        MenuPage page = page();
        page.place(this, px + rail + 8, py + 30, pw - rail - 16, ph - 38);
        page.init();
        seenSocial = ClientInbox.socialVersion();
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks % 40 == 1) {
            act("refresh", "", "");
        }
        MenuPage page = page();
        page.tick();
        if (page.social() && ClientInbox.socialVersion() != seenSocial && !(getFocused() instanceof EditBox)) {
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0xA0050308);
        MenuStyle.panel(g, px, py, pw, ph);
        // the title over the rail, and the page's over the page
        g.drawString(font, MenuStyle.title(Component.translatable("screen.beyonder.menu.title")), px + 12, py + 11, MenuStyle.BRASS_HI, true);
        g.fill(px + rail, py + 8, px + rail + 1, py + ph - 8, 0x805A4428);
        MenuPage page = page();
        g.drawString(font, MenuStyle.title(page.title()), px + rail + 8, py + 11, MenuStyle.PARCHMENT, true);
        MenuStyle.rule(g, px + rail + 8, py + 24, pw - rail - 16);
        Component hint = Component.translatable("screen.beyonder.menu.close_hint", minecraft.options.keyPlayerList.getTranslatedKeyMessage());
        g.drawString(font, hint, px + pw - 8 - font.width(hint), py + 11, MenuStyle.FADED, false);
        page.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean typing = getFocused() instanceof EditBox box && box.isFocused();
        if (minecraft.options.keyPlayerList.matches(keyCode, scanCode) && (!typing || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_TAB)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        return page().mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return page().mouseDragged(mx, my, button, dx, dy) || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        page().mouseReleased(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        return page().mouseScrolled(mx, my, scrollX, scrollY) || super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A page's name down the rail: parchment, gold with a brass diamond when it's the open one. */
    static final class RailButton extends AbstractButton {
        private final boolean selected;
        private final Runnable action;

        RailButton(int x, int y, int w, Component label, boolean selected, Runnable action) {
            super(x, y, w, 17, label.copy().withStyle(Style.EMPTY.withFont(MenuTheme.MENU_FONT)));
            this.selected = selected;
            this.action = action;
        }

        @Override
        public void onPress() {
            action.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean hot = isHoveredOrFocused();
            if (selected || hot) {
                g.fill(getX(), getY(), getX() + width, getY() + height, selected ? 0x60402A1C : 0x30402A1C);
                g.fill(getX(), getY(), getX() + 1, getY() + height, selected ? MenuStyle.BRASS_HI : MenuStyle.BRASS);
            }
            if (selected) {
                MenuStyle.diamond(g, getX() + 7, getY() + height / 2, 2, MenuStyle.BRASS_HI);
            }
            int colour = selected ? MenuStyle.BRASS_HI : hot ? 0xFFF5E8C8 : MenuStyle.PARCHMENT;
            g.drawString(Minecraft.getInstance().font, getMessage(), getX() + 14, getY() + (height - 8) / 2, colour, selected);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
