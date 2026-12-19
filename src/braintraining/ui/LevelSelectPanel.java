package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;
import braintraining.core.Stars;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;

/**
 * Bir oyunun seviye haritası: her seviye numaralı bir kare.
 * Geçilen seviyeler koyu renklidir ve kazanılan yıldızları gösterir; sıradaki
 * oynanacak seviye oyunun rengiyle çerçevelenir; kilitli seviyeler soluktur.
 */
public class LevelSelectPanel extends JPanel {

    private static final int COLUMNS = 5;

    public LevelSelectPanel(BrainGame game, ProgressStore store, IntConsumer onPlayLevel, Runnable onBack) {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        add(createToolbar(game, onBack), BorderLayout.NORTH);
        add(createContent(game, store, onPlayLevel), BorderLayout.CENTER);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "back");
        getActionMap().put("back", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    onBack.run();
                }
            }
        });
    }

    private JComponent createToolbar(BrainGame game, Runnable onBack) {
        return new Toolbar("← Menü", game.getTitle() + " · Seviye seç", onBack);
    }

    private JComponent createContent(BrainGame game, ProgressStore store, IntConsumer onPlayLevel) {
        String id = game.getId();
        int levelCount = game.getLevelCount();
        int nextLevel = store.getHighestUnlockedLevel(id, levelCount);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        JLabel skill = new JLabel(Theme.caps(game.getSkill()));
        skill.setFont(Theme.capsFont(12));
        skill.setForeground(game.getAccentColor());
        box.add(centered(skill));
        box.add(Box.createVerticalStrut(6));
        box.add(centered(label(game.getTitle(), Font.BOLD, 30, Theme.TEXT)));
        box.add(Box.createVerticalStrut(8));

        int totalStars = store.getTotalStars(id, levelCount);
        JLabel starTotal = label(totalStars + " / " + levelCount * Stars.MAX + " yıldız", Font.PLAIN, 14,
                Theme.TEXT_MUTED);
        starTotal.setIcon(new StarIcon(14, true));
        starTotal.setIconTextGap(6);
        box.add(centered(starTotal));
        box.add(Box.createVerticalStrut(24));

        int rows = (levelCount + COLUMNS - 1) / COLUMNS;
        JPanel grid = new JPanel(new GridLayout(rows, COLUMNS, 12, 12));
        grid.setOpaque(false);
        for (int level = 1; level <= levelCount; level++) {
            final int selected = level;
            grid.add(new LevelTile(level,
                    store.getStars(id, level),
                    store.isUnlocked(id, level),
                    level == nextLevel,
                    game.getAccentColor(),
                    game.getLevelGoal(level),
                    () -> onPlayLevel.accept(selected)));
        }
        grid.setMaximumSize(grid.getPreferredSize());
        box.add(centered(grid));
        box.add(Box.createVerticalStrut(22));

        box.add(centered(label("Bir seviyeyi geçince sonraki açılır. Hedefi aştıkça daha çok yıldız kazanırsın.",
                Font.PLAIN, 13, Theme.TEXT_MUTED)));

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.add(box);
        return wrapper;
    }

    private static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    private static JComponent centered(JComponent component) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        return component;
    }

    // ------------------------------------------------------------------ seviye kutucuğu

    /** Tek bir seviye kutucuğu: numara ve yıldızlar ya da kilit. */
    private static class LevelTile extends JComponent {

        private static final Dimension SIZE = new Dimension(76, 76);
        private static final int ARC = 16;

        private final int level;
        private final int stars;
        private final boolean unlocked;
        private final boolean next;
        private final Color accent;
        private boolean hovered;

        LevelTile(int level, int stars, boolean unlocked, boolean next, Color accent,
                  String goal, Runnable onClick) {
            this.level = level;
            this.stars = stars;
            this.unlocked = unlocked;
            this.next = next;
            this.accent = accent;
            setPreferredSize(SIZE);

            if (unlocked) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setToolTipText(goal.isEmpty() ? "Seviye " + level : "Seviye " + level + " · " + goal);
            } else {
                setToolTipText("Açmak için önce Seviye " + (level - 1) + "'i geç");
            }

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (LevelTile.this.unlocked) {
                        onClick.run();
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Fare üstündeyken kare 2 piksel yukarı kalkar.
            int lift = hovered && unlocked ? 2 : 0;
            RoundRectangle2D shape = new RoundRectangle2D.Double(1.5, 3.5 - lift, getWidth() - 3,
                    getHeight() - 5, ARC, ARC);
            boolean passed = stars > 0;

            if (passed) {
                g2.setColor(hovered ? Theme.INK_HOVER : Theme.TEXT);
                g2.fill(shape);
            } else if (next) {
                g2.setColor(Theme.SURFACE);
                g2.fill(shape);
                g2.setColor(accent);
                g2.setStroke(new BasicStroke(2.5f));
                g2.draw(shape);
            } else {
                g2.setColor(unlocked ? Theme.SURFACE : Theme.LOCKED);
                g2.fill(shape);
                g2.setColor(unlocked && hovered ? Theme.TEXT_SUBTLE : Theme.BORDER);
                g2.draw(shape);
            }

            int cx = getWidth() / 2;
            int top = 3 - lift;
            Color numberColor = passed ? Color.WHITE : next ? accent : unlocked ? Theme.TEXT : Theme.TEXT_SUBTLE;
            g2.setFont(Theme.font(Font.BOLD, 24));
            g2.setColor(numberColor);
            if (unlocked) {
                drawCentered(g2, String.valueOf(level), cx, top + 38);
                StarIcon.paintRow(g2, cx, top + 54, 11, stars, Stars.MAX, 3);
            } else {
                drawCentered(g2, String.valueOf(level), cx, top + 44);
                paintLock(g2, cx, top + 52);
            }
            g2.dispose();
        }

        /** Kilitli seviyelerin altındaki küçük kilit. */
        private static void paintLock(Graphics2D g, int cx, int top) {
            g.setColor(Theme.TEXT_SUBTLE);
            g.setStroke(new BasicStroke(1.6f));
            g.drawArc(cx - 4, top, 8, 9, 0, 180);
            g.fillRoundRect(cx - 6, top + 4, 12, 9, 3, 3);
        }

        private static void drawCentered(Graphics2D g, String text, int cx, int baseline) {
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
        }
    }
}
