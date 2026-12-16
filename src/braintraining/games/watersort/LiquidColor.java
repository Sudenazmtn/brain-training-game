package braintraining.games.watersort;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Şişelerdeki sıvı renkleri. Bir seviyede ilk N renk kullanılır.
 *
 * Her rengin bir de simgesi vardır. Renk körü modunda simgeler katmanların üstüne
 * çizilir; böylece renkleri ayırt edemeyen biri de şekillere bakarak oynayabilir.
 */
enum LiquidColor {
    RED(new Color(222, 62, 62), Symbol.CIRCLE),
    BLUE(new Color(48, 112, 222), Symbol.SQUARE),
    GREEN(new Color(58, 168, 82), Symbol.TRIANGLE),
    YELLOW(new Color(246, 202, 44), Symbol.STAR),
    PURPLE(new Color(142, 82, 204), Symbol.DIAMOND),
    ORANGE(new Color(246, 138, 40), Symbol.PLUS),
    PINK(new Color(240, 122, 182), Symbol.HEART),
    CYAN(new Color(56, 192, 204), Symbol.CROSS),
    BROWN(new Color(132, 86, 52), Symbol.HEXAGON),
    GRAY(new Color(150, 150, 150), Symbol.TRIANGLE_DOWN);

    private final Color color;
    private final Symbol symbol;

    LiquidColor(Color color, Symbol symbol) {
        this.color = color;
        this.symbol = symbol;
    }

    static Color colorOf(int index) {
        return values()[index].color;
    }

    /** Rengin simgesi; merkezi (cx, cy), genişliği ve yüksekliği yaklaşık {@code size}. */
    static Shape symbolOf(int index, double cx, double cy, double size) {
        return values()[index].symbol.shape(cx, cy, size / 2);
    }

    /** Renk körü modunda kullanılan şekiller. */
    private enum Symbol {
        CIRCLE, SQUARE, TRIANGLE, STAR, DIAMOND, PLUS, HEART, CROSS, HEXAGON, TRIANGLE_DOWN;

        /** {@code r}: şeklin yarı genişliği. */
        Shape shape(double cx, double cy, double r) {
            switch (this) {
                case CIRCLE:
                    return new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
                case SQUARE:
                    return new Rectangle2D.Double(cx - r * 0.85, cy - r * 0.85, r * 1.7, r * 1.7);
                case TRIANGLE:
                    return polygon(cx, cy, r, 3, -Math.PI / 2);
                case TRIANGLE_DOWN:
                    return polygon(cx, cy, r, 3, Math.PI / 2);
                case DIAMOND:
                    return polygon(cx, cy, r, 4, -Math.PI / 2);
                case HEXAGON:
                    return polygon(cx, cy, r, 6, 0);
                case STAR:
                    return star(cx, cy, r);
                case PLUS:
                    return plus(cx, cy, r, 0);
                case CROSS:
                    return plus(cx, cy, r, Math.PI / 4);
                default:
                    return heart(cx, cy, r);
            }
        }

        private static Shape polygon(double cx, double cy, double r, int corners, double startAngle) {
            Path2D.Double path = new Path2D.Double();
            for (int i = 0; i < corners; i++) {
                double angle = startAngle + 2 * Math.PI * i / corners;
                double x = cx + r * Math.cos(angle);
                double y = cy + r * Math.sin(angle);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.closePath();
            return path;
        }

        private static Shape star(double cx, double cy, double r) {
            Path2D.Double path = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double radius = i % 2 == 0 ? r : r * 0.45;
                double angle = -Math.PI / 2 + Math.PI * i / 5;
                double x = cx + radius * Math.cos(angle);
                double y = cy + radius * Math.sin(angle);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.closePath();
            return path;
        }

        /** Artı işareti; {@code rotation} = 45° ise çarpı olur. */
        private static Shape plus(double cx, double cy, double r, double rotation) {
            double t = r * 0.32;   // kol kalınlığının yarısı
            double[][] points = {
                {-t, -r}, {t, -r}, {t, -t}, {r, -t}, {r, t}, {t, t},
                {t, r}, {-t, r}, {-t, t}, {-r, t}, {-r, -t}, {-t, -t}
            };
            double cos = Math.cos(rotation);
            double sin = Math.sin(rotation);
            Path2D.Double path = new Path2D.Double();
            for (int i = 0; i < points.length; i++) {
                double x = cx + points[i][0] * cos - points[i][1] * sin;
                double y = cy + points[i][0] * sin + points[i][1] * cos;
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.closePath();
            return path;
        }

        private static Shape heart(double cx, double cy, double r) {
            Path2D.Double path = new Path2D.Double();
            path.moveTo(cx, cy + r);
            path.curveTo(cx - r * 1.4, cy - r * 0.1, cx - r * 0.6, cy - r * 1.2, cx, cy - r * 0.4);
            path.curveTo(cx + r * 0.6, cy - r * 1.2, cx + r * 1.4, cy - r * 0.1, cx, cy + r);
            path.closePath();
            return path;
        }
    }
}
