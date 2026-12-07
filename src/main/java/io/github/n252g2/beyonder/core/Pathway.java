package io.github.n252g2.beyonder.core;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * The pathways of the Beyonder world. Each lists the English names of its Sequences from 9 (the
 * first potion) down to 0; the names shown in game come from the lang file
 * ({@code pathway.beyonder.<id>.<sequence>}), with these as the fallback.
 *
 * <p>Adding a pathway: add a constant here, its lang lines, its potions and formulas, and a
 * powers class beside {@link io.github.n252g2.beyonder.pathway.seer.SeerPathway}. See
 * docs/ARCHITECTURE.md.
 */
public enum Pathway {
    NONE("none", 0xA0A4AC, List.of(), Pathway.MORTAL, Pathway.MORTAL),
    SEER("seer", 0x8FA8FF, List.of("Seer", "Clown", "Magician", "Faceless", "Marionettist", "Bizarro Sorcerer",
            "Scholar of Yore", "Miracle Invoker", "Attendant of Mysteries", "Fool"), 7, 9);

    /** Sequence value meaning "not a Beyonder". */
    public static final int MORTAL = 10;

    private final String id;
    private final int color;
    private final List<String> sequenceNames; // index 0 = Sequence 9
    private final int lowestImplemented;
    private final int spiritVisionFrom;

    Pathway(String id, int color, List<String> sequenceNames, int lowestImplemented, int spiritVisionFrom) {
        this.id = id;
        this.color = color;
        this.sequenceNames = sequenceNames;
        this.lowestImplemented = lowestImplemented;
        this.spiritVisionFrom = spiritVisionFrom;
    }

    public String id() {
        return id;
    }

    /** The pathway's colour (RGB), for anything that tells pathways apart at a glance. */
    public int color() {
        return color;
    }

    /** True when at least its first potion exists, so players can walk it. */
    public boolean playable() {
        return lowestImplemented <= 9;
    }

    /** The lowest Sequence (most advanced) that has a potion in the game so far. */
    public int lowestImplemented() {
        return lowestImplemented;
    }

    /** Whether a Beyonder of this pathway at this Sequence can open their Spirit Vision. */
    public boolean hasSpiritVision(int sequence) {
        return this != NONE && sequence <= spiritVisionFrom;
    }

    /** The English name of a Sequence, or "Mortal". For logs and fallbacks; players see {@link #sequenceName}. */
    public String sequenceNameEnglish(int sequence) {
        int index = 9 - sequence;
        return index >= 0 && index < sequenceNames.size() ? sequenceNames.get(index) : "Mortal";
    }

    /** The name of a Sequence of this pathway, as the player's language has it. */
    public Component sequenceName(int sequence) {
        if (sequence >= MORTAL || this == NONE) {
            return Component.translatable("pathway.beyonder.mortal");
        }
        return Component.translatableWithFallback("pathway.beyonder." + id + "." + sequence, sequenceNameEnglish(sequence));
    }

    /** The pathway's own name: that of its first Sequence ("the Seer pathway"). */
    public Component displayName() {
        return sequenceName(9);
    }

    /** How to digest a Sequence's potion by acting, shown when it is reached (empty if none written yet). */
    public Component actingHint(int sequence) {
        return Component.translatableWithFallback("acting.beyonder." + id + "." + sequence, "");
    }

    public static Pathway byId(String id) {
        for (Pathway p : values()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return NONE;
    }

    /** The ids of the pathways players can be set to (for commands), plus "none". */
    public static List<String> playableIds() {
        return Arrays.stream(values()).filter(p -> p == NONE || p.playable()).map(Pathway::id).toList();
    }
}
