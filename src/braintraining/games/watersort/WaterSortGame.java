package braintraining.games.watersort;

import braintraining.core.BrainGame;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Su Sıralama (Planlama)
 *
 * Şişelerde karışık renkli sıvı katmanları vardır. Bir şişeye tıklayıp sonra başka bir
 * şişeye tıklayınca, üstteki aynı renkli katmanlar oraya dökülür. Dökme yalnızca hedef
 * şişe boşsa ya da en üstteki rengi aynıysa ve yer varsa olur. Her şişede tek bir renk
 * kalınca seviye biter.
 *
 * Oyun ileriyi düşünmeyi (planlama) çalıştırır: rastgele dökmek şişeleri kilitler.
 * Her seviyenin en kısa çözümü bilgisayar tarafından hesaplanır ({@link PuzzleSolver});
 * yıldızlar ve hamle sınırı buna göre belirlenir.
 */
public class WaterSortGame extends JPanel implements BrainGame {

    private enum Phase { PLAYING, FINISHED }

    private static final int ANIMATION_MS = 220;
    private static final int RESULT_DISPLAY_MS = 2000;
    private static final int THREE_STAR_EXTRA = 1;
    private static final int HIDDEN_EXTRA = 2;

    private static final Font STATUS_FONT = Theme.font(Font.BOLD, 16);
    private static final Font MESSAGE_FONT = Theme.font(Font.BOLD, 16);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 14);

    /** Her seviyenin bulmacası ve en kısa çözümü bir kez hesaplanır, sonra hep aynı kalır. */
    private static final Map<Integer, GeneratedLevel> LEVEL_CACHE = new HashMap<>();

    private final BottleView bottleView = new BottleView();
    private final JLabel statusLabel = new JLabel();
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton undoButton = new JButton();
    private final JButton restartButton = new JButton("Baştan");

    private final Timer animationTimer = new Timer(15, e -> stepAnimation());
    private final Timer finishTimer = new Timer(RESULT_DISPLAY_MS, e -> notifyFinished());

    private int level = 1;
    private LevelSettings settings = LevelSettings.forLevel(1);
    private int shortestSolution;
    private Phase phase = Phase.FINISHED;

    private Puzzle puzzle;
    private boolean[][] revealed;           // gizli seviyelerde hangi katmanlar görüldü
    private final Deque<Move> history = new ArrayDeque<>();
    private int selected = -1;
    private int moves;
    private int undosLeft;
    private boolean solved;

    private Move animatedMove;              // en son yapılan dökme (animasyon için)
    private long animationStartNanos;

    private Runnable onFinish;

    public WaterSortGame() {
        super(new BorderLayout(0, 10));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(16, 24, 20, 24));

        statusLabel.setFont(STATUS_FONT);
        statusLabel.setForeground(Theme.TEXT);
        messageLabel.setFont(MESSAGE_FONT);

        for (JButton button : new JButton[] {undoButton, restartButton}) {
            button.setFont(BUTTON_FONT);
            button.setFocusable(false);
        }
        undoButton.addActionListener(e -> undo());
        restartButton.addActionListener(e -> restart());
        finishTimer.setRepeats(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(undoButton);
        buttons.add(restartButton);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(statusLabel, BorderLayout.WEST);
        top.add(buttons, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(bottleView, BorderLayout.CENTER);
        add(messageLabel, BorderLayout.SOUTH);
        bindKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Su Sıralama"; }
    @Override public String getSkill() { return "Planlama"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_PLANNING; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return moves; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getScoreText() {
        return solved ? moves + " hamle" : "Çözülemedi";
    }

    @Override
    public int getStars() {
        if (!solved) {
            return 0;
        }
        if (moves <= threeStarMoves(level)) {
            return 3;
        }
        return moves <= twoStarMoves(level) ? 2 : 1;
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
        text.append("Bir şişeye tıkla, sonra dökmek istediğin şişeye tıkla. Sıvı yalnızca")
            .append(" <b>boş</b> şişeye ya da üstte <b>aynı renk</b> olan şişeye dökülür.")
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
        text.append("<br><br>Kısayol: Ctrl+Z ya da U geri al, R baştan başla");
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        this.level = level;
        settings = LevelSettings.forLevel(level);
        shortestSolution = shortestSolution(level);
        resetPuzzle();
    }

    @Override
    public void stop() {
        animationTimer.stop();
        finishTimer.stop();
    }

    // ------------------------------------------------------------------ oyun akışı

    private void resetPuzzle() {
        puzzle = generatedLevel(level).puzzle().copy();
        revealed = new boolean[puzzle.getBottleCount()][puzzle.getCapacity()];
        for (boolean[] bottle : revealed) {
            java.util.Arrays.fill(bottle, !settings.hidden());
        }
        revealTops();

        history.clear();
        selected = -1;
        moves = 0;
        undosLeft = settings.undoCount();
        solved = false;
        animatedMove = null;
        phase = Phase.PLAYING;
        restartButton.setEnabled(true);
        showMessage(" ", false);
        updateStatus();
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
        if (selected < 0) {
            if (!puzzle.isEmpty(bottle)) {
                selected = bottle;
            }
        } else if (selected == bottle) {
            selected = -1;
        } else if (puzzle.canPour(selected, bottle)) {
            pour(selected, bottle);
        } else {
            showMessage("Buraya dökülemez: renk farklı ya da şişe dolu.", true);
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

        Move move = new Move(from, to, amount);
        history.push(move);
        moves++;
        selected = -1;
        startAnimation(move);
        showMessage(" ", false);
        checkEnd();
        updateStatus();
    }

    private void undo() {
        if (phase != Phase.PLAYING || history.isEmpty() || undosLeft == 0) {
            return;
        }
        Move move = history.pop();
        int before = puzzle.getSize(move.from());
        puzzle.undoPour(move.from(), move.to(), move.amount());
        for (int k = before; k < before + move.amount(); k++) {
            revealed[move.from()][k] = true;
        }
        moves--;
        undosLeft--;
        selected = -1;
        animatedMove = null;
        showMessage(" ", false);
        updateStatus();
        bottleView.repaint();
    }

    private void checkEnd() {
        if (puzzle.isSolved()) {
            solved = true;
            finish("Tebrikler! " + moves + " hamlede çözdün.", false);
        } else if (settings.moveLimit() && moves >= moveLimit(level)) {
            finish("Hamle hakkın bitti.", true);
        } else if (!puzzle.hasUsefulMove()) {
            showMessage(undosLeft > 0 ? "Hamle kalmadı! Geri al ya da baştan başla."
                                      : "Hamle kalmadı! Baştan başla.", true);
        }
    }

    private void finish(String message, boolean failed) {
        phase = Phase.FINISHED;
        restartButton.setEnabled(false);
        undoButton.setEnabled(false);
        showMessage(message, failed);
        finishTimer.restart();
    }

    private void notifyFinished() {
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

    private void updateStatus() {
        String text = "Hamle: " + moves;
        if (settings.moveLimit()) {
            text += "  ·  Kalan: " + Math.max(0, moveLimit(level) - moves);
        } else {
            text += "  ·  En kısa: " + shortestSolution;
        }
        statusLabel.setText(text);
        undoButton.setText("Geri al (" + undosLeft + ")");
        undoButton.setEnabled(phase == Phase.PLAYING && undosLeft > 0 && !history.isEmpty());
    }

    private void showMessage(String text, boolean error) {
        messageLabel.setText(text);
        messageLabel.setForeground(error ? Theme.ERROR : Theme.SUCCESS);
    }

    // ------------------------------------------------------------------ animasyon

    private void startAnimation(Move move) {
        animatedMove = move;
        animationStartNanos = System.nanoTime();
        animationTimer.start();
    }

    private void stepAnimation() {
        if (animationProgress() >= 1) {
            animationTimer.stop();
            animatedMove = null;
        }
        bottleView.repaint();
    }

    /** 0 ile 1 arası: dökülen sıvının ne kadarının hedefe ulaştığı. */
    private double animationProgress() {
        if (animatedMove == null) {
            return 1;
        }
        double elapsedMs = (System.nanoTime() - animationStartNanos) / 1_000_000.0;
        return Math.min(1, elapsedMs / ANIMATION_MS);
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

    // ------------------------------------------------------------------ klavye

    private void bindKeys() {
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undo", this::undo);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_U, 0), "undoKey", this::undo);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "restart", this::restart);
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

    // ------------------------------------------------------------------ çizim alanı

    /** Şişeleri ve içlerindeki sıvıyı çizen, tıklamaları dinleyen alan. */
    private class BottleView extends JPanel {

        private static final int MAX_LAYER_HEIGHT = 34;
        private static final int BOTTLE_WIDTH = 46;
        private static final int NECK = 14;
        private static final int LIFT = 18;
        private static final int MAX_PER_ROW = 6;
        private static final Color GLASS = new Color(255, 255, 255, 170);
        private static final Color GLASS_BORDER = new Color(120, 118, 112);
        private static final Color HIDDEN_LAYER = new Color(88, 88, 96);
        private static final Font HIDDEN_FONT = Theme.font(Font.BOLD, 18);
        private static final Font CHECK_FONT = Theme.font(Font.BOLD, 18);

        BottleView() {
            setOpaque(false);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    int bottle = bottleAt(e.getPoint());
                    if (bottle >= 0) {
                        handleBottleClick(bottle);
                    }
                }
            });
        }

        /** Şişelerin ekrandaki dikdörtgenlerini hesaplar (1 ya da 2 sıra, ortalanmış). */
        private Rectangle[] layoutBottles() {
            int count = puzzle.getBottleCount();
            int rows = count > MAX_PER_ROW ? 2 : 1;
            int perRow = (count + rows - 1) / rows;
            int capacity = puzzle.getCapacity();

            int rowHeight = getHeight() / rows;
            int layerHeight = Math.min(MAX_LAYER_HEIGHT, (rowHeight - NECK - LIFT - 30) / capacity);
            int bottleHeight = capacity * layerHeight + NECK;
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

        private int bottleAt(Point point) {
            if (puzzle == null) {
                return -1;
            }
            Rectangle[] rects = layoutBottles();
            for (int i = 0; i < rects.length; i++) {
                Rectangle hit = new Rectangle(rects[i]);
                hit.grow(10, 10);
                hit.y -= LIFT;
                hit.height += LIFT;
                if (hit.contains(point)) {
                    return i;
                }
            }
            return -1;
        }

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
            for (int i = 0; i < rects.length; i++) {
                Rectangle r = new Rectangle(rects[i]);
                if (i == selected) {
                    r.y -= LIFT;
                }
                drawBottle(g2, i, r);
            }
            g2.dispose();
        }

        private void drawBottle(Graphics2D g, int bottle, Rectangle r) {
            int capacity = puzzle.getCapacity();
            int layerHeight = (r.height - NECK) / capacity;
            Shape glass = new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 22, 22);

            g.setColor(GLASS);
            g.fill(glass);

            // Sıvı katmanları şişenin içine kırpılarak çizilir (alt köşeler yuvarlak kalır).
            Shape oldClip = g.getClip();
            Area clip = new Area(glass);
            clip.intersect(new Area(new Rectangle(r.x, r.y + NECK, r.width, r.height - NECK)));
            g.clip(clip);

            double progress = animationProgress();
            int size = puzzle.getSize(bottle);
            int bottom = r.y + r.height;
            double filled = 0;   // alttan itibaren dolu yükseklik (piksel)

            for (int k = 0; k < size; k++) {
                double scale = 1;
                if (animatedMove != null && bottle == animatedMove.to() && k >= size - animatedMove.amount()) {
                    scale = progress;   // hedefe dökülen katmanlar yavaşça yükselir
                }
                double height = layerHeight * scale;
                drawLayer(g, bottle, k, r.x, bottom - filled - height, r.width, height);
                filled += height;
            }
            if (animatedMove != null && bottle == animatedMove.from() && progress < 1) {
                // kaynaktan çıkan katmanlar yavaşça azalır
                double height = layerHeight * animatedMove.amount() * (1 - progress);
                g.setColor(LiquidColor.of(puzzle.topColor(animatedMove.to())));
                g.fill(new Rectangle.Double(r.x, bottom - filled - height, r.width, height));
            }
            g.setClip(oldClip);

            boolean isSelected = bottle == selected;
            g.setStroke(new BasicStroke(isSelected ? 3.5f : 2.5f));
            g.setColor(isSelected ? Theme.ACCENT_PLANNING : GLASS_BORDER);
            g.draw(glass);

            if (puzzle.isComplete(bottle)) {
                g.setFont(CHECK_FONT);
                g.setColor(Theme.SUCCESS);
                FontMetrics fm = g.getFontMetrics();
                g.drawString("✓", r.x + (r.width - fm.stringWidth("✓")) / 2, r.y - 6);
            }
        }

        private void drawLayer(Graphics2D g, int bottle, int index, int x, double y, int width, double height) {
            Rectangle.Double layer = new Rectangle.Double(x, y, width, Math.ceil(height));
            if (revealed[bottle][index]) {
                g.setColor(LiquidColor.of(puzzle.getColor(bottle, index)));
                g.fill(layer);
                return;
            }
            g.setColor(HIDDEN_LAYER);
            g.fill(layer);
            g.setColor(Color.WHITE);
            g.setFont(HIDDEN_FONT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString("?", (float) (x + (width - fm.stringWidth("?")) / 2.0),
                    (float) (y + (height + fm.getAscent() - fm.getDescent()) / 2.0));
        }
    }
}
