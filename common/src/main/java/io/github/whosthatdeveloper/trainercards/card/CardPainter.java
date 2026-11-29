package io.github.whosthatdeveloper.trainercards.card;

import io.github.whosthatdeveloper.trainercards.card.CardFonts.Weight;
import org.jetbrains.annotations.Nullable;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

/**
 * Draws a card with Java2D. Everything it needs is passed in, already translated and rendered, so it can run off the
 * game thread and in the preview tool.
 */
public final class CardPainter {

    private final Layout layout;
    private final Theme theme;
    private final CardContent content;
    private final CardFonts fonts;
    private final Labels labels;
    private final Function<String, @Nullable BufferedImage> textures;
    private final int w;
    private final int h;
    /** 1 on the landscape card; other sizes scale from it. */
    private final float u;
    private Graphics2D g;
    /** The background without its patterns. */
    private BufferedImage base;

    private CardPainter(Layout layout, Theme theme, CardContent content, CardFonts fonts, Labels labels,
                        Function<String, @Nullable BufferedImage> textures) {
        this.layout = layout;
        this.theme = theme;
        this.content = content;
        this.fonts = fonts;
        this.labels = labels;
        this.textures = textures;
        this.w = layout.width;
        this.h = layout.height;
        this.u = 1f;
    }

    /**
     * @param textures loads a theme texture by resource id, or returns null if there is none
     */
    public static BufferedImage paint(Layout layout, Theme theme, CardContent content, CardFonts fonts, Labels labels,
                                      Function<String, @Nullable BufferedImage> textures) {
        return new CardPainter(layout, theme, content, fonts, labels, textures).paint();
    }

    private BufferedImage paint() {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        try {
            float gridTop = layout == Layout.LANDSCAPE ? LANDSCAPE_GRID_TOP : PORTRAIT_GRID_TOP;
            float gridBottom = h - (layout == Layout.LANDSCAPE ? 76 : 104);
            List<Rectangle2D.Float> rects = slotRects(56, gridTop, w - 56, gridBottom);
            // Keep the pattern's single shapes off the text and the panels.
            Area avoid = new Area();
            float pad = layout == Layout.LANDSCAPE ? 56 : 64;
            avoid.add(new Area(new Rectangle2D.Float(pad - 8, pad - 8, w - pad * 2 + 16, gridTop - pad - 16)));
            float footTop = h - (layout == Layout.LANDSCAPE ? 60 : 84);
            avoid.add(new Area(new Rectangle2D.Float(pad - 8, footTop, w - pad * 2 + 16, h - footTop - 16)));
            for (Rectangle2D.Float r : rects) {
                avoid.add(new Area(new RoundRectangle2D.Float(r.x - 6, r.y - 6, r.width + 12, r.height + 12, 40, 40)));
            }
            background(avoid, gridTop);
            if (layout == Layout.LANDSCAPE) {
                header();
            } else {
                portraitHeader();
            }
            grid(rects, gridTop, gridBottom);
            footer();
            frame();
        } finally {
            g.dispose();
        }
        return img;
    }

    private static final float LANDSCAPE_GRID_TOP = 56 + 128 + 34;
    private static final float PORTRAIT_GRID_TOP = 64 + 60 + 176 + 48;

    // Background

