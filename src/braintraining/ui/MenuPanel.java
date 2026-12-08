package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.Difficulty;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Ana menü ekranı: zorluk seçimi, oyun listesi ve "Günlük antrenman" butonu.
 * Bir oyunu açmak için "Oyna" butonuna ya da satırın herhangi bir yerine tıklanabilir.
 *
 * Kullanıcı bir şeye tıkladığında ne yapılacağına menü karar vermez;
 * olayı {@link Listener} ile pencereye bildirir.
 */
public class MenuPanel extends JPanel {

    /** Menüdeki tıklamaları dinleyen taraf (MainFrame). */
    public interface Listener {
        void onPlay(int gameIndex);

        void onDailyTraining();
    }

    private final JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());
    private final JLabel[] lastScoreLabels;

    public MenuPanel(BrainGame[] games, Listener listener) {
        super(new BorderLayout(0, 16));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        lastScoreLabels = new JLabel[games.length];

        add(createHeader(), BorderLayout.NORTH);
        add(createGameList(games, listener), BorderLayout.CENTER);
        add(createDailyButton(games.length, listener), BorderLayout.SOUTH);
    }

    public Difficulty getSelectedDifficulty() {
        return (Difficulty) difficultyBox.getSelectedItem();
    }

    public void setLastScore(int gameIndex, String scoreText) {
        lastScoreLabels[gameIndex].setText("Son: " + scoreText);
    }

    // ------------------------------------------------------------------ yerleşim

    private JComponent createHeader() {
        JLabel title = label("Beyin Antrenmanı", Font.BOLD, 28, Theme.TEXT);
        JLabel subtitle = label("Hafıza · Dikkat · Odak · Mantık", Font.PLAIN, 15, Theme.TEXT_MUTED);

        JPanel titles = transparent(new GridLayout(2, 1));
        titles.add(title);
        titles.add(subtitle);

        difficultyBox.setSelectedItem(Difficulty.MEDIUM);
        difficultyBox.setFocusable(false);

        JPanel difficultyRow = transparent(new BorderLayout());
        difficultyRow.add(label("Zorluk seviyesi", Font.PLAIN, 15, Theme.TEXT), BorderLayout.WEST);
        difficultyRow.add(difficultyBox, BorderLayout.EAST);

        JPanel header = transparent(new BorderLayout(0, 12));
        header.add(titles, BorderLayout.NORTH);
        header.add(difficultyRow, BorderLayout.SOUTH);
        return header;
    }

    private JComponent createGameList(BrainGame[] games, Listener listener) {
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

        lastScoreLabels[index] = label("Son: -", Font.PLAIN, 13, Theme.TEXT_MUTED);

        JButton playButton = new JButton("Oyna");
        playButton.setFocusable(false);
        playButton.addActionListener(e -> listener.onPlay(index));

        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        actions.add(lastScoreLabels[index]);
        actions.add(playButton);

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(Theme.SURFACE);
        row.setBorder(restBorder());
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                listener.onPlay(index);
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

    private JComponent createDailyButton(int gameCount, Listener listener) {
        JButton button = new JButton("Günlük antrenman (" + gameCount + " oyun)");
        button.setFont(Theme.font(Font.BOLD, 16));
        button.setFocusable(false);
        button.setPreferredSize(new Dimension(0, 48));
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
