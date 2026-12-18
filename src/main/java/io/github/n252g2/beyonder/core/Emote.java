package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.anim.Bearing;
import io.github.n252g2.beyonder.anim.Fidget;
import java.util.Locale;

/**
 * Gestures a player can make on purpose (/emote, or hold H for the emote wheel), each done in their
 * bearing's manner: a Gentleman bows low with a hand to his heart, a Lady curtsies, a Dockhand knuckles
 * his brow. The server only passes them on (PlayerAnim.EMOTE, the emote as its variant); the body
 * animator plays them as fidgets, so they fade out if the player walks off or draws a weapon.
 */
public enum Emote {
    BOW, WAVE, SALUTE, SHRUG, POINT, CLAP, CHEER, THINK;

    /** How soon the same player may make another (ticks). */
    public static final int COOLDOWN = 20;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String key() {
        return "emote.beyonder." + id();
    }

    public static Emote byId(int ordinal) {
        Emote[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    public static Emote byName(String name) {
        for (Emote e : values()) {
            if (e.id().equals(name)) {
                return e;
            }
        }
        return null;
    }

    /** The gesture this emote is in a bearing's manner. */
    public Fidget fidget(Bearing bearing) {
        return switch (this) {
            case BOW -> switch (bearing) {
                case GENTLEMAN -> Fidget.BOW_GENTLEMAN;
                case LADY -> Fidget.CURTSY;
                case DOCKHAND -> Fidget.NOD_KNUCKLE;
                case SCHOLAR -> Fidget.BOW_SCHOLAR;
                default -> Fidget.BOW;
            };
            case WAVE -> switch (bearing) {
                case LADY -> Fidget.WAVE_SMALL;
                case DOCKHAND -> Fidget.WAVE_BIG;
                default -> Fidget.WAVE;
            };
            case SALUTE -> bearing == Bearing.GENTLEMAN ? Fidget.TIP_HAT : bearing == Bearing.DOCKHAND ? Fidget.NOD_KNUCKLE : Fidget.SALUTE;
            case SHRUG -> Fidget.SHRUG;
            case POINT -> Fidget.POINT;
            case CLAP -> Fidget.CLAP;
            case CHEER -> Fidget.CHEER;
            case THINK -> bearing == Bearing.SCHOLAR ? Fidget.PONDER : Fidget.CHIN_RUB;
        };
    }
}
