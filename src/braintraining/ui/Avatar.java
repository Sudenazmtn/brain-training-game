package braintraining.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

/** Oyuncunun renginde, adının baş harfini gösteren yuvarlak. */
class Avatar extends JComponent {

    private String name;
    private Color color;
    private final int size;

    Avatar(String name, Color color, int size) {
        this.name = name;
        this.color = color;
        this.size = size;
        Dimension d = new Dimension(size, size);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    void set(String newName, Color newColor) {
        name = newName;
        color = newColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int y = (getHeight() - size) / 2;
        g2.setColor(color);
        g2.fillOval(0, y, size, size);

        String initial = name == null || name.isBlank()
                ? "?" : name.substring(0, 1).toUpperCase(Locale.forLanguageTag("tr"));
        g2.setFont(Theme.font(Font.BOLD, Math.round(size * 0.45f)));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(initial, (size - fm.stringWidth(initial)) / 2f,
                y + (size - fm.getHeight()) / 2f + fm.getAscent());
        g2.dispose();
    }
}
