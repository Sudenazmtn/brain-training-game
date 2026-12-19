package braintraining.ui;

import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Beyaz, yuvarlak köşeli, ince çerçeveli kart. Kural ve sonuç kartları bunu kullanır.
 * Swing'in hazır kenarlıkları yuvarlak köşeyi düzgün çizemediği için kart kendisi çizilir.
 */
class RoundedPanel extends JPanel {

    private static final int ARC = 20;

    RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.5, getHeight() - 1.5,
                ARC, ARC);
        g2.setColor(Theme.SURFACE);
        g2.fill(shape);
        g2.setColor(Theme.BORDER);
        g2.draw(shape);
        g2.dispose();
    }
}
