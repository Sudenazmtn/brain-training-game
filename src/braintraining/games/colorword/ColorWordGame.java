package braintraining.games.colorword;

import braintraining.core.BrainGame;
import braintraining.core.Stars;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Random;

/**
 * Renk mi Kelime mi? (Dikkat)
 *
 * Ekranda bir renk adı, çoğu zaman başka bir renkle yazılır (örneğin kırmızı
 * renkte "MAVİ"). Oyuncu kelimeyi değil, yazının rengini seçer. 30 saniyede
 * hedef sayıda doğru cevap verilir; en az %80 isabet gerekir.
 *
 * Seviyeler (ayrıntısı {@link LevelSettings} içinde):
 * <pre>
 *   1-2   4 renk, turların yarısı kolay
 *   3-4   4 renk, kolay tur oranı azalır
 *   5-6   6 renk, yanlış cevap 2 saniye götürür
 *   7-8   butonların yeri her turda karışır
 *   9-10  bazı turlarda kural değişir: "KELİMEYİ seç"
 * </pre>
 *
 * Oyun sonunda, renk ile kelime farklıyken cevapların ne kadar yavaşladığı da gösterilir.
 * Cevaplar butonlarla ya da 1-6 tuşlarıyla verilebilir.
 */
public class ColorWordGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, GAME_OVER }

    /** Bu turda neyin seçileceği: yazının rengi mi, kelimenin kendisi mi. */
    private enum Rule { INK, WORD }

    private static final int MAX_COLORS = InkColor.values().length;
    private static final int TICK_MS = 50;
    private static final int FEEDBACK_MS = 450;
    private static final int RESULT_DISPLAY_MS = 3500;

    private static final Font WORD_FONT = Theme.font(Font.BOLD, 64);
    private static final Font RULE_FONT = Theme.font(Font.PLAIN, 16);
    private static final Font RULE_SWITCH_FONT = Theme.font(Font.BOLD, 18);
    private static final Font COUNTER_FONT = Theme.font(Font.BOLD, 18);
    private static final Font FEEDBACK_FONT = Theme.font(Font.BOLD, 22);
    private static final Font RESULT_TITLE_FONT = Theme.font(Font.BOLD, 26);
    private static final Font RESULT_FONT = Theme.font(Font.PLAIN, 17);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 16);
    private static final Color RULE_SWITCH_BACKGROUND = new Color(255, 236, 179);

    private final Random random = new Random();
    private final WordView wordView = new WordView();
    private final JProgressBar timeBar = new JProgressBar();
    private final JPanel answerPanel = new JPanel();
    private JButton[] answerButtons = new JButton[0];

    private final Timer clockTimer = new Timer(TICK_MS, e -> updateClock());
    private final Timer feedbackTimer = oneShotTimer(FEEDBACK_MS, e -> clearFeedback());
    private final Timer finishTimer = oneShotTimer(RESULT_DISPLAY_MS, e -> notifyFinished());

    private int level = 1;
    private LevelSettings settings = LevelSettings.forLevel(1);
    private InkColor[] activeColors = new InkColor[0];
    private InkColor[] buttonOrder = new InkColor[0];   // butonlarda soldan sağa görünen renkler

    private Phase phase = Phase.GAME_OVER;
    private InkColor currentWord;
    private InkColor currentInk;
    private Rule currentRule = Rule.INK;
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
        answerPanel.setOpaque(false);

        add(timeBar, BorderLayout.NORTH);
        add(wordView, BorderLayout.CENTER);
        add(answerPanel, BorderLayout.SOUTH);
        bindAnswerKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Renk mi Kelime mi?"; }
    @Override public String getSkill() { return "Dikkat"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_ATTENTION; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return correctCount; }
    @Override public String getScoreText() { return correctCount + " doğru"; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public int getStars() {
        return passed() ? Stars.forScore(correctCount, settings.targetCorrect()) : 0;
    }

    @Override
    public String getLevelGoal(int level) {
        return "Hedef: " + LevelSettings.forLevel(level).targetCorrect() + " doğru, en az %"
                + Math.round(LevelSettings.MIN_ACCURACY * 100) + " isabet";
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        StringBuilder text = new StringBuilder(
                "Ekranda bir renk adı göreceksin, ama çoğu zaman başka bir renkle yazılmış olacak."
                + "<br><br>Kelimeyi değil, <b>yazının rengini</b> seç. Süre: "
                + LevelSettings.DURATION_MS / 1000 + " saniye.");
        text.append("<br><br>Bu seviyede <b>").append(s.colorCount()).append(" renk</b> var.");
        if (s.wrongPenalty()) {
            text.append(" Yanlış cevap <b>").append(LevelSettings.PENALTY_MS / 1000).append(" saniye</b> götürür.");
        }
        if (s.shuffleButtons()) {
            text.append(" Butonların yeri <b>her turda karışır</b>.");
        }
        if (s.hasRuleSwitch()) {
            text.append("<br>Dikkat: bazı turlarda üstte <b>\"KELİMEYİ seç\"</b> yazar."
                    + " O turlarda yazının rengini değil, kelimenin kendisini seç!");
        }
        text.append("<br><br>Kısayol: 1-").append(s.colorCount()).append(" tuşları");
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        this.level = level;
        settings = LevelSettings.forLevel(level);
        activeColors = Arrays.copyOf(InkColor.values(), settings.colorCount());
        buttonOrder = activeColors.clone();
        rebuildAnswerButtons();

        timeBar.setMaximum(LevelSettings.DURATION_MS);
        endTimeMillis = System.currentTimeMillis() + LevelSettings.DURATION_MS;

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

    // ------------------------------------------------------------------ oyun akışı

    private void nextRound() {
        currentWord = randomColor();
        if (random.nextDouble() < settings.matchingChance()) {
            currentInk = currentWord;
        } else {
            do {
                currentInk = randomColor();
            } while (currentInk == currentWord);
        }

        currentRule = random.nextDouble() < settings.ruleSwitchChance() ? Rule.WORD : Rule.INK;

        if (settings.shuffleButtons()) {
            shuffle(buttonOrder);
            updateButtonLabels();
        }

        roundStartNanos = System.nanoTime();
        wordView.repaint();
    }

    private void handleAnswer(InkColor answer) {
        if (phase != Phase.PLAYING) {
            return;
        }

        long reactionMs = (System.nanoTime() - roundStartNanos) / 1_000_000;
        InkColor correctAnswer = currentRule == Rule.INK ? currentInk : currentWord;
        boolean correct = answer == correctAnswer;

        answerCount++;
        if (correct) {
            correctCount++;
            // Tepki süresi yalnızca normal kuralda ve doğru cevaplarda ölçülür.
            if (currentRule == Rule.INK) {
                if (currentWord == currentInk) {
                    matchingStats.add(reactionMs);
                } else {
                    mismatchStats.add(reactionMs);
                }
            }
            showFeedback("Doğru", true);
        } else if (settings.wrongPenalty()) {
            endTimeMillis -= LevelSettings.PENALTY_MS;
            showFeedback("Yanlış! −" + LevelSettings.PENALTY_MS / 1000 + " sn", false);
        } else {
            showFeedback("Yanlış", false);
        }

        nextRound();
        updateClock();
    }

    private void updateClock() {
        if (phase != Phase.PLAYING) {
            return;
        }
        long remaining = Math.max(0, endTimeMillis - System.currentTimeMillis());
        timeBar.setValue((int) remaining);
        timeBar.setString((remaining + 999) / 1000 + " sn");

        if (remaining == 0) {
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

    private boolean passed() {
        return correctCount >= settings.targetCorrect() && accuracy() >= LevelSettings.MIN_ACCURACY;
    }

    private double accuracy() {
        return answerCount == 0 ? 0 : (double) correctCount / answerCount;
    }

    private InkColor randomColor() {
        return activeColors[random.nextInt(activeColors.length)];
    }

    private void showFeedback(String text, boolean positive) {
        feedback = text;
        feedbackPositive = positive;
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

    /** Seviyedeki renk sayısına göre butonları yeniden oluşturur (4 renk: 2x2, 6 renk: 2x3). */
    private void rebuildAnswerButtons() {
        answerPanel.removeAll();
        answerPanel.setLayout(new GridLayout(2, buttonOrder.length / 2, 10, 10));
        answerButtons = new JButton[buttonOrder.length];
        for (int i = 0; i < buttonOrder.length; i++) {
            final int position = i;
            JButton button = new JButton();
            button.setFont(BUTTON_FONT);
            button.setFocusable(false);
            button.setPreferredSize(new Dimension(0, 52));
            button.addActionListener(e -> handleAnswer(buttonOrder[position]));
            answerButtons[i] = button;
            answerPanel.add(button);
        }
        updateButtonLabels();
        answerPanel.revalidate();
        answerPanel.repaint();
    }

    private void updateButtonLabels() {
        for (int i = 0; i < answerButtons.length; i++) {
            answerButtons[i].setText((i + 1) + " · " + buttonOrder[i].getButtonLabel());
        }
    }

    /** 1-6 tuşları (üst sıra ve sayısal tuş takımı) butonlarla aynı sırada cevap verir. */
    private void bindAnswerKeys() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        for (int i = 0; i < MAX_COLORS; i++) {
            String name = "answer" + i;
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), name);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + i, 0), name);
            final int position = i;
            getActionMap().put(name, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (isShowing() && position < buttonOrder.length) {
                        handleAnswer(buttonOrder[position]);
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

    /** Fisher-Yates karıştırma. */
    private void shuffle(InkColor[] array) {
        for (int i = array.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            InkColor tmp = array[i];
            array[i] = array[j];
            array[j] = tmp;
        }
    }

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

    /** Kelimeyi, sayaçları, kuralı, geri bildirimi ve oyun sonu özetini çizen alan. */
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

            String goal = "Hedef: " + settings.targetCorrect();
            FontMetrics fm = g.getFontMetrics();
            g.setColor(correctCount >= settings.targetCorrect() ? Theme.SUCCESS : Theme.TEXT_MUTED);
            g.drawString(goal, getWidth() - fm.stringWidth(goal), 24);

            drawRule(g, cx, cy - 70);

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

        /** Bu turun kuralını yazar; kural değiştiyse sarı bir şeritle dikkat çeker. */
        private void drawRule(Graphics2D g, int cx, int baseline) {
            if (currentRule == Rule.INK) {
                g.setFont(RULE_FONT);
                g.setColor(Theme.TEXT_MUTED);
                drawCentered(g, "Kelimeyi değil, yazının rengini seç", cx, baseline);
                return;
            }
            String text = "Şimdi KELİMEYİ seç!";
            g.setFont(RULE_SWITCH_FONT);
            FontMetrics fm = g.getFontMetrics();
            int width = fm.stringWidth(text) + 32;
            g.setColor(RULE_SWITCH_BACKGROUND);
            g.fillRoundRect(cx - width / 2, baseline - fm.getAscent() - 6, width, fm.getHeight() + 10, 14, 14);
            g.setColor(Theme.TEXT);
            drawCentered(g, text, cx, baseline);
        }

        private void drawResults(Graphics2D g) {
            int cx = getWidth() / 2;
            int y = getHeight() / 2 - 70;

            g.setColor(Theme.TEXT);
            g.setFont(RESULT_TITLE_FONT);
            drawCentered(g, "Süre doldu!", cx, y);

            g.setFont(RESULT_FONT);
            long accuracyPercent = Math.round(accuracy() * 100);
            drawCentered(g, "Doğru: " + correctCount + " / " + answerCount
                    + "   ·   İsabet: %" + accuracyPercent, cx, y + 40);

            g.setColor(passed() ? Theme.SUCCESS : Theme.ERROR);
            drawCentered(g, getLevelGoal(level), cx, y + 70);

            ReactionStats all = ReactionStats.combine(matchingStats, mismatchStats);
            g.setColor(Theme.TEXT_MUTED);
            if (all.hasData()) {
                drawCentered(g, "Ortalama cevap süresi: " + all.averageMs() + " ms", cx, y + 105);
            }
            if (matchingStats.hasData() && mismatchStats.hasData()) {
                long slowdown = mismatchStats.averageMs() - matchingStats.averageMs();
                if (slowdown > 0) {
                    drawCentered(g, "Renk ile kelime farklıyken " + slowdown + " ms daha yavaştın.", cx, y + 135);
                } else {
                    drawCentered(g, "Renk ile kelime farklıyken bile yavaşlamadın. Harika!", cx, y + 135);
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
