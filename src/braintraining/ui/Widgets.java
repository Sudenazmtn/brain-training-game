package braintraining.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.AbstractBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.time.Duration;

/**
 * Profil, istatistik ve sıralama ekranlarının ortak küçük parçaları:
 * hazır etiketler, metin kutusu kenarlığı, süre biçimlendirme, renk çevirme.
 */
final class Widgets {

    private Widgets() {
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    /** Harf aralığı açık, büyük harfli küçük etiket ("HAFIZA" gibi). */
    static JLabel caps(String text, Color color) {
        JLabel label = new JLabel(Theme.caps(text));
        label.setFont(Theme.capsFont(11));
        label.setForeground(color);
        return label;
    }

    static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static <T extends JComponent> T centered(T component) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        return component;
    }

    static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    /** Altında ince çizgi olan bölüm başlığı. */
    static JComponent sectionTitle(String text) {
        JLabel title = label(text, Font.BOLD, 15, Theme.TEXT);
        title.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 0, 8, 0)));
        title.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, title.getPreferredSize().height));
        return title;
    }

    /** "#0F8278" gibi bir metni renge çevirir; geçersizse koyu mavi. */
    static Color parseColor(String hex) {
        try {
            return Color.decode(hex);
        } catch (NumberFormatException | NullPointerException e) {
            return Theme.ACCENT_ATTENTION;
        }
    }

    /** Rengi "#RRGGBB" metnine çevirir (veritabanına yazmak için). */
    static String toHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    /** Milisaniyeyi okunur süreye çevirir: "45 sn", "12 dk 5 sn", "1 sa 20 dk". */
    static String formatDuration(long millis) {
        Duration d = Duration.ofMillis(Math.max(0, millis));
        long hours = d.toHours();
        int minutes = d.toMinutesPart();
        int seconds = d.toSecondsPart();
        if (hours > 0) {
            return hours + " sa " + minutes + " dk";
        }
        if (minutes > 0) {
            return minutes + " dk " + seconds + " sn";
        }
        return seconds + " sn";
    }

    /** Metin kutularının yuvarlak köşeli, odaklanınca koyulaşan kenarlığı. */
    static final class FieldBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.hasFocus() ? Theme.TEXT : Theme.BORDER_STRONG);
            g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 1.5, height - 1.5, 12, 12));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(9, 12, 9, 12);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(9, 12, 9, 12);
            return insets;
        }
    }
}
