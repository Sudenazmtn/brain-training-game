package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;
import braintraining.core.Stars;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Ana menü ekranı: başlık, toplam yıldız, numaralı oyun listesi ve "Günlük antrenman" butonu.
 *
 * Her oyun ince çizgilerle ayrılmış bir satırdır: numara, oyunun rengindeki nokta,
 * oyun adı ve becerisi, ilerleme ve "Oyna" butonu. Fare satırın üstüne gelince satır
 * hafifçe sağa kayar ve "Oyna" butonu koyulaşır. Satırın herhangi bir yerine
 * tıklamak oyunun seviye haritasını açar.
 *
 * Kullanıcı bir şeye tıkladığında ne yapılacağına menü karar vermez;
 * olayı {@link Listener} ile pencereye bildirir.
 */
public class MenuPanel extends JPanel {

    /** Menüdeki tıklamaları dinleyen taraf (MainFrame). */
    public interface Listener {
        void onOpenGame(int gameIndex);

        void onDailyTraining();

        void onShowStats();

        void onShowLeaderboard();

        /** Misafirse giriş ekranını, giriş yapmışsa çıkışı ister. */
        void onSwitchPlayer();
    }

    private final BrainGame[] games;
    private final ProgressStore progress;
    private final JLabel[] progressLabels;
    private final JLabel totalStars = new JLabel();
    private final JLabel maxStars = new JLabel();
    private final Avatar avatar = new Avatar("", Theme.TEXT_SUBTLE, 30);
    private final JLabel playerName = new JLabel();
    private final JButton switchButton = new JButton();

    public MenuPanel(BrainGame[] games, ProgressStore progress, Listener listener) {
        super(new BorderLayout(0, 12));
        this.games = games;
        this.progress = progress;
        this.progressLabels = new JLabel[games.length];

        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(22, 30, 22, 30));

