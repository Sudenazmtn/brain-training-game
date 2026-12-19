package braintraining.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * İnce, oksuz kaydırma çubuğu: zemin yok, yalnızca yuvarlak gri bir tutamak.
 * {@link Theme#install()} bunu Swing'e tanıtır; istatistik ve sıralama ekranları kullanır.
 */
public class ModernScrollBarUI extends BasicScrollBarUI {

    private static final int THICKNESS = 10;

    public static ComponentUI createUI(JComponent component) {
        return new ModernScrollBarUI();
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return new Dimension(THICKNESS, THICKNESS);
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
        // zemin çizilmez
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumb) {
        if (thumb.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isDragging || isThumbRollover() ? Theme.TEXT_SUBTLE : Theme.BORDER_STRONG);
        int w = THICKNESS - 4;
        g2.fillRoundRect(thumb.x + 2, thumb.y + 2, Math.min(w, thumb.width - 4), thumb.height - 4, w, w);
        g2.dispose();
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return emptyButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return emptyButton();
    }

    /** Okların yerine görünmeyen, yer kaplamayan buton. */
    private static JButton emptyButton() {
        JButton button = new JButton();
        Dimension zero = new Dimension(0, 0);
        button.setPreferredSize(zero);
        button.setMinimumSize(zero);
        button.setMaximumSize(zero);
        return button;
    }
}
