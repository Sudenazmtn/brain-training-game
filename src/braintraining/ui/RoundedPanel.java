package braintraining.ui;

import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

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
        Graphics2D g2 = DrawUtils.prepare(g);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.5, getHeight() - 1.5,
                ARC, ARC);
        g2.setColor(Theme.SURFACE);
        g2.fill(shape);
        g2.setColor(Theme.BORDER);
        g2.draw(shape);
        g2.dispose();
    }
}
