package braintraining.games.colorword;

import braintraining.core.BrainGame;
import braintraining.core.Difficulty;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.Random;

/**
 * Renk mi Kelime mi? (Dikkat)
 *
 * Ekranda bir renk adı, çoğu zaman başka bir renkle yazılır (örneğin kırmızı
 * renkte "MAVİ"). Oyuncu kelimeyi değil, yazının rengini seçer.
 * Süre bitene kadar olabildiğince çok doğru cevap verilir.
 *
 * Puan: doğru cevap sayısı. Zorluk: toplam süre (45 / 30 / 20 saniye).
 * Oyun sonunda, renk ile kelime farklıyken cevapların ne kadar yavaşladığı da gösterilir.
 * Cevaplar butonlarla ya da 1-4 tuşlarıyla verilebilir.
 */
public class ColorWordGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, GAME_OVER }

    /** Kelime ile rengin aynı olduğu turların oranı. Çoğu tur "zor" (farklı) olsun. */
    private static final double MATCHING_ROUND_CHANCE = 0.25;

    private static final int TICK_MS = 50;
    private static final int FEEDBACK_MS = 450;
    private static final int RESULT_DISPLAY_MS = 4500;

    private static final Font WORD_FONT = Theme.font(Font.BOLD, 64);
    private static final Font INFO_FONT = Theme.font(Font.PLAIN, 16);
    private static final Font COUNTER_FONT = Theme.font(Font.BOLD, 18);
    private static final Font FEEDBACK_FONT = Theme.font(Font.BOLD, 22);
    private static final Font RESULT_TITLE_FONT = Theme.font(Font.BOLD, 26);
    private static final Font RESULT_FONT = Theme.font(Font.PLAIN, 17);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 16);

    private final Random random = new Random();
    private final WordView wordView = new WordView();
    private final JProgressBar timeBar = new JProgressBar();
    private final JButton[] answerButtons = new JButton[InkColor.values().length];

    private final Timer clockTimer = new Timer(TICK_MS, e -> updateClock());
    private final Timer feedbackTimer = oneShotTimer(FEEDBACK_MS, e -> clearFeedback());
    private final Timer finishTimer = oneShotTimer(RESULT_DISPLAY_MS, e -> notifyFinished());

    private Phase phase = Phase.GAME_OVER;
    private InkColor currentWord;
    private InkColor currentInk;
    private long roundStartNanos;
    private long endTimeMillis;

    private int correctCount;
    private int answerCount;
    private final ReactionStats matchingStats = new ReactionStats();
    private final ReactionStats mismatchStats = new ReactionStats();

    private String feedback = "";
    private boolean feedbackPositive;
    private Runnable onFinish;

    public ColorWordGame() {
        super(new BorderLayout(0, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(16, 24, 24, 24));

        timeBar.setStringPainted(true);
        timeBar.setForeground(Theme.ACCENT_ATTENTION);
        timeBar.setFont(Theme.font(Font.BOLD, 13));

        add(timeBar, BorderLayout.NORTH);
        add(wordView, BorderLayout.CENTER);
        add(createAnswerButtons(), BorderLayout.SOUTH);
        bindAnswerKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Renk mi Kelime mi?"; }
    @Override public String getSkill() { return "Dikkat"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_ATTENTION; }
    @Override public JComponent getView() { return this; }
    @Override public int getScore() { return correctCount; }
    @Override public String getScoreText() { return correctCount + " doğru"; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getInstructions(Difficulty difficulty) {
        return "Ekranda bir renk adı göreceksin, ama çoğu zaman başka bir renkle yazılmış olacak."
                + "<br><br>Kelimeyi değil, <b>yazının rengini</b> seç."
                + " Süre: " + durationFor(difficulty) / 1000 + " saniye."
                + "<br><br>Kısayol: 1, 2, 3, 4 tuşları";
    }

    @Override
    public void start(Difficulty difficulty) {
        stop();
        int durationMs = durationFor(difficulty);
        timeBar.setMaximum(durationMs);
        endTimeMillis = System.currentTimeMillis() + durationMs;

        correctCount = 0;
        answerCount = 0;
        matchingStats.reset();
        mismatchStats.reset();
        feedback = "";

        phase = Phase.PLAYING;
        setButtonsEnabled(true);
        nextRound();
        updateClock();
        clockTimer.start();
    }

    @Override
    public void stop() {
        clockTimer.stop();
        feedbackTimer.stop();
        finishTimer.stop();
    }

    private static int durationFor(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 45_000;
            case MEDIUM -> 30_000;
            case HARD -> 20_000;
        };
    }

    // ------------------------------------------------------------------ oyun akışı

    private void nextRound() {
        InkColor[] colors = InkColor.values();
        currentWord = colors[random.nextInt(colors.length)];

        if (random.nextDouble() < MATCHING_ROUND_CHANCE) {
            currentInk = currentWord;
        } else {
            do {
                currentInk = colors[random.nextInt(colors.length)];
            } while (currentInk == currentWord);
        }

        roundStartNanos = System.nanoTime();
        wordView.repaint();
    }

    private void handleAnswer(InkColor answer) {
        if (phase != Phase.PLAYING) {
            return;
        }

        long reactionMs = (System.nanoTime() - roundStartNanos) / 1_000_000;
        boolean correct = answer == currentInk;

        answerCount++;
        if (correct) {
            correctCount++;
            // Tepki süresi yalnızca doğru cevaplarda ölçülür.
            if (currentWord == currentInk) {
                matchingStats.add(reactionMs);
            } else {
                mismatchStats.add(reactionMs);
            }
        }

        showFeedback(correct);
        nextRound();
    }

    private void updateClock() {
        long remaining = Math.max(0, endTimeMillis - System.currentTimeMillis());
        timeBar.setValue((int) remaining);
        timeBar.setString((remaining + 999) / 1000 + " sn");

        if (remaining == 0 && phase == Phase.PLAYING) {
            endGame();
        }
    }

    private void endGame() {
        phase = Phase.GAME_OVER;
        clockTimer.stop();
        feedbackTimer.stop();
        feedback = "";
        setButtonsEnabled(false);
        wordView.repaint();
        finishTimer.restart();
    }

    private void showFeedback(boolean correct) {
        feedback = correct ? "Doğru" : "Yanlış";
        feedbackPositive = correct;
        feedbackTimer.restart();
    }

    private void clearFeedback() {
        feedback = "";
        wordView.repaint();
    }

    private void notifyFinished() {
        if (onFinish != null) {
            onFinish.run();
        }
    }

    // ------------------------------------------------------------------ butonlar

    private JComponent createAnswerButtons() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.setOpaque(false);
        InkColor[] colors = InkColor.values();
        for (int i = 0; i < colors.length; i++) {
            InkColor color = colors[i];
            JButton button = new JButton((i + 1) + " · " + color.getButtonLabel());
            button.setFont(BUTTON_FONT);
            button.setFocusable(false);
            button.setPreferredSize(new Dimension(0, 52));
            button.addActionListener(e -> handleAnswer(color));
            answerButtons[i] = button;
            panel.add(button);
        }
        return panel;
    }

    /** 1-4 tuşları (üst sıra ve sayısal tuş takımı) butonlarla aynı sırada cevap verir. */
    private void bindAnswerKeys() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        InkColor[] colors = InkColor.values();
        for (int i = 0; i < colors.length; i++) {
            String name = "answer" + i;
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), name);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + i, 0), name);
            InkColor color = colors[i];
            getActionMap().put(name, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (isShowing()) {
                        handleAnswer(color);
                    }
                }
            });
        }
    }

    private void setButtonsEnabled(boolean enabled) {
        for (JButton button : answerButtons) {
            button.setEnabled(enabled);
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private static Timer oneShotTimer(int delayMs, ActionListener action) {
        Timer timer = new Timer(delayMs, action);
        timer.setRepeats(false);
        return timer;
    }

    private static void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }

    // ------------------------------------------------------------------ çizim alanı

    /** Kelimeyi, sayacı, geri bildirimi ve oyun sonu özetini çizen alan. */
    private class WordView extends JPanel {

        WordView() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (phase == Phase.GAME_OVER) {
                drawResults(g2);
            } else {
                drawRound(g2);
            }
        }

        private void drawRound(Graphics2D g) {
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;

            g.setFont(COUNTER_FONT);
            g.setColor(Theme.TEXT);
            g.drawString("Doğru: " + correctCount, 0, 24);

            g.setFont(INFO_FONT);
            g.setColor(Theme.TEXT_MUTED);
            drawCentered(g, "Kelimeyi değil, yazının rengini seç", cx, cy - 70);

            if (currentWord != null) {
                g.setFont(WORD_FONT);
                g.setColor(currentInk.getColor());
                drawCentered(g, currentWord.getWord(), cx, cy + 22);
            }

            if (!feedback.isEmpty()) {
                g.setFont(FEEDBACK_FONT);
                g.setColor(feedbackPositive ? Theme.SUCCESS : Theme.ERROR);
                drawCentered(g, feedback, cx, cy + 80);
            }
        }

        private void drawResults(Graphics2D g) {
            int cx = getWidth() / 2;
            int y = getHeight() / 2 - 60;

            g.setColor(Theme.TEXT);
            g.setFont(RESULT_TITLE_FONT);
            drawCentered(g, "Süre doldu!", cx, y);

            g.setFont(RESULT_FONT);
            drawCentered(g, "Doğru: " + correctCount + " / " + answerCount, cx, y + 40);

            ReactionStats all = ReactionStats.combine(matchingStats, mismatchStats);
            if (all.hasData()) {
                drawCentered(g, "Ortalama cevap süresi: " + all.averageMs() + " ms", cx, y + 70);
            }

            if (matchingStats.hasData() && mismatchStats.hasData()) {
                long slowdown = mismatchStats.averageMs() - matchingStats.averageMs();
                g.setColor(Theme.TEXT_MUTED);
                if (slowdown > 0) {
                    drawCentered(g, "Renk ile kelime farklıyken " + slowdown + " ms daha yavaştın.", cx, y + 110);
                    drawCentered(g, "Bu herkeste olur; çalıştıkça hızlanırsın.", cx, y + 135);
                } else {
                    drawCentered(g, "Renk ile kelime farklıyken bile yavaşlamadın. Harika!", cx, y + 110);
                }
            }
        }
    }

    // ------------------------------------------------------------------ istatistik

    /** Tepki sürelerinin toplamını ve adedini tutar; ortalamayı hesaplar. */
    private static final class ReactionStats {
        private long totalMs;
        private int count;

        void add(long ms) {
            totalMs += ms;
            count++;
        }

        void reset() {
            totalMs = 0;
            count = 0;
        }

        boolean hasData() {
            return count > 0;
        }

        long averageMs() {
            return count == 0 ? 0 : totalMs / count;
        }

        static ReactionStats combine(ReactionStats a, ReactionStats b) {
            ReactionStats result = new ReactionStats();
            result.totalMs = a.totalMs + b.totalMs;
            result.count = a.count + b.count;
            return result;
        }
    }
}
