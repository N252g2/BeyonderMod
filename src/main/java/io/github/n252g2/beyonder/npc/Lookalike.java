package io.github.n252g2.beyonder.npc;

import io.github.n252g2.beyonder.core.Appearance;

/** Something drawn and animated like a player's character: it has a look (an {@link Appearance} array). */
public interface Lookalike {
    int[] look();

    /** Reads a look stored as "a,b,c,..." (as synced and saved). */
    static int[] parse(String key) {
        if (key == null || key.isEmpty()) {
            return Appearance.defaults();
        }
        String[] parts = key.split(",");
        int[] a = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                a[i] = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException e) {
                a[i] = 0;
            }
        }
        return Appearance.sanitize(a);
    }

    static String key(int[] appearance) {
        int[] a = Appearance.sanitize(appearance);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            b.append(i == 0 ? "" : ",").append(a[i]);
        }
        return b.toString();
    }
}
