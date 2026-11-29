package io.github.whosthatdeveloper.trainercards.card;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Random;

/**
 * The background layers a theme can stack: {@code dots}, {@code stripes}, {@code stars}, {@code sparkles},
 * {@code waves}, {@code hex}, {@code rays}, {@code grid}, {@code blobs}, {@code blocks}, {@code confetti} and
 * {@code rings}. All are drawn in code, so they stay sharp at any size.
 */
final class Patterns {

    private static java.awt.Shape avoid;

    private static boolean blocked(float x, float y, float r) {
        return avoid != null && avoid.intersects(x - r, y - r, r * 2, r * 2);
    }

    private Patterns() {
    }

    /**
     * @param avoid where single shapes (stars, sparkles, confetti) must not go, such as text and panels; they are left
     *              out whole rather than cut in half
     */
    static void draw(Graphics2D g, Theme.Pattern p, int w, int h, float unit, java.awt.Shape avoid) {
        Patterns.avoid = avoid;
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(p.opacity())));
        float s = p.scale() * unit;
        Random rnd = new Random(p.seed());
        switch (p.type()) {
            case "dots" -> dots(g, p, w, h, s);
            case "stripes" -> stripes(g, p, w, h, s);
            case "stars" -> stars(g, p, w, h, s, rnd, false);
            case "sparkles" -> stars(g, p, w, h, s, rnd, true);
            case "waves" -> waves(g, p, w, h, s);
            case "hex" -> hex(g, p, w, h, s);
            case "rays" -> rays(g, p, w, h);
            case "grid" -> grid(g, p, w, h, s);
            case "blobs" -> blobs(g, p, w, h, rnd);
            case "blocks" -> blocks(g, p, w, h, s, rnd);
            case "confetti" -> confetti(g, p, w, h, s, rnd);
            case "rings" -> rings(g, p, w, h, s);
            default -> {
            }
        }
        g.setComposite(old);
    }

    private static Color pick(List<Color> colors, Random rnd) {
        return colors.isEmpty() ? Color.WHITE : colors.get(rnd.nextInt(colors.size()));
    }

    /** A halftone that grows from nothing in the top-left to full dots in the bottom-right. */
    private static void dots(Graphics2D g, Theme.Pattern p, int w, int h, float s) {
        g.setColor(p.color());
        float step = 26 * s;
        for (float y = step / 2; y < h; y += step) {
            for (float x = step / 2; x < w; x += step) {
                float t = (x / w + y / h) / 2f;
                float r = step * 0.32f * t * t;
                if (r > 0.6f) {
                    g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
                }
            }
        }
    }

    private static void stripes(Graphics2D g, Theme.Pattern p, int w, int h, float s) {
        g.setColor(p.color());
        AffineTransform at = g.getTransform();
        g.rotate(Math.toRadians(-35), w / 2.0, h / 2.0);
        float step = 46 * s, band = 16 * s;
        float d = (float) Math.hypot(w, h);
        for (float x = -d; x < d * 1.5f; x += step) {
            g.fill(new Rectangle2D.Float(x, -d, band, d * 3));
        }
        g.setTransform(at);
    }

    private static void stars(Graphics2D g, Theme.Pattern p, int w, int h, float s, Random rnd, boolean sparklesOnly) {
        Composite base = g.getComposite();
        float alpha = base instanceof AlphaComposite ac ? ac.getAlpha() : 1;
        if (!sparklesOnly) {
            int n = (int) (w * h / 5200f * p.density());
            for (int i = 0; i < n; i++) {
                float r = (0.6f + rnd.nextFloat() * rnd.nextFloat() * 2.2f) * s;
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * (0.25f + rnd.nextFloat() * 0.75f)));
                g.setColor(pick(p.colors(), rnd));
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h;
                if (!blocked(x, y, r + 2) && x > 24 && y > 24 && x < w - 24 && y < h - 24) {
                    g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
                }
            }
        }
        int sparkles = (int) ((sparklesOnly ? w * h / 26000f : w * h / 90000f) * p.density());
        for (int i = 0; i < sparkles; i++) {
            float r = (5 + rnd.nextFloat() * 11) * s;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * (0.4f + rnd.nextFloat() * 0.6f)));
            g.setColor(pick(p.colors(), rnd));
            float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h;
            if (!blocked(x, y, r + 3) && x > r + 20 && y > r + 20 && x < w - r - 20 && y < h - r - 20) {
                g.fill(Shapes.sparkle(x, y, r));
            }
        }
        g.setComposite(base);
    }

    private static void waves(Graphics2D g, Theme.Pattern p, int w, int h, float s) {
        int bands = 5;
        for (int b = 0; b < bands; b++) {
            g.setColor(p.colors().get(b % p.colors().size()));
            Path2D.Float path = new Path2D.Float();
            float base = h * (0.55f + b * 0.09f);
            float amp = (18 + b * 6) * s;
            float len = (420 + b * 90) * s;
            float phase = b * 1.7f;
            path.moveTo(0, h);
            for (int x = 0; x <= w; x += 8) {
                path.lineTo(x, base + Math.sin(x / len * Math.PI * 2 + phase) * amp);
            }
            path.lineTo(w, h);
            path.closePath();
            g.fill(path);
        }
    }

    private static void hex(Graphics2D g, Theme.Pattern p, int w, int h, float s) {
        g.setColor(p.color());
        g.setStroke(new BasicStroke(2f * s));
        float r = 38 * s;
        float hw = (float) (Math.sqrt(3) * r);
        int row = 0;
        for (float y = 0; y < h + r * 2; y += r * 1.5f, row++) {
            for (float x = (row % 2 == 0 ? 0 : hw / 2); x < w + hw; x += hw) {
                Path2D.Float hexagon = new Path2D.Float();
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(60 * i - 30);
                    float px = (float) (x + r * 0.92 * Math.cos(a)), py = (float) (y + r * 0.92 * Math.sin(a));
                    if (i == 0) {
                        hexagon.moveTo(px, py);
                    } else {
                        hexagon.lineTo(px, py);
                    }
                }
                hexagon.closePath();
                g.draw(hexagon);
            }
        }
    }

    private static void rays(Graphics2D g, Theme.Pattern p, int w, int h) {
        g.setColor(p.color());
        float cx = w * 0.82f, cy = -h * 0.25f;
        float len = (float) Math.hypot(w, h) * 1.6f;
        int n = 22;
        for (int i = 0; i < n; i += 1) {
            double a0 = Math.PI * 0.35 + i * (Math.PI * 0.62 / n);
            double a1 = a0 + Math.PI * 0.62 / n * 0.5;
            Path2D.Float wedge = new Path2D.Float();
            wedge.moveTo(cx, cy);
            wedge.lineTo(cx + Math.cos(a0) * len, cy + Math.sin(a0) * len);
            wedge.lineTo(cx + Math.cos(a1) * len, cy + Math.sin(a1) * len);
            wedge.closePath();
            g.fill(wedge);
        }
    }

    private static void grid(Graphics2D g, Theme.Pattern p, int w, int h, float s) {
        g.setColor(p.color());
        g.setStroke(new BasicStroke(Math.max(1, 1.5f * s)));
        float step = 40 * s;
        for (float x = 0; x < w; x += step) {
            g.draw(new Line2D.Float(x, 0, x, h));
        }
        for (float y = 0; y < h; y += step) {
            g.draw(new Line2D.Float(0, y, w, y));
        }
    }

    /** Big soft glows, like an aurora. */
    private static void blobs(Graphics2D g, Theme.Pattern p, int w, int h, Random rnd) {
        int n = Math.max(3, p.colors().size() + 1);
        for (int i = 0; i < n; i++) {
            Color c = p.colors().get(i % p.colors().size());
            float r = (0.3f + rnd.nextFloat() * 0.35f) * Math.max(w, h);
            float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h;
            g.setPaint(new RadialGradientPaint(x, y, r, new float[]{0, 1},
                    new Color[]{c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
        }
    }

    /** Square pixels that thicken towards the bottom of the card. */
    private static void blocks(Graphics2D g, Theme.Pattern p, int w, int h, float s, Random rnd) {
        float size = 28 * s;
        for (float y = 0; y < h; y += size) {
            float t = y / h;
            for (float x = 0; x < w; x += size) {
                if (rnd.nextFloat() < t * t * 0.7f) {
                    g.setColor(pick(p.colors(), rnd));
                    g.fill(new Rectangle2D.Float(x, y, size - Math.max(1, 2 * s), size - Math.max(1, 2 * s)));
                }
            }
        }
    }

    private static void confetti(Graphics2D g, Theme.Pattern p, int w, int h, float s, Random rnd) {
        int n = (int) (w * h / 14000f * p.density());
        AffineTransform at = g.getTransform();
        for (int i = 0; i < n; i++) {
            g.setColor(pick(p.colors(), rnd));
            float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h;
            g.rotate(rnd.nextFloat() * Math.PI, x, y);
            float cw = (6 + rnd.nextFloat() * 10) * s, ch = (3 + rnd.nextFloat() * 4) * s;
            if (blocked(x, y, cw / 2 + 2)) {
                g.setTransform(at);
                continue;
            }
            g.fill(new RoundRectangle2D.Float(x - cw / 2, y - ch / 2, cw, ch, ch, ch));
            g.setTransform(at);
        }
    }

    private static void rings(Graphics2D g, Theme.Pattern p, int w, int h, float s) {
        g.setColor(p.color());
        g.setStroke(new BasicStroke(3f * s));
        float cx = w * 0.95f, cy = h * 0.1f;
        for (float r = 60 * s; r < Math.hypot(w, h); r += 54 * s) {
            g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        }
    }

    static float clamp(float f) {
        return Math.max(0, Math.min(1, f));
    }
}
