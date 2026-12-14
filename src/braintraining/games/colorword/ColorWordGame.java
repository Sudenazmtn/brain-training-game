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
import java.util.Random;

/**
 * Renk mi Kelime mi? (Dikkat)
 *
 * Her turda ekrandaki iki bilgi birbiriyle çelişir; oyuncu kurala göre doğru olana
 * odaklanır. 30 saniyede hedef sayıda doğru cevap verilir, en az %80 isabet gerekir.
 *
 * Oyun türleri ({@link Challenge}):
 * <pre>
 *   Renk   kırmızı renkte "MAVİ"        → yazının rengi
 *   Yön    sağa bakan okta "SOL"        → okun yönü
 *   Sayı   "3 3 3 3"                    → kaç tane (4)
 *   Konum  altta yazan "YUKARI"         → kelimenin yeri
 *   Boyut  büyük "2", küçük "8"         → değeri büyük olan
 * </pre>
 * Seviyeler bu türleri sırayla tanıtır, sonra ceza, karışan butonlar, tersine dönen
 * kural ve kısa görünüm ekler; son seviyelerde türler karışık gelir ({@link LevelSettings}).
 *
 * Cevaplar butonlarla, 1-6 tuşlarıyla ya da (yön/konum/boyut türlerinde) ok tuşlarıyla verilir.
 */
