package braintraining.ui;

import braintraining.core.Stars;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Günlük antrenmanın sonundaki özet ekranı: her oyun için bir kart.
 * Kartta beceri, seviye, skor, yıldızlar ve en iyi skor yazar; rekor kırılan kart sarı çerçevelidir.
 */
public class ResultPanel extends JPanel {

    /** Bir oyunun günlük antrenmandaki sonucu. */
    public record Entry(String skill, Color accent, int level, int stars,
                        String scoreText, String bestText, boolean newRecord) {
    }

    public ResultPanel(Entry[] entries, Runnable onReplay, Runnable onMenu) {
        super(new BorderLayout(0, 16));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Bugünkü sonuçların", SwingConstants.CENTER);
        title.setFont(Theme.font(Font.BOLD, 26));
        title.setForeground(Theme.TEXT);
        add(title, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(0, 2, 12, 12));
        cards.setOpaque(false);
        for (Entry entry : entries) {
            cards.add(new SkillCard(entry));
        }
        add(cards, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setOpaque(false);
        buttons.add(button("Tekrar", onReplay));
        buttons.add(ModernButtonUI.primary(button("Menü", onMenu)));
        add(buttons, BorderLayout.SOUTH);
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(Theme.font(Font.BOLD, 15));
        button.setFocusable(false);
        button.setPreferredSize(new Dimension(150, 42));
        button.addActionListener(e -> action.run());
        return button;
    }

    /** Tek bir oyunun sonuç kartı. */
    private static class SkillCard extends JComponent {
        private final Entry e;

        SkillCard(Entry e) {
            this.e = e;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = DrawUtils.prepare(g);
            int w = getWidth(), h = getHeight();
            DrawUtils.roundRect(g2, new Rectangle(0, 0, w, h), 18, Theme.SURFACE,
                    e.newRecord() ? Theme.STAR : Theme.BORDER);
            DrawUtils.centeredText(g2, e.skill() + " · Seviye " + e.level(),
                    new Rectangle(0, h * 6 / 100, w, h * 18 / 100), Theme.font(Font.BOLD, 14), e.accent());
            DrawUtils.centeredText(g2, e.scoreText(),
                    new Rectangle(0, h * 25 / 100, w, h * 28 / 100), Theme.font(Font.BOLD, 21), Theme.TEXT);
            StarIcon.paintRow(g2, w / 2, h * 63 / 100, 20, e.stars(), Stars.MAX, 6);
            DrawUtils.centeredText(g2, e.newRecord() ? "Yeni rekor!" : "En iyi: " + e.bestText(),
                    new Rectangle(0, h * 75 / 100, w, h * 20 / 100), Theme.font(Font.PLAIN, 13),
                    e.newRecord() ? Theme.SUCCESS : Theme.TEXT_MUTED);
            g2.dispose();
        }
    }
}
