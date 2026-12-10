package io.github.n252g2.beyonder.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * What a character looks like: a small set of choices the client turns into a skin. Stored and sent
 * as an int array, one entry per {@link Slot}.
 */
public final class Appearance {
    public enum Slot {
        SKIN("Skin tone", List.of("Porcelain", "Fair", "Rose", "Olive", "Tan", "Bronze", "Brown", "Deep")),
        EYES("Eyes", List.of("Grey", "Blue", "Green", "Hazel", "Brown", "Dark", "Amber", "Violet")),
        BROWS("Brows", List.of("Straight", "Arched", "Heavy", "None")),
        HAIR("Hair", List.of("Short and neat", "Side parting", "Slicked back", "Tousled", "Curly",
                "Bob", "Long, tied back", "Long and loose", "Close-cropped")),
        HAIR_COLOR("Hair colour", List.of("Black", "Dark brown", "Brown", "Chestnut", "Auburn", "Copper",
                "Fair", "Platinum", "Grey", "White")),
        FACIAL_HAIR("Facial hair", List.of("None", "Stubble", "Moustache", "Mutton chops", "Full beard")),
        BUILD("Build", List.of("Broad", "Slender")),
        CLOTHES("Clothes", List.of("Charcoal", "Navy", "Brown", "Burgundy", "Bottle green")),
        // added after the first characters were saved, so it goes last in storage; ORDER shows it by the eyes
        EYE_SHAPE("Eye shape", List.of("Classic", "Bright", "Lashed", "Soft", "Narrow")),
        // how the character carries themselves: every animation follows it (see anim.Bearing)
        BEARING("Bearing", List.of("Natural", "Gentleman", "Lady", "Dockhand", "Scholar"));

        private final String label;
        private final List<String> options;

        Slot(String label, List<String> options) {
            this.label = label;
            this.options = options;
        }

        /** The choice's name, as the player's language has it (English if no translation). */
        public Component label() {
            return Component.translatableWithFallback("appearance.beyonder." + key(), label);
        }

        /** One option's name. Options are stored by index, so their order never changes. */
        public Component option(int index) {
            return Component.translatableWithFallback("appearance.beyonder." + key() + "." + index, options.get(index));
        }

        /** The English names, for the lang file generator and logs. */
        public List<String> optionsEnglish() {
            return options;
        }

        public String labelEnglish() {
            return label;
        }

        private String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public int count() {
            return options.size();
        }
    }

    public static final int SIZE = Slot.values().length;

    /** The order the creator lists the choices in. */
    public static final List<Slot> ORDER = List.of(Slot.SKIN, Slot.EYES, Slot.EYE_SHAPE, Slot.BROWS, Slot.HAIR,
            Slot.HAIR_COLOR, Slot.FACIAL_HAIR, Slot.BUILD, Slot.CLOTHES, Slot.BEARING);

    private Appearance() {}

    public static int[] defaults() {
        return new int[] {1, 0, 0, 0, 1, 0, 0, 0, 0, 0};
    }

    public static int[] random(RandomSource random) {
        int[] a = new int[SIZE];
        for (Slot s : Slot.values()) {
            a[s.ordinal()] = random.nextInt(s.count());
        }
        a[Slot.BEARING.ordinal()] = 0; // a look, not a manner: everyone starts Natural and picks a bearing themselves
        return a;
    }

    /** Clamps every choice into range (the server never trusts a client's numbers). */
    public static int[] sanitize(int[] in) {
        int[] out = defaults();
        if (in == null) {
            return out;
        }
        for (Slot s : Slot.values()) {
            int i = s.ordinal();
            if (i < in.length) {
                out[i] = Math.floorMod(in[i], s.count());
            }
        }
        return out;
    }

    public static int get(int[] appearance, Slot slot) {
        return slot.ordinal() < appearance.length ? Math.floorMod(appearance[slot.ordinal()], slot.count()) : 0;
    }

    public static boolean slim(int[] appearance) {
        return get(appearance, Slot.BUILD) == 1;
    }

    /** What the skin depends on (everything but the bearing, which only moves it). */
    public static String key(int[] appearance) {
        int[] a = sanitize(appearance);
        a[Slot.BEARING.ordinal()] = 0;
        return Arrays.toString(a);
    }

    public static int bearing(int[] appearance) {
        return get(appearance, Slot.BEARING);
    }
}
