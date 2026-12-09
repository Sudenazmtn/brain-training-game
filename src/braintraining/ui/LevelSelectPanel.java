package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;
import braintraining.core.Stars;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;

/**
 * Bir oyunun seviye haritası: her seviye bir kutucuk.
 * Açık seviyelerde kazanılan yıldızlar, kilitli seviyelerde kilit gösterilir.
 * Sıradaki oynanacak seviye oyunun rengiyle çerçevelenir.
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
        JButton backButton = new JButton("← Menü");
        backButton.setFocusable(false);
        backButton.addActionListener(e -> onBack.run());

        JLabel header = new JLabel(game.getTitle() + " · Seviye seç");
        header.setFont(Theme.font(Font.BOLD, 15));
        header.setForeground(Theme.TEXT);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(Theme.TOOLBAR);
        toolbar.setBorder(new EmptyBorder(8, 10, 8, 16));
        toolbar.add(backButton, BorderLayout.WEST);
        toolbar.add(header, BorderLayout.EAST);
        return toolbar;
    }

    private JComponent createContent(BrainGame game, ProgressStore store, IntConsumer onPlayLevel) {
        String id = game.getId();
        int levelCount = game.getLevelCount();
        int nextLevel = store.getHighestUnlockedLevel(id, levelCount);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        box.add(centered(label(game.getTitle(), Font.BOLD, 26, Theme.TEXT)));
        box.add(Box.createVerticalStrut(4));
        box.add(centered(label(game.getSkill(), Font.PLAIN, 15, Theme.TEXT_MUTED)));
        box.add(Box.createVerticalStrut(10));

        int totalStars = store.getTotalStars(id, levelCount);
        JLabel starTotal = label(totalStars + " / " + levelCount * Stars.MAX + " yıldız", Font.BOLD, 15, Theme.TEXT);
        starTotal.setIcon(new StarIcon(18, true));
        starTotal.setIconTextGap(6);
        box.add(centered(starTotal));
        box.add(Box.createVerticalStrut(20));

        int rows = (levelCount + COLUMNS - 1) / COLUMNS;
        JPanel grid = new JPanel(new GridLayout(rows, COLUMNS, 10, 10));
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
        box.add(Box.createVerticalStrut(18));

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

        private static final Dimension SIZE = new Dimension(84, 92);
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

            int w = getWidth() - 4;
            int h = getHeight() - 4;
            g2.setColor(unlocked ? Theme.SURFACE : Theme.LOCKED);
            g2.fillRoundRect(2, 2, w, h, ARC, ARC);

            if (next || (hovered && unlocked)) {
                g2.setColor(accent);
                g2.setStroke(new BasicStroke(next ? 3f : 2f));
            } else {
                g2.setColor(Theme.BORDER);
                g2.setStroke(new BasicStroke(1f));
            }
            g2.drawRoundRect(2, 2, w, h, ARC, ARC);

            if (unlocked) {
                paintUnlocked(g2);
            } else {
                paintLocked(g2);
            }
            g2.dispose();
        }

        private void paintUnlocked(Graphics2D g) {
            g.setFont(Theme.font(Font.BOLD, 28));
            g.setColor(Theme.TEXT);
            drawCentered(g, String.valueOf(level), getWidth() / 2, 48);
            StarIcon.paintRow(g, getWidth() / 2, 70, 15, stars, Stars.MAX, 3);
        }

        private void paintLocked(Graphics2D g) {
            int cx = getWidth() / 2;
            int top = 26;

            g.setColor(Theme.TEXT_MUTED);
            g.setStroke(new BasicStroke(3f));
            g.drawArc(cx - 9, top, 18, 20, 0, 180);           // kilidin halkası
            g.fillRoundRect(cx - 13, top + 10, 26, 20, 6, 6); // kilidin gövdesi

            g.setFont(Theme.font(Font.BOLD, 14));
            drawCentered(g, String.valueOf(level), cx, top + 50);
        }

        private static void drawCentered(Graphics2D g, String text, int cx, int baseline) {
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
        }
    }
}
