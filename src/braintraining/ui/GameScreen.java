package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.Stars;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

/**
 * Bir oyunun bir seviyesini baştan sona gösteren ekran.
 *
 * Akış: kural kartı ("Nasıl oynanır?") → 3-2-1 geri sayım → oyun → sonuç kartı.
 * Üstteki "← Geri" butonu ve Esc tuşu, oyun sürüyorsa önce onay ister.
 */
public class GameScreen extends JPanel {

    /** Bir seviyenin sonucu; sonuç kartında gösterilir. */
    public record Result(int level, int stars, String scoreText, String goalText,
                         boolean nextLevelUnlocked, boolean hasNextLevel) {

        public boolean passed() {
            return stars > 0;
        }
    }

    private static final String CARD_INTRO = "intro";
    private static final String CARD_COUNTDOWN = "countdown";
    private static final String CARD_GAME = "game";
    private static final String CARD_RESULT = "result";

    private static final int COUNTDOWN_FROM = 3;
    private static final int COUNTDOWN_STEP_MS = 800;

    private final BrainGame game;
    private final int level;
    private final Runnable onExit;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final CountdownView countdownView = new CountdownView();
    private final Timer countdownTimer = new Timer(COUNTDOWN_STEP_MS, e -> countdownStep());

    private String visibleCard;
    private int countdownValue;
    private boolean inProgress;          // geri sayım başladı ve oyun henüz bitmedi
    private Runnable resultPrimaryAction; // sonuç kartında Enter'ın yapacağı iş
    private long playStartNanos;          // oyunun başladığı an (geri sayımdan sonra)
    private long playEndNanos;            // oyunun bittiği an

    /**
     * @param backLabel      sol üstteki geri butonunun yazısı ("← Menü", "← Seviyeler")
     * @param headerText     üst çubukta sağda görünen bilgi
     * @param previousResult günlük antrenmanda bir önceki oyunun sonucu; yoksa null
     * @param onExit         kullanıcı geri dönmek istediğinde çalışır
     */
    public GameScreen(BrainGame game, int level, String backLabel, String headerText,
                      String previousResult, Runnable onExit) {
        super(new BorderLayout());
        this.game = game;
        this.level = level;
        this.onExit = onExit;
        setBackground(Theme.BACKGROUND);

        cards.setOpaque(false);
        cards.add(createIntroCard(previousResult), CARD_INTRO);
        cards.add(countdownView, CARD_COUNTDOWN);
        cards.add(game.getView(), CARD_GAME);
        showCard(CARD_INTRO);

        add(createToolbar(backLabel, headerText), BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);

        bindKey(KeyEvent.VK_ENTER, "primary", this::handleEnter);
        bindKey(KeyEvent.VK_ESCAPE, "exit", this::requestExit);
    }

    /** Oyun kendiliğinden bittiğinde pencere bunu çağırır; artık çıkışta onay sorulmaz. */
    public void markFinished() {
        inProgress = false;
        playEndNanos = System.nanoTime();
    }

    /** Oyunun ne kadar sürdüğü (geri sayım hariç), milisaniye. Veritabanına bu süre yazılır. */
    public long playDurationMs() {
        if (playStartNanos == 0) {
            return 0;
        }
        long end = playEndNanos != 0 ? playEndNanos : System.nanoTime();
        return (end - playStartNanos) / 1_000_000;
    }

    /**
     * Seviye sonucunu gösterir.
     *
     * @param onNext sonraki seviyeye geçiş; sonraki seviye yoksa ya da açılmadıysa yok sayılır
     */
    public void showResult(Result result, Runnable onRetry, Runnable onNext, Runnable onLevels) {
        boolean canGoNext = result.passed() && result.hasNextLevel();
        resultPrimaryAction = canGoNext ? onNext : onRetry;
        cards.add(createResultCard(result, onRetry, canGoNext ? onNext : null, onLevels), CARD_RESULT);
        showCard(CARD_RESULT);
    }

    // ------------------------------------------------------------------ akış

