import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;

/**
 * Generates the mod's original theme art. Run from the repo root: {@code java tools/GenTextures.java}.
 * <p>
 * overworld.png: a small pixel-art landscape (sky, hills, grass and dirt), drawn from code and
 * a fixed seed so it is the same every time. The card scales it up without smoothing.
 */
public class GenTextures {

    static final int W = 320, H = 180;

    public static void main(String[] args) throws IOException {
        File out = new File("common/src/main/resources/assets/trainercards/textures/card");
        out.mkdirs();
        ImageIO.write(overworld(), "png", new File(out, "overworld.png"));
        System.out.println("wrote " + out);
    }

    static BufferedImage overworld() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Random rnd = new Random(20261128);
        // Sky: bands of colour with a little dither between them.
        Color top = new Color(0x4f8fe8), bottom = new Color(0xbfe3ff);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float t = Math.min(1, y / (H * 0.72f));
                float d = ((x + y) % 2 == 0 ? 0.03f : -0.03f);
                float b = Math.round((t + d) * 9) / 9f;
                img.setRGB(x, y, lerp(top, bottom, Math.max(0, Math.min(1, b))).getRGB());
            }
        }
        // Far hills.
        int[] far = heights(rnd, 108, 16, 40);
        for (int x = 0; x < W; x++) {
            for (int y = far[x]; y < H; y++) {
                img.setRGB(x, y, new Color(0x5f9f73).getRGB());
            }
        }
        // Near hills.
        int[] near = heights(rnd, 132, 12, 24);
        for (int x = 0; x < W; x++) {
            for (int y = near[x]; y < H; y++) {
                img.setRGB(x, y, new Color(0x3f8a4c).getRGB());
            }
        }
        // Ground: grass on top of dirt, in blocks of 8.
        int ground = 150;
        for (int x = 0; x < W; x++) {
            for (int y = ground; y < H; y++) {
                Color c;
                int depth = y - ground;
                if (depth < 3) {
                    c = rnd.nextFloat() < 0.25f ? new Color(0x6cc24a) : new Color(0x5aad3c);
                } else if (depth < 5) {
                    c = rnd.nextFloat() < 0.5f ? new Color(0x5aad3c) : new Color(0x8a6340);
                } else {
                    float r = rnd.nextFloat();
                    c = r < 0.15f ? new Color(0x6e4c30) : r < 0.25f ? new Color(0x9c7550) : new Color(0x86603d);
                    if (depth > 22 && r < 0.03f) {
                        c = new Color(0x8f8f8f);
                    }
                }
                img.setRGB(x, y, c.getRGB());
            }
        }
        // Block seams in the dirt.
        for (int x = 0; x < W; x += 8) {
            for (int y = ground + 5; y < H; y++) {
                img.setRGB(x, y, lerp(new Color(img.getRGB(x, y)), Color.BLACK, 0.12f).getRGB());
            }
        }
        // Tufts of grass and flowers.
        for (int i = 0; i < 40; i++) {
            int x = rnd.nextInt(W);
            img.setRGB(x, ground - 1, new Color(0x6cc24a).getRGB());
            if (rnd.nextFloat() < 0.3f) {
                img.setRGB(x, ground - 2, (rnd.nextBoolean() ? new Color(0xffe14d) : new Color(0xff6b6b)).getRGB());
            }
        }
        return img;
    }

    static int[] heights(Random rnd, int base, int amp, int period) {
        int[] h = new int[W];
        double p1 = rnd.nextDouble() * 6, p2 = rnd.nextDouble() * 6;
        for (int x = 0; x < W; x++) {
            double v = Math.sin(x / (double) period + p1) * amp + Math.sin(x / (period * 2.7) + p2) * amp * 0.6;
            h[x] = base - (int) (Math.round(v / 2) * 2);
        }
        // Step it into flat runs so it reads as blocks.
        for (int x = 0; x < W; x += 4) {
            for (int i = 1; i < 4 && x + i < W; i++) {
                h[x + i] = h[x];
            }
        }
        return h;
    }

    static void rect(BufferedImage img, int x, int y, int w, int h, Color c) {
        for (int yy = Math.max(0, y); yy < Math.min(H, y + h); yy++) {
            for (int xx = Math.max(0, x); xx < Math.min(W, x + w); xx++) {
                img.setRGB(xx, yy, c.getRGB());
            }
        }
    }

    static void tint(BufferedImage img, int x, int y, int w, int h, Color c, float t) {
        for (int yy = Math.max(0, y); yy < Math.min(H, y + h); yy++) {
            for (int xx = Math.max(0, x); xx < Math.min(W, x + w); xx++) {
                img.setRGB(xx, yy, lerp(new Color(img.getRGB(xx, yy)), c, t).getRGB());
            }
        }
    }

    static Color lerp(Color a, Color b, float t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
