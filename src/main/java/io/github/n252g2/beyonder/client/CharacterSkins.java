package io.github.n252g2.beyonder.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.anim.FacePainter;
import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Appearance.Slot;
import io.github.n252g2.beyonder.net.BeyonderSyncPayload;
import io.github.n252g2.beyonder.net.CharacterSyncPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/**
 * Builds each character's skin from the pixel-art parts in {@code textures/skin/} (made by
 * tools/gen_skin_parts.py): every visible pixel of a part names a material (red channel) and a shade
 * (green channel, 0..5). Palettes come from the character's choices, hue-shifted the way skin
 * artists shade: darker steps richer and cooler, lighter steps warmer. The mixin on
 * AbstractClientPlayer asks {@link #skinFor} for the skin to draw.
 */
public final class CharacterSkins {
    // materials (match gen_skin_parts.py)
    static final int SKIN = 1, HAIR = 2, IRIS = 3, WHITE = 4, LASH = 5, LIP = 6, CLOTH = 7, TROUSER = 8, SHIRT = 9,
            LEATHER = 10, BRASS = 11, SILVER = 12, SILK = 13, STUBBLE = 14;

    static final int[][] SKIN_C = {{250, 226, 210}, {240, 204, 174}, {232, 186, 160}, {206, 166, 122}, {192, 144, 102},
            {158, 108, 72}, {120, 80, 52}, {82, 52, 38}};
    static final int[][] EYES_C = {{118, 134, 148}, {70, 122, 208}, {70, 148, 96}, {142, 112, 58}, {112, 72, 42},
            {52, 38, 32}, {210, 146, 42}, {138, 92, 190}};
    static final int[][] HAIR_C = {{40, 34, 40}, {66, 46, 34}, {104, 70, 44}, {130, 76, 44}, {148, 62, 40},
            {196, 104, 54}, {222, 186, 114}, {236, 228, 206}, {152, 152, 158}, {230, 230, 234}};
    static final int[][] CLOTH_C = {{62, 64, 74}, {40, 52, 94}, {98, 66, 46}, {112, 34, 48}, {40, 80, 58}};
    private static final Map<Integer, int[]> FIXED = Map.of(
            WHITE, new int[] {236, 234, 230}, LASH, new int[] {46, 30, 32}, SHIRT, new int[] {226, 222, 210},
            LEATHER, new int[] {76, 52, 38}, BRASS, new int[] {196, 154, 70}, SILVER, new int[] {196, 202, 212},
            SILK, new int[] {52, 44, 60});

    private static final Map<String, int[]> PARTS = new HashMap<>();      // part name -> 64*64 (mat << 8 | shade), -1 = empty

    /** A built skin: its pixels (0xAARRGGBB), what drew each (FacePainter's layers), its face colours and its texture. */
    private record Built(int[] argb, int[] layer, FacePainter.Colors colors, ResourceLocation texture) {}

    private static final Map<String, Built> BUILT = new HashMap<>();
    /** The same skins with another face painted on (anim.Face codes), the least recently drawn let go first. */
    private static final LinkedHashMap<String, ResourceLocation> FACES = new LinkedHashMap<>(64, 0.75F, true);
    private static final int MAX_FACES = 384;
    private static int[] preview;                                         // the creator's live choices for the local player

    private CharacterSkins() {}

    /** While the creator is open the local player is drawn with these choices. */
    public static void setPreview(int[] appearance) {
        preview = appearance == null ? null : appearance.clone();
    }

