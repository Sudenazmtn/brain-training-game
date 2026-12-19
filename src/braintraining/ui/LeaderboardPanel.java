package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.data.Account;
import braintraining.data.Records.LeaderboardEntry;
import braintraining.data.Records.Player;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import static braintraining.ui.Widgets.caps;
import static braintraining.ui.Widgets.formatDuration;
import static braintraining.ui.Widgets.label;
import static braintraining.ui.Widgets.transparent;

/**
 * Sıralama tablosu. Üstteki düğmelerle "Tümü" ya da tek bir oyun seçilir.
 *
 * Sıralama ölçüsü bütün oyunlarda aynıdır: her seviyede kazanılan en iyi yıldızların
 * toplamı. Eşitlikte geçilen en yüksek seviye, o da eşitse daha kısa süre öne geçer.
 * (Puanlar oyundan oyuna farklı anlam taşıdığı için yıldız kullanılır: Şişe Bulmacası'nda
 * az hamle iyidir, Renk Sırası'nda çok tur.) Giriş yapmış oyuncunun satırı vurgulanır.
 */
public class LeaderboardPanel extends JPanel {

    private final Account account;
    private final JPanel list = transparent(null);
    private final List<JButton> filters = new ArrayList<>();
    private int requestCount;

    public LeaderboardPanel(BrainGame[] games, Account account, Runnable onBack) {
        super(new BorderLayout());
        this.account = account;
        setBackground(Theme.BACKGROUND);
        add(new Toolbar("← Menü", "Sıralama", onBack), BorderLayout.NORTH);

        JPanel body = transparent(new BorderLayout(0, 16));
        body.setBorder(new EmptyBorder(22, 30, 22, 30));

        JPanel top = transparent(new BorderLayout(0, 14));
        JPanel titles = transparent(new GridLayout(2, 1));
        titles.add(caps("Bütün oyuncular", Theme.TEXT_MUTED));
        titles.add(label("Sıralama", Font.BOLD, 28, Theme.TEXT));
        top.add(titles, BorderLayout.NORTH);
        top.add(createFilters(games), BorderLayout.CENTER);
        body.add(top, BorderLayout.NORTH);

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        body.add(scroll, BorderLayout.CENTER);
        body.add(label("Sıralama, her seviyedeki en iyi yıldızların toplamına göre yapılır.",
                Font.PLAIN, 12, Theme.TEXT_SUBTLE), BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "back");
        getActionMap().put("back", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    onBack.run();
                }
            }
        });

        select(0, null);
    }

    private JComponent createFilters(BrainGame[] games) {
        List<String[]> options = new ArrayList<>();
        options.add(new String[] {"Tümü", null});
        for (BrainGame game : games) {
            if (game.isAvailable()) {
                options.add(new String[] {game.getTitle(), game.getId()});
            }
        }
        JPanel panel = transparent(new GridLayout(0, 3, 8, 8));
        for (int i = 0; i < options.size(); i++) {
            final int index = i;
            final String gameId = options.get(i)[1];
            JButton button = new JButton(options.get(i)[0]);
            button.setFont(Theme.mediumFont(13));
            button.setFocusable(false);
            button.addActionListener(e -> select(index, gameId));
            filters.add(button);
            panel.add(button);
        }
        return panel;
    }

    /** Seçilen düğmeyi koyulaştırır ve o oyunun sıralamasını yükler. */
    private void select(int index, String gameId) {
        for (int i = 0; i < filters.size(); i++) {
            ModernButtonUI.setPrimary(filters.get(i), i == index);
        }
        showMessage("Yükleniyor…", Theme.TEXT_MUTED);
        // Düğmelere hızlı hızlı basılırsa yalnızca son isteğin cevabı gösterilir.
        int request = ++requestCount;
        Background.run(() -> account.leaderboard(gameId),
                entries -> {
                    if (request == requestCount) {
                        showEntries(entries);
                    }
                },
                error -> {
                    if (request == requestCount) {
                        showMessage(error, Theme.ERROR);
                    }
                });
    }

    private void showEntries(List<LeaderboardEntry> entries) {
        list.removeAll();
        if (entries.isEmpty()) {
            showMessage("Henüz kimse yıldız kazanmadı. İlk sen ol!", Theme.TEXT_MUTED);
            return;
        }
        list.add(headerRow());
        Player me = account.current();
        for (LeaderboardEntry entry : entries) {
            boolean mine = me != null && me.name().equalsIgnoreCase(entry.name());
            list.add(new EntryRow(entry, mine));
        }
        list.revalidate();
        list.repaint();
    }

    private JComponent headerRow() {
        JPanel row = columns(caps("#", Theme.TEXT_SUBTLE), caps("Oyuncu", Theme.TEXT_SUBTLE),
                caps("Yıldız", Theme.TEXT_SUBTLE), caps("Seviye", Theme.TEXT_SUBTLE), caps("Süre", Theme.TEXT_SUBTLE));
        row.setBorder(new EmptyBorder(0, 12, 6, 12));
        return row;
    }

    private void showMessage(String text, Color color) {
        list.removeAll();
        JLabel message = label(text, Font.PLAIN, 14, color);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(message);
        list.revalidate();
        list.repaint();
    }

    /** Sütunları sabit genişlikte yan yana dizer: sıra, oyuncu, yıldız, seviye, süre. */
    private static JPanel columns(JComponent rank, JComponent name, JComponent stars, JComponent level,
                                  JComponent time) {
        JPanel row = transparent(new BorderLayout(10, 0));
        rank.setPreferredSize(new Dimension(34, 28));
        row.add(rank, BorderLayout.WEST);
        row.add(name, BorderLayout.CENTER);
        JPanel numbers = transparent(new GridLayout(1, 3, 10, 0));
        numbers.setPreferredSize(new Dimension(230, 28));
        numbers.add(stars);
        numbers.add(level);
        numbers.add(time);
        row.add(numbers, BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        return row;
    }

    /** Sıralamanın bir satırı; ilk üç sıra altın, gümüş ve bronz yuvarlakla gösterilir. */
    private static class EntryRow extends JPanel {
        private static final Color[] MEDALS = {
            new Color(240, 165, 0), new Color(161, 161, 170), new Color(196, 120, 60)
        };
        private final boolean mine;

        EntryRow(LeaderboardEntry entry, boolean mine) {
            super(new BorderLayout());
            this.mine = mine;
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            setBorder(new EmptyBorder(8, 12, 8, 12));

            JComponent rank = entry.rank() <= 3
                    ? new Medal(entry.rank(), MEDALS[entry.rank() - 1])
                    : label(String.valueOf(entry.rank()), Font.BOLD, 14, Theme.TEXT_MUTED);

            JPanel name = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
            name.add(new Avatar(entry.name(), Widgets.parseColor(entry.color()), 26));
            name.add(label(entry.name() + (mine ? "  (sen)" : ""), Font.BOLD, 14, Theme.TEXT));

            JLabel stars = label(String.valueOf(entry.stars()), Font.BOLD, 14, Theme.TEXT);
            stars.setIcon(new StarIcon(13, true));
            stars.setIconTextGap(5);
            JLabel level = label(String.valueOf(entry.bestLevel()), Font.PLAIN, 13, Theme.TEXT_MUTED);
            JLabel time = label(formatDuration(entry.totalMs()), Font.PLAIN, 13, Theme.TEXT_MUTED);
            add(columns(rank, name, stars, level, time), BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (mine) {
                g2.setColor(Theme.HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            }
            g2.setColor(Theme.BORDER);
            g2.fillRect(0, getHeight() - 1, getWidth(), 1);
            g2.dispose();
        }
    }

    /** İlk üç sıradaki renkli yuvarlak ve içindeki sıra numarası. */
    private static class Medal extends JComponent {
        private final int rank;
        private final Color color;

        Medal(int rank, Color color) {
            this.rank = rank;
            this.color = color;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int size = 24;
            int y = (getHeight() - size) / 2;
            g2.setColor(color);
            g2.fillOval(0, y, size, size);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            String text = String.valueOf(rank);
            g2.drawString(text, (size - fm.stringWidth(text)) / 2f, y + (size - fm.getHeight()) / 2f + fm.getAscent());
            g2.dispose();
        }
    }
}
