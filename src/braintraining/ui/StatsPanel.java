package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.Stars;
import braintraining.data.Account;
import braintraining.data.Records.GameStat;
import braintraining.data.Records.Play;
import braintraining.data.Records.Player;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static braintraining.ui.Widgets.caps;
import static braintraining.ui.Widgets.formatDuration;
import static braintraining.ui.Widgets.label;
import static braintraining.ui.Widgets.left;
import static braintraining.ui.Widgets.sectionTitle;
import static braintraining.ui.Widgets.transparent;

/**
 * Oyuncunun istatistikleri: toplam yıldız, oynama süresi, oyun başına özet ve son oynayışlar.
 * Veriler açılışta veritabanından arka planda okunur.
 */
public class StatsPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d.MM.yyyy");

    private final BrainGame[] games;
    private final JPanel content = transparent(null);

    public StatsPanel(BrainGame[] games, Account account, Runnable onBack) {
        super(new BorderLayout());
        this.games = games;
        setBackground(Theme.BACKGROUND);
        add(new Toolbar("← Menü", "İstatistikler", onBack), BorderLayout.NORTH);

        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(22, 30, 26, 30));
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        bindEscape(onBack);

        Player player = account.current();
        if (player == null) {
            showMessage("İstatistiklerin için giriş yapmalısın.", Theme.TEXT_MUTED);
            return;
        }
        showMessage("Yükleniyor…", Theme.TEXT_MUTED);
        Background.run(
                () -> new Loaded(account.stats(), account.recentPlays(8)),
                loaded -> show(player, loaded),
                error -> showMessage(error, Theme.ERROR));
    }

    private record Loaded(List<GameStat> stats, List<Play> recent) {
    }

    // ------------------------------------------------------------------ içerik

    private void show(Player player, Loaded data) {
        content.removeAll();

        JPanel header = transparent(new BorderLayout(12, 0));
        header.add(new Avatar(player.name(), Widgets.parseColor(player.color()), 44), BorderLayout.WEST);
        JPanel names = transparent(new GridLayout(2, 1));
        names.add(caps("Oyuncu", Theme.TEXT_MUTED));
        names.add(label(player.name(), Font.BOLD, 24, Theme.TEXT));
        header.add(names, BorderLayout.CENTER);
        content.add(left(limitHeight(header)));
        content.add(Box.createVerticalStrut(20));

        int stars = 0;
        int plays = 0;
        long totalMs = 0;
        Map<String, GameStat> byGame = new HashMap<>();
        for (GameStat stat : data.stats()) {
            byGame.put(stat.gameId(), stat);
            stars += stat.stars();
            plays += stat.plays();
            totalMs += stat.totalMs();
        }

        JPanel tiles = transparent(new GridLayout(1, 3, 12, 0));
        tiles.add(tile("Toplam yıldız", String.valueOf(stars)));
        tiles.add(tile("Oynanan seviye", String.valueOf(plays)));
        tiles.add(tile("Oynama süresi", formatDuration(totalMs)));
        content.add(left(limitHeight(tiles)));
        content.add(Box.createVerticalStrut(26));

        content.add(left(sectionTitle("Oyunlar")));
        content.add(Box.createVerticalStrut(4));
        for (BrainGame game : games) {
            if (game.isAvailable()) {
                content.add(left(gameRow(game, byGame.get(game.getId()))));
            }
        }
        content.add(Box.createVerticalStrut(24));

        content.add(left(sectionTitle("Son oynayışlar")));
        content.add(Box.createVerticalStrut(4));
        if (data.recent().isEmpty()) {
            content.add(left(label("Henüz oynamadın. Bir oyun seç ve başla!", Font.PLAIN, 13, Theme.TEXT_MUTED)));
        }
        for (Play play : data.recent()) {
            content.add(left(playRow(play)));
        }

        content.revalidate();
        content.repaint();
    }

    private JComponent tile(String title, String value) {
        JPanel tile = new RoundedPanel(new GridLayout(2, 1, 0, 2));
        tile.setBorder(new EmptyBorder(12, 14, 12, 14));
        tile.add(label(title, Font.PLAIN, 12, Theme.TEXT_MUTED));
        tile.add(label(value, Font.BOLD, 22, Theme.TEXT));
        return tile;
    }

    /** Bir oyunun satırı: ad, kaç kez oynandı, yıldız çubuğu, en yüksek seviye, süre. */
    private JComponent gameRow(BrainGame game, GameStat stat) {
        int maxStars = game.getLevelCount() * Stars.MAX;
        int stars = stat == null ? 0 : stat.stars();

        JPanel row = transparent(new BorderLayout(14, 0));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(10, 0, 10, 0)));

        JPanel names = transparent(new GridLayout(2, 1));
        names.add(label(game.getTitle(), Font.BOLD, 15, Theme.TEXT));
        names.add(label(stat == null ? "Henüz oynanmadı"
                : stat.plays() + " oynayış · en yüksek seviye " + stat.bestLevel()
                  + " · " + formatDuration(stat.totalMs()), Font.PLAIN, 12, Theme.TEXT_MUTED));
        names.setPreferredSize(new Dimension(300, 38));
        row.add(names, BorderLayout.WEST);

        JPanel right = transparent(new BorderLayout(8, 0));
        right.add(new ProgressBar(game.getAccentColor(), maxStars == 0 ? 0 : stars / (double) maxStars),
                BorderLayout.CENTER);
        JLabel count = label(stars + " / " + maxStars, Font.PLAIN, 12, Theme.TEXT_MUTED);
        count.setIcon(new StarIcon(12, true));
        count.setPreferredSize(new Dimension(70, 20));
        right.add(count, BorderLayout.EAST);
        row.add(right, BorderLayout.CENTER);
        return limitHeight(row);
    }

    /** Son oynayışlardan biri: oyun ve seviye, puan, yıldızlar, ne zaman. */
    private JComponent playRow(Play play) {
        JPanel row = transparent(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(7, 0, 7, 0));
        row.add(label(titleOf(play.gameId()) + " · Seviye " + play.level(), Font.PLAIN, 13, Theme.TEXT),
                BorderLayout.WEST);

        String detail = (play.scoreText() == null || play.scoreText().isBlank() ? "" : play.scoreText() + " · ")
                + formatDuration(play.durationMs()) + " · " + when(play.playedAt());
        JLabel right = label(detail, Font.PLAIN, 12, Theme.TEXT_MUTED);
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        right.setIcon(new StarsIcon(play.stars()));
        right.setHorizontalTextPosition(SwingConstants.LEFT);
        right.setIconTextGap(10);
        row.add(right, BorderLayout.EAST);
        return limitHeight(row);
    }

    private String titleOf(String gameId) {
        for (BrainGame game : games) {
            if (game.getId().equals(gameId)) {
                return game.getTitle();
            }
        }
        return gameId;
    }

    /** "bugün 14:05", "dün 09:30" ya da "12.12.2026". */
    private static String when(Instant instant) {
        if (instant == null) {
            return "";
        }
        ZoneId zone = ZoneId.systemDefault();
        LocalDate day = instant.atZone(zone).toLocalDate();
        LocalDate today = LocalDate.now(zone);
        if (day.equals(today)) {
            return "bugün " + TIME.format(instant.atZone(zone));
        }
        if (day.equals(today.minusDays(1))) {
            return "dün " + TIME.format(instant.atZone(zone));
        }
        return DATE.format(instant.atZone(zone));
    }

    private void showMessage(String text, Color color) {
        content.removeAll();
        content.add(left(label(text, Font.PLAIN, 14, color)));
        content.revalidate();
        content.repaint();
    }

    private static <T extends JComponent> T limitHeight(T component) {
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        return component;
    }

    private void bindEscape(Runnable onBack) {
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

    // ------------------------------------------------------------------ küçük çizimler

    /** İnce, yuvarlak uçlu ilerleme çubuğu. */
    private static class ProgressBar extends JComponent {
        private final Color color;
        private final double ratio;

        ProgressBar(Color color, double ratio) {
            this.color = color;
            this.ratio = Math.max(0, Math.min(1, ratio));
            setPreferredSize(new Dimension(120, 20));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = 6;
            int y = (getHeight() - h) / 2;
            g2.setColor(Theme.LOCKED);
            g2.fillRoundRect(0, y, getWidth(), h, h, h);
            int w = (int) Math.round(getWidth() * ratio);
            if (w > 0) {
                g2.setColor(color);
                g2.fillRoundRect(0, y, Math.max(w, h), h, h, h);
            }
            g2.dispose();
        }
    }

    /** Üç küçük yıldız (dolu ya da boş). */
    private static class StarsIcon implements Icon {
        private final int stars;

        StarsIcon(int stars) {
            this.stars = stars;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            StarIcon.paintRow(g2, x + getIconWidth() / 2, y + getIconHeight() / 2, 11, stars, Stars.MAX, 2);
            g2.dispose();
        }

        @Override public int getIconWidth() { return 37; }
        @Override public int getIconHeight() { return 12; }
    }
}
