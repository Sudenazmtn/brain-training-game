package braintraining.games.nback;

import braintraining.core.BrainGame;
import braintraining.core.TonePlayer;
import braintraining.games.nback.LevelSettings.Mode;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.Random;

/**
 * N-Geri (Çalışan bellek)
 *
 * 3×3 bir ızgarada her adımda bir kare yanar (ve/veya bir nota çalar). Oyuncu, şu anki
 * karenin N adım önce yanan kareyle aynı yerde olup olmadığını takip eder; aynıysa tuşa
 * basar. Çift N-Geri seviyelerinde yer ve nota iki ayrı soru olarak aynı anda takip edilir.
 *
 * Puan: (yakalanan eşleşme − yanlış alarm) / eşleşme sayısı. Hiç basmamak da her adımda
 * basmak da 0 puan getirir; yalnızca gerçekten hatırlamak puan kazandırır.
 */
public class NBackGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, RESULT }

    private static final int LIT_MS = 500;
    private static final int FIRST_STEP_DELAY_MS = 700;
    private static final int RESULT_DISPLAY_MS = 4500;
    private static final int SOUND_COUNT = 8;

    private static final Font INFO_FONT = Theme.font(Font.BOLD, 16);
    private static final Font QUESTION_FONT = Theme.font(Font.PLAIN, 16);
    private static final Font N_FONT = Theme.font(Font.BOLD, 22);
    private static final Font FEEDBACK_FONT = Theme.font(Font.BOLD, 17);
    private static final Font NOTE_FONT = Theme.font(Font.BOLD, 40);
    private static final Font RESULT_TITLE_FONT = Theme.font(Font.BOLD, 26);
    private static final Font RESULT_FONT = Theme.font(Font.PLAIN, 17);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 16);
    private static final Color CELL = new Color(230, 227, 219);

    private final Random random = new Random();
    private final TonePlayer tones = new TonePlayer();
    private final GridView gridView = new GridView();
    private final JPanel buttonPanel = new JPanel();

    private final Timer stepTimer = new Timer(1000, e -> step());
    private final Timer litTimer = oneShot(LIT_MS, e -> lightOff());
    private final Timer finishTimer = oneShot(RESULT_DISPLAY_MS, e -> notifyFinished());

    private LevelSettings settings = LevelSettings.forLevel(1);
    private Phase phase = Phase.RESULT;
    private Stream positions;
    private Stream sounds;
    private int index = -1;          // şu anki adım
    private boolean lit;             // kare / nota şu an "açık" mı
    private String feedback = "";
    private Color feedbackColor = Theme.TEXT;
    private Runnable onFinish;

    public NBackGame() {
        super(new BorderLayout(0, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(14, 24, 20, 24));
        buttonPanel.setOpaque(false);
        add(gridView, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
        bindKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "N-Geri"; }
    @Override public String getSkill() { return "Çalışan bellek"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_WORKING_MEMORY; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return score(); }
    @Override public String getScoreText() { return "%" + score() + " puan"; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public int getStars() {
        int score = score();
        if (score >= LevelSettings.THREE_STARS) {
            return 3;
        }
        if (score >= LevelSettings.TWO_STARS) {
            return 2;
        }
        return score >= LevelSettings.ONE_STAR ? 1 : 0;
    }

    @Override
    public String getLevelGoal(int level) {
        return "Hedef: en az %" + LevelSettings.ONE_STAR + " puan · 3★: %" + LevelSettings.THREE_STARS;
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        int n = s.n();
        StringBuilder text = new StringBuilder();
        text.append("<b>").append(s.mode() == Mode.DUAL ? "Çift " : "").append(n).append("-Geri:</b> ");
        text.append(switch (s.mode()) {
            case POSITION -> "Izgarada her adımda bir kare yanar. Yanan kare <b>" + n
                    + " adım önce</b> yanan kareyle <b>aynı yerdeyse</b> A'ya (ya da Boşluk'a) bas.";
            case SOUND -> "Her adımda bir nota çalar. Nota <b>" + n
                    + " adım önce</b> çalan notayla <b>aynıysa</b> L'ye (ya da Boşluk'a) bas. Sesin açık olsun!";
            case DUAL -> "Her adımda hem bir kare yanar hem bir nota çalar."
                    + " Yer " + n + " adım öncekiyle aynıysa <b>A</b>'ya, nota aynıysa <b>L</b>'ye bas."
                    + " İkisi birden aynı olabilir.";
        });
        if (n == 1) {
            text.append("<br><br>Örnek: sol üst, <b>sol üst</b> → ikinci adımda bas (bir öncekiyle aynı).");
        } else {
            text.append("<br><br>Örnek (").append(n).append("-geri): ")
                .append(n == 2 ? "sol üst, orta, <b>sol üst</b>" : "sol üst, orta, sağ alt, <b>sol üst</b>")
                .append(" → son adımda bas.");
        }
        text.append("<br>Aynı değilse hiçbir şeye basma. Toplam ").append(s.trials()).append(" adım, her adım ")
            .append(String.format("%.1f", s.stepMs() / 1000.0).replace('.', ',')).append(" saniye.");
        text.append("<br>Puan = (yakalanan eşleşme − yanlış basma) / eşleşme sayısı.");
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        settings = LevelSettings.forLevel(level);
        int n = settings.n();
        positions = settings.mode().usesPosition() ? Stream.generate(settings.trials(), n, 9, random) : null;
        sounds = settings.mode().usesSound() ? Stream.generate(settings.trials(), n, SOUND_COUNT, random) : null;
        if (sounds != null) {
            tones.preload(SOUND_COUNT);
        }
        index = -1;
        lit = false;
        feedback = "";
        rebuildButtons();
        phase = Phase.PLAYING;
        stepTimer.setDelay(settings.stepMs());
        stepTimer.setInitialDelay(FIRST_STEP_DELAY_MS);
        stepTimer.restart();
        gridView.repaint();
    }

    @Override
    public void stop() {
        stepTimer.stop();
        litTimer.stop();
        finishTimer.stop();
    }

    // ------------------------------------------------------------------ oyun akışı

    /** Bir adım: önceki adımda kaçırılan eşleşmeleri sayar, sonra yeni kareyi/notayı gösterir. */
    private void step() {
        if (index >= 0) {
            String missed = "";
            if (positions != null && positions.close(index)) {
                missed = "yer";
            }
            if (sounds != null && sounds.close(index)) {
                missed = missed.isEmpty() ? "ses" : "yer ve ses";
            }
            if (!missed.isEmpty()) {
                setFeedback("Kaçırdın: " + missed + " aynıydı", Theme.ERROR);
            } else {
                setFeedback("", Theme.TEXT);
            }
        }

        index++;
        if (index >= settings.trials()) {
            endGame();
            return;
        }
        lit = true;
        if (sounds != null) {
            tones.playNote(sounds.value(index));
        }
        litTimer.restart();
        gridView.repaint();
    }

    private void lightOff() {
        lit = false;
        gridView.repaint();
    }

    /** Oyuncu "aynı" dedi: bu adım için o bilginin cevabını kaydeder. */
    private void press(Stream stream, String name) {
        if (phase != Phase.PLAYING || index < 0 || stream == null || stream.wasPressed(index)) {
            return;
        }
        if (stream.press(index)) {
            setFeedback("Doğru! " + name + " aynı", Theme.SUCCESS);
        } else {
            setFeedback("Yanlış: " + name + " " + settings.n() + " adım öncekiyle aynı değildi", Theme.ERROR);
        }
        gridView.repaint();
    }

    private void endGame() {
        stepTimer.stop();
        litTimer.stop();
        lit = false;
        phase = Phase.RESULT;
        for (Component button : buttonPanel.getComponents()) {
            button.setEnabled(false);
        }
        gridView.repaint();
        finishTimer.restart();
    }

    private void notifyFinished() {
        if (onFinish != null) {
            onFinish.run();
        }
    }

    /** (yakalanan − yanlış alarm) / eşleşme, yüzde olarak; en az 0. */
    private int score() {
        int hits = 0;
        int falseAlarms = 0;
        int matches = 0;
        for (Stream stream : new Stream[] {positions, sounds}) {
            if (stream != null) {
                hits += stream.hits;
                falseAlarms += stream.falseAlarms;
                matches += stream.matches;
            }
        }
        if (matches == 0) {
            return 0;
        }
        return Math.max(0, Math.round(100f * (hits - falseAlarms) / matches));
    }

    private void setFeedback(String text, Color color) {
        feedback = text;
        feedbackColor = color;
    }

    // ------------------------------------------------------------------ butonlar ve klavye

    private void rebuildButtons() {
        buttonPanel.removeAll();
        buttonPanel.setLayout(new GridLayout(1, 0, 10, 0));
        if (positions != null) {
            buttonPanel.add(button(sounds != null ? "A · Yer aynı" : "A / Boşluk · Aynı yer", () -> press(positions, "Yer")));
        }
        if (sounds != null) {
            buttonPanel.add(button(positions != null ? "L · Ses aynı" : "L / Boşluk · Aynı nota", () -> press(sounds, "Nota")));
        }
        buttonPanel.revalidate();
        buttonPanel.repaint();
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setFocusable(false);
        button.setPreferredSize(new Dimension(0, 52));
        button.addActionListener(e -> action.run());
        return button;
    }

    /** A: yer aynı, L: ses aynı. Tek bilgi takip edilen seviyelerde Boşluk da çalışır. */
    private void bindKeys() {
        bindKey(KeyEvent.VK_A, "position", () -> press(positions, "Yer"));
        bindKey(KeyEvent.VK_L, "sound", () -> press(sounds, "Nota"));
        bindKey(KeyEvent.VK_SPACE, "single", () -> {
            if (settings.mode() == Mode.POSITION) {
                press(positions, "Yer");
            } else if (settings.mode() == Mode.SOUND) {
                press(sounds, "Nota");
            }
        });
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

    // ------------------------------------------------------------------ bir bilgi akışı

    /**
     * Takip edilen tek bir bilginin (yer ya da nota) adım adım dizisi ve sonuçları.
     * Çift N-Geri'de iki ayrı Stream vardır; her biri kendi eşleşmelerini sayar.
     */
    private static final class Stream {
        private final int n;
        private final int[] values;
        private final boolean[] pressed;
        int hits;
        int misses;
        int falseAlarms;
        int matches;

        private Stream(int n, int[] values) {
            this.n = n;
            this.values = values;
            this.pressed = new boolean[values.length];
            for (int i = n; i < values.length; i++) {
                if (isMatch(i)) {
                    matches++;
                }
            }
        }

        /**
         * Rastgele bir dizi üretir. İlk N adımdan sonra her adımda %30 olasılıkla N adım
         * önceki değer tekrarlanır (eşleşme); diğer adımlarda bilerek farklı bir değer seçilir.
         */
        static Stream generate(int length, int n, int alphabet, Random random) {
            int[] values = new int[length];
            for (int i = 0; i < length; i++) {
                if (i >= n && random.nextDouble() < LevelSettings.MATCH_CHANCE) {
                    values[i] = values[i - n];
                } else {
                    int value;
                    do {
                        value = random.nextInt(alphabet);
                    } while (i >= n && value == values[i - n]);
                    values[i] = value;
                }
            }
            return new Stream(n, values);
        }

        int value(int i) {
            return values[i];
        }

        boolean isMatch(int i) {
            return i >= n && values[i] == values[i - n];
        }

        boolean wasPressed(int i) {
            return pressed[i];
        }

        /** Oyuncu bu adımda "aynı" dedi; doğruysa true. */
        boolean press(int i) {
            pressed[i] = true;
            if (isMatch(i)) {
                hits++;
                return true;
            }
            falseAlarms++;
            return false;
        }

        /** Adım bitti; eşleşme vardı ama basılmadıysa kaçırılmış sayılır ve true döner. */
        boolean close(int i) {
            if (isMatch(i) && !pressed[i]) {
                misses++;
                return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------------ çizim alanı

    /** Bilgi satırını, 3×3 ızgarayı ve oyun sonu özetini çizen alan. */
    private class GridView extends JPanel {

        private static final int GRID_TOP = 96;
        private static final int GAP = 10;

        GridView() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (positions == null && sounds == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (phase == Phase.RESULT) {
                drawResults(g2);
            } else {
                drawPlaying(g2);
            }
            g2.dispose();
        }

        private void drawPlaying(Graphics2D g) {
            int w = getWidth();
            g.setFont(INFO_FONT);
            g.setColor(Theme.TEXT);
            g.drawString("Adım " + Math.max(1, index + 1) + " / " + settings.trials(), 0, 22);
            g.setFont(N_FONT);
            g.setColor(Theme.ACCENT_WORKING_MEMORY);
            String nText = settings.n() + "-Geri";
            g.drawString(nText, w - g.getFontMetrics().stringWidth(nText), 24);

            g.setFont(QUESTION_FONT);
            g.setColor(Theme.TEXT_MUTED);
            String what = switch (settings.mode()) {
                case POSITION -> "Yer";
                case SOUND -> "Nota";
                case DUAL -> "Yer ya da nota";
            };
            drawCentered(g, what + ", " + settings.n() + " adım öncekiyle aynı mı?", w / 2, 54);

            g.setFont(FEEDBACK_FONT);
            g.setColor(feedbackColor);
            drawCentered(g, feedback, w / 2, 82);

            int side = Math.min(w, getHeight() - GRID_TOP - 8);
            int cell = (side - 2 * GAP) / 3;
            int left = (w - (3 * cell + 2 * GAP)) / 2;
            for (int i = 0; i < 9; i++) {
                int x = left + (i % 3) * (cell + GAP);
                int y = GRID_TOP + (i / 3) * (cell + GAP);
                boolean on = lit && positions != null && index >= 0 && positions.value(index) == i;
                g.setColor(on ? Theme.ACCENT_WORKING_MEMORY : CELL);
                g.fillRoundRect(x, y, cell, cell, 18, 18);
            }

            // Sesli seviyelerde ses aygıtı yoksa nota adı ortada yazıyla gösterilir.
            if (lit && sounds != null && index >= 0 && !tones.isAvailable()) {
                g.setFont(NOTE_FONT);
                g.setColor(Theme.TEXT);
                int cy = GRID_TOP + (3 * cell + 2 * GAP) / 2;
                drawCentered(g, TonePlayer.noteName(sounds.value(index)), w / 2, cy + 14);
            } else if (lit && sounds != null && index >= 0) {
                drawNoteIcon(g, w / 2, GRID_TOP + (3 * cell + 2 * GAP) / 2);
            }
        }

        /** Nota çalarken ızgaranın ortasında küçük bir nota simgesi. */
        private void drawNoteIcon(Graphics2D g, int cx, int cy) {
            g.setColor(positions == null ? Theme.ACCENT_WORKING_MEMORY : Theme.TEXT);
            g.fillOval(cx - 16, cy + 6, 20, 15);
            g.fillRect(cx + 1, cy - 26, 4, 40);
            g.fillRect(cx + 1, cy - 26, 16, 6);
        }

        private void drawResults(Graphics2D g) {
            int cx = getWidth() / 2;
            int y = getHeight() / 2 - 80;
            g.setFont(RESULT_TITLE_FONT);
            g.setColor(Theme.TEXT);
            drawCentered(g, "Bitti!", cx, y);

            g.setFont(RESULT_FONT);
            g.setColor(getStars() > 0 ? Theme.SUCCESS : Theme.ERROR);
            drawCentered(g, "Puan: %" + score() + "   ·   " + getLevelGoal(0), cx, y + 40);

            g.setColor(Theme.TEXT);
            int line = y + 76;
            if (positions != null) {
                drawCentered(g, streamLine("Yer", positions), cx, line);
                line += 28;
            }
            if (sounds != null) {
                drawCentered(g, streamLine("Nota", sounds), cx, line);
                line += 28;
            }
            g.setColor(Theme.TEXT_MUTED);
            drawCentered(g, "Puan = (yakalanan − yanlış basma) / eşleşme sayısı", cx, line + 12);
        }

        private String streamLine(String name, Stream stream) {
            return name + ": " + stream.hits + " / " + stream.matches + " eşleşme yakalandı · "
                    + stream.falseAlarms + " yanlış basma";
        }
    }
}
