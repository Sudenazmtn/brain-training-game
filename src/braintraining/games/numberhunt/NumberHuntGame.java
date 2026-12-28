package braintraining.games.numberhunt;

import braintraining.core.BrainGame;
import braintraining.core.TonePlayer;
import braintraining.ui.DrawUtils;
import braintraining.ui.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;
import java.util.Random;

/**
 * Sayı Avı (Odak)
 *
 * Karışık dizilmiş sayılara 1'den başlayarak sırayla tıklanır. Süre ilk tıklamayla başlar;
 * her yanlış tıklama süreye 2 saniye ekler. Bütün sayılar hedef sürede bulunursa seviye geçilir.
 * Seviyeler ilerledikçe ızgara büyür ({@link LevelSettings}).
 */
public class NumberHuntGame extends JPanel implements BrainGame {

    private static final int PENALTY_MS = 2000;
    private static final int FLASH_MS = 350;
    private static final int FINISH_DELAY_MS = 900;

    private LevelSettings settings = LevelSettings.forLevel(1);
    private int[] numbers = shuffled(settings.count(), new Random());
    private int next = 1;
    private long startNanos;
    private long penaltyMs;
    private long finalMs;
    private boolean playing;
    private boolean running;
    private boolean finished;
    private int wrongIndex = -1;
    private Runnable onFinish;

    private final TonePlayer tones = new TonePlayer();
    private final JLabel timeLabel = new JLabel();
    private final JLabel goalLabel = new JLabel();
    private final JLabel nextLabel = new JLabel("", SwingConstants.CENTER);
    private final Timer clock = new Timer(100, e -> updateLabels());
    private final Timer flash = new Timer(FLASH_MS, e -> { wrongIndex = -1; repaint(); });
    private final Timer finishTimer = new Timer(FINISH_DELAY_MS, e -> {
        if (onFinish != null) {
            onFinish.run();
        }
    });

    public NumberHuntGame() {
        super(new BorderLayout(0, 12));
        flash.setRepeats(false);
        finishTimer.setRepeats(false);
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        timeLabel.setFont(Theme.font(Font.BOLD, 18));
        timeLabel.setForeground(Theme.TEXT);
        goalLabel.setFont(Theme.font(Font.BOLD, 18));
        goalLabel.setForeground(Theme.TEXT_MUTED);
        top.add(timeLabel, BorderLayout.WEST);
        top.add(goalLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(new Grid(), BorderLayout.CENTER);
        nextLabel.setFont(Theme.font(Font.BOLD, 15));
        nextLabel.setForeground(Theme.TEXT_MUTED);
        add(nextLabel, BorderLayout.SOUTH);
        updateLabels();
    }

    @Override public String getTitle() { return "Sayı Avı"; }
    @Override public String getSkill() { return "Odak"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_FOCUS; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    /** Süre, saniyenin onda biri cinsinden; düşük olan iyidir. */
    @Override public int getScore() { return (int) (elapsedMs() / 100); }
    @Override public boolean isLowerScoreBetter() { return true; }
    @Override public String getScoreText() { return format(elapsedMs()); }
    @Override public int getStars() { return finished ? settings.starsFor(elapsedMs() / 100 * 100) : 0; }

    @Override
    public String getLevelGoal(int level) {
        int target = LevelSettings.forLevel(level).targetSeconds();
        return "Hedef: " + target + " sn · 3★: " + format(target * 800L);
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        return "Bu seviyede <b>" + s.count() + " sayı</b> var. <b>1'den başlayıp</b> sırayla, olabildiğince hızlı tıkla."
                + "<br><br>Süre ilk tıklamanla başlar. Her yanlış tıklama süreye <b>2 saniye</b> ekler.";
    }

    @Override
    public void start(int level) {
        stop();
        settings = LevelSettings.forLevel(level);
        tones.preloadAnswerSounds();
        numbers = shuffled(settings.count(), new Random());
        next = 1;
        penaltyMs = finalMs = 0;
        finished = false;
        playing = true;
        updateLabels();
        repaint();
    }

    @Override
    public void stop() {
        playing = running = false;
        clock.stop();
        flash.stop();
        finishTimer.stop();
        wrongIndex = -1;
    }

    /** 1..n sayılarını Fisher–Yates algoritmasıyla karıştırır. */
    private static int[] shuffled(int n, Random random) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = i + 1;
        }
        for (int i = n - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = a[i];
            a[i] = a[j];
            a[j] = tmp;
        }
        return a;
    }

    /** Bir kareye tıklandı: sıradaki sayıysa ilerler, değilse süreye ceza eklenir. */
    private void select(int index) {
        if (!playing || numbers[index] < next) {
            return;
        }
        if (!running) {
            running = true;
            startNanos = System.nanoTime();
            clock.start();
        }
        if (numbers[index] == next) {
            next++;
            if (next > numbers.length) {
                finalMs = elapsedMs();
                finished = true;
                playing = running = false;
                clock.stop();
                finishTimer.restart();
                tones.playComplete();
            } else {
                tones.playCorrect();
            }
        } else {
            tones.playError();
            penaltyMs += PENALTY_MS;
            wrongIndex = index;
            flash.restart();
        }
        updateLabels();
        repaint();
    }

    private long elapsedMs() {
        if (finished) {
            return finalMs;
        }
        return (running ? (System.nanoTime() - startNanos) / 1_000_000 : 0) + penaltyMs;
    }

    /** Milisaniyeyi "12,4 sn" biçiminde yazar. */
    private static String format(long millis) {
        return String.format(Locale.ROOT, "%d,%d sn", millis / 1000, millis % 1000 / 100);
    }

    private void updateLabels() {
        timeLabel.setText("Süre: " + format(elapsedMs()));
        goalLabel.setText("Hedef: " + settings.targetSeconds() + " sn");
        nextLabel.setText(finished ? "Bitti!" : "Sıradaki: " + next);
    }

    /** Sayıların dizildiği ızgara. */
    private class Grid extends JComponent {
        private static final int GAP = 10;

        Grid() {
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) {
                        return;
                    }
                    for (int i = 0; i < numbers.length; i++) {
                        if (cell(i).contains(e.getPoint())) {
                            select(i);
                            return;
                        }
                    }
                }
            });
        }

        private Rectangle cell(int i) {
            int n = settings.columns();
            int rows = settings.rows();
            int c = Math.min((getWidth() - GAP * (n - 1)) / n, (getHeight() - GAP * (rows - 1)) / rows);
            int x0 = (getWidth() - c * n - GAP * (n - 1)) / 2;
            int y0 = (getHeight() - c * rows - GAP * (rows - 1)) / 2;
            return new Rectangle(x0 + (i % n) * (c + GAP), y0 + (i / n) * (c + GAP), c, c);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = DrawUtils.prepare(g);
            for (int i = 0; i < numbers.length; i++) {
                boolean found = numbers[i] < next;
                boolean wrong = i == wrongIndex;
                Color fill = found ? Theme.SUCCESS : wrong ? Theme.ERROR : Theme.SURFACE;
                Rectangle r = cell(i);
                DrawUtils.roundRect(g2, r, 16, fill, found || wrong ? null : Theme.BORDER);
                DrawUtils.centeredText(g2, String.valueOf(numbers[i]), r,
                        Theme.font(Font.BOLD, Math.max(12, r.height * 2 / 5)),
                        found || wrong ? Color.WHITE : Theme.TEXT);
            }
            g2.dispose();
        }
    }
}