    /** The skin to draw for this player, or null to keep their normal one. */
    public static PlayerSkin skinFor(AbstractClientPlayer player, PlayerSkin original) {
        if (GrayFogClient.veiled(player)) {
            return GrayFogClient.veil(player); // above the gray fog, nobody's face is their own
        }
        int[] appearance = null;
        Minecraft mc = Minecraft.getInstance();
        if (preview != null && player == mc.player) {
            appearance = preview;
        } else {
            CharacterSyncPayload c = ClientInbox.character(player.getId());
            if (c != null && c.created()) {
                appearance = c.appearance();
            }
        }
        if (appearance == null) {
            return null;
        }
        BeyonderSyncPayload b = ClientInbox.get(player.getId());
        ResourceLocation texture = texture(appearance, b != null && b.corrupted(), Faces.code(player));
        if (texture == null) {
            return null;
        }
        return new PlayerSkin(texture, null, original.capeTexture(), original.elytraTexture(),
                Appearance.slim(appearance) ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, true);
    }

    /** The skin texture for a look, as a passer-by wears it (null if the parts aren't loaded). */
    public static ResourceLocation texture(int[] appearance, int face) {
        return texture(appearance, false, face);
    }

    /** Forget built textures and parts (after a resource reload). */
    public static void reset() {
        Minecraft mc = Minecraft.getInstance();
        for (Built b : BUILT.values()) {
            mc.getTextureManager().release(b.texture());
        }
        for (ResourceLocation id : FACES.values()) {
            mc.getTextureManager().release(id);
        }
        BUILT.clear();
        FACES.clear();
        PARTS.clear();
    }

