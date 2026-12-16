package braintraining.games.watersort;

import braintraining.ui.Theme;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Şişeleri, sıvı katmanlarını, ipucu okunu, dökülen sıvı akışını ve oyun sonu
 * kartını çizen yardımcı sınıf. Oyun mantığı bilmez; ne çizeceğini parametrelerden alır.
 */
final class BottlePainter {

    static final int NECK = 14;
    static final Color HINT_COLOR = new Color(236, 152, 20);
    static final Color DROP_OK = Theme.SUCCESS;
    static final Color DROP_BAD = Theme.ERROR;

    private static final Color GLASS = new Color(255, 255, 255, 170);
    private static final Color GLASS_BORDER = new Color(120, 118, 112);
    private static final Color HIDDEN_LAYER = new Color(88, 88, 96);
    private static final Color SYMBOL_OUTLINE = new Color(0, 0, 0, 150);
    private static final Color OVERLAY = new Color(250, 248, 242, 235);
    private static final Font HIDDEN_FONT = Theme.font(Font.BOLD, 18);
    private static final Font CARD_TITLE_FONT = Theme.font(Font.BOLD, 24);
    private static final Font CARD_FONT = Theme.font(Font.PLAIN, 16);
    private static final Font CARD_ADVICE_FONT = Theme.font(Font.BOLD, 15);
    private static final Font CARD_HINT_FONT = Theme.font(Font.PLAIN, 13);

    /**
     * Dökme animasyonunda bir şişenin geçici durumu.
     *
     * @param incoming      hedef şişeye yeni gelen katman sayısı (en üstteki katmanlar)
     * @param incomingScale bu katmanların ne kadarının doldu (0..1)
     * @param outgoing      kaynak şişeden çıkmakta olan katman sayısı
     * @param outgoingColor çıkan sıvının rengi
     * @param outgoingScale çıkan sıvının ne kadarının hâlâ şişede olduğu (1..0)
     */
    record Pouring(int incoming, double incomingScale, int outgoing, int outgoingColor, double outgoingScale) {
        static final Pouring NONE = new Pouring(0, 1, 0, 0, 0);
    }

    private BottlePainter() {
    }

    // ------------------------------------------------------------------ şişe

    static void drawBottle(Graphics2D g, Puzzle puzzle, int bottle, boolean[] revealed, Rectangle r,
                           boolean symbols, Color border, float borderWidth, Pouring pouring) {
        int capacity = puzzle.getCapacity();
        double layerHeight = (r.height - NECK) / (double) capacity;
        Shape glass = new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 22, 22);

        g.setColor(GLASS);
        g.fill(glass);

        // Sıvı katmanları şişenin içine kırpılarak çizilir (alt köşeler yuvarlak kalır).
        Shape oldClip = g.getClip();
        Area clip = new Area(glass);
        clip.intersect(new Area(new Rectangle(r.x, r.y + NECK, r.width, r.height - NECK)));
        g.clip(clip);

        int size = puzzle.getSize(bottle);
        double bottom = r.y + r.height;
        double filled = 0;   // alttan itibaren dolu yükseklik
        for (int k = 0; k < size; k++) {
            double scale = k >= size - pouring.incoming() ? pouring.incomingScale() : 1;
            double height = layerHeight * scale;
            boolean wholeLayer = scale >= 0.99;
            drawLayer(g, puzzle, bottle, k, revealed[k], symbols && wholeLayer,
                    r.x, bottom - filled - height, r.width, height);
            filled += height;
        }
        if (pouring.outgoing() > 0 && pouring.outgoingScale() > 0) {
            double height = layerHeight * pouring.outgoing() * pouring.outgoingScale();
            g.setColor(LiquidColor.colorOf(pouring.outgoingColor()));
            g.fill(new Rectangle2D.Double(r.x, bottom - filled - height, r.width, height));
        }
        g.setClip(oldClip);

        g.setStroke(new BasicStroke(borderWidth));
        g.setColor(border == null ? GLASS_BORDER : border);
        g.draw(glass);

