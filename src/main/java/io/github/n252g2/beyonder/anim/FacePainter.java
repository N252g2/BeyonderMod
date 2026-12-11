package io.github.n252g2.beyonder.anim;

/**
 * Paints a {@link Face} code onto a built character skin: the 8 x 8 face on the head's front, where
 * the eyes are two pixels wide on rows 5 and 6, the brows sit above them and the mouth is row 7.
 * Every change is a pixel-art redraw of those few pixels (a lid line, a moved iris, a dark open
 * mouth), never a blur. Hair and beards drawn over the face are left alone, though an open mouth
 * still shows through a beard.
 *
 * <p>Pixels are 0xAARRGGBB; {@code layer} says what drew each one: {@code kind << 16 | material << 8
 * | shade} (kinds below, materials as in CharacterSkins), -1 for nothing.</p>
 */
public final class FacePainter {
    /** Which part drew a pixel. */
    public static final int BASE = 0, EYES = 1, BROWS = 2, FACIAL = 3, HAIR = 4;
    /** The materials that matter here (CharacterSkins' numbering). */
    public static final int M_SKIN = 1, M_HAIR = 2, M_IRIS = 3, M_WHITE = 4, M_LASH = 5, M_LIP = 6, M_STUBBLE = 14;

    /** The colours a face is redrawn in, from the character's own palette. */
    public record Colors(int skin, int skinLight, int lid, int lash, int white, int lip, int lipDark, int mouth, int teeth,
            int blush, int glow) {}

    private static final int FX = 8, FY = 8; // the head's front on the skin

    private FacePainter() {}

    public static void paint(int[] argb, int[] layer, Colors c, int code) {
        if (code == 0) {
            return;
        }
        eye(argb, layer, c, code, 1, 2);
        eye(argb, layer, c, code, 6, 5);
        brows(argb, layer, c, Face.brows(code));
        mouth(argb, layer, c, Face.mouth(code));
        if (Face.flush(code)) {
            blendIf(argb, layer, 1, 7, c.blush(), 0.4F);
            blendIf(argb, layer, 6, 7, c.blush(), 0.4F);
            blendIf(argb, layer, 0, 6, c.blush(), 0.25F);
            blendIf(argb, layer, 7, 6, c.blush(), 0.25F);
        }
    }

    // ------------------------------------------------------------------ eyes

    /** One eye: its outer and inner columns. */
    private static void eye(int[] argb, int[] layer, Colors c, int code, int outer, int inner) {
        int to = at(outer, 5), ti = at(inner, 5), bo = at(outer, 6), bi = at(inner, 6);
        if (kind(layer[bo]) == HAIR || kind(layer[bi]) == HAIR) {
            return; // hair over the eyes: leave them be
        }
        int iris = mat(layer[bi]) == M_IRIS ? argb[bi] : mat(layer[bo]) == M_IRIS ? argb[bo] : 0;
        if (iris == 0) {
            return;
        }
        int white = mat(layer[bo]) == M_WHITE ? argb[bo] : mat(layer[bi]) == M_WHITE ? argb[bi] : c.white();
        // the eye as drawn: top row (lid) and bottom row, outer then inner
        int[] top = {argb[to], argb[ti]}, bottom = {argb[bo], argb[bi]};
        int[] topMat = {mat(layer[to]), mat(layer[ti])}, bottomMat = {mat(layer[bo]), mat(layer[bi])};
        switch (Face.eyes(code)) {
            case Face.HALF -> {
                top[0] = top[1] = c.lid();
                topMat[0] = topMat[1] = M_SKIN;
            }
            case Face.CLOSED -> {
                top[0] = top[1] = c.skin();
                bottom[0] = bottom[1] = c.lash();
                topMat[0] = topMat[1] = M_SKIN;
                bottomMat[0] = bottomMat[1] = M_LASH;
            }
            case Face.HAPPY -> {          // shut and smiling: low at the outer corner, high at the nose ("^ ^" across the face)
                top[0] = c.skin();
                top[1] = c.lash();
                bottom[0] = c.lash();
                bottom[1] = c.skin();
                topMat[0] = M_SKIN;
                topMat[1] = M_LASH;
                bottomMat[0] = M_LASH;
                bottomMat[1] = M_SKIN;
            }
            case Face.SQUEEZE -> {        // screwed shut: high at the outer corner, low at the nose
                top[0] = c.lash();
                top[1] = c.skin();
                bottom[0] = c.skin();
                bottom[1] = c.lash();
                topMat[0] = M_LASH;
                topMat[1] = M_SKIN;
                bottomMat[0] = M_SKIN;
                bottomMat[1] = M_LASH;
            }
            case Face.ANGRY -> {          // the lid slants down to the nose
                top[0] = c.lid();
                top[1] = c.lash();
                topMat[0] = M_SKIN;
                topMat[1] = M_LASH;
            }
            case Face.SAD -> {            // the lid slants down to the outer corner
                top[0] = c.lash();
                top[1] = c.lid();
                topMat[0] = M_LASH;
                topMat[1] = M_SKIN;
            }
            case Face.WIDE -> {           // both rows open
                top[0] = white;
                top[1] = darker(iris);
                bottom[0] = white;
                bottom[1] = iris;
                topMat[0] = M_WHITE;
                topMat[1] = M_IRIS;
                bottomMat[0] = M_WHITE;
                bottomMat[1] = M_IRIS;
            }
            default -> {}
        }
        // where it looks: the iris moves to the side it looks towards (the skin's left is the character's right)
        int gaze = Face.gaze(code);
        if (gaze != Face.AHEAD) {
            boolean towardsOuter = (outer < inner) == (gaze == Face.RIGHT);
            int want = towardsOuter ? 0 : 1;
            swapIris(top, topMat, want);
            swapIris(bottom, bottomMat, want);
        }
        if (Face.glow(code)) {
            for (int i = 0; i < 2; i++) {
                if (topMat[i] == M_IRIS) top[i] = mix(top[i], c.glow(), 0.9F);
                if (bottomMat[i] == M_IRIS) bottom[i] = mix(bottom[i], c.glow(), 0.9F);
                if (topMat[i] == M_WHITE) top[i] = mix(top[i], c.glow(), 0.4F);
                if (bottomMat[i] == M_WHITE) bottom[i] = mix(bottom[i], c.glow(), 0.4F);
            }
        }
        argb[to] = top[0];
        argb[ti] = top[1];
        argb[bo] = bottom[0];
        argb[bi] = bottom[1];
    }

