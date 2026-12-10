package io.github.n252g2.beyonder.stats;

import net.minecraft.network.chat.Component;

/**
 * The four trained stats. Each grows by doing it: Strength by landing melee hits, Stamina by spending
 * stamina, Fortitude by taking damage, Agility by sprinting (see {@link PlayerStats}).
 */
public enum Stat {
    STRENGTH("strength", 0xFFC8503C),
    STAMINA("stamina", 0xFF8FBF5A),
    FORTITUDE("fortitude", 0xFFC9A23A),
    AGILITY("agility", 0xFF5AB8C0);

    private final String id;
    private final int colour;

    Stat(String id, int colour) {
        this.id = id;
        this.colour = colour;
    }

    public String id() {
        return id;
    }

    /** ARGB, for the stat's bar and name. */
    public int colour() {
        return colour;
    }

    public Component title() {
        return Component.translatable("stat.beyonder." + id);
    }

    public static Stat byId(String id) {
        for (Stat s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return null;
    }
}
