package io.github.whosthatdeveloper.trainercards.card;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** Small vector icons, drawn rather than taken from a font so they look the same everywhere. */
final class Shapes {

    private Shapes() {
    }

    /** A four-pointed sparkle centred on (cx, cy). */
    static Shape sparkle(double cx, double cy, double r) {
        double w = r * 0.28;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, cy - r);
        p.quadTo(cx + w * 0.35, cy - w * 0.35, cx + r, cy);
        p.quadTo(cx + w * 0.35, cy + w * 0.35, cx, cy + r);
        p.quadTo(cx - w * 0.35, cy + w * 0.35, cx - r, cy);
        p.quadTo(cx - w * 0.35, cy - w * 0.35, cx, cy - r);
        p.closePath();
        return p;
    }

    /** The male sign, fitting a box of {@code size} with its top-left at (x, y). */
    static void male(Graphics2D g, double x, double y, double size, Color color) {
        Stroke old = g.getStroke();
        float sw = (float) (size * 0.15);
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(color);
        double r = size * 0.3;
        double cx = x + size * 0.4, cy = y + size * 0.6;
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        double ax = x + size * 0.92, ay = y + size * 0.08;
        double sx = cx + r * 0.72, sy = cy - r * 0.72;
        g.draw(new Line2D.Double(sx, sy, ax, ay));
        GeneralPath head = new GeneralPath();
        head.moveTo(ax - size * 0.32, ay);
        head.lineTo(ax, ay);
        head.lineTo(ax, ay + size * 0.32);
        g.draw(head);
        g.setStroke(old);
    }

    /** The female sign, fitting a box of {@code size} with its top-left at (x, y). */
    static void female(Graphics2D g, double x, double y, double size, Color color) {
        Stroke old = g.getStroke();
        float sw = (float) (size * 0.15);
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(color);
        double r = size * 0.28;
        double cx = x + size * 0.5, cy = y + size * 0.34;
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.draw(new Line2D.Double(cx, cy + r, cx, y + size * 0.98));
        g.draw(new Line2D.Double(cx - size * 0.2, y + size * 0.8, cx + size * 0.2, y + size * 0.8));
        g.setStroke(old);
    }

    /** An egg standing on (cx, bottom), {@code h} tall. */
    static Shape egg(double cx, double bottom, double h) {
        double w = h * 0.78;
        double top = bottom - h;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, top);
        p.curveTo(cx + w * 0.42, top, cx + w * 0.5, bottom - h * 0.42, cx + w * 0.5, bottom - h * 0.36);
        p.curveTo(cx + w * 0.5, bottom - h * 0.12, cx + w * 0.28, bottom, cx, bottom);
        p.curveTo(cx - w * 0.28, bottom, cx - w * 0.5, bottom - h * 0.12, cx - w * 0.5, bottom - h * 0.36);
        p.curveTo(cx - w * 0.5, bottom - h * 0.42, cx - w * 0.42, top, cx, top);
        p.closePath();
        return p;
    }
}