    private void handleEnter() {
        if (CARD_INTRO.equals(visibleCard)) {
            startCountdown();
        } else if (CARD_RESULT.equals(visibleCard) && resultPrimaryAction != null) {
            resultPrimaryAction.run();
        }
    }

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
        playStartNanos = System.nanoTime();
        game.start(level);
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
                "Oyun yarıda kalacak ve puanın kaydedilmeyecek.\nÇıkmak istiyor musun?",
                "Oyundan çık", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[1]);
        return answer == 0;
    }

    private void showCard(String name) {
        visibleCard = name;
        cardLayout.show(cards, name);
    }

    // ------------------------------------------------------------------ kartlar

    private JComponent createToolbar(String backLabel, String headerText) {
        return new Toolbar(backLabel, headerText, this::requestExit);
    }

    private JComponent createIntroCard(String previousResult) {
        JPanel box = cardBox();

        if (previousResult != null) {
            box.add(centered(label(previousResult, Font.BOLD, 14, Theme.SUCCESS)));
            box.add(Box.createVerticalStrut(16));
        }

        box.add(centered(caps(game.getSkill() + " · Seviye " + level, game.getAccentColor())));
        box.add(Box.createVerticalStrut(6));
        box.add(centered(label(game.getTitle(), Font.BOLD, 28, Theme.TEXT)));

        String goal = game.getLevelGoal(level);
        if (!goal.isEmpty()) {
            box.add(Box.createVerticalStrut(10));
            box.add(centered(label(goal, Font.BOLD, 15, game.getAccentColor())));
        }
        box.add(Box.createVerticalStrut(14));
        box.add(centered(divider()));
        box.add(Box.createVerticalStrut(16));

        String instructions = game.getInstructions(level);
        if (!instructions.isEmpty()) {
            box.add(centered(htmlLabel(instructions, 15)));
            box.add(Box.createVerticalStrut(22));
        }

        box.add(centered(button("Başla", true, this::startCountdown)));
        box.add(Box.createVerticalStrut(10));
        box.add(centered(label("ya da Enter'a bas", Font.PLAIN, 12, Theme.TEXT_SUBTLE)));
        return wrap(box);
    }

    private JComponent createResultCard(Result result, Runnable onRetry, Runnable onNext, Runnable onLevels) {
        JPanel box = cardBox();

        String headline = result.passed()
                ? "Seviye " + result.level() + " geçildi!"
                : "Seviye " + result.level() + " geçilemedi";
        box.add(centered(caps(game.getTitle() + " · " + (result.passed() ? "Tebrikler" : "Bir daha dene"),
                result.passed() ? Theme.SUCCESS : Theme.ERROR)));
        box.add(Box.createVerticalStrut(6));
        box.add(centered(label(headline, Font.BOLD, 28, Theme.TEXT)));
        box.add(Box.createVerticalStrut(16));
        box.add(centered(new StarsView(result.stars())));
        box.add(Box.createVerticalStrut(16));

        box.add(centered(label("Puanın: " + result.scoreText(), Font.BOLD, 17, Theme.TEXT)));
        if (!result.goalText().isEmpty()) {
            box.add(Box.createVerticalStrut(4));
            box.add(centered(label(result.goalText(), Font.PLAIN, 14, Theme.TEXT_MUTED)));
        }

        box.add(Box.createVerticalStrut(12));
        if (result.nextLevelUnlocked()) {
            box.add(centered(label("Seviye " + (result.level() + 1) + " açıldı!", Font.BOLD, 16,
                    Theme.SUCCESS)));
        } else if (!result.passed()) {
            box.add(centered(label("Seviyeyi geçmek için hedefe ulaşmalısın. Tekrar dene!",
                    Font.PLAIN, 14, Theme.TEXT_MUTED)));
        } else if (result.stars() < Stars.MAX) {
            box.add(centered(label("Hedefi daha çok aşarsan daha fazla yıldız kazanırsın.",
                    Font.PLAIN, 14, Theme.TEXT_MUTED)));
        }
        box.add(Box.createVerticalStrut(22));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setOpaque(false);
        buttons.add(button("Seviyeler", false, onLevels));
        buttons.add(button("Tekrar dene", onNext == null, onRetry));
        if (onNext != null) {
            buttons.add(button("Sonraki seviye →", true, onNext));
        }
        box.add(centered(buttons));
        box.add(Box.createVerticalStrut(8));
        box.add(centered(label(onNext != null ? "Enter: sonraki seviye" : "Enter: tekrar dene",
                Font.PLAIN, 12, Theme.TEXT_SUBTLE)));
        return wrap(box);
    }

    // ------------------------------------------------------------------ yardımcılar

    /** Kartın içindeki ince yatay çizgi. */
    private static JComponent divider() {
        JPanel line = new JPanel();
        line.setBackground(Theme.BORDER);
        line.setPreferredSize(new Dimension(320, 1));
        line.setMaximumSize(new Dimension(320, 1));
        return line;
    }

    private static JPanel cardBox() {
        JPanel box = new RoundedPanel(null);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(28, 36, 26, 36));
        return box;
    }

    private static JComponent wrap(JComponent box) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.add(box);
        return wrapper;
    }

    private static JButton button(String text, boolean primary, Runnable action) {
        JButton button = new JButton(text);
        if (primary) {
            ModernButtonUI.primary(button);
        }
        button.setFont(Theme.mediumFont(14));
        button.setFocusable(false);
        button.setPreferredSize(new Dimension(Math.max(120, text.length() * 9 + 40), 42));
        button.setMaximumSize(button.getPreferredSize());
        button.addActionListener(e -> action.run());
        return button;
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

    /** Harf aralığı açık, büyük harfli küçük etiket. */
    private static JLabel caps(String text, Color color) {
        JLabel label = new JLabel(Theme.caps(text));
        label.setFont(Theme.capsFont(12));
        label.setForeground(color);
        return label;
    }

    private static JLabel htmlLabel(String html, int size) {
        JLabel label = new JLabel("<html><div style='text-align:center; width:300px'>" + html + "</div></html>");
        label.setFont(Theme.font(Font.PLAIN, size));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private static JComponent centered(JComponent component) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        return component;
    }

    // ------------------------------------------------------------------ çizim bileşenleri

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
            drawCentered(g2, "Seviye " + level + " · Hazır ol", cx, cy - 80);

            g2.setFont(numberFont);
            g2.setColor(game.getAccentColor());
            drawCentered(g2, String.valueOf(countdownValue), cx, cy + 40);
        }

        private void drawCentered(Graphics2D g, String text, int cx, int baseline) {
            FontMetrics fm = g.getFontMetrics();
            g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
        }
    }

    /** Sonuç kartındaki üç büyük yıldız. */
    private static class StarsView extends JComponent {

        private static final int STAR_SIZE = 46;
        private static final int GAP = 10;
        private final int stars;

        StarsView(int stars) {
            this.stars = stars;
            Dimension size = new Dimension(Stars.MAX * STAR_SIZE + (Stars.MAX - 1) * GAP, STAR_SIZE);
            setPreferredSize(size);
            setMaximumSize(size);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            StarIcon.paintRow(g2, getWidth() / 2, getHeight() / 2, STAR_SIZE, stars, Stars.MAX, GAP);
            g2.dispose();
        }
    }
}
