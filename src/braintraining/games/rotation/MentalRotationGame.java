package braintraining.games.rotation;

import braintraining.core.BrainGame;
import braintraining.core.Stars;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Zihinden Döndürme (Uzamsal düşünme)
 *
 * İki modu var:
 * <ul>
 *   <li><b>Aynı mı, ayna mı?</b> Soldaki örnek şekil ve sağda onun döndürülmüş hali ya da
 *       döndürülmüş ayna görüntüsü. Oyuncu "Aynı" ya da "Ayna" der.</li>
 *   <li><b>Hangisi aynı?</b> Üstte örnek, altta üç seçenek; biri örneğin döndürülmüş hali,
 *       ikisi ayna görüntüsü. Oyuncu aynı olanı seçer.</li>
 * </ul>
 * 45 saniyede hedef sayıda doğru cevap verilir; en az %80 isabet gerekir.
 *
 * Psikolojideki Shepard–Metzler deneyine dayanır: insanlar şekli zihninde gerçekten
 * döndürür, bu yüzden açı büyüdükçe cevap süresi uzar. Oyun sonunda bu fark gösterilir.
 */
public class MentalRotationGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, GAME_OVER }

    private static final int TICK_MS = 50;
    private static final int FEEDBACK_MS = 450;
    private static final int RESULT_DISPLAY_MS = 4000;
    private static final int SMALL_ANGLE = 60;
    private static final int LARGE_ANGLE = 120;

    private static final String[] PAIR_LABELS = {"Aynı", "Ayna"};

    private static final Font COUNTER_FONT = Theme.font(Font.BOLD, 18);
    private static final Font QUESTION_FONT = Theme.font(Font.PLAIN, 16);
    private static final Font CAPTION_FONT = Theme.font(Font.BOLD, 14);
    private static final Font FEEDBACK_FONT = Theme.font(Font.BOLD, 20);
    private static final Font HIDDEN_FONT = Theme.font(Font.BOLD, 54);
    private static final Font RESULT_TITLE_FONT = Theme.font(Font.BOLD, 26);
    private static final Font RESULT_FONT = Theme.font(Font.PLAIN, 17);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 16);
    private static final Color SHAPE_EDGE = new Color(255, 255, 255, 200);

    private final Random random = new Random();
    private final ShapeView shapeView = new ShapeView();
    private final JProgressBar timeBar = new JProgressBar();
    private final JPanel answerPanel = new JPanel();

    private final Timer clockTimer = new Timer(TICK_MS, e -> updateClock());
    private final Timer feedbackTimer = oneShot(FEEDBACK_MS, e -> clearFeedback());
    private final Timer finishTimer = oneShot(RESULT_DISPLAY_MS, e -> notifyFinished());

    private int level = 1;
    private LevelSettings settings = LevelSettings.forLevel(1);
    private Phase phase = Phase.GAME_OVER;
    private Trial trial;
    private long trialStartNanos;
    private long endTimeMillis;

    private int correctCount;
    private int answerCount;
    private final AngleStats smallAngles = new AngleStats();
    private final AngleStats largeAngles = new AngleStats();
    private final AngleStats allAngles = new AngleStats();

    private String feedback = "";
    private boolean feedbackPositive;
    private Runnable onFinish;

    /**
     * Bir soru.
     *
     * @param reference      örnek şekil
     * @param referenceAngle örneğin döndürme açısı
     * @param options        karşılaştırılacak şekil(ler): Aynı/Ayna modunda 1, seçmeli modda 3 tane
     * @param optionAngles   her seçeneğin açısı
     * @param answer         doğru cevap: Aynı/Ayna modunda 0 = Aynı, 1 = Ayna; seçmeli modda doğru seçenek
     * @param rotation       örnekle doğru şekil arasındaki açı farkı (0-180°), istatistik için
     */
    private record Trial(Shape reference, int referenceAngle, Shape[] options, int[] optionAngles,
                         int answer, int rotation) {
    }

    public MentalRotationGame() {
        super(new BorderLayout(0, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(16, 24, 24, 24));

        timeBar.setStringPainted(true);
        timeBar.setForeground(Theme.ACCENT_SPATIAL);
        timeBar.setFont(Theme.font(Font.BOLD, 13));
        answerPanel.setOpaque(false);

        add(timeBar, BorderLayout.NORTH);
        add(shapeView, BorderLayout.CENTER);
        add(answerPanel, BorderLayout.SOUTH);
        bindKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Zihinden Döndürme"; }
    @Override public String getSkill() { return "Uzamsal düşünme"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_SPATIAL; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return correctCount; }
    @Override public String getScoreText() { return correctCount + " doğru"; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public int getStars() {
        return passed() ? Stars.forScore(correctCount, settings.target()) : 0;
    }

    @Override
    public String getLevelGoal(int level) {
        return "Hedef: " + LevelSettings.forLevel(level).target() + " doğru, en az %"
                + Math.round(LevelSettings.MIN_ACCURACY * 100) + " isabet";
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        StringBuilder text = new StringBuilder();
        if (s.choice()) {
            text.append("<b>Hangisi aynı?</b> Üstte bir örnek şekil, altta üç seçenek var.")
                .append(" Biri örneğin <b>döndürülmüş</b> hali, diğer ikisi <b>aynadaki görüntüsü</b>.")
                .append(" Aynı olanı seç.");
        } else {
            text.append("Sağdaki şekil, soldakinin <b>döndürülmüş</b> hali mi (<b>Aynı</b>),")
                .append(" yoksa döndürülmüş <b>aynadaki görüntüsü</b> mü (<b>Ayna</b>)?")
                .append(" Şekli zihninde çevirip karşılaştır.");
        }
        text.append("<br><br>Şekiller <b>").append(s.cells()).append(" kareden</b> oluşuyor; ");
        text.append(switch (s.angles()) {
            case RIGHT -> "yalnızca dik açılarla (90°, 180°, 270°) dönüyor.";
            case STEP_45 -> "45°'nin katlarıyla dönüyor.";
            case ANY -> "<b>her açıyla</b> dönebiliyor.";
        });
        if (s.bothRotated()) {
            text.append(" Örnek şekil de <b>düz durmuyor</b>.");
        }
        text.append("<br>Süre: ").append(LevelSettings.DURATION_MS / 1000).append(" saniye.");
        if (s.penalty()) {
            text.append(" Yanlış cevap <b>").append(LevelSettings.PENALTY_MS / 1000).append(" saniye</b> götürür.");
        }
        if (s.flashMs() > 0) {
            text.append(" Şekiller yalnızca <b>")
                .append(String.format("%.1f", s.flashMs() / 1000.0).replace('.', ','))
                .append(" saniye</b> görünür; sonra aklında çevir!");
        }
        text.append("<br><br>Kısayol: ")
            .append(s.choice() ? "1, 2, 3 tuşları" : "1 ya da ← Aynı, 2 ya da → Ayna");
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        this.level = level;
        settings = LevelSettings.forLevel(level);
        correctCount = 0;
        answerCount = 0;
        smallAngles.reset();
        largeAngles.reset();
        allAngles.reset();
        feedback = "";

        rebuildAnswerButtons();
        timeBar.setMaximum(LevelSettings.DURATION_MS);
        endTimeMillis = System.currentTimeMillis() + LevelSettings.DURATION_MS;
        phase = Phase.PLAYING;
        nextTrial();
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

    /** Yeni bir şekil üretir ve soruyu hazırlar. */
    private void nextTrial() {
        Shape shape = Shape.random(settings.cells(), random);
        int referenceAngle = settings.bothRotated() ? settings.angles().randomAngle(random) : 0;

        if (settings.choice()) {
            int correct = random.nextInt(3);
            Shape[] options = new Shape[3];
            int[] angles = new int[3];
            for (int i = 0; i < 3; i++) {
                options[i] = i == correct ? shape : shape.mirrored();
                angles[i] = referenceAngle + settings.angles().randomAngle(random);
            }
            trial = new Trial(shape, referenceAngle, options, angles, correct,
                    angleBetween(referenceAngle, angles[correct]));
        } else {
            boolean mirrored = random.nextBoolean();
            int otherAngle = referenceAngle + settings.angles().randomAngle(random);
            trial = new Trial(shape, referenceAngle, new Shape[] {mirrored ? shape.mirrored() : shape},
                    new int[] {otherAngle}, mirrored ? 1 : 0, angleBetween(referenceAngle, otherAngle));
        }
        trialStartNanos = System.nanoTime();
        shapeView.repaint();
    }

    private void handleAnswer(int answer) {
        if (phase != Phase.PLAYING || answer < 0) {
            return;
        }
        long reactionMs = (System.nanoTime() - trialStartNanos) / 1_000_000;
        answerCount++;

        if (answer == trial.answer()) {
            correctCount++;
            allAngles.add(reactionMs);
            if (trial.rotation() <= SMALL_ANGLE) {
                smallAngles.add(reactionMs);
            } else if (trial.rotation() >= LARGE_ANGLE) {
                largeAngles.add(reactionMs);
            }
            showFeedback("Doğru", true);
        } else {
            String right = settings.choice() ? (trial.answer() + 1) + ". şekildi" : PAIR_LABELS[trial.answer()] + " olacaktı";
            if (settings.penalty()) {
                endTimeMillis -= LevelSettings.PENALTY_MS;
                showFeedback("Yanlış, " + right + "  (−" + LevelSettings.PENALTY_MS / 1000 + " sn)", false);
            } else {
                showFeedback("Yanlış, " + right, false);
            }
        }
        nextTrial();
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
            shapeView.repaint();   // kısa görünüm süresi dolunca şekilleri gizlemek için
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
        shapeView.repaint();
        finishTimer.restart();
    }

    private boolean passed() {
        return correctCount >= settings.target() && accuracy() >= LevelSettings.MIN_ACCURACY;
    }

    private double accuracy() {
        return answerCount == 0 ? 0 : (double) correctCount / answerCount;
    }

    private boolean shapesVisible() {
        if (settings.flashMs() <= 0) {
            return true;
        }
        return (System.nanoTime() - trialStartNanos) / 1_000_000 < settings.flashMs();
    }

    /** İki açı arasındaki en küçük fark, 0-180°. */
    private static int angleBetween(int a, int b) {
        int difference = Math.floorMod(b - a, 360);
        return Math.min(difference, 360 - difference);
    }

    private void showFeedback(String text, boolean positive) {
        feedback = text;
        feedbackPositive = positive;
        feedbackTimer.restart();
    }

    private void clearFeedback() {
        feedback = "";
        shapeView.repaint();
    }

    private void notifyFinished() {
        if (onFinish != null) {
            onFinish.run();
        }
    }

    // ------------------------------------------------------------------ butonlar ve klavye

    private void rebuildAnswerButtons() {
        answerPanel.removeAll();
        String[] labels = settings.choice() ? new String[] {"1", "2", "3"} : new String[] {"1 · Aynı", "2 · Ayna"};
        answerPanel.setLayout(new GridLayout(1, labels.length, 10, 0));
        for (int i = 0; i < labels.length; i++) {
            final int answer = i;
            JButton button = new JButton(labels[i]);
            button.setFont(BUTTON_FONT);
            button.setFocusable(false);
            button.setPreferredSize(new Dimension(0, 52));
            button.addActionListener(e -> handleAnswer(answer));
            answerPanel.add(button);
        }
        answerPanel.revalidate();
        answerPanel.repaint();
    }

    private void setButtonsEnabled(boolean enabled) {
        for (Component button : answerPanel.getComponents()) {
            button.setEnabled(enabled);
        }
    }

    /** 1-3 tuşları cevap verir; Aynı/Ayna modunda ← Aynı, → Ayna. */
    private void bindKeys() {
        for (int i = 0; i < 3; i++) {
            final int answer = i;
            bindKey(KeyEvent.VK_1 + i, "answer" + i, () -> answerIfAllowed(answer));
            bindKey(KeyEvent.VK_NUMPAD1 + i, "numpad" + i, () -> answerIfAllowed(answer));
        }
        bindKey(KeyEvent.VK_LEFT, "same", () -> { if (!settings.choice()) handleAnswer(0); });
        bindKey(KeyEvent.VK_RIGHT, "mirror", () -> { if (!settings.choice()) handleAnswer(1); });
    }

    private void answerIfAllowed(int answer) {
        int answerCount = settings.choice() ? 3 : 2;
        if (answer < answerCount) {
            handleAnswer(answer);
        }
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

    private static Timer oneShot(int delayMs, ActionListener action) {
        Timer timer = new Timer(delayMs, action);
        timer.setRepeats(false);
        return timer;
    }

    private static void drawCentered(Graphics2D g, String text, int cx, int baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
    }

    // ------------------------------------------------------------------ çizim alanı

    /** Sayaçları, şekil kutularını, geri bildirimi ve oyun sonu özetini çizen alan. */
    private class ShapeView extends JPanel {

        private static final int TOP = 66;
        private static final int BOTTOM_MARGIN = 40;
        private static final int GAP = 16;

        ShapeView() {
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
            } else if (trial != null) {
                drawTrial(g2);
            }
            g2.dispose();
        }

        private void drawTrial(Graphics2D g) {
            int w = getWidth();
            g.setFont(COUNTER_FONT);
            g.setColor(Theme.TEXT);
            g.drawString("Doğru: " + correctCount, 0, 24);
            String goal = "Hedef: " + settings.target();
            g.setColor(correctCount >= settings.target() ? Theme.SUCCESS : Theme.TEXT_MUTED);
            g.drawString(goal, w - g.getFontMetrics().stringWidth(goal), 24);

            g.setFont(QUESTION_FONT);
            g.setColor(Theme.TEXT_MUTED);
            drawCentered(g, settings.choice() ? "Hangisi örnekle aynı?" : "Aynı mı, ayna mı?", w / 2, 52);

            int areaHeight = getHeight() - TOP - BOTTOM_MARGIN;
            boolean visible = shapesVisible();
            Rectangle[] boxes;
            Shape[] shapes;
            int[] angles;
            String[] captions;
            if (settings.choice()) {
                int optionWidth = (w - 2 * GAP) / 3;
                int boxHeight = (areaHeight - GAP) / 2;
                int optionTop = TOP + boxHeight + GAP;
                boxes = new Rectangle[] {
                    new Rectangle((w - optionWidth) / 2, TOP, optionWidth, boxHeight),
                    new Rectangle(0, optionTop, optionWidth, boxHeight),
                    new Rectangle(optionWidth + GAP, optionTop, optionWidth, boxHeight),
                    new Rectangle(2 * (optionWidth + GAP), optionTop, optionWidth, boxHeight)
                };
                shapes = new Shape[] {trial.reference(), trial.options()[0], trial.options()[1], trial.options()[2]};
                angles = new int[] {trial.referenceAngle(), trial.optionAngles()[0], trial.optionAngles()[1],
                    trial.optionAngles()[2]};
                captions = new String[] {"Örnek", "1", "2", "3"};
            } else {
                int slotWidth = (w - GAP) / 2;
                boxes = new Rectangle[] {
                    new Rectangle(0, TOP, slotWidth, areaHeight),
                    new Rectangle(slotWidth + GAP, TOP, slotWidth, areaHeight)
                };
                shapes = new Shape[] {trial.reference(), trial.options()[0]};
                angles = new int[] {trial.referenceAngle(), trial.optionAngles()[0]};
                captions = new String[] {"Örnek", "Bu şekil"};
            }

            // Karşılaştırma adil olsun diye bir sorudaki bütün şekiller aynı ölçekte çizilir.
            double cell = Double.MAX_VALUE;
            for (int i = 0; i < boxes.length; i++) {
                cell = Math.min(cell, cellSize(shapes[i], shapeArea(boxes[i])));
            }
            for (int i = 0; i < boxes.length; i++) {
                drawSlot(g, boxes[i], captions[i], shapes[i], angles[i], cell, visible);
            }

            if (!feedback.isEmpty()) {
                g.setFont(FEEDBACK_FONT);
                g.setColor(feedbackPositive ? Theme.SUCCESS : Theme.ERROR);
                drawCentered(g, feedback, w / 2, getHeight() - 10);
            }
        }

        /** Beyaz bir kutu, altında başlığı ve ortasında döndürülmüş şekil. */
        private void drawSlot(Graphics2D g, Rectangle box, String caption, Shape shape, int angle,
                              double cell, boolean visible) {
            g.setColor(Theme.SURFACE);
            g.fillRoundRect(box.x, box.y, box.width, box.height, 18, 18);
            g.setColor(Theme.BORDER);
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(box.x, box.y, box.width, box.height, 18, 18);

            g.setFont(CAPTION_FONT);
            g.setColor(Theme.TEXT_MUTED);
            drawCentered(g, caption, (int) box.getCenterX(), box.y + box.height - 10);

            Rectangle area = shapeArea(box);
            if (visible) {
                drawShape(g, shape, angle, area, cell);
            } else {
                g.setFont(HIDDEN_FONT);
                g.setColor(Theme.STAR_EMPTY);
                FontMetrics fm = g.getFontMetrics();
                drawCentered(g, "?", (int) area.getCenterX(),
                        (int) (area.getCenterY() + (fm.getAscent() - fm.getDescent()) / 2.0));
            }
        }

        /** Kutunun içinde şeklin çizileceği alan (alttaki başlık hariç). */
        private Rectangle shapeArea(Rectangle box) {
            return new Rectangle(box.x + 8, box.y + 8, box.width - 16, box.height - 34);
        }

        /** Şeklin her açıda alana sığacağı hücre boyu (şeklin çevrel çemberine göre). */
        private double cellSize(Shape shape, Rectangle area) {
            return Math.min(44, Math.min(area.width, area.height) / (2 * shape.radius() + 0.4));
        }

        /** Şekli alanın ortasına, verilen açıyla döndürerek ve verilen hücre boyuyla çizer. */
        private void drawShape(Graphics2D g, Shape shape, int angle, Rectangle area, double cell) {
            Graphics2D turned = (Graphics2D) g.create();
            turned.translate(area.getCenterX(), area.getCenterY());
            turned.rotate(Math.toRadians(angle));
            turned.transform(AffineTransform.getScaleInstance(cell, cell));
            turned.translate(-shape.centerX(), -shape.centerY());

            turned.setStroke(new BasicStroke((float) (2 / cell)));
            for (int i = 0; i < shape.size(); i++) {
                int[] c = shape.cell(i);
                Rectangle2D.Double square = new Rectangle2D.Double(c[0], c[1], 1, 1);
                turned.setColor(Theme.ACCENT_SPATIAL);
                turned.fill(square);
                turned.setColor(SHAPE_EDGE);
                turned.draw(square);
            }
            turned.dispose();
        }

        private void drawResults(Graphics2D g) {
            int cx = getWidth() / 2;
            int y = getHeight() / 2 - 80;

            g.setColor(Theme.TEXT);
            g.setFont(RESULT_TITLE_FONT);
            drawCentered(g, "Süre doldu!", cx, y);

            g.setFont(RESULT_FONT);
            drawCentered(g, "Doğru: " + correctCount + " / " + answerCount
                    + "   ·   İsabet: %" + Math.round(accuracy() * 100), cx, y + 40);
            g.setColor(passed() ? Theme.SUCCESS : Theme.ERROR);
            drawCentered(g, getLevelGoal(level), cx, y + 70);

            g.setColor(Theme.TEXT_MUTED);
            if (allAngles.hasData()) {
                drawCentered(g, "Ortalama cevap süresi: " + allAngles.averageMs() + " ms", cx, y + 105);
            }
            if (smallAngles.hasData() && largeAngles.hasData()) {
                long slower = largeAngles.averageMs() - smallAngles.averageMs();
                if (slower > 0) {
                    drawCentered(g, "Büyük açılarda " + slower + " ms daha yavaştın:", cx, y + 135);
                    drawCentered(g, "beynin şekli gerçekten zihninde döndürüyor.", cx, y + 158);
                } else {
                    drawCentered(g, "Büyük açılarda bile yavaşlamadın. Harika!", cx, y + 135);
                }
            }
        }
    }

    // ------------------------------------------------------------------ istatistik

    /** Doğru cevapların tepki sürelerinin toplamı ve adedi. */
    private static final class AngleStats {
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
    }
}