    /** In a row with one iris pixel, puts the iris on the wanted side (0 outer, 1 inner). */
    private static void swapIris(int[] row, int[] mats, int want) {
        int other = 1 - want;
        if (mats[other] == M_IRIS && mats[want] != M_IRIS && (mats[want] == M_WHITE || mats[want] == M_LASH)) {
            int p = row[want];
            row[want] = row[other];
            row[other] = p;
            int m = mats[want];
            mats[want] = mats[other];
            mats[other] = m;
        }
    }

    // ------------------------------------------------------------------ brows

    private static void brows(int[] argb, int[] layer, Colors c, int state) {
        if (state == Face.BROWS_NEUTRAL) {
            return;
        }
        int[] colour = new int[64], row = new int[64], col = new int[64];
        int n = 0;
        for (int r = 1; r <= 5; r++) {
            for (int x = 0; x < 8; x++) {
                int i = at(x, r);
                if (kind(layer[i]) == BROWS) {
                    colour[n] = argb[i];
                    row[n] = r;
                    col[n] = x;
                    n++;
                }
            }
        }
        if (n == 0) {
            return;
        }
        for (int k = 0; k < n; k++) {
            argb[at(col[k], row[k])] = skinAt(c, col[k], row[k]);
        }
        for (int k = 0; k < n; k++) {
            boolean inner = col[k] >= 2 && col[k] <= 5;
            int dy = switch (state) {
                case Face.BROWS_RAISED -> -1;
                case Face.BROWS_ANGRY -> inner ? 1 : -1;
                case Face.BROWS_SAD -> inner ? -1 : 0;
                default -> 0;
            };
            int r = row[k] + dy;
            if (r < 0 || r > 5) {
                r = row[k];
            }
            int i = at(col[k], r);
            int kd = kind(layer[i]);
            if (kd == HAIR || kd == FACIAL) {
                i = at(col[k], row[k]); // the fringe is in the way: the brow stays put
            }
            argb[i] = colour[k];
        }
    }

    // ------------------------------------------------------------------ mouth

    private static void mouth(int[] argb, int[] layer, Colors c, int state) {
        switch (state) {
            case Face.SMILE -> {
                soft(argb, layer, 2, c.lipDark());
                soft(argb, layer, 5, c.lipDark());
                soft(argb, layer, 3, c.lip());
                soft(argb, layer, 4, c.lip());
            }
            case Face.SMIRK -> {
                soft(argb, layer, 3, c.lip());
                soft(argb, layer, 4, c.lip());
                soft(argb, layer, 5, c.lipDark());
            }
            case Face.MOUTH_OPEN -> {
                argb[at(3, 7)] = c.mouth();
                argb[at(4, 7)] = c.mouth();
            }
            case Face.MOUTH_WIDE -> {
                argb[at(3, 7)] = c.mouth();
                argb[at(4, 7)] = c.mouth();
                soft(argb, layer, 2, c.lipDark());
                soft(argb, layer, 5, c.lipDark());
            }
            case Face.TEETH -> {
                argb[at(3, 7)] = c.teeth();
                argb[at(4, 7)] = c.teeth();
                soft(argb, layer, 2, c.lipDark());
                soft(argb, layer, 5, c.lipDark());
            }
            case Face.TIGHT -> {
                soft(argb, layer, 3, c.lipDark());
                soft(argb, layer, 4, c.lipDark());
            }
            default -> {}
        }
    }

    /** A mouth pixel that only goes where there's no moustache or beard. */
    private static void soft(int[] argb, int[] layer, int x, int colour) {
        int i = at(x, 7);
        int l = layer[i];
        if (kind(l) == HAIR || kind(l) == FACIAL && mat(l) != M_STUBBLE) {
            return;
        }
        argb[i] = colour;
    }

    // ------------------------------------------------------------------ helpers

    private static void blendIf(int[] argb, int[] layer, int x, int y, int colour, float t) {
        int i = at(x, y);
        if (kind(layer[i]) == BASE && mat(layer[i]) == M_SKIN) {
            argb[i] = mix(argb[i], colour, t);
        }
    }

    /** The bare face under a brow, lit as the base skin lights it (the forehead's middle catches the light). */
    private static int skinAt(Colors c, int x, int y) {
        return y <= 4 && x >= 2 && x <= 5 ? c.skinLight() : c.skin();
    }

    private static int at(int x, int y) {
        return (FY + y) * 64 + FX + x;
    }

    private static int kind(int l) {
        return l < 0 ? -1 : l >> 16;
    }

    private static int mat(int l) {
        return l < 0 ? -1 : l >> 8 & 0xFF;
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static int darker(int c) {
        return 0xFF000000 | (((c >> 16) & 0xFF) * 3 / 4) << 16 | (((c >> 8) & 0xFF) * 3 / 4) << 8 | (c & 0xFF) * 3 / 4;
    }
}