        add(createHeader(listener), BorderLayout.NORTH);
        add(createGameList(listener), BorderLayout.CENTER);
        add(createDailyButton(listener), BorderLayout.SOUTH);
        refresh();
    }

    /** Oyunların yıldız ve seviye bilgisini kayıttan yeniden okur. */
    public void refresh() {
        int stars = 0;
        int maxStarCount = 0;
        for (int i = 0; i < games.length; i++) {
            String id = games[i].getId();
            int levelCount = games[i].getLevelCount();
            int gameStars = progress.getTotalStars(id, levelCount);
            int level = progress.getHighestUnlockedLevel(id, levelCount);
            if (games[i].isAvailable()) {
                stars += gameStars;
                maxStarCount += levelCount * Stars.MAX;
                progressLabels[i].setText("Seviye " + level + "   " + gameStars);
            }
        }
        totalStars.setText(String.valueOf(stars));
        maxStars.setText(" / " + maxStarCount);
    }

    // ------------------------------------------------------------------ yerleşim

    /** Menünün üstünde kimin oynadığını gösterir. */
    public void setPlayer(String name, Color color, boolean guest) {
        avatar.set(guest ? "M" : name, guest ? Theme.TEXT_SUBTLE : color);
        playerName.setText(guest ? "Misafir" : name);
        switchButton.setText(guest ? "Giriş yap" : "Çıkış");
    }

    private JComponent createHeader(Listener listener) {
        JPanel titles = transparent(new GridLayout(2, 1, 0, 2));
        titles.add(caps("YZ 203 · Günlük zihin egzersizi", Theme.TEXT_MUTED));
        titles.add(label("Beyin Antrenmanı", Font.BOLD, 30, Theme.TEXT));

        totalStars.setFont(Theme.font(Font.BOLD, 24));
        totalStars.setForeground(Theme.TEXT);
        maxStars.setFont(Theme.font(Font.PLAIN, 13));
        maxStars.setForeground(Theme.TEXT_SUBTLE);
        FlowLayout baseline = new FlowLayout(FlowLayout.RIGHT, 0, 0);
        baseline.setAlignOnBaseline(true);
        JPanel count = transparent(baseline);
        count.add(totalStars);
        count.add(maxStars);
        JLabel starCaption = caps("Yıldız", Theme.TEXT_MUTED);
        starCaption.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel starBox = transparent(new BorderLayout(0, 2));
        starBox.add(count, BorderLayout.CENTER);
        starBox.add(starCaption, BorderLayout.SOUTH);
        JPanel stars = transparent(new BorderLayout());
        stars.add(starBox, BorderLayout.SOUTH);

        JPanel top = transparent(new BorderLayout());
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.TEXT),
                new EmptyBorder(0, 0, 12, 0)));
        top.add(titles, BorderLayout.CENTER);
        top.add(stars, BorderLayout.EAST);

        JPanel header = transparent(new BorderLayout());
        header.add(top, BorderLayout.NORTH);
        header.add(createPlayerBar(listener), BorderLayout.SOUTH);
        return header;
    }

    /** Başlığın altındaki satır: oyuncu, giriş/çıkış, istatistikler ve sıralama. */
    private JComponent createPlayerBar(Listener listener) {
        playerName.setFont(Theme.font(Font.BOLD, 14));
        playerName.setForeground(Theme.TEXT);

        JButton stats = smallButton("İstatistikler", e -> listener.onShowStats());
        JButton board = smallButton("Sıralama", e -> listener.onShowLeaderboard());
        smallButton(switchButton, e -> listener.onSwitchPlayer());
        switchButton.setForeground(Theme.TEXT_MUTED);

        JPanel who = transparent(null);
        who.setLayout(new BoxLayout(who, BoxLayout.X_AXIS));
        who.add(avatar);
        who.add(Box.createHorizontalStrut(10));
        who.add(playerName);
        who.add(Box.createHorizontalStrut(10));
        who.add(switchButton);

        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(stats);
        actions.add(board);

        JPanel bar = transparent(new BorderLayout());
        bar.setBorder(new EmptyBorder(12, 0, 4, 0));
        bar.add(who, BorderLayout.WEST);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private static JButton smallButton(String text, java.awt.event.ActionListener action) {
        return smallButton(new JButton(text), action);
    }

    private static JButton smallButton(JButton button, java.awt.event.ActionListener action) {
        button.setFont(Theme.mediumFont(12));
        button.setFocusable(false);
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setBorder(new EmptyBorder(6, 14, 6, 14));
        button.addActionListener(action);
        return button;
    }

    private JComponent createGameList(Listener listener) {
        JPanel list = transparent(new GridLayout(games.length, 1));
        for (int i = 0; i < games.length; i++) {
            list.add(new GameRow(games[i], i, listener));
        }
        return list;
    }

    private JComponent createDailyButton(Listener listener) {
        JButton button = ModernButtonUI.primary(new JButton("Günlük antrenmana başla"));
        button.setFont(Theme.font(Font.BOLD, 15));
        button.setFocusable(false);
        button.setPreferredSize(new Dimension(0, 48));
        button.setToolTipText("Her oyunu, açtığın en yüksek seviyede art arda oynatır");
        button.addActionListener(e -> listener.onDailyTraining());
        return button;
    }

    // ------------------------------------------------------------------ oyun satırı

    /** Menüdeki tek bir oyun satırı. */
    private class GameRow extends JPanel {

        private static final int SLIDE = 6;   // fare üstündeyken sağa kayma (piksel)
        private static final int STEP_MS = 15;

        private final JPanel content = transparent(new BorderLayout(14, 0));
        private final Timer slideTimer = new Timer(STEP_MS, e -> slideStep());
        private int offset;
        private boolean hovered;
        private JButton playButton;

        GameRow(BrainGame game, int index, Listener listener) {
            super(null);
            setOpaque(false);
            boolean available = game.isAvailable();

            JLabel number = label(String.format("%02d", index + 1), Font.PLAIN, 12, Theme.TEXT_SUBTLE);
            number.setPreferredSize(new Dimension(20, 0));
            JPanel left = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
            left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
            left.add(number);
            left.add(Box.createHorizontalStrut(6));
            left.add(new Dot(available ? game.getAccentColor() : Theme.TEXT_SUBTLE));

            JPanel texts = transparent(new GridLayout(2, 1));
            texts.add(label(game.getTitle(), Font.BOLD, 17, available ? Theme.TEXT : Theme.TEXT_SUBTLE));
            texts.add(caps(available ? game.getSkill() : game.getSkill() + " · Yakında", Theme.TEXT_SUBTLE));

            content.add(left, BorderLayout.WEST);
            content.add(texts, BorderLayout.CENTER);

            if (available) {
                progressLabels[index] = label("", Font.PLAIN, 12, Theme.TEXT_MUTED);
                progressLabels[index].setIcon(new StarIcon(12, true));
                progressLabels[index].setHorizontalTextPosition(SwingConstants.LEFT);
                progressLabels[index].setIconTextGap(4);

                playButton = new JButton("Oyna");
                playButton.setFont(Theme.mediumFont(13));
                playButton.setFocusable(false);
                playButton.addActionListener(e -> listener.onOpenGame(index));

                JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 14, 0));
                actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
                actions.add(progressLabels[index]);
                actions.add(Box.createHorizontalStrut(16));
                actions.add(playButton);
                content.add(actions, BorderLayout.EAST);

                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                MouseAdapter mouse = new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        listener.onOpenGame(index);
                    }

                    @Override
                    public void mouseEntered(MouseEvent e) {
                        setHovered(true);
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        // Butonun üstüne geçmek satırdan çıkmak sayılmasın.
                        Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), GameRow.this);
                        setHovered(contains(p));
                    }
                };
                addMouseListener(mouse);
                playButton.addMouseListener(mouse);
            } else {
                progressLabels[index] = new JLabel();
            }
            add(content);
        }

        private void setHovered(boolean value) {
            if (hovered == value) {
                return;
            }
            hovered = value;
            ModernButtonUI.setPrimary(playButton, value);
            slideTimer.start();
        }

        private void slideStep() {
            int target = hovered ? SLIDE : 0;
            offset += Integer.compare(target, offset);
            doLayout();
            if (offset == target) {
                slideTimer.stop();
            }
        }

        @Override
        public void doLayout() {
            content.setBounds(offset, 1, getWidth() - SLIDE, getHeight() - 1);
            content.validate();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(content.getPreferredSize().width + SLIDE, 58);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(Theme.BORDER);
            g.fillRect(0, 0, getWidth(), 1);   // satırların arasındaki ince çizgi
        }
    }

    /** Oyunun rengindeki küçük yuvarlak. */
    private static class Dot extends JComponent {
        private final Color color;

        Dot(Color color) {
            this.color = color;
            Dimension size = new Dimension(8, 8);
            setPreferredSize(size);
            setMaximumSize(size);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(0, (getHeight() - 8) / 2, 8, 8);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    /** Harf aralığı açık, büyük harfli küçük etiket. */
    private static JLabel caps(String text, Color color) {
        JLabel label = new JLabel(Theme.caps(text));
        label.setFont(Theme.capsFont(11));
        label.setForeground(color);
        return label;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }
}
