package braintraining.ui;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * Yıldız çizimi. Yıldızlar yazı karakteri (★) yerine çizilir; böylece her
 * bilgisayarda, yazı tipinden bağımsız olarak aynı görünür.
 *
 * Tek bir yıldız {@link javax.swing.JLabel} ikonu olarak kullanılabilir;
 * {@link #paintRow} ise yan yana dolu/boş yıldız sırası çizer.
 */
public class StarIcon implements Icon {

    private static final double INNER_RATIO = 0.45;

    private final int size;
    private final boolean filled;

    public StarIcon(int size, boolean filled) {
        this.size = size;
        this.filled = filled;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintStar(g2, x + size / 2.0, y + size / 2.0, size / 2.0, filled);
        g2.dispose();
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    /** Merkezi (cx, cy), dış yarıçapı radius olan beş köşeli bir yıldız çizer. */
    public static void paintStar(Graphics2D g, double cx, double cy, double radius, boolean filled) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = (i % 2 == 0) ? radius : radius * INNER_RATIO;
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            double px = cx + r * Math.cos(angle);
            double py = cy + r * Math.sin(angle);
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        g.setColor(filled ? Theme.STAR : Theme.STAR_EMPTY);
        g.fill(star);
    }

    /**
     * Ortası centerX olan bir yıldız sırası çizer: ilk {@code filledCount} tanesi dolu,
     * kalanlar boş.
     */
    public static void paintRow(Graphics2D g, int centerX, int centerY, int size,
                                int filledCount, int total, int gap) {
        int rowWidth = total * size + (total - 1) * gap;
        double x = centerX - rowWidth / 2.0 + size / 2.0;
        for (int i = 0; i < total; i++) {
            paintStar(g, x, centerY, size / 2.0, i < filledCount);
            x += size + gap;
        }
    }
}
