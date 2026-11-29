import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Draws the mod's logo: a tilted trainer card with six party dots round a star on a night-sky square. Original art, drawn from
 * code. Run from the repo root: {@code java tools/GenLogo.java}.
 */
public class GenLogo {

    public static void main(String[] args) throws IOException {
        int s = 512;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        // Background tile.
        RoundRectangle2D tile = new RoundRectangle2D.Float(8, 8, s - 16, s - 16, 120, 120);
        g.setPaint(new GradientPaint(0, 0, new Color(0x2a1f6b), s, s, new Color(0x0d1433)));
        g.fill(tile);
        g.setPaint(new RadialGradientPaint(s * 0.3f, s * 0.25f, s * 0.7f, new float[]{0, 1},
                new Color[]{new Color(120, 110, 255, 90), new Color(120, 110, 255, 0)}));
        g.fill(tile);
        // A few stars.
        g.setColor(new Color(255, 255, 255, 150));
        float[][] stars = {{90, 110, 5}, {420, 90, 4}, {440, 400, 6}, {70, 420, 4}, {380, 180, 3}, {130, 260, 3}};
        for (float[] st : stars) {
            g.fill(new Ellipse2D.Float(st[0] - st[2], st[1] - st[2], st[2] * 2, st[2] * 2));
        }

        // The card, tilted.
        g.rotate(Math.toRadians(-10), s / 2.0, s / 2.0);
        float cw = 300, ch = 380, cx = (s - cw) / 2, cy = (s - ch) / 2 + 8;
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new RoundRectangle2D.Float(cx + 10, cy + 18, cw, ch, 48, 48));
        RoundRectangle2D card = new RoundRectangle2D.Float(cx, cy, cw, ch, 48, 48);
        g.setPaint(new GradientPaint(cx, cy, new Color(0xffd36e), cx + cw, cy + ch, new Color(0xff8a4c)));
        g.fill(card);
        RoundRectangle2D inner = new RoundRectangle2D.Float(cx + 18, cy + 18, cw - 36, ch - 36, 34, 34);
        g.setPaint(new GradientPaint(cx, cy, new Color(0x2c2470), cx, cy + ch, new Color(0x161339)));
        g.fill(inner);

        // The emblem: six party dots in a ring around a star.
        float r = 92, bx = s / 2f, by = cy + 150;
        Color[] dots = {new Color(0xff6b6b), new Color(0xffd36e), new Color(0x7ee05a), new Color(0x5ec8ff), new Color(0x9d7bff), new Color(0xff8ad8)};
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(-90 + i * 60);
            float dx = bx + (float) Math.cos(a) * r, dy = by + (float) Math.sin(a) * r;
            g.setColor(dots[i]);
            g.fill(new Ellipse2D.Float(dx - 24, dy - 24, 48, 48));
        }
        g.setColor(new Color(0xfff07a));
        g.fill(sparkle(bx, by, 58));

        // Text lines under the emblem, as on a card.
        g.setColor(new Color(255, 255, 255, 230));
        g.fill(new RoundRectangle2D.Float(cx + 52, by + r + 34, cw - 104, 26, 26, 26));
        g.setColor(new Color(255, 255, 255, 110));
        g.fill(new RoundRectangle2D.Float(cx + 76, by + r + 76, cw - 152, 18, 18, 18));

        // A sparkle at the corner.
        g.setColor(new Color(0xfff07a));
        g.fill(sparkle(cx + cw - 20, cy + 26, 46));
        g.fill(sparkle(cx + cw + 22, cy + 90, 20));
        g.dispose();

        BufferedImage out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        Graphics2D o = out.createGraphics();
        o.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        o.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        o.drawImage(img, 0, 0, 256, 256, null);
        o.dispose();
        File f = new File("common/src/main/resources/trainercards_logo.png");
        ImageIO.write(out, "png", f);
        System.out.println("wrote " + f);
    }

    static Path2D sparkle(float x, float y, float r) {
        Path2D p = new Path2D.Float();
        float k = r * 0.22f;
        p.moveTo(x, y - r);
        p.quadTo(x + k, y - k, x + r, y);
        p.quadTo(x + k, y + k, x, y + r);
        p.quadTo(x - k, y + k, x - r, y);
        p.quadTo(x - k, y - k, x, y - r);
        p.closePath();
        return p;
    }
}
