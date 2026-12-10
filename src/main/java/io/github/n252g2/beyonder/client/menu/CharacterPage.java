package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Corruption;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.CharacterSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.SetBearingPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The skill tree: your pathway as a ladder of its ten Sequences, from 9 at the foot to 0 at the top.
 * Those behind you are filled in brass, your own glows in the pathway's colour with how far its potion
 * is digested, the ones ahead are outlined (or dim where the game doesn't reach yet). Pick one to see its
 * powers (with their Spirituality cost and cooldown) and, for your own, how to act it out. Above: your
 * Spirituality, loss of control and trial life; below: the corruption track and its gifts, once you
 * have any. Mortals see the 22 pathways and how to begin.
 */
public final class CharacterPage extends MenuPage {
    private static int selected = -1;
    private final List<int[]> nodes = new ArrayList<>(); // sequence, y
    private int ladderWidth = 160, detailScroll, detailHeight;
    private final int[] bearingBox = new int[4];
    private int bearingNow;
    private final int[] detailsBox = new int[4];

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.character");
    }

    private BeyonderSyncPayload me() {
        return mc.player == null ? null : ClientInbox.get(mc.player.getId());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        BeyonderSyncPayload me = me();
        Pathway pathway = me == null ? Pathway.NONE : Pathway.byId(me.pathway());
        int top = y + 2;
        CharacterSyncPayload character = mc.player == null ? null : ClientInbox.character(mc.player.getId());
        int nameEnd = x;
        if (character != null && character.created()) {
            MenuStyle.heading(g, Component.literal(character.name()), x, top);
            nameEnd = x + font().width(MenuStyle.title(Component.literal(character.name()))) + 6;
            Component background = Component.translatable("background.beyonder." + character.background());
            MenuStyle.text(g, background, nameEnd, top + 2, MenuStyle.FADED);
            nameEnd += font().width(background) + 8;
            // the bearing: click to change how the character carries themselves (right click goes back)
            int bearing = Appearance.bearing(character.appearance());
            Component label = Component.translatable("screen.beyonder.menu.bearing", Appearance.Slot.BEARING.option(bearing));
            int lw = font().width(label);
            boolean hover = mouseX >= nameEnd && mouseX < nameEnd + lw && mouseY >= top && mouseY < top + 11;
            MenuStyle.text(g, label, nameEnd, top + 2, hover ? MenuStyle.BRASS_HI : MenuStyle.BRASS);
            bearingBox[0] = nameEnd;
            bearingBox[1] = top;
            bearingBox[2] = nameEnd + lw;
            bearingBox[3] = top + 11;
            bearingNow = bearing;
            nameEnd += lw + 8;
            if (hover) {
                g.renderTooltip(font(), font().split(Component.translatable("screen.beyonder.bearing.hint." + bearing), 200), mouseX, mouseY + 12);
            }
        } else {
            bearingBox[2] = bearingBox[0];
        }
        if (me == null || pathway == Pathway.NONE || me.sequence() >= Pathway.MORTAL) {
            mortal(g, top + 18);
            return;
        }
        int cur = me.sequence();
        if (selected < 0 || selected > 9) {
            selected = cur;
        }
        // the trial life (or the monster) at the end of the name line, or under it when the line is full
        int ry = top + 16;
        Component lives = Component.translatable(me.corrupted() ? "screen.beyonder.menu.monster" : "screen.beyonder.menu.trial_lives", me.trialLives());
        int livesColour = me.corrupted() ? MenuStyle.RED : MenuStyle.PARCHMENT;
        boolean livesUp = nameEnd + font().width(lives) <= x + w;
        if (livesUp) {
            MenuStyle.text(g, lives, x + w - font().width(lives), top + 2, livesColour);
        }
        // Spirituality and loss of control on one line, the bars taking what room is left; on a narrow
        // page, loss of control (and the trial life, if it didn't fit above) goes on a line of its own
        Component spiritLabel = Component.translatable("screen.beyonder.menu.spirituality");
        Component controlLabel = Component.translatable("screen.beyonder.menu.control");
        String amount = Math.round(me.spirituality()) + " / " + Math.round(me.maxSpirituality());
        int spiritFixed = font().width(spiritLabel) + 6 + 6 + font().width(amount);
        int controlFixed = font().width(controlLabel) + 6;
        int livesFixed = livesUp ? 0 : 12 + font().width(lives);
        boolean oneLine = w - (spiritFixed + 12 + controlFixed + livesFixed) >= 50 + 30;
        int spiritBar, controlBar;
        if (oneLine) {
            int bars = w - (spiritFixed + 12 + controlFixed + livesFixed);
            spiritBar = Math.min(90, bars * 3 / 5);
            controlBar = Math.min(60, bars - spiritBar);
        } else {
            spiritBar = Math.max(20, Math.min(90, w - spiritFixed));
            controlBar = Math.max(20, Math.min(60, w - controlFixed - livesFixed));
        }
        int rx = x;
        MenuStyle.text(g, spiritLabel, rx, ry, MenuStyle.FADED);
        rx += font().width(spiritLabel) + 6;
        MenuStyle.bar(g, rx, ry + 1, spiritBar, 5, me.maxSpirituality() <= 0 ? 0 : me.spirituality() / me.maxSpirituality(), 0xFF6A8CD8);
        rx += spiritBar + 6;
        MenuStyle.text(g, amount, rx, ry, MenuStyle.PARCHMENT);
        if (oneLine) {
            rx += font().width(amount) + 12;
        } else {
            ry += 11;
            rx = x;
        }
        MenuStyle.text(g, controlLabel, rx, ry, MenuStyle.FADED);
        rx += font().width(controlLabel) + 6;
        MenuStyle.bar(g, rx, ry + 1, controlBar, 5, me.lossOfControl() / 100.0F, 0xFFB03838);
        if (!livesUp) {
            MenuStyle.text(g, lives, x + w - font().width(lives), ry, livesColour);
        }
        int ladderTop = ry + 16;

        ladderWidth = ladderWidth(pathway);
        ladder(g, pathway, cur, me.digestion(), ladderTop, mouseX, mouseY);
        details(g, pathway, cur, me, x + ladderWidth + 10, ladderTop, w - ladderWidth - 10);
    }

    static net.minecraft.client.gui.Font font() {
        return MenuStyle.font();
    }

    /** As wide as the pathway's longest Sequence name needs, leaving the details at least half the page. */
    private int ladderWidth(Pathway p) {
        int widest = 0;
        for (int s = 0; s <= 9; s++) {
            widest = Math.max(widest, font().width(MenuStyle.menu(Component.literal(s + "  ").append(p.sequenceName(s)))));
        }
        return Math.max(100, Math.min(Math.min(170, w / 2), widest + 26));
    }

    private void ladder(GuiGraphics g, Pathway p, int cur, float digestion, int top, int mouseX, int mouseY) {
        nodes.clear();
        int bottom = y + h - 10;
        float step = Math.max(12.0F, (bottom - top - 8) / 9.0F);
        int nx = x + 10;
        int lw = ladderWidth;
        int colour = 0xFF000000 | p.color();
        long t = net.minecraft.Util.getMillis();
        for (int s = 9; s >= 0; s--) {
            int ny = Math.round(bottom - (9 - s) * step);
            nodes.add(new int[] {s, ny});
            if (s > 0) { // the line up to the next Sequence
                int upper = Math.round(bottom - (9 - s + 1) * step);
                g.fill(nx, upper + 4, nx + 1, ny - 4, s > cur ? MenuStyle.BRASS : 0x503A2C1C);
            }
            boolean reached = s >= cur, mine = s == cur, inGame = s >= p.lowestImplemented();
            boolean hover = mouseX >= x && mouseX < x + lw && Math.abs(mouseY - ny) <= step / 2;
            if (s == selected || hover) {
                g.fill(x, ny - 6, x + lw, ny + 7, s == selected ? 0x50402A1C : 0x28402A1C);
            }
            if (mine) {
                float pulse = 0.5F + 0.5F * Mth.sin(t / 300.0F);
                MenuStyle.diamond(g, nx, ny, 6, (Math.round(60 + 80 * pulse) << 24) | (p.color() & 0xFFFFFF));
                MenuStyle.diamond(g, nx, ny, 4, colour);
            } else if (reached) {
                MenuStyle.diamond(g, nx, ny, 4, MenuStyle.BRASS_HI);
            } else {
                MenuStyle.diamond(g, nx, ny, 4, inGame ? MenuStyle.BRASS : 0xFF3A2C1C);
                MenuStyle.diamond(g, nx, ny, 2, 0xFF120D16);
            }
            Component name = p.sequenceName(s);
            int textColour = mine ? (0xFF000000 | p.color()) : reached ? MenuStyle.PARCHMENT : inGame ? 0xFFB8A888 : 0xFF5A5048;
            Component label = MenuStyle.menu(Component.literal(s + "  ").append(name));
            int room = lw - 24;
            if (font().width(label) > room) { // cut short with an ellipsis rather than run under the details
                String plain = s + "  " + name.getString();
                while (plain.length() > 3 && font().width(MenuStyle.menu(Component.literal(plain + "…"))) > room) {
                    plain = plain.substring(0, plain.length() - 1);
                }
                label = MenuStyle.menu(Component.literal(plain.stripTrailing() + "…"));
            }
            g.drawString(font(), label, nx + 12, ny - 4, textColour, false);
            if (mine) {
                MenuStyle.bar(g, nx + 12, ny + 6, lw - 28, 2, digestion / 100.0F, colour);
            }
        }
    }

    /**
     * The chosen Sequence: its powers, and for your own how to act it out; then the corruption track.
     * Scrolls (mouse wheel) when it runs longer than the panel.
     */
    private void details(GuiGraphics g, Pathway p, int cur, BeyonderSyncPayload me, int dx, int dy, int dw) {
        int boxTop = dy - 4, boxBottom = y + h;
        MenuStyle.inset(g, dx - 6, boxTop, dw + 6, boxBottom - boxTop);
        detailsBox[0] = dx - 6;
        detailsBox[1] = boxTop;
        detailsBox[2] = dx + dw;
        detailsBox[3] = boxBottom;
        int view = boxBottom - 2 - dy;
        detailScroll = Math.max(0, Math.min(detailScroll, detailHeight - view));
        int tw = dw - 8; // text width, clear of the scroll bar
        g.enableScissor(dx - 6, boxTop + 1, dx + dw, boxBottom - 1);
        int ly = dy - detailScroll;
        int s = selected;
        MenuStyle.heading(g, p.sequenceName(s), dx, ly);
        Component status;
        int statusColour = MenuStyle.FADED;
        if (s == cur) {
            status = Component.translatable("screen.beyonder.menu.seq.current", s, Math.round(me.digestion()));
            statusColour = 0xFF000000 | p.color();
        } else if (s > cur) {
            status = Component.translatable("screen.beyonder.menu.seq.reached", s);
        } else if (s < p.lowestImplemented()) {
            status = Component.translatable("screen.beyonder.menu.seq.unwritten", s);
        } else {
            status = Component.translatable(s == cur - 1 ? "screen.beyonder.menu.seq.next" : "screen.beyonder.menu.seq.ahead", s);
        }
        ly = MenuStyle.paragraph(g, status, dx, ly + 14, tw, statusColour) + 6;
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.powers"), dx, ly, MenuStyle.BRASS_HI);
        ly += 12;
        boolean any = false;
        for (Ability a : Abilities.all()) {
            if (a.pathway() != p || a.sequence() != s) {
                continue;
            }
            any = true;
            MenuStyle.diamond(g, dx + 3, ly + 3, 2, s >= cur ? MenuStyle.BRASS_HI : MenuStyle.BRASS);
            Component name = a.displayName();
            MenuStyle.text(g, name, dx + 10, ly, s >= cur ? MenuStyle.PARCHMENT : 0xFFB8A888);
            Component cost = Component.translatable("screen.beyonder.menu.cost", Math.round(a.cost()), Math.round(a.cooldownTicks() / 20.0F));
            int costW = font().width(cost);
            if (dx + 10 + font().width(name) + 8 + costW > dx + tw) {
                ly += 10; // no room beside the name: under it
            }
            MenuStyle.text(g, cost, dx + tw - costW, ly, MenuStyle.FADED);
            ly += 11;
        }
        if (!any) {
            ly = MenuStyle.paragraph(g, Component.translatable(s < p.lowestImplemented() ? "screen.beyonder.menu.powers.unwritten"
                    : "screen.beyonder.menu.powers.none"), dx + 10, ly, tw - 10, MenuStyle.FADED) + 1;
        }
        if (s == cur) {
            Component hint = p.actingHint(s);
            if (!hint.getString().isEmpty()) {
                ly += 6;
                MenuStyle.text(g, Component.translatable("screen.beyonder.menu.acting"), dx, ly, MenuStyle.BRASS_HI);
                ly = MenuStyle.paragraph(g, hint, dx, ly + 12, tw, MenuStyle.PARCHMENT);
            }
        }
        if (me.corruption() > 0.0F || me.corrupted()) {
            ly = corruption(g, me, dx, ly + 10, tw);
        }
        g.disableScissor();
        detailHeight = ly + detailScroll - dy;
        if (detailHeight > view) {
            int track = boxBottom - boxTop - 4;
            int thumb = Math.max(10, track * view / detailHeight);
            int ty = boxTop + 2 + (track - thumb) * detailScroll / Math.max(1, detailHeight - view);
            g.fill(dx + dw - 3, ty, dx + dw - 1, ty + thumb, MenuStyle.BRASS);
        }
    }

    /** The corruption track: the rank, a diamond for each rank, and the gifts so far. Returns the y below it. */
    private int corruption(GuiGraphics g, BeyonderSyncPayload me, int dx, int cy, int tw) {
        int rank = Corruption.rank(me.corruption());
        cy = MenuStyle.paragraph(g, Component.translatable("screen.beyonder.menu.corruption", Corruption.rankName(rank),
                Math.round(me.corruption())), dx, cy, tw, 0xFFC05050) + 2;
        int next = Math.round(Corruption.nextRankAt(rank));
        int px = dx;
        for (int r = 1; r <= Corruption.TOP_RANK; r++) {
            MenuStyle.diamond(g, px + 4, cy + 4, 4, r <= rank ? 0xFFB03030 : 0xFF3A1C1C);
            px += 12;
        }
        cy += 12;
        if (next > 0) {
            Component nextText = Component.translatable("screen.beyonder.menu.corruption.next", next);
            if (px + 4 + font().width(nextText) <= dx + tw) {
                MenuStyle.text(g, nextText, px + 4, cy - 12, MenuStyle.FADED);
            } else {
                cy = MenuStyle.paragraph(g, nextText, dx, cy, tw, MenuStyle.FADED);
            }
        }
        cy += 2;
        for (int r = 1; r <= rank; r++) {
            cy = MenuStyle.paragraph(g, Component.literal("• ").append(Corruption.gift(r)), dx, cy, tw, 0xFFD8A0A0);
        }
        return cy;
    }

    private void mortal(GuiGraphics g, int top) {
        int ly = MenuStyle.paragraph(g, Component.translatable("screen.beyonder.menu.mortal"), x, top, w, MenuStyle.PARCHMENT) + 8;
        MenuStyle.text(g, Component.translatable("screen.beyonder.menu.pathways"), x, ly, MenuStyle.BRASS_HI);
        ly += 14;
        int col = 0, colW = w / 3;
        for (Pathway p : Pathway.values()) {
            if (p == Pathway.NONE) {
                continue;
            }
            int cx = x + col * colW;
            MenuStyle.diamond(g, cx + 3, ly + 3, 2, 0xFF000000 | p.color());
            MenuStyle.text(g, p.displayName(), cx + 10, ly, p.playable() ? MenuStyle.PARCHMENT : MenuStyle.FADED);
            col++;
            if (col == 3) {
                col = 0;
                ly += 11;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= bearingBox[0] && mx < bearingBox[2] && my >= bearingBox[1] && my < bearingBox[3]) {
            int count = Appearance.Slot.BEARING.optionsEnglish().size();
            int next = Math.floorMod(bearingNow + (button == 1 ? -1 : 1), count);
            PacketDistributor.sendToServer(new SetBearingPayload(next));
            bearingNow = next;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        if (mx < x || mx > x + ladderWidth) {
            return false;
        }
        int best = -1;
        double bestD = 9;
        for (int[] n : nodes) {
            double d = Math.abs(my - n[1]);
            if (d < bestD) {
                bestD = d;
                best = n[0];
            }
        }
        if (best >= 0) {
            if (selected != best) {
                detailScroll = 0;
            }
            selected = best;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (mx >= detailsBox[0] && mx < detailsBox[2] && my >= detailsBox[1] && my < detailsBox[3]) {
            detailScroll = Math.max(0, detailScroll - (int) Math.signum(scrollY) * 20);
            return true;
        }
        if (mx >= x && mx < x + ladderWidth && inside(mx, my)) { // the wheel over the ladder steps through the Sequences
            int next = Math.max(0, Math.min(9, selected + (scrollY > 0 ? -1 : 1)));
            if (next != selected) {
                selected = next;
                detailScroll = 0;
            }
            return true;
        }
        return false;
    }
}
