package braintraining.ui;

import java.awt.*;
import java.awt.geom.Path2D;

/** Kendi çizimini yapan bileşenlerin ortak çizim yardımcıları. */
public final class DrawUtils {

    private DrawUtils() {
    }

    /** Kenar yumuşatması açık bir kopya döndürür; işi biten çağıran {@code dispose()} etmelidir. */
    public static Graphics2D prepare(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    /** Yuvarlak köşeli dolu dikdörtgen; {@code border} null ise kenarlık çizilmez. */
    public static void roundRect(Graphics2D g, Rectangle r, int arc, Color fill, Color border) {
        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        if (border != null) {
            g.setColor(border);
            g.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, arc, arc);
        }
    }

    /** Yazıyı, o anki yazı tipiyle, yatayda verilen noktaya ortalayarak yazar. */
    public static void drawCentered(Graphics2D g, String text, int centerX, int baseline) {
        g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    /** Merkezi ve yarıçapı verilen kalp şekli. */
    public static Shape heart(double cx, double cy, double r) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(cx, cy + r);
        path.curveTo(cx - r * 1.4, cy - r * 0.1, cx - r * 0.6, cy - r * 1.2, cx, cy - r * 0.4);
        path.curveTo(cx + r * 0.6, cy - r * 1.2, cx + r * 1.4, cy - r * 0.1, cx, cy + r);
        path.closePath();
        return path;
    }

    /** Yazıyı dikdörtgenin tam ortasına yazar. */
    public static void centeredText(Graphics2D g, String text, Rectangle r, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, r.x + (r.width - fm.stringWidth(text)) / 2,
                r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent());
    }
}