public class ColorWordGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, GAME_OVER }

    private static final int MAX_BUTTONS = 6;
    private static final int TICK_MS = 50;
    private static final int FEEDBACK_MS = 450;
    private static final int RESULT_DISPLAY_MS = 3500;

    private static final Font MODE_FONT = Theme.font(Font.BOLD, 13);
    private static final Font RULE_FONT = Theme.font(Font.PLAIN, 16);
    private static final Font RULE_SWITCH_FONT = Theme.font(Font.BOLD, 18);
    private static final Font COUNTER_FONT = Theme.font(Font.BOLD, 18);
    private static final Font FEEDBACK_FONT = Theme.font(Font.BOLD, 20);
    private static final Font HIDDEN_FONT = Theme.font(Font.BOLD, 64);
    private static final Font RESULT_TITLE_FONT = Theme.font(Font.BOLD, 26);
    private static final Font RESULT_FONT = Theme.font(Font.PLAIN, 17);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 16);
    private static final Color RULE_SWITCH_BACKGROUND = new Color(255, 236, 179);
    private static final Color MODE_BACKGROUND = new Color(230, 241, 251);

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
    private Phase phase = Phase.GAME_OVER;

    private Challenge currentChallenge;
    private Challenge buttonsBuiltFor;      // butonlar en son hangi tür için kuruldu
    private int[] buttonOrder = new int[0]; // her butonun gösterdiği cevap numarası
    private Round currentRound;
    private boolean ruleSwitched;           // bu turda kural tersine döndü mü
    private long roundStartNanos;
    private long endTimeMillis;

    private int correctCount;
    private int answerCount;
    private final ReactionStats matchingStats = new ReactionStats();
    private final ReactionStats conflictStats = new ReactionStats();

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
        bindKeys();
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
        StringBuilder text = new StringBuilder();

        if (s.isMixed()) {
            text.append("<b>Karışık seviye!</b> Her turda oyun türü değişebilir: ");
            for (int i = 0; i < s.challenges().length; i++) {
                text.append(i == 0 ? "" : ", ").append("<b>").append(s.challenges()[i].getName()).append("</b>");
            }
            text.append(". Her turda üstte yazan kurala bak.");
        } else {
            text.append(s.challenges()[0].getInstructions());
        }

        text.append("<br><br>Süre: ").append(LevelSettings.DURATION_MS / 1000).append(" saniye.");
        if (s.wrongPenalty()) {
            text.append(" Yanlış cevap <b>").append(LevelSettings.PENALTY_MS / 1000).append(" saniye</b> götürür.");
        }
        if (s.shuffleButtons()) {
            text.append(" Butonların yeri <b>her turda karışır</b>.");
        }
        if (s.flashMs() > 0) {
            text.append(" Her tur ekranda yalnızca <b>")
                .append(String.format("%.1f", s.flashMs() / 1000.0).replace('.', ','))
                .append(" saniye</b> görünür; hızlı bak!");
        }
        if (s.hasRuleSwitch()) {
            text.append("<br>Dikkat: bazı turlarda <b>kural tersine döner</b>."
                    + " Üstte sarı şeritte yazan kurala uy!");
        }

        text.append("<br><br>Kısayol: 1-").append(s.maxAnswerCount()).append(" tuşları");
        if (s.supportsArrowKeys()) {
            text.append(" ya da ok tuşları");
        }
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        this.level = level;
        settings = LevelSettings.forLevel(level);
        buttonsBuiltFor = null;

        timeBar.setMaximum(LevelSettings.DURATION_MS);
        endTimeMillis = System.currentTimeMillis() + LevelSettings.DURATION_MS;

        correctCount = 0;
        answerCount = 0;
        matchingStats.reset();
        conflictStats.reset();
        feedback = "";

        phase = Phase.PLAYING;
        nextRound();
        setButtonsEnabled(true);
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
        Challenge[] challenges = settings.challenges();
        currentChallenge = challenges[random.nextInt(challenges.length)];
        currentRound = currentChallenge.newRound(random, settings.matchingChance());
        ruleSwitched = random.nextDouble() < settings.ruleSwitchChance();

        if (currentChallenge != buttonsBuiltFor) {
            rebuildAnswerButtons();
        } else if (settings.shuffleButtons()) {
            shuffle(buttonOrder);
            updateButtonLabels();
        }

        roundStartNanos = System.nanoTime();
        wordView.repaint();
    }

    private void handleAnswer(int answer) {
        if (phase != Phase.PLAYING || answer < 0) {
            return;
        }

        long reactionMs = (System.nanoTime() - roundStartNanos) / 1_000_000;
        int correctAnswer = ruleSwitched ? currentRound.alternateAnswer() : currentRound.primaryAnswer();
        boolean correct = answer == correctAnswer;

        answerCount++;
        if (correct) {
            correctCount++;
            // Çelişkinin etkisi yalnızca normal kuralda ve doğru cevaplarda ölçülür.
            if (!ruleSwitched) {
                (currentRound.isConflict() ? conflictStats : matchingStats).add(reactionMs);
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

        if (settings.flashMs() > 0) {
            wordView.repaint();   // kısa görünüm süresi dolunca uyarıcıyı gizlemek için
        }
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

    private boolean stimulusVisible() {
        if (settings.flashMs() <= 0) {
            return true;
        }
        long elapsedMs = (System.nanoTime() - roundStartNanos) / 1_000_000;
        return elapsedMs < settings.flashMs();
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

    /** Butonları o anki türün cevaplarına göre yeniden kurar (2, 4, 5 ya da 6 buton). */
    private void rebuildAnswerButtons() {
        String[] labels = currentChallenge.getAnswerLabels();
        buttonOrder = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            buttonOrder[i] = i;
        }
        if (settings.shuffleButtons()) {
            shuffle(buttonOrder);
        }

        int count = labels.length;
        int rows = (count == 4 || count == 6) ? 2 : 1;
        answerPanel.removeAll();
        answerPanel.setLayout(new GridLayout(rows, count / rows, 10, 10));
        answerButtons = new JButton[count];
        for (int i = 0; i < count; i++) {
            final int position = i;
            JButton button = new JButton();
            button.setFont(BUTTON_FONT);
            button.setFocusable(false);
            button.setPreferredSize(new Dimension(0, 52));
            button.setEnabled(phase == Phase.PLAYING);
            button.addActionListener(e -> handleAnswer(buttonOrder[position]));
            answerButtons[i] = button;
            answerPanel.add(button);
        }
        buttonsBuiltFor = currentChallenge;
        updateButtonLabels();
        answerPanel.revalidate();
        answerPanel.repaint();
    }

    private void updateButtonLabels() {
        String[] labels = currentChallenge.getAnswerLabels();
        for (int i = 0; i < answerButtons.length; i++) {
            String label = labels[buttonOrder[i]];
            // Sayı türünde buton yazısı zaten bir rakam; kısayol numarasını eklemek kafa karıştırır.
            boolean numeric = label.chars().allMatch(Character::isDigit);
            answerButtons[i].setText(numeric && !settings.shuffleButtons() ? label : (i + 1) + " · " + label);
        }
    }

    private void setButtonsEnabled(boolean enabled) {
        for (JButton button : answerButtons) {
            button.setEnabled(enabled);
        }
    }

    /** 1-6 tuşları butonları sırayla seçer; ok tuşları yön/konum/boyut cevabı verir. */
    private void bindKeys() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        for (int i = 0; i < MAX_BUTTONS; i++) {
            String name = "button" + i;
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), name);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + i, 0), name);
            final int position = i;
            bindAction(name, () -> {
                if (position < buttonOrder.length) {
                    handleAnswer(buttonOrder[position]);
                }
            });
        }
        int[] arrows = {KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT};
        for (int keyCode : arrows) {
            String name = "arrow" + keyCode;
            inputMap.put(KeyStroke.getKeyStroke(keyCode, 0), name);
            bindAction(name, () -> {
                if (currentChallenge != null) {
                    handleAnswer(currentChallenge.answerForArrowKey(keyCode));
                }
            });
        }
    }

    private void bindAction(String name, Runnable action) {
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    action.run();
                }
            }
        });
    }

    // ------------------------------------------------------------------ yardımcılar

    /** Fisher-Yates karıştırma. */
    private void shuffle(int[] array) {
        for (int i = array.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = array[i];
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

    /** Sayaçları, kuralı, uyarıcıyı, geri bildirimi ve oyun sonu özetini çizen alan. */
    private class WordView extends JPanel {

        private static final int RULE_BASELINE = 78;
        private static final int STIMULUS_TOP = 96;
        private static final int STIMULUS_BOTTOM_MARGIN = 44;

        WordView() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (phase == Phase.GAME_OVER) {
                drawResults(g2);
            } else {
                drawRound(g2);
            }
            g2.dispose();
        }

        private void drawRound(Graphics2D g) {
            int cx = getWidth() / 2;

            g.setFont(COUNTER_FONT);
            g.setColor(Theme.TEXT);
            g.drawString("Doğru: " + correctCount, 0, 24);

            String goal = "Hedef: " + settings.targetCorrect();
            FontMetrics fm = g.getFontMetrics();
            g.setColor(correctCount >= settings.targetCorrect() ? Theme.SUCCESS : Theme.TEXT_MUTED);
            g.drawString(goal, getWidth() - fm.stringWidth(goal), 24);

            if (currentChallenge == null || currentRound == null) {
                return;
            }
            if (settings.isMixed()) {
                drawModeBadge(g, cx, 48);
            }
            drawRule(g, cx);

            Rectangle area = new Rectangle(0, STIMULUS_TOP, getWidth(),
                    getHeight() - STIMULUS_TOP - STIMULUS_BOTTOM_MARGIN);
            if (stimulusVisible()) {
                currentRound.draw(g, area);
            } else {
                g.setFont(HIDDEN_FONT);
                g.setColor(Theme.STAR_EMPTY);
                FontMetrics hm = g.getFontMetrics();
                drawCentered(g, "?", cx, (int) (area.getCenterY() + (hm.getAscent() - hm.getDescent()) / 2.0));
            }

            if (!feedback.isEmpty()) {
                g.setFont(FEEDBACK_FONT);
                g.setColor(feedbackPositive ? Theme.SUCCESS : Theme.ERROR);
                drawCentered(g, feedback, cx, getHeight() - 14);
            }
        }

        /** Karışık seviyelerde bu turun türünü küçük bir etiketle gösterir. */
        private void drawModeBadge(Graphics2D g, int cx, int centerY) {
            String text = currentChallenge.getName();
            g.setFont(MODE_FONT);
            FontMetrics fm = g.getFontMetrics();
            int width = fm.stringWidth(text) + 20;
            int height = fm.getHeight() + 4;
            g.setColor(MODE_BACKGROUND);
            g.fillRoundRect(cx - width / 2, centerY - height / 2, width, height, height, height);
            g.setColor(Theme.ACCENT_ATTENTION);
            drawCentered(g, text, cx, centerY + (fm.getAscent() - fm.getDescent()) / 2);
        }

        /** Bu turun kuralını yazar; kural tersine döndüyse sarı bir şeritle dikkat çeker. */
        private void drawRule(Graphics2D g, int cx) {
            if (!ruleSwitched) {
                g.setFont(RULE_FONT);
                g.setColor(Theme.TEXT_MUTED);
                drawCentered(g, currentChallenge.getRuleText(), cx, RULE_BASELINE);
                return;
            }
            String text = currentChallenge.getSwitchedRuleText();
            g.setFont(RULE_SWITCH_FONT);
            FontMetrics fm = g.getFontMetrics();
            int width = fm.stringWidth(text) + 32;
            g.setColor(RULE_SWITCH_BACKGROUND);
            g.fillRoundRect(cx - width / 2, RULE_BASELINE - fm.getAscent() - 6, width, fm.getHeight() + 10, 14, 14);
            g.setColor(Theme.TEXT);
            drawCentered(g, text, cx, RULE_BASELINE);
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

            ReactionStats all = ReactionStats.combine(matchingStats, conflictStats);
            g.setColor(Theme.TEXT_MUTED);
            if (all.hasData()) {
                drawCentered(g, "Ortalama cevap süresi: " + all.averageMs() + " ms", cx, y + 105);
            }
            if (matchingStats.hasData() && conflictStats.hasData()) {
                long slowdown = conflictStats.averageMs() - matchingStats.averageMs();
                if (slowdown > 0) {
                    drawCentered(g, "Çelişkili turlarda " + slowdown + " ms daha yavaştın.", cx, y + 135);
                } else {
                    drawCentered(g, "Çelişkili turlarda bile yavaşlamadın. Harika!", cx, y + 135);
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