    private void background(Area avoid, float gridTop) {
        // The gradient and texture are kept on their own as well, to show through the glass panels without the
        // patterns on top.
        base = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D main = g;
        g = base.createGraphics();
        g.setRenderingHints(main.getRenderingHints());
        backdrop();
        g.dispose();
        g = main;
        g.drawImage(base, 0, 0, null);
        for (Theme.Pattern p : theme.patterns) {
            Patterns.draw(g, p, w, h, u, avoid);
        }
        if (theme.overlayTexture != null) {
            BufferedImage tex = textures.apply(theme.overlayTexture);
            if (tex != null) {
                drawTexture(tex, "stretch");
            }
        }
        if (theme.headerScrim.getAlpha() > 0) {
            g.setPaint(new GradientPaint(0, 0, theme.headerScrim, 0, gridTop + 10, withAlpha(theme.headerScrim, 0)));
            g.fillRect(0, 0, w, (int) gridTop + 10);
        }
        if (theme.headerScrim.getAlpha() > 0) {
            float fh = layout == Layout.LANDSCAPE ? 96 : 130;
            g.setPaint(new GradientPaint(0, h - fh, withAlpha(theme.headerScrim, 0), 0, h, theme.headerScrim));
            g.fillRect(0, (int) (h - fh), w, (int) fh + 1);
        }
        if (theme.vignette > 0) {
            float r = (float) Math.hypot(w, h) * 0.62f;
            g.setPaint(new RadialGradientPaint(w / 2f, h * 0.45f, r, new float[]{0.45f, 1f},
                    new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, (int) (255 * Patterns.clamp(theme.vignette)))}));
            g.fillRect(0, 0, w, h);
        }
        if (theme.grain > 0) {
            g.setPaint(new TexturePaint(grain(theme.grain), new Rectangle2D.Float(0, 0, 192, 192)));
            g.fillRect(0, 0, w, h);
        }
    }

    /** The gradient and the background texture. */
    private void backdrop() {
        List<Color> colors = theme.background;
        double a = Math.toRadians(theme.backgroundAngle);
        double half = (Math.abs(Math.cos(a)) * w + Math.abs(Math.sin(a)) * h) / 2;
        double cx = w / 2.0, cy = h / 2.0;
        Point2D p0 = new Point2D.Double(cx - Math.cos(a) * half, cy - Math.sin(a) * half);
        Point2D p1 = new Point2D.Double(cx + Math.cos(a) * half, cy + Math.sin(a) * half);
        if (colors.size() == 1) {
            g.setColor(colors.get(0));
        } else {
            float[] fr = new float[colors.size()];
            for (int i = 0; i < fr.length; i++) {
                fr[i] = i / (float) (fr.length - 1);
            }
            g.setPaint(new LinearGradientPaint(p0, p1, fr, colors.toArray(new Color[0])));
        }
        g.fillRect(0, 0, w, h);

        if (theme.backgroundTexture != null) {
            BufferedImage tex = textures.apply(theme.backgroundTexture);
            if (tex != null) {
                withAlpha(theme.textureOpacity, () -> drawTexture(tex, theme.textureMode));
            }
        }
    }

    private void drawTexture(BufferedImage tex, String mode) {
        Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        boolean pixel = tex.getWidth() <= 512 && tex.getHeight() <= 512;
        if (pixel) {
            // Small textures are pixel art: keep their pixels sharp.
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        }
        switch (mode) {
            case "tile" -> {
                float s = Math.max(1, Math.round(w / 400f));
                g.setPaint(new TexturePaint(tex, new Rectangle2D.Float(0, 0, tex.getWidth() * s, tex.getHeight() * s)));
                g.fillRect(0, 0, w, h);
            }
            case "stretch" -> g.drawImage(tex, 0, 0, w, h, null);
            default -> {
                double s = Math.max(w / (double) tex.getWidth(), h / (double) tex.getHeight());
                int tw = (int) Math.ceil(tex.getWidth() * s), th = (int) Math.ceil(tex.getHeight() * s);
                g.drawImage(tex, (w - tw) / 2, (h - th) / 2, tw, th, null);
            }
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
    }

    private static BufferedImage grain(float strength) {
        BufferedImage n = new BufferedImage(192, 192, BufferedImage.TYPE_INT_ARGB);
        Random rnd = new Random(1234);
        int max = (int) (255 * Patterns.clamp(strength));
        for (int y = 0; y < 192; y++) {
            for (int x = 0; x < 192; x++) {
                int a = (int) (rnd.nextFloat() * max);
                int v = rnd.nextBoolean() ? 255 : 0;
                n.setRGB(x, y, (a << 24) | (v << 16) | (v << 8) | v);
            }
        }
        return n;
    }

    private void frame() {
        if (theme.frameWidth <= 0) {
            return;
        }
        float fw = theme.frameWidth;
        g.setColor(theme.frame);
        g.setStroke(new BasicStroke(fw));
        float inset = 16 + fw / 2;
        g.draw(new RoundRectangle2D.Float(inset, inset, w - inset * 2, h - inset * 2, 44, 44));
    }

    // Header

    /** The landscape header: face, name and facts on the left, the title on the right. Returns where the grid starts. */
    private float header() {
        float pad = 56, size = 128;
        headBox(pad, pad, size);
        float x = pad + size + 32;

        // The title block on the right.
        Font title = fonts.get(Weight.HEAVY, 21, 0.22f);
        String titleText = labels.get("title").toUpperCase();
        float tw = width(titleText, title);
        drawText(titleText, title, theme.accent, w - pad - tw, pad + 26, false);
        Font sub = fonts.get(Weight.SEMIBOLD, 18);
        float sw = width(content.subtitle(), sub);
        drawText(content.subtitle(), sub, theme.textMuted, w - pad - sw, pad + 54, false);
        partyDots(w - pad, pad + 100, 17);
        float right = Math.max(Math.max(tw, sw), 6 * 30) + 40;

        Font nameFont = fit(content.trainerName(), Weight.HEAVY, 66, 36, w - x - pad - right);
        drawText(content.trainerName(), nameFont, theme.text, x, pad + 62, true);
        facts(x, pad + 82, w - pad - x);
        return pad + size + 34;
    }

    private float portraitHeader() {
        float pad = 64, size = 176;
        Font title = fonts.get(Weight.HEAVY, 24, 0.24f);
        String titleText = labels.get("title").toUpperCase();
        drawText(titleText, title, theme.accent, pad, pad + 24, false);
        Font sub = fonts.get(Weight.SEMIBOLD, 22);
        float sw = width(content.subtitle(), sub);
        drawText(content.subtitle(), sub, theme.textMuted, w - pad - sw, pad + 24, false);

        float top = pad + 60;
        headBox(pad, top, size);
        float x = pad + size + 36;
        Font nameFont = fit(content.trainerName(), Weight.HEAVY, 72, 38, w - x - pad);
        drawText(content.trainerName(), nameFont, theme.text, x, top + 74, true);
        float factsBottom = facts(x, top + 98, w - x - pad);
        if (factsBottom <= top + 140) {
            partyDots(x + 6 * (17 * 2 + 9) - 9, top + 162, 17);
        }
        return top + size + 48;
    }

    /** One dot per party slot, right-aligned at {@code right}: filled for a Pokémon (with a sparkle if shiny), hollow for an empty slot. */
    private void partyDots(float right, float cy, float r) {
        int n = Math.min(6, content.slots().size());
        float step = r * 2 + 9;
        for (int i = 0; i < 6; i++) {
            float cx = right - r - (5 - i) * step;
            Ellipse2D dot = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
            if (i < n) {
                boolean shiny = content.slots().get(i).mon().shiny();
                g.setColor(shiny ? theme.shiny : theme.accent);
                g.fill(dot);
                if (shiny) {
                    g.setColor(theme.accentText);
                    g.fill(Shapes.sparkle(cx, cy, r * 0.62f));
                }
            } else {
                g.setColor(withAlpha(theme.textMuted, 0.6f));
                g.setStroke(new BasicStroke(2f));
                g.draw(new Ellipse2D.Float(cx - r + 1, cy - r + 1, r * 2 - 2, r * 2 - 2));
            }
        }
    }

    private void headBox(float x, float y, float size) {
        RoundRectangle2D box = new RoundRectangle2D.Float(x, y, size, size, 32, 32);
        softShadow(box, 18);
        g.setColor(mix(theme.accent, Color.BLACK, 0.15f));
        g.fill(box);
        float inset = 6;
        RoundRectangle2D inner = new RoundRectangle2D.Float(x + inset, y + inset, size - inset * 2, size - inset * 2, 24, 24);
        Shape clip = g.getClip();
        g.clip(inner);
        if (content.head() != null) {
            Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(content.head(), (int) (x + inset), (int) (y + inset), (int) (size - inset * 2), (int) (size - inset * 2), null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
        } else {
            g.setColor(mix(theme.accent, Color.BLACK, 0.45f));
            g.fill(inner);
            String initial = content.trainerName().isEmpty() ? "?" : content.trainerName().substring(0, 1).toUpperCase();
            Font f = fonts.get(Weight.HEAVY, size * 0.5f);
            drawText(initial, f, Color.WHITE, x + (size - width(initial, f)) / 2, y + size * 0.68f, false);
        }
        // A soft shine across the top of the face.
        g.setPaint(new GradientPaint(x, y, new Color(255, 255, 255, 46), x, y + size * 0.5f, new Color(255, 255, 255, 0)));
        g.fill(inner);
        g.setClip(clip);
    }

    /** The label/value chips under the name, wrapping onto a second row if they need to. */
    /** @return the bottom of the last row */
    private float facts(float x, float y, float maxW) {
        Font label = fonts.get(Weight.SEMIBOLD, 14, 0.12f);
        Font value = fonts.get(Weight.BOLD, 19);
        float ch = 40, gap = 12, cx = x, cy = y;
        for (CardContent.Fact fact : content.facts()) {
            String l = fact.label().toUpperCase();
            float cw = 18 + width(l, label) + 10 + width(fact.value(), value) + 18;
            if (cx > x && cx + cw > x + maxW) {
                cx = x;
                cy += ch + 10;
            }
            RoundRectangle2D chip = new RoundRectangle2D.Float(cx, cy, cw, ch, ch, ch);
            g.setColor(chipFill());
            g.fill(chip);
            g.setColor(theme.panelBorder);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(chip);
            drawText(l, label, theme.textMuted, cx + 18, cy + 25, false);
            drawText(fact.value(), value, theme.text, cx + 18 + width(l, label) + 10, cy + 27, false);
            cx += cw + gap;
        }
        return cy + ch;
    }

    private Color chipFill() {
        if (theme.chip != null) {
            return theme.chip;
        }
        return theme.isLight() ? new Color(255, 255, 255, 150) : new Color(0, 0, 0, 70);
    }

    // Party grid

    /** Where each party slot goes. */
    private List<Rectangle2D.Float> slotRects(float left, float top, float right, float bottom) {
        List<Rectangle2D.Float> out = new ArrayList<>();
        int n = content.slots().size();
        if (n == 0) {
            return out;
        }
        int[] rows = rowsFor(n);
        int cols = 0;
        for (int r : rows) {
            cols = Math.max(cols, r);
        }
        float gap = layout == Layout.LANDSCAPE ? 24 : 28;
        float cw = (right - left - gap * (cols - 1)) / cols;
        float rh = (bottom - top - gap * (rows.length - 1)) / rows.length;
        for (int r = 0; r < rows.length; r++) {
            float rowW = rows[r] * cw + (rows[r] - 1) * gap;
            float x = left + (right - left - rowW) / 2;
            float y = top + r * (rh + gap);
            for (int c = 0; c < rows[r]; c++) {
                out.add(new Rectangle2D.Float(x + c * (cw + gap), y, cw, rh));
            }
        }
        return out;
    }

    private void grid(List<Rectangle2D.Float> rects, float top, float bottom) {
        List<CardContent.Slot> slots = content.slots();
        if (slots.isEmpty()) {
            Font f = fonts.get(Weight.BOLD, 34);
            String s = labels.get("empty");
            drawText(s, f, theme.textMuted, (w - width(s, f)) / 2, (top + bottom) / 2, false);
            return;
        }
        // Every slot keeps room for the stats if any of them shows stats, so the rows line up.
        boolean anyStats = slots.stream().anyMatch(s -> s.mon().stats() != null);
        for (int i = 0; i < slots.size(); i++) {
            slot(slots.get(i), rects.get(i), anyStats);
        }
    }

    /** How many slots go on each row, for {@code n} Pokémon. */
    private int[] rowsFor(int n) {
        if (layout == Layout.LANDSCAPE) {
            return switch (n) {
                case 1 -> new int[]{1};
                case 2 -> new int[]{2};
                case 3 -> new int[]{3};
                case 4 -> new int[]{2, 2};
                case 5 -> new int[]{3, 2};
                default -> new int[]{3, 3};
            };
        }
        return switch (n) {
            case 1 -> new int[]{1};
            case 2 -> new int[]{1, 1};
            case 3 -> new int[]{1, 1, 1};
            case 4 -> new int[]{2, 2};
            case 5 -> new int[]{2, 2, 1};
            default -> new int[]{2, 2, 2};
        };
    }

    // The info block's rows, in units of k from its top: name, species line, type chips, then three stat rows.
    private static final float NAME_BASE = 34, SUB_BASE = 64, TYPES_TOP = 80, TYPE_H = 30, STATS_TOP = 122, ROW_H = 28;
    private static final float INFO_PAD = 24;

    private static float infoHeight(boolean stats) {
        return (stats ? STATS_TOP + ROW_H * 3 : TYPES_TOP + TYPE_H) + INFO_PAD;
    }

    private void slot(CardContent.Slot slot, Rectangle2D.Float rect, boolean anyStats) {
        CardMon mon = slot.mon();
        float x = rect.x, y = rect.y, sw = rect.width, sh = rect.height;
        float radius = theme.panelRadius;
        RoundRectangle2D panel = new RoundRectangle2D.Float(x, y, sw, sh, radius * 2, radius * 2);
        softShadow(panel, 14);
        Shape oldClip = g.getClip();
        g.clip(panel);
        // The background without its patterns, so stars and dots never show through behind the text.
        g.drawImage(base, 0, 0, null);
        g.setClip(oldClip);
        g.setColor(theme.panel);
        g.fill(panel);
        // Glass: a highlight across the top half.
        g.setPaint(new GradientPaint(x, y, new Color(255, 255, 255, theme.isLight() ? 70 : 22), x, y + sh * 0.55f, new Color(255, 255, 255, 0)));
        g.fill(panel);

        boolean wide = sw / sh > 1.25f;
        // Text scales with the slot, from the 6-slot landscape size up.
        float fit = Math.min(sw / 480f, sh / 290f);
        float k = wide ? clamp(fit, 1f, 1.45f) : clamp(fit * (layout == Layout.PORTRAIT ? 1f : 1.12f), 1f, fit > 1.6f ? 1.75f : 1.3f);
        float infoH = infoHeight(anyStats) * k;

        float modelX, modelY, modelW, modelH, infoX, infoTop, infoW;
        if (wide) {
            modelW = Math.min(sh * 1.2f, sw * 0.47f);
            modelH = sh;
            modelX = x;
            modelY = y;
            infoX = x + modelW + 6 * k;
            infoW = sw - modelW - 6 * k - 28 * k;
            infoTop = y + Math.max(18 * k, (sh - infoH) / 2 + 4 * k);
        } else {
            infoX = x + 28 * k;
            infoW = sw - 56 * k;
            infoTop = y + sh - infoH;
            modelX = x;
            modelY = y;
            modelW = sw;
            modelH = infoTop - y + 6 * k;
        }

        g.clip(panel);
        Color glow = mon.egg() || mon.types().isEmpty() ? theme.accent : theme.typeColor(mon.types().get(0).id());
        if (mon.shiny()) {
            shinySheen(x, y, sw, sh);
        }
        model(slot, glow, modelX, modelY, modelW, modelH, k, wide);
        g.setClip(oldClip);

        // Border, gold for shinies.
        if (mon.shiny()) {
            g.setPaint(new LinearGradientPaint(x, y, x + sw, y + sh, new float[]{0, 0.5f, 1},
                    new Color[]{theme.shiny, new Color(255, 250, 225), mix(theme.shiny, new Color(255, 140, 60), 0.35f)}));
            g.setStroke(new BasicStroke(5f));
        } else {
            g.setColor(theme.panelBorder);
            g.setStroke(new BasicStroke(2f));
        }
        g.draw(new RoundRectangle2D.Float(x + 1, y + 1, sw - 2, sh - 2, radius * 2 - 2, radius * 2 - 2));

        if (!mon.egg()) {
            levelPill(mon, x + 18 * k, y + 18 * k, k);
        }
        float bs = 34 * k;
        if (slot.ball() != null) {
            g.drawImage(slot.ball(), (int) (x + sw - bs - 16 * k), (int) (y + 16 * k), (int) bs, (int) bs, null);
        }
        // In a wide slot the name can run under the ball; keep clear of it.
        float nameRoom = infoW;
        if (wide && slot.ball() != null && infoTop < y + 16 * k + bs + 4 * k) {
            nameRoom = x + sw - bs - 26 * k - infoX;
        }
        if (mon.egg()) {
            eggInfo(mon, infoX, infoTop, infoW, infoH, k, !wide);
        } else {
            info(mon, infoX, infoTop, infoW, nameRoom, k);
        }
    }

    private void model(CardContent.Slot slot, Color glow, float x, float y, float bw, float bh, float k, boolean wide) {
        CardMon mon = slot.mon();
        float cx = x + bw / 2;
        float floor = y + bh - Math.min(bw, bh) * (wide ? 0.1f : 0.07f);
        // Room at the top for the level pill.
        float top = y + (wide ? 54 * k : Math.max(24 * k, bh * 0.055f));
        float glowR = Math.min(bw, bh) * 0.56f;
        float glowY = (top + floor) / 2;
        if (theme.glow > 0) {
            Color c = withAlpha(glow, theme.glow);
            g.setPaint(new RadialGradientPaint(cx, glowY, glowR, new float[]{0, 0.55f, 1},
                    new Color[]{c, withAlpha(glow, theme.glow * 0.35f), withAlpha(glow, 0)}));
            g.fill(new Ellipse2D.Float(cx - glowR, glowY - glowR, glowR * 2, glowR * 2));
        }
        // A soft shadow for the Pokémon to stand on.
        float shW = Math.min(bw, bh) * 0.58f, shH = shW * 0.16f;
        g.setPaint(new RadialGradientPaint(cx, floor, shW / 2, new float[]{0, 1},
                new Color[]{new Color(0, 0, 0, 90), new Color(0, 0, 0, 0)}));
        g.fill(new Ellipse2D.Float(cx - shW / 2, floor - shH / 2, shW, shH));

        float maxW = bw * (wide ? 0.84f : 0.82f), maxH = floor - top;
        BufferedImage img = slot.model();
        if (mon.egg() && img == null) {
            egg(cx, floor + shH * 0.15f, Math.min(maxH * 0.8f, maxW * 0.7f));
        } else if (img != null) {
            double s = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
            if (img.getWidth() > 96) {
                // A model picture: past this it only gets blurry.
                s = Math.min(s, 1.7);
            }
            int dw = (int) Math.round(img.getWidth() * s), dh = (int) Math.round(img.getHeight() * s);
            if (s > 2.2 && img.getWidth() <= 96) {
                // A small sprite: scale it up without blurring.
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            }
            int mx = (int) (cx - dw / 2f), my = (int) (floor + shH * 0.2f - dh);
            if (mon.shiny()) {
                // Beside the picture and behind it, so they never sit on the Pokémon itself.
                g.setColor(theme.shiny);
                float right = Math.min(mx + dw + 6 * k, x + bw - 24 * k), left = Math.max(mx - 6 * k, x + 24 * k);
                g.fill(Shapes.sparkle(right, my + dh * 0.18f, 14 * k));
                g.fill(Shapes.sparkle(right + 4 * k, my + dh * 0.38f, 8 * k));
                g.fill(Shapes.sparkle(left, my + dh * 0.72f, 10 * k));
            }
            if (theme.rim > 0) {
                rim(img, mx, my, dw, dh, Math.max(2f, 3.5f * k));
            }
            g.drawImage(img, mx, my, dw, dh, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        } else {
            // No picture at all: a plain silhouette circle with a question mark.
            float r = Math.min(maxW, maxH) * 0.32f;
            float cy = (top + floor) / 2;
            g.setColor(withAlpha(theme.text, 0.12f));
            g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            Font f = fonts.get(Weight.HEAVY, r * 1.1f);
            drawText("?", f, withAlpha(theme.text, 0.5f), cx - width("?", f) / 2, cy + r * 0.38f, false);
        }
    }

    /**
     * A soft light outline round the model, so dark Pokémon stand out from dark panels: the picture's silhouette,
     * drawn in a ring of offsets behind it.
     */
    private void rim(BufferedImage img, int x, int y, int dw, int dh, float r) {
        int pad = (int) Math.ceil(r) + 1;
        BufferedImage sil = new BufferedImage(dw + pad * 2, dh + pad * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = sil.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        sg.drawImage(img, pad, pad, dw, dh, null);
        sg.setComposite(AlphaComposite.SrcIn);
        sg.setColor(theme.rimColor);
        sg.fillRect(0, 0, sil.getWidth(), sil.getHeight());
        sg.dispose();
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Patterns.clamp(theme.rim) / 4f));
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            g.drawImage(sil, x - pad + (int) Math.round(Math.cos(a) * r), y - pad + (int) Math.round(Math.sin(a) * r), null);
        }
        g.setComposite(old);
    }

    private void egg(float cx, float bottom, float eh) {
        Shape egg = Shapes.egg(cx, bottom, eh);
        Color shell = theme.isLight() ? new Color(255, 251, 240) : new Color(250, 244, 228);
        g.setPaint(new RadialGradientPaint(cx - eh * 0.15f, bottom - eh * 0.7f, eh * 0.9f, new float[]{0, 1},
                new Color[]{Color.WHITE, mix(shell, theme.accent, 0.18f)}));
        g.fill(egg);
        Shape clip = g.getClip();
        g.clip(egg);
        g.setColor(withAlpha(theme.accent, 0.55f));
        Random rnd = new Random(42);
        for (int i = 0; i < 7; i++) {
            float r = eh * (0.06f + rnd.nextFloat() * 0.07f);
            float sx = cx + (rnd.nextFloat() - 0.5f) * eh * 0.7f, sy = bottom - eh * (0.15f + rnd.nextFloat() * 0.7f);
            g.fill(new Ellipse2D.Float(sx - r, sy - r, r * 2, r * 1.6f));
        }
        g.setClip(clip);
        g.setColor(new Color(0, 0, 0, 40));
        g.setStroke(new BasicStroke(2f));
        g.draw(egg);
    }

    private void shinySheen(float x, float y, float sw, float sh) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, theme.isLight() ? 0.22f : 0.13f));
        g.setPaint(new LinearGradientPaint(x, y, x + sw, y + sh, new float[]{0, 0.25f, 0.5f, 0.75f, 1},
                new Color[]{new Color(255, 120, 200), new Color(255, 230, 120), new Color(120, 255, 210),
                        new Color(120, 170, 255), new Color(220, 120, 255)}, MultipleGradientPaint.CycleMethod.REFLECT));
        g.fillRect((int) x, (int) y, (int) sw, (int) sh);
        g.setComposite(old);
    }

    private void levelPill(CardMon mon, float x, float y, float k) {
        Font f = fonts.get(Weight.BOLD, 17 * k);
        String s = labels.get("level", mon.level());
        float spark = mon.shiny() ? 24 * k : 0;
        float pw = width(s, f) + 24 * k + spark, ph = 32 * k;
        RoundRectangle2D pill = new RoundRectangle2D.Float(x, y, pw, ph, ph, ph);
        g.setColor(mon.shiny() ? theme.shiny : theme.accent);
        g.fill(pill);
        drawText(s, f, theme.accentText, x + 12 * k, y + ph * 0.7f, false);
        if (mon.shiny()) {
            // The shiny mark rides in the pill, so it never crowds the name.
            g.setColor(theme.accentText);
            g.fill(Shapes.sparkle(x + pw - 12 * k - spark / 2 + 6 * k, y + ph / 2, 9 * k));
        }
    }

    /** Small caps labels such as NATURE: a little brighter than the secondary text, to read at small sizes. */
    private Color labelColor() {
        return mix(theme.textMuted, theme.text, 0.3f);
    }

    /** Gold for perfect IVs; darker on light themes so it reads on white. */
    private Color perfectColor() {
        return luminance(theme.text) < 0.5 ? new Color(0xA8, 0x6A, 0x00) : theme.shiny;
    }

    private void eggInfo(CardMon mon, float x, float top, float maxW, float infoH, float k, boolean centre) {
        // Centred in the info block: there is nothing else to show for an egg.
        float y = top + Math.max(0, (infoH - (SUB_BASE + INFO_PAD) * k) / 2);
        Font nameFont = fit(mon.name(), Weight.BOLD, 36 * k, 20 * k, maxW);
        float nx = centre ? x + (maxW - width(mon.name(), nameFont)) / 2 : x;
        drawText(mon.name(), nameFont, theme.text, nx, y + NAME_BASE * k, true);
        String hint = labels.get("egg_hint");
        Font f = fit(hint, Weight.SEMIBOLD, 18 * k, 13 * k, maxW);
        drawText(hint, f, theme.textMuted, centre ? x + (maxW - width(hint, f)) / 2 : x, y + SUB_BASE * k, false);
    }

    private void info(CardMon mon, float x, float top, float maxW, float nameRoom, float k) {
        // Name, then gender and shiny marks.
        float icons = mon.gender() != CardMon.Gender.NONE ? 32 * k : 0;
        Font nameFont = fit(mon.name(), Weight.BOLD, 36 * k, 20 * k, nameRoom - icons);
        float base = top + NAME_BASE * k;
        drawText(mon.name(), nameFont, theme.text, x, base, true);
        float ix = x + width(mon.name(), nameFont) + 10 * k;
        float is = 22 * k;
        if (mon.gender() == CardMon.Gender.MALE) {
            Shapes.male(g, ix, base - is * 0.95f, is, theme.male);
            ix += is + 10 * k;
        } else if (mon.gender() == CardMon.Gender.FEMALE) {
            Shapes.female(g, ix, base - is * 1.02f, is, theme.female);
            ix += is + 10 * k;
        }

        String sub = subtitle(mon);
        if (sub != null) {
            Font f = fit(sub, Weight.SEMIBOLD, 19 * k, 14 * k, maxW);
            drawText(sub, f, theme.textMuted, x, top + SUB_BASE * k, false);
        }

        // Type chips.
        float cx = x, ty = top + TYPES_TOP * k;
        Font tf = fonts.get(Weight.BOLD, 15 * k, 0.1f);
        float th = TYPE_H * k;
        for (CardMon.TypeChip type : mon.types()) {
            String label = type.label().toUpperCase();
            float tw = width(label, tf) + 26 * k;
            Color c = theme.typeColor(type.id());
            RoundRectangle2D chip = new RoundRectangle2D.Float(cx, ty, tw, th, th, th);
            g.setPaint(new GradientPaint(cx, ty, mix(c, Color.WHITE, 0.12f), cx, ty + th, mix(c, Color.BLACK, 0.12f)));
            g.fill(chip);
            g.setColor(withAlpha(theme.text, theme.isLight() ? 0.28f : 0.42f));
            g.setStroke(new BasicStroke(2f));
            g.draw(chip);
            drawText(label, tf, luminance(c) > 0.62 ? new Color(30, 30, 30) : Color.WHITE, cx + 13 * k, ty + th * 0.69f, false);
            cx += tw + 8 * k;
        }

        CardMon.Stats stats = mon.stats();
        if (stats == null) {
            return;
        }
        float rowH = ROW_H * k;
        float y = top + STATS_TOP * k;
        Font lf = fonts.get(Weight.SEMIBOLD, 15 * k, 0.08f);
        Font vf = fonts.get(Weight.SEMIBOLD, 18 * k);
        Color lc = labelColor();
        float labelW = Math.max(width(labels.get("nature").toUpperCase(), lf), width(labels.get("ability").toUpperCase(), lf));
        labelW = Math.max(labelW, width(labels.get("ivs").toUpperCase(), lf)) + 14 * k;
        String[][] rows = {{labels.get("nature"), stats.nature()}, {labels.get("ability"), stats.ability()}};
        for (String[] row : rows) {
            if (row[1] != null) {
                drawText(row[0].toUpperCase(), lf, lc, x, y + rowH * 0.62f, false);
                Font f = fit(row[1], Weight.SEMIBOLD, 18 * k, 12 * k, maxW - labelW);
                drawText(row[1], f, theme.text, x + labelW, y + rowH * 0.66f, false);
            }
            y += rowH;
        }
        // IVs: a bar and the total, always on the last row so they line up across the card.
        drawText(labels.get("ivs").toUpperCase(), lf, lc, x, y + rowH * 0.62f, false);
        String total = stats.ivTotal() + "/" + stats.ivMaxTotal();
        Font totalFont = stats.perfect() ? fonts.get(Weight.BOLD, 18 * k) : vf;
        String widest = stats.ivMaxTotal() + "/" + stats.ivMaxTotal();
        float totalW = width(widest, fonts.get(Weight.BOLD, 18 * k)) + 18 * k;
        // The bar starts after its own short label, not the column the longer labels need, to get more length.
        float ivLabelW = width(labels.get("ivs").toUpperCase(), lf) + 12 * k;
        float bx = x + ivLabelW, bw = maxW - ivLabelW - totalW - 8 * k, bh = 9 * k, by = y + rowH * 0.5f - bh / 2;
        if (bw > 20) {
            RoundRectangle2D track = new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh);
            g.setColor(withAlpha(theme.text, 0.14f));
            g.fill(track);
            float frac = stats.ivMaxTotal() == 0 ? 0 : stats.ivTotal() / (float) stats.ivMaxTotal();
            float fw = Math.max(bh, bw * frac);
            Color c0 = stats.perfect() ? perfectColor() : mix(theme.accent, Color.WHITE, 0.1f);
            Color c1 = stats.perfect() ? mix(perfectColor(), Color.WHITE, 0.6f) : mix(theme.accent, Color.WHITE, 0.45f);
            g.setPaint(new GradientPaint(bx, by, c0, bx + fw, by, c1));
            g.fill(new RoundRectangle2D.Float(bx, by, fw, bh, bh, bh));
        }
        if (stats.perfect()) {
            g.setColor(perfectColor());
            g.fill(Shapes.sparkle(x + maxW - width(total, totalFont) - 11 * k, y + rowH * 0.47f, 7.5f * k));
        }
        drawText(total, totalFont, stats.perfect() ? perfectColor() : theme.text, x + maxW - width(total, totalFont), y + rowH * 0.66f, false);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    @Nullable
    private String subtitle(CardMon mon) {
        if (mon.egg()) {
            return null;
        }
        String species = mon.species();
        if (species != null && mon.form() != null) {
            return mon.form() + " " + species;
        }
        if (species != null) {
            return species;
        }
        if (mon.form() != null) {
            return mon.dex() > 0 ? mon.form() + "  ·  " + labels.get("dex", String.format("%03d", mon.dex())) : mon.form();
        }
        // Nothing else to say: the Pokédex number keeps the line from looking empty.
        return mon.dex() > 0 ? labels.get("dex", String.format("%03d", mon.dex())) : null;
    }

    // Footer

    private void footer() {
        float pad = layout == Layout.LANDSCAPE ? 56 : 64;
        float base = h - (layout == Layout.LANDSCAPE ? 30 : 46) - (theme.frameWidth > 0 ? 8 : 0);
        if (content.credit() != null) {
            Font f = fonts.get(Weight.SEMIBOLD, layout == Layout.LANDSCAPE ? 17 : 22, 0.04f);
            float s = layout == Layout.LANDSCAPE ? 17 : 22;
            // A tiny card icon before the credit.
            RoundRectangle2D icon = new RoundRectangle2D.Float(pad, base - s * 0.92f, s * 0.78f, s, s * 0.25f, s * 0.25f);
            Color cc = theme.isLight() ? mix(theme.textMuted, theme.text, 0.45f) : withAlpha(theme.textMuted, 0.9f);
            g.setColor(cc);
            g.setStroke(new BasicStroke(2f));
            g.draw(icon);
            g.fill(Shapes.sparkle(pad + s * 0.39f, base - s * 0.42f, s * 0.24f));
            drawText(content.credit(), f, cc, pad + s * 1.2f, base, false);
        }
        if (content.watermark() != null && !content.watermark().isBlank()) {
            Font f = fonts.get(Weight.BOLD, layout == Layout.LANDSCAPE ? 20 : 26, 0.05f);
            String s = content.watermark();
            drawText(s, f, theme.accent, w - pad - width(s, f), base, false);
        }
    }

    // Helpers

    private void softShadow(Shape shape, float spread) {
        Color c = theme.shadow;
        if (c.getAlpha() == 0) {
            return;
        }
        int steps = 6;
        Rectangle2D b = shape.getBounds2D();
        for (int i = steps; i >= 1; i--) {
            float grow = spread * i / steps;
            float alpha = c.getAlpha() / 255f / steps * 1.3f;
            g.setColor(withAlpha(c, alpha));
            g.fill(new RoundRectangle2D.Double(b.getX() - grow / 2, b.getY() - grow / 2 + spread * 0.45, b.getWidth() + grow,
                    b.getHeight() + grow, theme.panelRadius * 2 + grow, theme.panelRadius * 2 + grow));
        }
    }

    private Font fit(String text, Weight weight, float size, float min, float maxW) {
        Font f = fonts.get(weight, size);
        while (size > min && width(text, f) > maxW) {
            size -= 1;
            f = fonts.get(weight, size);
        }
        return f;
    }

    private float width(String text, Font font) {
        Font f = CardFonts.forText(font, text);
        return (float) f.getStringBounds(text, g.getFontRenderContext()).getWidth();
    }

    private void drawText(String text, Font font, Color color, float x, float y, boolean shadow) {
        Font f = CardFonts.forText(font, text);
        g.setFont(f);
        if (shadow && theme.textShadow > 0) {
            g.setColor(new Color(0, 0, 0, (int) (255 * Patterns.clamp(theme.textShadow))));
            g.drawString(text, x, y + Math.max(2, f.getSize2D() / 22));
        }
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private void withAlpha(float alpha, Runnable r) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Patterns.clamp(alpha)));
        r.run();
        g.setComposite(old);
    }

    static Color withAlpha(Color c, float alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (Patterns.clamp(alpha) * c.getAlpha()));
    }

    static Color mix(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    static double luminance(Color c) {
        return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
    }

}
