package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.AbilityKind;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * How a power looks in a slot (the ability bar and the Tab menu's Powers page): its kind as a small
 * glyph in the kind's colour (a blade for attack, a shield for defence, a cross for healing, an eye for
 * utility), two letters of its name, and a line of its pathway's colour along the bottom.
 */
public final class AbilitySlots {
    private static final String[] ATTACK = {
        "......#",
        ".....#.",
        "....#..",
        "#..#...",
        ".##....",
        ".##....",
        "#..#...",
    };
    private static final String[] DEFENCE = {
        "#######",
        "#ooooo#",
        "#ooooo#",
        "#ooooo#",
        ".#ooo#.",
        "..#o#..",
        "...#...",
    };
    private static final String[] HEALING = {
        "..###..",
        "..###..",
        "#######",
        "#######",
        "#######",
        "..###..",
        "..###..",
    };
    private static final String[] UTILITY = {
        "...#...",
        "..#.#..",
        ".#...#.",
        "#..#..#",
        ".#...#.",
        "..#.#..",
        "...#...",
    };

    private AbilitySlots() {}

    /** A power drawn into a square of the given size (16 or more) at x, y. */
    public static void draw(GuiGraphics g, Font font, Ability ability, int x, int y, int size) {
        AbilityKind kind = ability.kind();
        int scale = size >= 24 ? 2 : 1;
        glyph(g, kind, x + size - 7 * scale - 1, y + 1, scale, kind.colour());
        String letters = initials(ability.displayName().getString());
        int tx = x + (size - font.width(letters)) / 2;
        int ty = y + size - 9 - (size >= 24 ? 2 : 0);
        g.drawString(font, letters, tx, ty, 0xFFE6DCC6, true);
        g.fill(x + 1, y + size - 1, x + size - 1, y + size, 0xC0000000 | (ability.pathway().color() & 0xFFFFFF));
    }

    /** A kind's glyph alone (for headings), at a pixel scale. */
    public static void glyph(GuiGraphics g, AbilityKind kind, int x, int y, int scale, int colour) {
        String[] rows = switch (kind) {
            case ATTACK -> ATTACK;
            case DEFENCE -> DEFENCE;
            case HEALING -> HEALING;
            case UTILITY -> UTILITY;
        };
        int dim = 0xFF000000 | ((colour >> 1) & 0x7F7F7F);
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                char ch = rows[r].charAt(c);
                if (ch != '.') {
                    g.fill(x + c * scale, y + r * scale, x + (c + 1) * scale, y + (r + 1) * scale, ch == 'o' ? dim : colour);
                }
            }
        }
    }

    /** Two letters for a power: the first letters of its main words ("Card Throw" CT), or the first two. */
    static String initials(String name) {
        StringBuilder out = new StringBuilder();
        for (String word : name.split("[\\s-]+")) {
            if (word.isEmpty() || (out.length() > 0 && (word.equalsIgnoreCase("of") || word.equalsIgnoreCase("to")
                    || word.equalsIgnoreCase("the")))) {
                continue;
            }
            out.append(word.charAt(0));
            if (out.length() == 2) {
                break;
            }
        }
        if (out.length() < 2 && name.length() >= 2) {
            return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1, 2).toLowerCase(Locale.ROOT);
        }
        return out.toString().toUpperCase(Locale.ROOT);
    }
}
