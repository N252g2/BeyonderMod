package io.github.n252g2.beyonder.client;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.AbilityKind;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * How a power looks in a slot (the ability bar and the Tab menu's Powers page): its own icon, its kind as
 * a small glyph in the kind's colour (a blade for attack, a shield for defence, a cross for healing, an eye
 * for utility), and a line of its pathway's colour along the bottom.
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

    private static final Map<String, Optional<ResourceLocation>> ICONS = new HashMap<>();

    private AbilitySlots() {}

    /**
     * A power drawn into a square of the given size (16 or more) at x, y: its own icon (whole pixels: twice
     * the size from 32 up), its kind's glyph in the corner when there's room, and its pathway's colour along
     * the bottom. A power with no icon yet shows two letters of its name instead.
     */
    public static void draw(GuiGraphics g, Font font, Ability ability, int x, int y, int size) {
        AbilityKind kind = ability.kind();
        ResourceLocation icon = icon(ability);
        if (icon != null) {
            int px = size >= 32 ? 32 : 16;
            g.blit(icon, x + (size - px) / 2, y + (size - px) / 2, px, px, 0.0F, 0.0F, 16, 16, 16, 16);
            if (size >= 24) {
                glyph(g, kind, x + size - 8, y + 1, 1, kind.colour());
            }
        } else {
            int scale = size >= 24 ? 2 : 1;
            glyph(g, kind, x + size - 7 * scale - 1, y + 1, scale, kind.colour());
            String letters = initials(ability.displayName().getString());
            int tx = x + (size - font.width(letters)) / 2;
            int ty = y + size - 9 - (size >= 24 ? 2 : 0);
            g.drawString(font, letters, tx, ty, 0xFFE6DCC6, true);
        }
        g.fill(x + 1, y + size - 1, x + size - 1, y + size, 0xC0000000 | (ability.pathway().color() & 0xFFFFFF));
    }

    /** A power's icon (textures/gui/power/<id>.png, drawn by tools/gen_power_icons.py), or null if it has none. */
    public static ResourceLocation icon(Ability ability) {
        return ICONS.computeIfAbsent(ability.id(), id -> {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(Beyonder.MODID, "textures/gui/power/" + id + ".png");
            return Minecraft.getInstance().getResourceManager().getResource(loc).isPresent() ? Optional.of(loc) : Optional.empty();
        }).orElse(null);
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
