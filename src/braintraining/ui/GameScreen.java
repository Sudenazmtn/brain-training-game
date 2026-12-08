package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.Difficulty;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

/**
 * Bir oyunu baştan sona gösteren ekran.
 *
 * Akış: kural kartı ("Nasıl oynanır?") → 3-2-1 geri sayım → oyun.
 * Üstteki "← Menü" butonu ve Esc tuşu, oyun sürüyorsa önce onay ister.
 */
public class GameScreen extends JPanel {

    private static final String CARD_INTRO = "intro";
    private static final String CARD_COUNTDOWN = "countdown";
    private static final String CARD_GAME = "game";

    private static final int COUNTDOWN_FROM = 3;
    private static final int COUNTDOWN_STEP_MS = 800;

    private final BrainGame game;
    private final Difficulty difficulty;
    private final Runnable onExit;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final CountdownView countdownView = new CountdownView();
    private final Timer countdownTimer = new Timer(COUNTDOWN_STEP_MS, e -> countdownStep());

    private String visibleCard;
    private int countdownValue;
    private boolean inProgress;   // geri sayım başladı ve oyun henüz bitmedi

    /**
     * @param headerText     üst çubukta sağda görünen bilgi
     * @param previousResult günlük antrenmanda bir önceki oyunun sonucu; yoksa null
     * @param onExit         kullanıcı menüye dönmek istediğinde çalışır
     */
    public GameScreen(BrainGame game, Difficulty difficulty, String headerText,
                      String previousResult, Runnable onExit) {
        super(new BorderLayout());
        this.game = game;
        this.difficulty = difficulty;
        this.onExit = onExit;
        setBackground(Theme.BACKGROUND);

        cards.setOpaque(false);
        cards.add(createIntroCard(previousResult), CARD_INTRO);
        cards.add(countdownView, CARD_COUNTDOWN);
        cards.add(game.getView(), CARD_GAME);
        showCard(CARD_INTRO);

        add(createToolbar(headerText), BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);

        bindKey(KeyEvent.VK_ENTER, "start", this::startCountdown);
        bindKey(KeyEvent.VK_ESCAPE, "exit", this::requestExit);
    }

    /** Oyun kendiliğinden bittiğinde pencere bunu çağırır; artık çıkışta onay sorulmaz. */
    public void markFinished() {
        inProgress = false;
    }

    // ------------------------------------------------------------------ akış

    private void startCountdown() {
        if (!CARD_INTRO.equals(visibleCard)) {
            return;
        }
        inProgress = true;
        countdownValue = COUNTDOWN_FROM;
        showCard(CARD_COUNTDOWN);
        countdownTimer.restart();
    }

    private void countdownStep() {
        countdownValue--;
        if (countdownValue > 0) {
            countdownView.repaint();
            return;
        }
        countdownTimer.stop();
        showCard(CARD_GAME);
        game.start(difficulty);
        game.getView().requestFocusInWindow();
    }

    private void requestExit() {
        if (inProgress && !confirmExit()) {
            return;
        }
        countdownTimer.stop();
        game.stop();
        inProgress = false;
        onExit.run();
    }

    private boolean confirmExit() {
        String[] options = {"Evet, çık", "Hayır, devam et"};
        int answer = JOptionPane.showOptionDialog(this,
                "Oyun yarıda kalacak ve puanın kaydedilmeyecek.\nMenüye dönmek istiyor musun?",
                "Oyundan çık", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[1]);
        return answer == 0;
    }

    private void showCard(String name) {
        visibleCard = name;
        cardLayout.show(cards, name);
    }

    // ------------------------------------------------------------------ yerleşim

    private JComponent createToolbar(String headerText) {
        JButton backButton = new JButton("← Menü");
        backButton.setFocusable(false);
        backButton.addActionListener(e -> requestExit());

        JLabel header = new JLabel(headerText);
        header.setFont(Theme.font(Font.BOLD, 15));
        header.setForeground(Theme.TEXT);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(Theme.TOOLBAR);
        toolbar.setBorder(new EmptyBorder(8, 10, 8, 16));
        toolbar.add(backButton, BorderLayout.WEST);
        toolbar.add(header, BorderLayout.EAST);
        return toolbar;
    }

    private JComponent createIntroCard(String previousResult) {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(Theme.SURFACE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                new EmptyBorder(24, 32, 24, 32)));

        if (previousResult != null) {
            box.add(centered(label(previousResult, Font.BOLD, 14, Theme.SUCCESS)));
            box.add(Box.createVerticalStrut(16));
        }

        JPanel accent = new JPanel();
        accent.setBackground(game.getAccentColor());
        accent.setMaximumSize(new Dimension(60, 5));
        accent.setPreferredSize(new Dimension(60, 5));
        box.add(centered(accent));
        box.add(Box.createVerticalStrut(14));

        box.add(centered(label(game.getTitle(), Font.BOLD, 26, Theme.TEXT)));
        box.add(Box.createVerticalStrut(4));
        box.add(centered(label(game.getSkill() + " · Seviye: " + difficulty.getLabel(),
                Font.PLAIN, 15, Theme.TEXT_MUTED)));
        box.add(Box.createVerticalStrut(18));

        String instructions = game.getInstructions(difficulty);
        if (!instructions.isEmpty()) {
            JLabel text = new JLabel("<html><div style='text-align:center; width:300px'>"
                    + instructions + "</div></html>");
            text.setFont(Theme.font(Font.PLAIN, 15));
            text.setForeground(Theme.TEXT);
            box.add(centered(text));
            box.add(Box.createVerticalStrut(22));
        }

        JButton startButton = new JButton("Başla");
        startButton.setFont(Theme.font(Font.BOLD, 16));
        startButton.setFocusable(false);
        startButton.setPreferredSize(new Dimension(180, 44));
        startButton.setMaximumSize(new Dimension(180, 44));
        startButton.addActionListener(e -> startCountdown());
        box.add(centered(startButton));
        box.add(Box.createVerticalStrut(8));
        box.add(centered(label("ya da Enter'a bas", Font.PLAIN, 12, Theme.TEXT_MUTED)));

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.add(box);
        return wrapper;
    }

    private void bindKey(int keyCode, String name, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    action.run();
                }
            }
        });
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

    // ------------------------------------------------------------------ geri sayım

    /** Ortada büyük bir sayı (3, 2, 1) çizer. */
    private class CountdownView extends JPanel {

        private final Font numberFont = Theme.font(Font.BOLD, 120);
        private final Font hintFont = Theme.font(Font.PLAIN, 18);

        CountdownView() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int cx = getWidth() / 2;
            int cy = getHeight() / 2;

            g2.setFont(hintFont);
            g2.setColor(Theme.TEXT_MUTED);
            drawCentered(g2, "Hazır ol", cx, cy - 80);

            g2.setFont(numberFont);
            g2.setColor(game.getAccentColor());
            drawCentered(g2, String.valueOf(countdownValue), cx, cy + 40);
        }

        private void drawCentered(Graphics2D g, String text, int cx, int baseline) {
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
        }
    }
}