    private static ResourceLocation texture(int[] appearance, boolean corrupted, int face) {
        int[] a = Appearance.sanitize(appearance);
        String key = Appearance.key(a) + (corrupted ? ":corrupted" : "");
        Built built = BUILT.get(key);
        if (built == null) {
            built = compose(a, corrupted, key);
            if (built == null) {
                return null;
            }
            BUILT.put(key, built);
        }
        if (face == 0) {
            return built.texture();
        }
        String faceKey = key + "#" + face;
        ResourceLocation id = FACES.get(faceKey);
        if (id != null) {
            return id;
        }
        int[] argb = built.argb().clone();
        FacePainter.paint(argb, built.layer(), built.colors(), face);
        id = Beyonder.id("dynamic/character/" + Integer.toHexString(key.hashCode()) + "_" + Integer.toHexString(face));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image(argb)));
        FACES.put(faceKey, id);
        if (FACES.size() > MAX_FACES) {
            var eldest = FACES.entrySet().iterator();
            Map.Entry<String, ResourceLocation> e = eldest.next();
            Minecraft.getInstance().getTextureManager().release(e.getValue());
            eldest.remove();
        }
        return id;
    }

    private static NativeImage image(int[] argb) {
        NativeImage image = new NativeImage(64, 64, true);
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            // NativeImage stores ABGR
            image.setPixelRGBA(i % 64, i / 64, (c & 0xFF000000) | (c & 0xFF) << 16 | (c & 0xFF00) | (c >> 16) & 0xFF);
        }
        return image;
    }

    /** Which FacePainter layer a part draws on. */
    private static int kind(String part) {
        if (part.startsWith("face_")) {
            return FacePainter.EYES;
        }
        if (part.startsWith("brows_")) {
            return FacePainter.BROWS;
        }
        if (part.startsWith("facial_")) {
            return FacePainter.FACIAL;
        }
        return part.startsWith("hair_") ? FacePainter.HAIR : FacePainter.BASE;
    }

    /**
     * The skin for an appearance. A monster's is the same person gone wrong: ashen grey-violet skin
     * cracked with dark veins, black where the whites of the eyes were, eyes burning red, and hair and
     * clothes gone dark and filthy.
     */
    private static Built compose(int[] a, boolean corrupted, String key) {
        boolean slim = Appearance.slim(a);
        List<String> parts = new ArrayList<>();
        parts.add(slim ? "base_slim" : "base_wide");
        parts.add("face_" + Appearance.get(a, Slot.EYE_SHAPE));
        int brows = Appearance.get(a, Slot.BROWS);
        if (brows != 3) {          // 3 = none
            parts.add("brows_" + brows);
        }
        int facial = Appearance.get(a, Slot.FACIAL_HAIR);
        if (facial > 0) {
            parts.add("facial_" + facial);
        }
        parts.add("hair_" + Appearance.get(a, Slot.HAIR));

        Map<Integer, int[][]> pal = palettes(a);
        if (corrupted) {
            pal.put(SKIN, ramp(new int[] {118, 102, 116}, 300.0));
            pal.put(WHITE, ramp(new int[] {22, 14, 18}, 300.0));
            pal.put(IRIS, ramp(new int[] {236, 44, 40}, 20.0));
            pal.put(LIP, ramp(new int[] {70, 22, 34}, 340.0));
        }
        int[] argb = new int[64 * 64];
        int[] layer = new int[64 * 64];
        java.util.Arrays.fill(layer, -1);
        for (String name : parts) {
            int[] part = part(name);
            if (part == null) {
                continue;
            }
            int kind = kind(name);
            for (int i = 0; i < part.length; i++) {
                int v = part[i];
                if (v < 0) {
                    continue;
                }
                int[][] ramp = pal.get(v >> 8);
                if (ramp == null) {
                    continue;
                }
                int[] c = ramp[Math.min(5, v & 0xFF)];
                if (corrupted) {
                    int mat = v >> 8;
                    if (mat == SKIN && vein(i % 64, i / 64)) {
                        c = new int[] {c[0] / 3, c[1] / 4, c[2] / 3};
                    } else if (mat != SKIN && mat != WHITE && mat != IRIS && mat != LIP) {
                        c = new int[] {c[0] * 55 / 100, c[1] / 2, c[2] * 55 / 100}; // hair and clothes gone dark and filthy
                    }
                }
                argb[i] = 0xFF000000 | (c[0] << 16) | (c[1] << 8) | c[2];
                layer[i] = kind << 16 | v;
            }
        }
        int[][] skin = pal.get(SKIN), lip = pal.get(LIP), iris = pal.get(IRIS);
        FacePainter.Colors colors = new FacePainter.Colors(rgb(skin[3]), rgb(skin[4]), rgb(skin[2]), rgb(pal.get(LASH)[1]),
                rgb(pal.get(WHITE)[4]), rgb(lip[3]), rgb(lip[1]), corrupted ? 0xFF1A0608 : 0xFF3A161E,
                corrupted ? 0xFFC4B878 : 0xFFE8E2D2, 0xFFD65C5C, FacePainter.mix(rgb(iris[5]), 0xFFFFF4D8, 0.35F));
        ResourceLocation id = Beyonder.id("dynamic/character/" + Integer.toHexString(key.hashCode()));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image(argb)));
        return new Built(argb, layer, colors, id);
    }

    private static int rgb(int[] c) {
        return 0xFF000000 | c[0] << 16 | c[1] << 8 | c[2];
    }

    /** Dark veins across a monster's skin: thin wandering lines, the same on every monster. */
    private static boolean vein(int x, int y) {
        int h = (x * 7 + y * 13 + (x / 3) * (y / 5)) % 23;
        return h == 0 || h == 11 && (x + y) % 3 == 0;
    }

    private static int[] part(String name) {
        int[] cached = PARTS.get(name);
        if (cached != null) {
            return cached;
        }
        ResourceLocation id = Beyonder.id("textures/skin/" + name + ".png");
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) {
            Beyonder.LOGGER.warn("Missing character skin part {}", id);
            return null;
        }
        try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
            int[] out = new int[64 * 64];
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int abgr = img.getPixelRGBA(x, y);
                    int alpha = (abgr >>> 24) & 0xFF;
                    int r = abgr & 0xFF;
                    int g = (abgr >> 8) & 0xFF;
                    out[y * 64 + x] = alpha == 0 ? -1 : (r << 8) | g;
                }
            }
            PARTS.put(name, out);
            return out;
        } catch (Exception e) {
            Beyonder.LOGGER.warn("Could not read character skin part {}", id, e);
            return null;
        }
    }

    // ------------------------------------------------------------------ palettes (mirror gen_skin_parts.py)

    private static Map<Integer, int[][]> palettes(int[] a) {
        int[] skin = SKIN_C[Appearance.get(a, Slot.SKIN)];
        int[] hair = HAIR_C[Appearance.get(a, Slot.HAIR_COLOR)];
        int[] cloth = CLOTH_C[Appearance.get(a, Slot.CLOTHES)];
        int[] trousers = {(int) (cloth[0] * 0.6 + 24 * 0.4), (int) (cloth[1] * 0.6 + 24 * 0.4), (int) (cloth[2] * 0.6 + 24 * 0.4)};
        int[] lip = {(int) (skin[0] * 0.72 + 170 * 0.28), (int) (skin[1] * 0.72 + 60 * 0.28), (int) (skin[2] * 0.72 + 64 * 0.28)};
        int[] stubble = {(skin[0] + hair[0]) / 2, (skin[1] + hair[1]) / 2, (skin[2] + hair[2]) / 2};
        Map<Integer, int[][]> pal = new HashMap<>();
        pal.put(SKIN, ramp(skin, 340.0));
        pal.put(HAIR, ramp(hair, 250.0));
        pal.put(IRIS, ramp(EYES_C[Appearance.get(a, Slot.EYES)], 250.0));
        pal.put(CLOTH, ramp(cloth, 250.0));
        pal.put(TROUSER, ramp(trousers, 250.0));
        pal.put(LIP, ramp(lip, 340.0));
        pal.put(STUBBLE, ramp(stubble, 340.0));
        for (Map.Entry<Integer, int[]> e : FIXED.entrySet()) {
            pal.put(e.getKey(), ramp(e.getValue(), 250.0));
        }
        return pal;
    }

    /** Six hue-shifted shades around a base colour (index 3). */
    static int[][] ramp(int[] rgb, double darkHue) {
        double[] hsv = toHsv(rgb);
        double h = hsv[0], s = hsv[1], v = hsv[2];
        int[][] out = new int[6][];
        for (int k = -3; k <= 2; k++) {
            double vv, ss, hh;
            if (k < 0) {
                vv = v * (1 + 0.17 * k);
                ss = Math.min(1.0, s * (1 - 0.12 * k) + 0.02 * -k);
                hh = shift(h, darkHue, 8.0 * -k * Math.min(1.0, s * 3));
            } else if (k > 0) {
                vv = v + (1 - v) * 0.30 * k;
                ss = s * (1 - 0.18 * k);
                hh = shift(h, 55.0, 6.0 * k * Math.min(1.0, s * 3));
            } else {
                vv = v;
                ss = s;
                hh = h;
            }
            out[k + 3] = toRgb(((hh % 360) + 360) % 360, Math.max(0, Math.min(1, ss)), Math.max(0, Math.min(1, vv)));
        }
        return out;
    }

    /** HSV with hue in degrees (no AWT: it must stay out of the game client). */
    private static double[] toHsv(int[] rgb) {
        double r = rgb[0] / 255.0, g = rgb[1] / 255.0, b = rgb[2] / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        double h;
        if (d == 0) {
            h = 0;
        } else if (max == r) {
            h = 60 * (((g - b) / d) % 6);
        } else if (max == g) {
            h = 60 * ((b - r) / d + 2);
        } else {
            h = 60 * ((r - g) / d + 4);
        }
        if (h < 0) {
            h += 360;
        }
        return new double[] {h, max == 0 ? 0 : d / max, max};
    }

    private static int[] toRgb(double h, double s, double v) {
        double c = v * s, x = c * (1 - Math.abs((h / 60.0) % 2 - 1)), m = v - c;
        double r, g, b;
        int sector = (int) (h / 60.0) % 6;
        switch (sector) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        return new int[] {(int) ((r + m) * 255), (int) ((g + m) * 255), (int) ((b + m) * 255)};
    }

    private static double shift(double h, double target, double amount) {
        double d = ((target - h + 540) % 360) - 180;
        double step = Math.min(Math.abs(d), amount) * (d >= 0 ? 1 : -1);
        return h + step;
    }
}
