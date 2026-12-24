package braintraining.ui;

import java.awt.*;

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

    /** Yazıyı dikdörtgenin tam ortasına yazar. */
    public static void centeredText(Graphics2D g, String text, Rectangle r, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, r.x + (r.width - fm.stringWidth(text)) / 2,
                r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent());
    }
}
