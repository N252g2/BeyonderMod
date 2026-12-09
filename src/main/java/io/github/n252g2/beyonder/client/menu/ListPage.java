package io.github.n252g2.beyonder.client.menu;

import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A social page: a few controls along the top (fields and buttons), then a scrolling list of rows (section
 * headings, people with their status and the buttons that apply to them, notes). Rebuilt whenever a new
 * snapshot comes in, so the buttons always match what the server says.
 */
public abstract class ListPage extends MenuPage {
    protected static final int ROW = 18;

    protected record Action(Component label, int width, Runnable run) {
    }

    protected static final class Row {
        Component text = Component.empty();
        Component detail = Component.empty();
        int colour = MenuStyle.PARCHMENT;
        boolean heading;
        int dot; // 0 none, 1 online, 2 offline
        float bar = -1; // health, 0..1, or -1
        final List<Action> actions = new ArrayList<>();
    }

    protected final List<Row> rows = new ArrayList<>();
    private int scroll;
    private int listTop;

    @Override
    public boolean social() {
        return true;
    }

    /** How tall the controls along the top are. */
    protected abstract int controls(SocialSnapshotPayload s, int top);

    /** Fills {@link #rows} from the snapshot. */
    protected abstract void build(SocialSnapshotPayload s);

    protected Row heading(Component text) {
        Row r = new Row();
        r.text = text;
        r.heading = true;
        r.colour = MenuStyle.BRASS_HI;
        rows.add(r);
        return r;
    }

    protected Row note(Component text) {
        Row r = new Row();
        r.text = text;
        r.colour = MenuStyle.FADED;
        rows.add(r);
        return r;
    }

    /** A longer note, wrapped over as many rows as it needs. */
    protected void paragraph(Component text, int colour) {
        for (var line : MenuStyle.font().getSplitter().splitLines(text, Math.max(60, w - 16), net.minecraft.network.chat.Style.EMPTY)) {
            Row r = note(Component.literal(line.getString()));
            r.colour = colour;
        }
    }

    protected Row person(SocialSnapshotPayload.Person p, Component detail) {
        Row r = new Row();
        Component name = Component.literal(p.shownName());
        if (!p.tag().isEmpty()) {
            name = Component.literal(p.shownName() + " ").append(Component.literal("[" + p.tag() + "]").withColor(0xA8C888));
        }
        r.text = name;
        r.detail = detail;
        r.dot = p.online() ? 1 : 2;
        r.colour = p.online() ? MenuStyle.PARCHMENT : MenuStyle.FADED;
        rows.add(r);
        return r;
    }

    protected static Action action(String key, int width, Runnable run) {
        return new Action(Component.translatable(key), width, run);
    }

    /** Where someone is, in words: the dimension's name, or offline. */
    protected static Component where(SocialSnapshotPayload.Person p) {
        if (!p.online()) {
            return Component.translatable("screen.beyonder.menu.offline");
        }
        String dim = p.dimension();
        String key = switch (dim) {
            case "minecraft:overworld" -> "screen.beyonder.menu.dim.overworld";
            case "minecraft:the_nether" -> "screen.beyonder.menu.dim.nether";
            case "minecraft:the_end" -> "screen.beyonder.menu.dim.end";
            default -> "";
        };
        return key.isEmpty() ? Component.translatable("screen.beyonder.menu.online_in", dim)
                : Component.translatable("screen.beyonder.menu.online_in", Component.translatable(key));
    }

    @Override
    public void init() {
        rows.clear();
        SocialSnapshotPayload s = ClientInbox.social();
        int used = controls(s, y);
        listTop = y + used + (used > 0 ? 6 : 0);
        build(s);
        int visible = Math.max(1, (y + h - listTop - 4) / ROW);
        scroll = Math.max(0, Math.min(scroll, rows.size() - visible));
        for (int i = scroll; i < Math.min(rows.size(), scroll + visible); i++) {
            Row r = rows.get(i);
            int ry = listTop + 2 + (i - scroll) * ROW;
            int bx = x + w - 6;
            for (int a = r.actions.size() - 1; a >= 0; a--) {
                Action act = r.actions.get(a);
                bx -= act.width();
                screen.button(act.label(), bx, ry + 1, act.width(), act.run());
                bx -= 3;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuStyle.inset(g, x, listTop, w, y + h - listTop);
        int visible = Math.max(1, (y + h - listTop - 4) / ROW);
        for (int i = scroll; i < Math.min(rows.size(), scroll + visible); i++) {
            Row r = rows.get(i);
            int ry = listTop + 2 + (i - scroll) * ROW;
            if (r.heading) {
                g.drawString(MenuStyle.font(), MenuStyle.menu(r.text), x + 6, ry + 5, r.colour, false);
                g.fill(x + 6, ry + ROW - 2, x + w - 6, ry + ROW - 1, 0x605A4428);
                continue;
            }
            if (!r.actions.isEmpty() && (i - scroll) % 2 == 0) {
                g.fill(x + 1, ry, x + w - 1, ry + ROW, 0x18FFFFFF);
            }
            int tx = x + 8;
            if (r.dot != 0) {
                MenuStyle.diamond(g, tx + 2, ry + 9, 2, r.dot == 1 ? MenuStyle.GREEN : 0xFF5A5048);
                tx += 10;
            }
            // the text stops short of the row's buttons (trimmed with an ellipsis when it must be)
            int limit = x + w - 8;
            for (Action a : r.actions) {
                limit -= a.width() + 3;
            }
            var font = MenuStyle.font();
            if (tx + font.width(r.text) > limit) {
                MenuStyle.text(g, trim(r.text.getString(), limit - tx), tx, ry + 5, r.colour);
                continue;
            }
            MenuStyle.text(g, r.text, tx, ry + 5, r.colour);
            int after = tx + font.width(r.text) + 8;
            if (r.bar >= 0 && after + 50 <= limit) {
                MenuStyle.bar(g, after, ry + 7, 50, 3, r.bar, 0xFFC04040);
                after += 58;
            }
            if (after < limit - 12) {
                String detail = r.detail.getString();
                MenuStyle.text(g, font.width(detail) > limit - after ? trim(detail, limit - after) : detail, after, ry + 5, MenuStyle.FADED);
            }
        }
        if (rows.size() > visible) {
            int track = y + h - listTop - 4;
            int thumb = Math.max(10, track * visible / rows.size());
            int ty = listTop + 2 + (track - thumb) * scroll / Math.max(1, rows.size() - visible);
            g.fill(x + w - 3, ty, x + w - 1, ty + thumb, MenuStyle.BRASS);
        }
    }

    /** Text cut to a width, ending in an ellipsis. */
    protected static String trim(String text, int width) {
        var font = MenuStyle.font();
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))).stripTrailing() + "…";
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (!inside(mx, my)) {
            return false;
        }
        int before = scroll;
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 2);
        if (scroll != before) {
            screen.rebuild();
        }
        return true;
    }
}
