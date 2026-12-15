package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;
import braintraining.core.Stars;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Ana menü ekranı: oyun listesi (her oyunun ilerlemesiyle) ve "Günlük antrenman" butonu.
 * Bir oyunun seviye haritasını açmak için "Oyna" butonuna ya da satırın herhangi bir
 * yerine tıklanabilir.
 *
 * Kullanıcı bir şeye tıkladığında ne yapılacağına menü karar vermez;
 * olayı {@link Listener} ile pencereye bildirir.
 */
public class MenuPanel extends JPanel {

    /** Menüdeki tıklamaları dinleyen taraf (MainFrame). */
    public interface Listener {
        void onOpenGame(int gameIndex);

        void onDailyTraining();
    }

    private final BrainGame[] games;
    private final ProgressStore progress;
    private final JLabel[] progressLabels;

    public MenuPanel(BrainGame[] games, ProgressStore progress, Listener listener) {
        super(new BorderLayout(0, 16));
        this.games = games;
        this.progress = progress;
        this.progressLabels = new JLabel[games.length];

        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(createHeader(), BorderLayout.NORTH);
        add(createGameList(listener), BorderLayout.CENTER);
        add(createDailyButton(listener), BorderLayout.SOUTH);
        refresh();
    }

    /** Oyunların yıldız ve seviye bilgisini kayıttan yeniden okur. */
    public void refresh() {
        for (int i = 0; i < games.length; i++) {
            String id = games[i].getId();
            int levelCount = games[i].getLevelCount();
            int stars = progress.getTotalStars(id, levelCount);
            int level = progress.getHighestUnlockedLevel(id, levelCount);
            progressLabels[i].setText(stars + "/" + levelCount * Stars.MAX + "  ·  Seviye " + level);
        }
    }

    // ------------------------------------------------------------------ yerleşim

    private JComponent createHeader() {
        JPanel header = transparent(new GridLayout(2, 1));
        header.add(label("Beyin Antrenmanı", Font.BOLD, 28, Theme.TEXT));
        header.add(label(skillList(), Font.PLAIN, 15, Theme.TEXT_MUTED));
        return header;
    }

    /** Oyunların becerilerinden alt başlık: "Hafıza · Dikkat · ...". Yeni oyun eklenince kendiliğinden güncellenir. */
    private String skillList() {
        StringBuilder text = new StringBuilder();
        for (BrainGame game : games) {
            text.append(text.length() == 0 ? "" : " · ").append(game.getSkill());
        }
        return text.toString();
    }

    private JComponent createGameList(Listener listener) {
        JPanel list = transparent(new GridLayout(games.length, 1, 0, 10));
        for (int i = 0; i < games.length; i++) {
            list.add(createGameRow(games[i], i, listener));
        }
        return list;
    }

    private JComponent createGameRow(BrainGame game, int index, Listener listener) {
        JPanel colorStrip = new JPanel();
        colorStrip.setBackground(game.getAccentColor());
        colorStrip.setPreferredSize(new Dimension(8, 0));

        JPanel texts = transparent(new GridLayout(2, 1));
        texts.add(label(game.getTitle(), Font.BOLD, 18, Theme.TEXT));
        texts.add(label(game.getSkill(), Font.PLAIN, 14, Theme.TEXT_MUTED));

        progressLabels[index] = label("", Font.PLAIN, 13, Theme.TEXT_MUTED);
        progressLabels[index].setIcon(new StarIcon(15, true));
        progressLabels[index].setIconTextGap(5);

        JButton playButton = new JButton("Oyna");
        playButton.setFocusable(false);
        playButton.addActionListener(e -> listener.onOpenGame(index));

        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        actions.add(progressLabels[index]);
        actions.add(playButton);

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(Theme.SURFACE);
        row.setBorder(restBorder());
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                listener.onOpenGame(index);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                row.setBorder(new LineBorder(game.getAccentColor(), 2, true));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                row.setBorder(restBorder());
            }
        });
        row.add(colorStrip, BorderLayout.WEST);
        row.add(texts, BorderLayout.CENTER);
        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private JComponent createDailyButton(Listener listener) {
        JButton button = new JButton("Günlük antrenman (" + games.length + " oyun)");
        button.setFont(Theme.font(Font.BOLD, 16));
        button.setFocusable(false);
        button.setPreferredSize(new Dimension(0, 48));
        button.setToolTipText("Her oyunu, açtığın en yüksek seviyede art arda oynatır");
        button.addActionListener(e -> listener.onDailyTraining());
        return button;
    }

    // ------------------------------------------------------------------ yardımcılar

    /** Normal kenarlık; boşluk payı sayesinde fareyle üzerine gelince satır kaymaz. */
    private static Border restBorder() {
        return BorderFactory.createCompoundBorder(
                new LineBorder(Theme.BORDER, 1, true), new EmptyBorder(1, 1, 1, 1));
    }

    private static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }
}
