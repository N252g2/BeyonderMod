import io.github.n252g2.beyonder.anim.FacePainter;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Paints faces (anim.FacePainter) on skins built by tools/anim/faces.py: args out-dir, sample count, codes... */
public final class FaceHarness {
    public static void main(String[] args) throws Exception {
        String dir = args[0];
        int samples = Integer.parseInt(args[1]);
        for (int s = 0; s < samples; s++) {
            BufferedImage skin = ImageIO.read(new File(dir, "s" + s + "_skin.png"));
            BufferedImage lay = ImageIO.read(new File(dir, "s" + s + "_layer.png"));
            String json = Files.readString(Path.of(dir, "s" + s + "_colors.json")).replaceAll("[\\[\\] ]", "");
            String[] c = json.split(",");
            long[] v = new long[c.length];
            for (int i = 0; i < c.length; i++) {
                v[i] = Long.parseLong(c[i].trim());
            }
            FacePainter.Colors colors = new FacePainter.Colors((int) v[0], (int) v[1], (int) v[2], (int) v[3], (int) v[4], (int) v[5],
                    (int) v[6], (int) v[7], (int) v[8], (int) v[9], (int) v[10]);
            int[] argb = new int[64 * 64], layer = new int[64 * 64];
            for (int i = 0; i < 64 * 64; i++) {
                argb[i] = skin.getRGB(i % 64, i / 64);
                int l = lay.getRGB(i % 64, i / 64);
                layer[i] = (l >>> 24) == 0 ? -1 : ((l >> 16) & 0xFF) << 16 | ((l >> 8) & 0xFF) << 8 | (l & 0xFF);
            }
            for (int k = 2; k < args.length; k++) {
                int code = Integer.parseInt(args[k]);
                int[] px = argb.clone();
                FacePainter.paint(px, layer, colors, code);
                BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                for (int i = 0; i < px.length; i++) {
                    out.setRGB(i % 64, i / 64, px[i]);
                }
                ImageIO.write(out, "png", new File(dir, "s" + s + "_face" + code + ".png"));
            }
        }
    }
}