        if (puzzle.isComplete(bottle)) {
            drawCheck(g, r.getCenterX(), r.y - 14);
        }
    }

    static void drawPlaceholder(Graphics2D g, Rectangle r) {
        g.setColor(GLASS_BORDER);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[] {6, 6}, 0));
        g.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 22, 22));
    }

    private static void drawLayer(Graphics2D g, Puzzle puzzle, int bottle, int index, boolean visible,
                                  boolean symbol, double x, double y, double width, double height) {
        Rectangle2D.Double layer = new Rectangle2D.Double(x, y, width, Math.ceil(height));
        if (!visible) {
            g.setColor(HIDDEN_LAYER);
            g.fill(layer);
            g.setColor(Color.WHITE);
            g.setFont(HIDDEN_FONT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString("?", (float) (x + (width - fm.stringWidth("?")) / 2.0),
                    (float) (y + (height + fm.getAscent() - fm.getDescent()) / 2.0));
            return;
        }
        int color = puzzle.getColor(bottle, index);
        g.setColor(LiquidColor.colorOf(color));
        g.fill(layer);
        if (symbol) {
            double size = Math.min(height * 0.62, width * 0.5);
            Shape shape = LiquidColor.symbolOf(color, x + width / 2, y + height / 2, size);
            g.setColor(Color.WHITE);
            g.fill(shape);
            g.setColor(SYMBOL_OUTLINE);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(shape);
        }
    }

    /** Tamamlanan şişenin üstüne yeşil bir onay işareti. */
    private static void drawCheck(Graphics2D g, double cx, double cy) {
        Path2D.Double check = new Path2D.Double();
        check.moveTo(cx - 8, cy);
        check.lineTo(cx - 2, cy + 6);
        check.lineTo(cx + 9, cy - 7);
        g.setColor(Theme.SUCCESS);
        g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(check);
    }

    // ------------------------------------------------------------------ akış ve ipucu

    /** Eğilen şişenin ağzından hedef şişedeki sıvı yüzeyine akan sıvı. */
    static void drawStream(Graphics2D g, double fromX, double fromY, double toX, double toY, int color) {
        g.setColor(LiquidColor.colorOf(color));
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double stream = new Path2D.Double();
        stream.moveTo(fromX, fromY);
        stream.quadTo(toX, fromY, toX, toY);   // ağızdan çıkıp aşağı doğru kıvrılır
        g.draw(stream);
    }

    /** İpucu: kaynak şişeden hedef şişeye kavisli bir ok. */
    static void drawHintArrow(Graphics2D g, Rectangle from, Rectangle to) {
        double x1 = from.getCenterX();
        double y1 = from.y - 8;
        double x2 = to.getCenterX();
        double y2 = to.y - 8;
        double controlY = Math.min(y1, y2) - 70;
        QuadCurve2D.Double curve = new QuadCurve2D.Double(x1, y1, (x1 + x2) / 2, controlY, x2, y2);

        g.setColor(HINT_COLOR);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(curve);

        // ok ucu: eğrinin son yönüne göre iki kısa çizgi
        double angle = Math.atan2(y2 - controlY, x2 - (x1 + x2) / 2);
        for (double side : new double[] {-0.5, 0.5}) {
            double a = angle + Math.PI + side;
            g.draw(new java.awt.geom.Line2D.Double(x2, y2, x2 + 14 * Math.cos(a), y2 + 14 * Math.sin(a)));
        }
    }

    // ------------------------------------------------------------------ sonuç kartı

    /** Oyun sonunda şişelerin üstüne açılan, planlama istatistiklerini gösteren kart. */
    static void drawResultCard(Graphics2D g, int panelWidth, int panelHeight,
                               String title, boolean success, String[] lines, String advice) {
        int width = Math.min(480, panelWidth - 20);
        int height = 96 + lines.length * 26 + 70;
        int x = (panelWidth - width) / 2;
        int y = Math.max(0, (panelHeight - height) / 2);

        g.setColor(new Color(0, 0, 0, 40));
        g.fillRoundRect(x + 3, y + 5, width, height, 24, 24);
        g.setColor(OVERLAY);
        g.fillRoundRect(x, y, width, height, 24, 24);
        g.setColor(success ? Theme.SUCCESS : Theme.ERROR);
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(x, y, width, height, 24, 24);

        int cx = x + width / 2;
        int lineY = y + 42;
        g.setFont(CARD_TITLE_FONT);
        drawCentered(g, title, cx, lineY);

        g.setFont(CARD_FONT);
        g.setColor(Theme.TEXT);
        lineY += 36;
        for (String line : lines) {
            drawCentered(g, line, cx, lineY);
            lineY += 26;
        }

        g.setFont(CARD_ADVICE_FONT);
        g.setColor(Theme.ACCENT_PLANNING);
        lineY += 8;
        for (String part : wrap(g, advice, width - 40)) {
            drawCentered(g, part, cx, lineY);
            lineY += 20;
        }

        g.setFont(CARD_HINT_FONT);
        g.setColor(Theme.TEXT_MUTED);
        drawCentered(g, "Devam etmek için tıkla", cx, y + height - 14);
    }

    private static void drawCentered(Graphics2D g, String text, int cx, int baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
    }

    /** Uzun bir cümleyi verilen genişliğe sığacak satırlara böler. */
    private static java.util.List<String> wrap(Graphics2D g, String text, int maxWidth) {
        FontMetrics fm = g.getFontMetrics();
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
