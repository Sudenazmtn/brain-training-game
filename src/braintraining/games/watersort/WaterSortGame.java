package braintraining.games.watersort;

import braintraining.core.BrainGame;
import braintraining.core.TonePlayer;
import braintraining.games.watersort.BottlePainter.Pouring;
import braintraining.games.watersort.PuzzleSolver.Pour;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Şişe Bulmacası (Planlama)
 *
 * Şişelerde karışık renkli sıvı katmanları vardır. Bir şişeye tıklayıp sonra başka bir
 * şişeye tıklayınca (ya da şişeyi sürükleyip diğerinin üstüne bırakınca) üstteki aynı
 * renkli katmanlar oraya dökülür. Dökme yalnızca hedef şişe boşsa ya da en üstteki
 * rengi aynıysa ve yer varsa olur. Her şişede tek bir renk kalınca seviye biter.
 *
 * Ek özellikler:
 * <ul>
 *   <li>İpucu: çözücü o anki durumdan en iyi sonraki dökmeyi gösterir (yıldız düşürür).</li>
 *   <li>Çözümü göster: çözücü seviyeyi baştan sona animasyonla oynar.</li>
 *   <li>Simgeler (renk körü modu): her rengin üstünde ayrı bir şekil çizilir.</li>
 *   <li>Planlama istatistiği: oyun sonunda düşünme süresi, geri alma ve ipucu sayısı.</li>
 *   <li>Ses, sürükle-bırak ve şişenin eğilerek döktüğü animasyon.</li>
 * </ul>
 */
public class WaterSortGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, DEMO, RESULT }

    private static final int ANIMATION_MS = 650;
    private static final double MOVE_PART = 0.30;     // animasyonun şişenin hedefe gittiği kısmı
    private static final double POUR_PART = 0.75;     // ... sıvının aktığı kısmın sonu
    private static final double TILT_DEGREES = 80;
    private static final int DEMO_STEP_MS = 1000;
    private static final int HINT_SHOW_MS = 4000;
    private static final int RESULT_DISPLAY_MS = 7000;
    private static final int HINTS_PER_LEVEL = 2;
    private static final int THREE_STAR_EXTRA = 1;
    private static final int HIDDEN_EXTRA = 2;
    private static final int DRAG_THRESHOLD = 6;

    private static final Font STATUS_FONT = Theme.font(Font.BOLD, 16);
    private static final Font MESSAGE_FONT = Theme.font(Font.BOLD, 15);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 13);

    /** Her seviyenin bulmacası ve en kısa çözümü bir kez hesaplanır, sonra hep aynı kalır. */
    private static final Map<Integer, GeneratedLevel> LEVEL_CACHE = new HashMap<>();

    /** Simge ve ses ayarı seviyeler arasında korunur. */
    private static boolean symbolsOn;
    private static boolean soundOn = true;

    private final TonePlayer tones = new TonePlayer();
    private final BottleView bottleView = new BottleView();
    private final JLabel statusLabel = new JLabel();
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton hintButton = button("İpucu");
    private final JButton solutionButton = button("Çözümü göster");
    private final JButton undoButton = button("Geri al");
    private final JButton restartButton = button("Baştan");
    private final JToggleButton symbolsToggle = new JToggleButton("Simgeler");
    private final JToggleButton soundToggle = new JToggleButton("Ses");

    private final Timer animationTimer = new Timer(15, e -> stepAnimation());
    private final Timer finishTimer = oneShot(RESULT_DISPLAY_MS, e -> notifyFinished());
    private final Timer hintTimer = oneShot(HINT_SHOW_MS, e -> clearHint());
    private final Timer demoTimer = new Timer(DEMO_STEP_MS, e -> demoStep());

    private int level = 1;
    private LevelSettings settings = LevelSettings.forLevel(1);
    private int shortestSolution;
    private Phase phase = Phase.RESULT;

    // ---- bulmacanın o anki durumu
    private Puzzle puzzle;
    private boolean[][] revealed;           // gizli seviyelerde hangi katmanlar görüldü
    private final Deque<Move> history = new ArrayDeque<>();
    private int selected = -1;
    private int moves;
    private int undosLeft;
    private boolean solved;
    private PlayStats stats = new PlayStats();
    private boolean finishNotified;

    // ---- ipucu ve çözüm gösterimi
    private int hintsLeft;
    private int hintsUsed;
    private boolean watchedSolution;
    private Pour hint;
    private List<Pour> demoMoves;
    private int demoIndex;

    // ---- animasyon
    private Move animatedMove;
    private long animationStartNanos;

    // ---- sürükle-bırak
    private int pressedBottle = -1;
    private Point pressPoint;
    private Point dragPoint;
    private Point grabOffset;
    private boolean dragging;

    private Runnable onFinish;

    public WaterSortGame() {
        super(new BorderLayout(0, 8));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(14, 20, 14, 20));

        statusLabel.setFont(STATUS_FONT);
        statusLabel.setForeground(Theme.TEXT);
        messageLabel.setFont(MESSAGE_FONT);

        for (JToggleButton toggle : new JToggleButton[] {symbolsToggle, soundToggle}) {
            toggle.setFont(BUTTON_FONT);
            toggle.setFocusable(false);
        }
        symbolsToggle.setToolTipText("Renk körü modu: her renge bir şekil ekler (C)");
        soundToggle.setToolTipText("Sesi aç/kapat (M)");
        symbolsToggle.addActionListener(e -> setSymbols(symbolsToggle.isSelected()));
        soundToggle.addActionListener(e -> setSound(soundToggle.isSelected()));

        hintButton.addActionListener(e -> showHint());
        solutionButton.addActionListener(e -> toggleDemo());
        undoButton.addActionListener(e -> undo());
        restartButton.addActionListener(e -> restart());

        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        toggles.setOpaque(false);
        toggles.add(symbolsToggle);
        toggles.add(soundToggle);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(statusLabel, BorderLayout.WEST);
        top.add(toggles, BorderLayout.EAST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.setOpaque(false);
        buttons.add(hintButton);
        buttons.add(solutionButton);
        buttons.add(undoButton);
        buttons.add(restartButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(messageLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(bottleView, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        bindKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Şişe Bulmacası"; }
    @Override public String getSkill() { return "Planlama"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_PLANNING; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return moves; }
    @Override public boolean isLowerScoreBetter() { return true; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getScoreText() {
        if (!solved) {
            return "Çözülemedi";
        }
        return moves + " hamle" + (hintsUsed > 0 ? " · " + hintsUsed + " ipucu" : "");
    }

    /**
     * Hamle sayısına göre 1-3 yıldız. İpucu kullanmak 1 yıldız düşürür,
     * çözümü izlemek en fazla 1 yıldıza izin verir.
     */
    @Override
    public int getStars() {
        if (!solved) {
            return 0;
        }
        int stars = moves <= threeStarMoves(level) ? 3 : moves <= twoStarMoves(level) ? 2 : 1;
        if (watchedSolution) {
            return 1;
        }
        return hintsUsed > 0 ? Math.max(1, stars - 1) : stars;
    }

    @Override
    public String getLevelGoal(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        String stars = " · 3★: en fazla " + threeStarMoves(level) + " hamle";
        if (s.moveLimit()) {
            return "Hedef: en fazla " + moveLimit(level) + " hamlede ayır" + stars;
        }
        return "Hedef: her şişede tek renk kalsın" + stars;
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        StringBuilder text = new StringBuilder();
        text.append("Bir şişeye tıkla, sonra dökmek istediğin şişeye tıkla ya da şişeyi <b>sürükleyip bırak</b>.")
            .append(" Sıvı yalnızca <b>boş</b> şişeye ya da üstte <b>aynı renk</b> olan şişeye dökülür.")
            .append(" Her şişede tek renk kalınca kazanırsın.");
        text.append("<br><br>Bu seviyede <b>").append(s.colors()).append(" renk</b> ve <b>")
            .append(s.emptyBottles()).append(" boş şişe</b> var");
        if (s.capacity() != 4) {
            text.append("; şişeler <b>").append(s.capacity()).append(" katman</b> alıyor");
        }
        text.append(". En kısa çözüm: <b>").append(shortestSolution(level)).append(" hamle</b>.");

        if (s.hidden()) {
            text.append("<br>Dikkat: alttaki katmanlar <b>gizli (?)</b>; ancak üstleri boşalınca görünür.");
        }
        if (s.moveLimit()) {
            text.append("<br>Dikkat: <b>hamle sınırı</b> var (").append(moveLimit(level)).append(" hamle).");
        }
        if (s.undoCount() == 0) {
            text.append("<br>Bu seviyede <b>geri alma yok</b>; her hamleyi düşünerek yap.");
        } else {
            text.append("<br>Geri alma hakkı: ").append(s.undoCount()).append(".");
        }
        text.append("<br>Takılırsan <b>İpucu</b> (").append(HINTS_PER_LEVEL)
            .append(" hak, 1 yıldız düşürür) ya da <b>Çözümü göster</b> (en fazla 1 yıldız).");
        text.append("<br><br>Kısayol: H ipucu, U geri al, R baştan, C simgeler, M ses");
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        this.level = level;
        settings = LevelSettings.forLevel(level);
        shortestSolution = shortestSolution(level);
        hintsLeft = HINTS_PER_LEVEL;
        hintsUsed = 0;
        watchedSolution = false;
        symbolsToggle.setSelected(symbolsOn);
        soundToggle.setSelected(soundOn);
        tones.setMuted(!soundOn);
        tones.preload(TonePlayer.noteCount());
        resetPuzzle();
    }

    @Override
    public void stop() {
        animationTimer.stop();
        finishTimer.stop();
        hintTimer.stop();
        demoTimer.stop();
    }

    // ------------------------------------------------------------------ oyun akışı

    /** Bulmacayı başlangıç durumuna getirir. İpucu hakları ve yıldız cezaları korunur. */
    private void resetPuzzle() {
        puzzle = generatedLevel(level).puzzle().copy();
        revealed = new boolean[puzzle.getBottleCount()][puzzle.getCapacity()];
        for (boolean[] bottle : revealed) {
            Arrays.fill(bottle, !settings.hidden());
        }
        revealTops();

        history.clear();
        selected = -1;
        moves = 0;
        undosLeft = settings.undoCount();
        solved = false;
        stats = new PlayStats();
        finishAnimation();
        clearHint();
        cancelDrag();
        phase = Phase.PLAYING;
        showMessage(" ", Theme.TEXT);
        updateControls();
        bottleView.repaint();
    }

    private void restart() {
        if (phase == Phase.PLAYING) {
            resetPuzzle();
        }
    }

    /** Bir şişeye tıklandığında: seçer, seçimi kaldırır ya da seçili şişeden döker. */
    private void handleBottleClick(int bottle) {
        if (phase != Phase.PLAYING) {
            return;
        }
        finishAnimation();
        clearHint();
        if (selected < 0) {
            if (!puzzle.isEmpty(bottle)) {
                selected = bottle;
            }
        } else if (selected == bottle) {
            selected = -1;
        } else if (puzzle.canPour(selected, bottle)) {
            pour(selected, bottle);
        } else {
            tones.playError();
            showMessage("Buraya dökülemez: renk farklı ya da şişe dolu.", Theme.ERROR);
            selected = puzzle.isEmpty(bottle) ? -1 : bottle;
        }
        bottleView.repaint();
    }

    private void pour(int from, int to) {
        int before = puzzle.getSize(to);
        int amount = puzzle.pour(from, to);
        for (int k = before; k < before + amount; k++) {
            revealed[to][k] = true;
        }
        revealTops();

        history.push(new Move(from, to, amount));
        moves++;
        selected = -1;
        stats.recordMove();
        startAnimation(new Move(from, to, amount));

        if (puzzle.isComplete(to)) {
            // Her tamamlanan şişe bir öncekinden daha ince bir nota çalar.
            tones.playNote(Math.min(completedBottles(), TonePlayer.noteCount()) - 1);
        } else {
            tones.playPour();
        }

        if (phase == Phase.PLAYING) {
            showMessage(" ", Theme.TEXT);
            checkEnd();
        }
        updateControls();
    }

    private void undo() {
        if (phase != Phase.PLAYING || history.isEmpty() || undosLeft == 0) {
            return;
        }
        finishAnimation();
        clearHint();
        Move move = history.pop();
        int before = puzzle.getSize(move.from());
        puzzle.undoPour(move.from(), move.to(), move.amount());
        for (int k = before; k < before + move.amount(); k++) {
            revealed[move.from()][k] = true;
        }
        moves--;
        undosLeft--;
        stats.recordUndo();
        selected = -1;
        showMessage(" ", Theme.TEXT);
        updateControls();
        bottleView.repaint();
    }

    private void checkEnd() {
        if (puzzle.isSolved()) {
            solved = true;
            showResult();
        } else if (settings.moveLimit() && moves >= moveLimit(level)) {
            showResult();
        } else if (!puzzle.hasUsefulMove()) {
            showMessage(undosLeft > 0 ? "Hamle kalmadı! Geri al ya da baştan başla."
                                      : "Hamle kalmadı! Baştan başla.", Theme.ERROR);
        }
    }

    /** Oyun sonu: şişelerin üstünde istatistik kartı açılır, birkaç saniye sonra sonuç ekranına geçilir. */
    private void showResult() {
        phase = Phase.RESULT;
        finishNotified = false;
        stats.finish();
        showMessage(solved ? "Tebrikler!" : "Hamle hakkın bitti.", solved ? Theme.SUCCESS : Theme.ERROR);
        finishTimer.restart();
        updateControls();
        bottleView.repaint();
    }

    private void notifyFinished() {
        finishTimer.stop();
        if (finishNotified) {
            return;
        }
        finishNotified = true;
        if (onFinish != null) {
            onFinish.run();
        }
    }

    /** Gizli seviyelerde her şişenin en üstteki katmanı her zaman görünür. */
    private void revealTops() {
        for (int i = 0; i < puzzle.getBottleCount(); i++) {
            if (!puzzle.isEmpty(i)) {
                revealed[i][puzzle.getSize(i) - 1] = true;
            }
        }
    }

    private int completedBottles() {
        int count = 0;
        for (int i = 0; i < puzzle.getBottleCount(); i++) {
            if (puzzle.isComplete(i)) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ ipucu

    /** Çözücüye o anki durumu çözdürür ve ilk dökmeyi ok ile gösterir. */
    private void showHint() {
        if (phase != Phase.PLAYING || hintsLeft == 0) {
            return;
        }
        finishAnimation();
        List<Pour> solution = PuzzleSolver.findSolution(puzzle.copy(), settings.colors());
        if (solution == null) {
            tones.playError();
            showMessage("Bu durumdan çözüm yok! Geri al ya da baştan başla.", Theme.ERROR);
            return;
        }
        if (solution.isEmpty()) {
            return;
        }
        hint = solution.get(0);
        hintsLeft--;
        hintsUsed++;
        selected = -1;
        showMessage("İpucu: turuncu oklu şişeden okun gösterdiği şişeye dök.", BottlePainter.HINT_COLOR);
        hintTimer.restart();
        updateControls();
        bottleView.repaint();
    }

    private void clearHint() {
        if (hint != null) {
            hint = null;
            hintTimer.stop();
            bottleView.repaint();
        }
    }

    // ------------------------------------------------------------------ çözümü göster

    private void toggleDemo() {
        if (phase == Phase.DEMO) {
            endDemo();
        } else if (phase == Phase.PLAYING) {
            startDemo();
        }
    }

    /** Bulmacayı baştan alır ve çözücünün bulduğu en kısa çözümü adım adım oynatır. */
    private void startDemo() {
        resetPuzzle();
        demoMoves = PuzzleSolver.findSolution(puzzle.copy(), settings.colors());
        if (demoMoves == null) {
            return;
        }
        demoIndex = 0;
        watchedSolution = true;
        phase = Phase.DEMO;
        showMessage("Çözüm oynatılıyor… (" + demoMoves.size() + " hamle)", Theme.ACCENT_PLANNING);
        updateControls();
        demoTimer.setInitialDelay(600);
        demoTimer.restart();
    }

    private void demoStep() {
        if (demoIndex < demoMoves.size()) {
            Pour next = demoMoves.get(demoIndex++);
            pour(next.from(), next.to());
            showMessage("Çözüm: hamle " + demoIndex + " / " + demoMoves.size(), Theme.ACCENT_PLANNING);
        } else {
            endDemo();   // son hamleden sonra bir adım bekleyip bitir
        }
    }

    private void endDemo() {
        demoTimer.stop();
        resetPuzzle();
        showMessage("Çözümü izledin, şimdi sen dene! (Bu seviyede en fazla 1★)", Theme.ACCENT_PLANNING);
    }

    // ------------------------------------------------------------------ ayarlar ve kontroller

    private void setSymbols(boolean on) {
        symbolsOn = on;
        symbolsToggle.setSelected(on);
        bottleView.repaint();
    }

    private void setSound(boolean on) {
        soundOn = on;
        soundToggle.setSelected(on);
        tones.setMuted(!on);
    }

    private void updateControls() {
        String text = "Hamle: " + moves;
        if (settings.moveLimit()) {
            text += "  ·  Kalan: " + Math.max(0, moveLimit(level) - moves);
        } else {
            text += "  ·  En kısa: " + shortestSolution;
        }
        statusLabel.setText(text);

        boolean playing = phase == Phase.PLAYING;
        undoButton.setText("Geri al (" + undosLeft + ")");
        undoButton.setEnabled(playing && undosLeft > 0 && !history.isEmpty());
        hintButton.setText("İpucu (" + hintsLeft + ")");
        hintButton.setEnabled(playing && hintsLeft > 0);
        solutionButton.setText(phase == Phase.DEMO ? "Durdur" : "Çözümü göster");
        solutionButton.setEnabled(playing || phase == Phase.DEMO);
        restartButton.setEnabled(playing);
    }

    private void showMessage(String text, Color color) {
        messageLabel.setText(text);
        messageLabel.setForeground(color);
    }

    // ------------------------------------------------------------------ animasyon

    private void startAnimation(Move move) {
        animatedMove = move;
        animationStartNanos = System.nanoTime();
        animationTimer.start();
    }

    private void stepAnimation() {
        if (animationProgress() >= 1) {
            finishAnimation();
        }
        bottleView.repaint();
    }

    private void finishAnimation() {
        animatedMove = null;
        animationTimer.stop();
    }

    /** 0 ile 1 arası: animasyonun ne kadarı tamamlandı. */
    private double animationProgress() {
        if (animatedMove == null) {
            return 1;
        }
        double elapsedMs = (System.nanoTime() - animationStartNanos) / 1_000_000.0;
        return Math.min(1, elapsedMs / ANIMATION_MS);
    }

    /** Sıvının ne kadarının aktığı: şişe hedefe giderken 0, dönerken 1. */
    private static double pourAmount(double progress) {
        if (progress < MOVE_PART) {
            return 0;
        }
        return Math.min(1, (progress - MOVE_PART) / (POUR_PART - MOVE_PART));
    }

    /** Şişenin hedefe ne kadar yaklaştığı ve eğildiği (0: yerinde, 1: dökme konumunda). */
    private static double tiltAmount(double progress) {
        double t;
        if (progress < MOVE_PART) {
            t = progress / MOVE_PART;
        } else if (progress < POUR_PART) {
            t = 1;
        } else {
            t = 1 - (progress - POUR_PART) / (1 - POUR_PART);
        }
        return t * t * (3 - 2 * t);   // yumuşak hızlanma ve yavaşlama
    }

    // ------------------------------------------------------------------ seviye hesapları

    private static int shortestSolution(int level) {
        return generatedLevel(level).shortestSolution();
    }

    private static int threeStarMoves(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        return shortestSolution(level) + THREE_STAR_EXTRA + (s.hidden() ? HIDDEN_EXTRA : 0);
    }

    private static int twoStarMoves(int level) {
        int shortest = shortestSolution(level);
        LevelSettings s = LevelSettings.forLevel(level);
        return shortest + Math.max(4, shortest / 3) + (s.hidden() ? HIDDEN_EXTRA : 0);
    }

    private static int moveLimit(int level) {
        return shortestSolution(level) + LevelSettings.MOVE_LIMIT_SLACK
                + (LevelSettings.forLevel(level).hidden() ? HIDDEN_EXTRA : 0);
    }

    /**
     * Seviyenin bulmacasını üretir. Tohum (seed) seviye numarasından gelir, böylece
     * aynı seviye her seferinde aynı bulmacadır. Çözülemeyen bir dağıtım çıkarsa
     * sonraki tohum denenir.
     */
    private static GeneratedLevel generatedLevel(int level) {
        return LEVEL_CACHE.computeIfAbsent(level, l -> {
            LevelSettings s = LevelSettings.forLevel(l);
            long seed = l * 1000L;
            while (true) {
                Puzzle candidate = Puzzle.deal(s.colors(), s.emptyBottles(), s.capacity(), new Random(seed));
                int shortest = PuzzleSolver.solve(candidate, s.colors());
                if (shortest > 0) {
                    return new GeneratedLevel(candidate, shortest);
                }
                seed++;
            }
        });
    }

    private record GeneratedLevel(Puzzle puzzle, int shortestSolution) {
    }

    private record Move(int from, int to, int amount) {
    }

    // ------------------------------------------------------------------ klavye ve yardımcılar

    private void bindKeys() {
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undo", this::undo);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_U, 0), "undoKey", this::undo);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "restart", this::restart);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_H, 0), "hint", this::showHint);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_C, 0), "symbols", () -> setSymbols(!symbolsOn));
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0), "sound", () -> setSound(!soundOn));
    }

    private void bindKey(KeyStroke key, String name, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(key, name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    action.run();
                }
            }
        });
    }

    private static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setFocusable(false);
        return button;
    }

    private static Timer oneShot(int delayMs, java.awt.event.ActionListener action) {
        Timer timer = new Timer(delayMs, action);
        timer.setRepeats(false);
        return timer;
    }

    private void cancelDrag() {
        dragging = false;
        pressedBottle = -1;
    }

    // ------------------------------------------------------------------ çizim alanı

    /** Şişeleri yerleştiren, çizen ve fare (tıklama/sürükleme) olaylarını işleyen alan. */
    private class BottleView extends JPanel {

        private static final int MAX_LAYER_HEIGHT = 34;
        private static final int BOTTLE_WIDTH = 46;
        private static final int LIFT = 18;
        private static final int MAX_PER_ROW = 6;

        BottleView() {
            setOpaque(false);
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { onPress(e.getPoint()); }
                @Override public void mouseDragged(MouseEvent e) { onDrag(e.getPoint()); }
                @Override public void mouseReleased(MouseEvent e) { onRelease(e.getPoint()); }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        // ---- fare

        private void onPress(Point point) {
            if (phase == Phase.RESULT && animationProgress() >= 1) {
                notifyFinished();   // sonuç kartına tıklayınca hemen devam et
                return;
            }
            if (phase != Phase.PLAYING) {
                return;
            }
            pressedBottle = bottleAt(point, -1);
            pressPoint = point;
        }

        private void onDrag(Point point) {
            if (phase != Phase.PLAYING || pressedBottle < 0 || puzzle.isEmpty(pressedBottle)) {
                return;
            }
            if (!dragging && point.distance(pressPoint) > DRAG_THRESHOLD) {
                dragging = true;
                finishAnimation();
                clearHint();
                selected = pressedBottle;
                Rectangle home = layoutBottles()[pressedBottle];
                grabOffset = new Point(pressPoint.x - home.x, pressPoint.y - home.y);
            }
            if (dragging) {
                dragPoint = point;
                repaint();
            }
        }

        private void onRelease(Point point) {
            if (dragging) {
                int source = selected;
                int target = bottleAt(point, source);
                dragging = false;
                if (target >= 0) {
                    handleBottleClick(target);   // seçili şişe kaynak: döker ya da uyarır
                }
                selected = -1;                   // her durumda şişe yerine döner
                repaint();
            } else if (pressedBottle >= 0 && pressedBottle == bottleAt(point, -1)) {
                handleBottleClick(pressedBottle);
            }
            pressedBottle = -1;
        }

        // ---- yerleşim

        /** Şişelerin ekrandaki dikdörtgenlerini hesaplar (1 ya da 2 sıra, ortalanmış). */
        private Rectangle[] layoutBottles() {
            int count = puzzle.getBottleCount();
            int rows = count > MAX_PER_ROW ? 2 : 1;
            int perRow = (count + rows - 1) / rows;
            int capacity = puzzle.getCapacity();

            int rowHeight = getHeight() / rows;
            int layerHeight = Math.min(MAX_LAYER_HEIGHT, (rowHeight - BottlePainter.NECK - LIFT - 30) / capacity);
            int bottleHeight = capacity * layerHeight + BottlePainter.NECK;
            int slotWidth = Math.min(90, getWidth() / perRow);

            Rectangle[] rects = new Rectangle[count];
            for (int i = 0; i < count; i++) {
                int row = i / perRow;
                int inRow = Math.min(perRow, count - row * perRow);
                int column = i - row * perRow;
                int rowLeft = (getWidth() - inRow * slotWidth) / 2;
                int x = rowLeft + column * slotWidth + (slotWidth - BOTTLE_WIDTH) / 2;
                int y = row * rowHeight + (rowHeight - bottleHeight) / 2 + LIFT / 2;
                rects[i] = new Rectangle(x, y, BOTTLE_WIDTH, bottleHeight);
            }
            return rects;
        }

        /** Noktanın üstünde olduğu şişe ({@code except} hariç); yoksa -1. */
        private int bottleAt(Point point, int except) {
            if (puzzle == null) {
                return -1;
            }
            Rectangle[] rects = layoutBottles();
            for (int i = 0; i < rects.length; i++) {
                Rectangle hit = new Rectangle(rects[i]);
                hit.grow(10, 10);
                hit.y -= LIFT;
                hit.height += LIFT;
                if (i != except && hit.contains(point)) {
                    return i;
                }
            }
            return -1;
        }

        // ---- çizim

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (puzzle == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Rectangle[] rects = layoutBottles();
            Move animation = animatedMove;
            double progress = animationProgress();
            int dropTarget = dragging && dragPoint != null ? bottleAt(dragPoint, selected) : -1;

            for (int i = 0; i < rects.length; i++) {
                if (dragging && i == selected) {
                    BottlePainter.drawPlaceholder(g2, rects[i]);
                    continue;
                }
                if (animation != null && i == animation.from()) {
                    continue;   // eğilen şişe en son, diğerlerinin üstüne çizilir
                }
                Rectangle r = new Rectangle(rects[i]);
                if (i == selected) {
                    r.y -= LIFT;
                }
                Pouring pouring = Pouring.NONE;
                if (animation != null && i == animation.to()) {
                    pouring = new Pouring(animation.amount(), pourAmount(progress), 0, 0, 0);
                }
                Color border = null;
                float width = 2.5f;
                if (i == selected) {
                    border = Theme.ACCENT_PLANNING;
                    width = 3.5f;
                } else if (i == dropTarget) {
                    border = puzzle.canPour(selected, i) ? BottlePainter.DROP_OK : BottlePainter.DROP_BAD;
                    width = 3.5f;
                } else if (hint != null && (i == hint.from() || i == hint.to())) {
                    border = BottlePainter.HINT_COLOR;
                    width = 3.5f;
                }
                BottlePainter.drawBottle(g2, puzzle, i, revealed[i], r, symbolsOn, border, width, pouring);
            }

            if (animation != null) {
                drawPouringBottle(g2, rects, animation, progress);
            }
            if (dragging && dragPoint != null) {
                Rectangle r = new Rectangle(rects[selected]);
                r.setLocation(dragPoint.x - grabOffset.x, dragPoint.y - grabOffset.y);
                // Yarı saydam çizilir; altındaki hedef şişenin yeşil/kırmızı çerçevesi görünsün.
                Graphics2D ghost = (Graphics2D) g2.create();
                ghost.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
                BottlePainter.drawBottle(ghost, puzzle, selected, revealed[selected], r, symbolsOn,
                        Theme.ACCENT_PLANNING, 3.5f, Pouring.NONE);
                ghost.dispose();
            }
            if (hint != null) {
                BottlePainter.drawHintArrow(g2, rects[hint.from()], rects[hint.to()]);
            }
            if (phase == Phase.RESULT && animation == null) {
                drawResult(g2);
            }
            g2.dispose();
        }

        /**
         * Kaynak şişe hedefin üstüne gider, ağzı hedefe dönük olacak şekilde eğilir,
         * sıvı akar ve şişe yerine döner. Şişe ağzının (üst orta noktası) etrafında döner.
         */
        private void drawPouringBottle(Graphics2D g, Rectangle[] rects, Move move, double progress) {
            Rectangle source = rects[move.from()];
            Rectangle target = rects[move.to()];
            int direction = target.getCenterX() >= source.getCenterX() ? 1 : -1;

            // Giderken seçili (yukarı kalkmış) konumdan çıkar, dönüşte normal yerine iner.
            double homeY = progress < MOVE_PART ? source.y - LIFT : source.y;
            Point2D.Double home = new Point2D.Double(source.getCenterX(), homeY);
            Point2D.Double pourSpot = new Point2D.Double(target.getCenterX() - direction * 10, target.y - 55);
            double t = tiltAmount(progress);
            double pivotX = home.x + (pourSpot.x - home.x) * t;
            double pivotY = home.y + (pourSpot.y - home.y) * t;
            double angle = Math.toRadians(direction * TILT_DEGREES * t);
            double poured = pourAmount(progress);
            int color = puzzle.topColor(move.to());

            // Akan sıvı: şişe dökme konumundayken ağızdan hedefteki sıvı yüzeyine.
            if (progress >= MOVE_PART && progress < POUR_PART) {
                double layerHeight = (target.height - BottlePainter.NECK) / (double) puzzle.getCapacity();
                double level = puzzle.getSize(move.to()) - move.amount() * (1 - poured);
                double surfaceY = target.y + target.height - level * layerHeight;
                BottlePainter.drawStream(g, pivotX, pivotY, target.getCenterX(), surfaceY, color);
            }

            Graphics2D tilted = (Graphics2D) g.create();
            tilted.rotate(angle, pivotX, pivotY);
            Rectangle r = new Rectangle((int) Math.round(pivotX - source.width / 2.0), (int) Math.round(pivotY),
                    source.width, source.height);
            Pouring pouring = new Pouring(0, 1, move.amount(), color, 1 - poured);
            BottlePainter.drawBottle(tilted, puzzle, move.from(), revealed[move.from()], r, symbolsOn,
                    Theme.ACCENT_PLANNING, 3f, pouring);
            tilted.dispose();
        }

        private void drawResult(Graphics2D g) {
            String movesLine = solved
                    ? "Hamle: " + moves + "   (en kısa çözüm: " + shortestSolution + ")"
                    : "Hamle: " + moves + "   (sınır: " + moveLimit(level) + ")";
            String[] lines = {
                movesLine,
                "Başlamadan önce düşünme: " + PlayStats.formatSeconds(stats.thinkingSeconds()),
                "Toplam süre: " + PlayStats.formatSeconds(stats.totalSeconds()),
                "Geri alma: " + stats.getUndos() + "   ·   İpucu: " + hintsUsed
            };
            BottlePainter.drawResultCard(g, getWidth(), getHeight(),
                    solved ? "Tebrikler!" : "Hamle hakkın bitti", solved, lines,
                    stats.advice(solved, moves, shortestSolution));
        }
    }
}
