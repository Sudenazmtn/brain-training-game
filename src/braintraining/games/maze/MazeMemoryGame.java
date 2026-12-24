package braintraining.games.maze;

import braintraining.core.BrainGame;
import braintraining.core.TonePlayer;
import braintraining.games.maze.LevelSettings.Preview;
import braintraining.games.maze.LevelSettings.Walls;
import braintraining.ui.StarIcon;
import braintraining.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gizli Labirent (Yön bulma)
 *
 * Her labirentte önce kısa bir süre duvarlar ve çıkışa giden yol gösterilir (ezberleme).
 * Sonra duvarlar kaybolur; oyuncu yolu hatırlayarak ok tuşlarıyla çıkışa yürür.
 * Görünmeyen bir duvara çarpmak bir can götürür ve o duvar kırmızıyla görünür olur.
 * Canlar bitmeden seviyedeki bütün labirentler tamamlanınca seviye geçilir.
 *
 * Yolu unutan oyuncu ipucu alabilir (H): duvarlar kısa süre geri gelir ve bulunduğu
 * hücreden, kalan yıldızlardan geçerek çıkışa giden yol adım adım çizilir. İpucu sayısı
 * sınırlıdır ve ipucu alınan seviyede en çok 2 yıldız kazanılır.
 *
 * İlk seviyeler alıştırır: ezberleme süresizdir, yol az dönüşlüdür ve duvarlar yürürken de
 * silik görünür. Duvarlar görünürken çarpmak zor olduğu için bu seviyelerde yoldan sapmak
 * da hata sayılır (can götürmez, yıldızı azaltır).
 *
 * Seviyelerdeki zorluklar ({@link LevelSettings}): kaybolan duvarlar, büyüyen labirent, kısalan süre,
 * toplanacak yıldızlar, yalnızca duvarların gösterilmesi, yolun bir kez çizilmesi,
 * ters kontroller ve yürürken döndürülmüş görünen labirent.
 */
public class MazeMemoryGame extends JPanel implements BrainGame {

    private enum Phase { PREVIEW, WALK, HINT, MAZE_DONE, FINISHED }

    private static final int TICK_MS = 30;
    private static final int TRACE_HOLD_MS = 800;
    private static final int HINT_STEP_MS = 90;     // ipucunda yolun her adımının çizilme süresi
    private static final int HINT_HOLD_MS = 1800;   // yol tamamlanınca ekranda kalma süresi
    private static final int MAX_MAZE_TRIES = 400;  // az dönüşlü yol bulmak için en çok deneme
    private static final int BETWEEN_MAZES_MS = 1200;
    private static final int RESULT_DISPLAY_MS = 3500;

    private static final Font INFO_FONT = Theme.font(Font.BOLD, 16);
    private static final Font MESSAGE_FONT = Theme.font(Font.BOLD, 17);
    private static final Font RESULT_TITLE_FONT = Theme.font(Font.BOLD, 26);
    private static final Font RESULT_FONT = Theme.font(Font.PLAIN, 17);
    private static final Font BUTTON_FONT = Theme.font(Font.BOLD, 16);

    private static final Color WALL = new Color(52, 50, 46);
    private static final Color WALL_FAINT = new Color(205, 202, 194);
    private static final Color WALL_WALKING = new Color(150, 147, 140);
    private static final Color GRID_DOT = new Color(190, 186, 176);
    private static final Color BUMPED_WALL = Theme.ERROR;
    private static final Color ROUTE = new Color(70, 85, 150, 150);
    private static final Color TRAIL = new Color(70, 85, 150, 90);
    private static final Color HINT_ROUTE = new Color(240, 165, 0, 190);
    private static final Color START_FILL = new Color(220, 225, 245);
    private static final Color GOAL_FILL = new Color(214, 236, 200);
    private static final Color HEART = new Color(205, 55, 75);

    private final Random random = new Random();
    private final TonePlayer tones = new TonePlayer();
    private final MazeView mazeView = new MazeView();
    /** Ezberlerken "Hazırım", yürürken "İpucu", ipucu açıkken "Devam et" butonu. */
    private final JButton actionButton = new JButton("Hazırım (Boşluk)");

    private final Timer tickTimer = new Timer(TICK_MS, e -> tick());
    private final Timer betweenTimer = oneShot(BETWEEN_MAZES_MS, e -> afterMaze());
    private final Timer finishTimer = oneShot(RESULT_DISPLAY_MS, e -> notifyFinished());

    private int level = 1;
    private LevelSettings settings = LevelSettings.forLevel(1);
    private Phase phase = Phase.FINISHED;

    // ---- o anki labirent
    private Maze maze;
    private int mazeIndex;
    private int goalX;
    private int goalY;
    private final List<int[]> checkpoints = new ArrayList<>();
    private boolean[] collected;
    private List<int[]> route = new ArrayList<>();     // başlangıçtan yıldızlardan geçip çıkışa giden yol
    private final List<int[]> trail = new ArrayList<>();  // oyuncunun yürüdüğü hücreler
    private final List<int[]> bumpedWalls = new ArrayList<>();  // {x, y, yön}
    private int playerX;
    private int playerY;
    private int rotationSteps;      // yürürken labirent kaç kez 90° döndürülmüş görünür
    private long previewStartNanos;
    private long previewDurationMs;
    private long walkStartNanos;
    private List<int[]> hintRoute = new ArrayList<>();  // bulunulan hücreden çıkışa giden yol
    private long hintStartNanos;

    // ---- seviyenin toplamı
    private int livesLeft;
    private int hintsLeft;
    private int hintsUsed;
    private int mistakes;
    private int mistakesThisMaze;
    private int detours;            // duvarlar görünürken yanlış yola sapma sayısı
    private boolean offRoute;       // oyuncu şu an yanlış yolda mı
    private int mazesCompleted;
    private int cleanMazes;
    private long walkMillis;
    private boolean completed;

    private String message = "";
    private Color messageColor = Theme.TEXT;
    private Runnable onFinish;

    public MazeMemoryGame() {
        super(new BorderLayout(0, 10));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(14, 20, 16, 20));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        controls.setOpaque(false);
        actionButton.setFont(BUTTON_FONT);
        actionButton.setFocusable(false);
        actionButton.setPreferredSize(new Dimension(190, actionButton.getPreferredSize().height));
        actionButton.addActionListener(e -> {
            if (phase == Phase.WALK) {
                showHint();
            } else {
                ready();
            }
        });
        controls.add(actionButton);
        controls.add(Box.createHorizontalStrut(12));
        controls.add(arrowButton("←", Maze.LEFT));
        controls.add(arrowButton("↑", Maze.UP));
        controls.add(arrowButton("↓", Maze.DOWN));
        controls.add(arrowButton("→", Maze.RIGHT));

        add(mazeView, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);
        bindKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Gizli Labirent"; }
    @Override public String getSkill() { return "Yön bulma"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_NAVIGATION; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return mistakes + detours; }
    @Override public boolean isLowerScoreBetter() { return true; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getScoreText() {
        if (!completed) {
            return "Tamamlanamadı";
        }
        String text = mistakes == 0 && detours == 0 ? "Hatasız"
                : detours == 0 ? mistakes + " çarpma"
                : mistakes == 0 ? detours + " yanlış yol"
                : mistakes + " çarpma, " + detours + " yanlış yol";
        return hintsUsed == 0 ? text : text + " · " + hintsUsed + " ipucu";
    }

    /**
     * Tamamlandıysa: hatasız 3, bir hatayla 2, daha fazlasıyla 1 yıldız.
     * İpucu alındıysa en çok 2 yıldız.
     */
    @Override
    public int getStars() {
        if (!completed) {
            return 0;
        }
        int errors = mistakes + detours;
        int stars = errors == 0 ? 3 : errors == 1 ? 2 : 1;
        return hintsUsed > 0 ? Math.min(stars, 2) : stars;
    }

    @Override
    public String getLevelGoal(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        return "Hedef: " + s.mazes() + " labirent, " + s.lives() + " can · 3★: hatasız ve ipucusuz";
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        StringBuilder text = new StringBuilder();
        text.append(switch (s.preview()) {
            case PATH -> "Önce labirent ve çıkışa giden <b>yol</b> gösterilecek. Yolu ezberle.";
            case TRACE -> "Çıkışa giden yol <b>bir kez, adım adım çizilecek</b>. İzle ve ezberle.";
            case WALLS -> "Önce yalnızca <b>duvarlar</b> gösterilecek; çıkışa giden yolu <b>kendin bul</b> ve ezberle.";
        });
        text.append(switch (s.walls()) {
            case ALL -> " Sonra yol kaybolur, <b>duvarlar silik kalır</b>.";
            case NEAR -> " Sonra yol kaybolur; <b>yalnızca geçtiğin yerlerin duvarları</b> görünür.";
            case HIDDEN -> " Sonra <b>duvarlar da kaybolur</b>.";
        });
        text.append(" Ok tuşlarıyla (ya da W A S D) <b>yeşil bayrağa</b> yürü.<br>");
        if (s.preview() != Preview.TRACE) {
            text.append(s.previewMs() == 0
                    ? "<br><b>Süre yok:</b> ezberleyince Boşluk'a bas."
                    : "<br>Ezberleme süresi: " + s.previewMs() / 1000 + " saniye (hazırsan Boşluk).");
        }
        if (s.checkpoints() > 0) {
            text.append("<br>Çıkıştan önce <b>").append(s.checkpoints()).append(" yıldızı</b> toplamalısın.");
        }
        if (s.reversed()) {
            text.append("<br>Dikkat: <b>sağ ve sol tuşları ters</b> çalışıyor!");
        }
        if (s.rotated()) {
            text.append("<br>Dikkat: yürürken labirent <b>döndürülmüş</b> görünecek; ezberlediğin yolu zihninde çevir.");
        }
        text.append("<br>Duvara çarpmak 1 can götürür (").append(s.lives()).append(" canın var).");
        if (s.walls() != Walls.HIDDEN) {
            text.append(" Yanlış yola sapmak can götürmez ama yıldızı azaltır.");
        }
        text.append("<br>Yolu unutursan <b>H</b>: kalan yol kısa süre gösterilir (")
            .append(s.hints()).append(" ipucu; kullanırsan en çok 2 yıldız).");
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        this.level = level;
        settings = LevelSettings.forLevel(level);
        tones.preload(TonePlayer.noteCount());
        livesLeft = settings.lives();
        hintsLeft = settings.hints();
        hintsUsed = 0;
        mistakes = 0;
        detours = 0;
        mazesCompleted = 0;
        cleanMazes = 0;
        walkMillis = 0;
        completed = false;
        startMaze(0);
    }

    @Override
    public void stop() {
        tickTimer.stop();
        betweenTimer.stop();
        finishTimer.stop();
    }

    // ------------------------------------------------------------------ oyun akışı

    /** Yeni bir labirent üretir, yıldızları yerleştirir ve ezberleme aşamasını başlatır. */
    private void startMaze(int index) {
        mazeIndex = index;
        goalX = settings.size() - 1;
        goalY = settings.size() - 1;
        generateMaze();

        playerX = 0;
        playerY = 0;
        trail.clear();
        trail.add(new int[] {0, 0});
        bumpedWalls.clear();
        mistakesThisMaze = 0;
        offRoute = false;
        rotationSteps = settings.rotated() ? 1 + random.nextInt(3) : 0;

        phase = Phase.PREVIEW;
        previewStartNanos = System.nanoTime();
        previewDurationMs = settings.preview() == Preview.TRACE
                ? (long) route.size() * settings.previewMs() + TRACE_HOLD_MS
                : settings.previewMs();
        setMessage(switch (settings.preview()) {
            case PATH -> settings.previewMs() == 0 ? "Yolu ezberle, hazır olunca Boşluk'a bas" : "Yolu ezberle!";
            case TRACE -> "Yolu izle ve ezberle!";
            case WALLS -> "Çıkışa giden yolu bul ve ezberle!";
        }, Theme.TEXT);
        updateActionButton();
        tickTimer.start();
        mazeView.repaint();
    }

    /**
     * Yolunda en çok {@code maxTurns} dönüş olan bir labirent bulana kadar üretir.
     * Bulamazsa denediklerinin en az dönüşlüsünü kullanır.
     */
    private void generateMaze() {
        Maze bestMaze = null;
        List<int[]> bestCheckpoints = null;
        List<int[]> bestRoute = null;
        int bestTurns = Integer.MAX_VALUE;
        for (int i = 0; i < MAX_MAZE_TRIES && bestTurns > settings.maxTurns(); i++) {
            maze = Maze.generate(settings.size(), random);
            placeCheckpoints();
            List<int[]> candidate = buildRoute(0, 0);
            int turns = countTurns(candidate);
            if (turns < bestTurns) {
                bestTurns = turns;
                bestMaze = maze;
                bestCheckpoints = new ArrayList<>(checkpoints);
                bestRoute = candidate;
            }
        }
        maze = bestMaze;
        checkpoints.clear();
        checkpoints.addAll(bestCheckpoints);
        collected = new boolean[checkpoints.size()];
        route = bestRoute;
    }

    /** Yolun kaç kez yön değiştirdiği (yıldızdan geri dönmek de bir dönüştür). */
    private static int countTurns(List<int[]> path) {
        int turns = 0;
        for (int i = 2; i < path.size(); i++) {
            int[] a = path.get(i - 2);
            int[] b = path.get(i - 1);
            int[] c = path.get(i);
            if (b[0] - a[0] != c[0] - b[0] || b[1] - a[1] != c[1] - b[1]) {
                turns++;
            }
        }
        return turns;
    }

    /**
     * Yıldızları, çıkışa giden doğrudan yolun üstünde olmayan hücrelere koyar; böylece
     * oyuncu yoldan sapıp onları toplamak zorunda kalır.
     */
    private void placeCheckpoints() {
        checkpoints.clear();
        List<int[]> direct = maze.path(0, 0, goalX, goalY);
        List<int[]> candidates = new ArrayList<>();
        for (int x = 0; x < maze.size(); x++) {
            for (int y = 0; y < maze.size(); y++) {
                if (!containsCell(direct, x, y)) {
                    candidates.add(new int[] {x, y});
                }
            }
        }
        for (int i = 0; i < settings.checkpoints() && !candidates.isEmpty(); i++) {
            checkpoints.add(candidates.remove(random.nextInt(candidates.size())));
        }
        collected = new boolean[checkpoints.size()];
    }

    /**
     * Verilen hücreden çıkışa giden yol; önce en yakın yıldızdan başlayarak henüz
     * toplanmamış bütün yıldızlardan geçer. Ezberleme aşamasında başlangıç hücresinden,
     * ipucunda oyuncunun bulunduğu hücreden hesaplanır.
     */
    private List<int[]> buildRoute(int startX, int startY) {
        List<int[]> remaining = new ArrayList<>();
        for (int i = 0; i < checkpoints.size(); i++) {
            if (!collected[i]) {
                remaining.add(checkpoints.get(i));
            }
        }
        List<int[]> full = new ArrayList<>();
        int x = startX;
        int y = startY;
        full.add(new int[] {x, y});
        while (!remaining.isEmpty()) {
            List<int[]> best = null;
            int[] bestTarget = null;
            for (int[] target : remaining) {
                List<int[]> path = maze.path(x, y, target[0], target[1]);
                if (best == null || path.size() < best.size()) {
                    best = path;
                    bestTarget = target;
                }
            }
            full.addAll(best.subList(1, best.size()));
            remaining.remove(bestTarget);
            x = bestTarget[0];
            y = bestTarget[1];
        }
        List<int[]> last = maze.path(x, y, goalX, goalY);
        full.addAll(last.subList(1, last.size()));
        return full;
    }

    private void tick() {
        if (phase == Phase.PREVIEW && previewDurationMs > 0 && previewElapsedMs() >= previewDurationMs) {
            beginWalk();
        } else if (phase == Phase.HINT
                && hintElapsedMs() >= (long) hintRoute.size() * HINT_STEP_MS + HINT_HOLD_MS) {
            endHint();
        }
        mazeView.repaint();
    }

    /** Boşluk ya da buton: ezberlemeyi ya da açık ipucunu erken bitirir. */
    private void ready() {
        if (phase == Phase.PREVIEW) {
            beginWalk();
        } else if (phase == Phase.HINT) {
            endHint();
        }
    }

    /**
     * Duvarları geri getirir ve bulunulan hücreden çıkışa giden yolu adım adım çizer.
     * İpucu açıkken yürünemez; yalnızca izlenip hatırlanır.
     */
    private void showHint() {
        if (phase != Phase.WALK || hintsLeft <= 0) {
            return;
        }
        hintsLeft--;
        hintsUsed++;
        hintRoute = buildRoute(playerX, playerY);
        hintStartNanos = System.nanoTime();
        phase = Phase.HINT;
        setMessage("Kaldığın yerden çıkışa giden yol", Theme.ACCENT_NAVIGATION);
        updateActionButton();
        mazeView.repaint();
    }

    private void endHint() {
        phase = Phase.WALK;
        walkStartNanos += System.nanoTime() - hintStartNanos;   // ipucu yürüme süresine sayılmaz
        setMessage("Devam et, çıkışa yürü!", Theme.TEXT);
        updateActionButton();
        mazeView.repaint();
    }

    private void updateActionButton() {
        switch (phase) {
            case PREVIEW -> actionButton.setText("Hazırım (Boşluk)");
            case HINT -> actionButton.setText("Devam et (Boşluk)");
            default -> actionButton.setText("İpucu (H) · " + hintsLeft);
        }
        actionButton.setEnabled(phase == Phase.PREVIEW || phase == Phase.HINT
                || phase == Phase.WALK && hintsLeft > 0);
    }

    private void beginWalk() {
        phase = Phase.WALK;
        walkStartNanos = System.nanoTime();
        updateActionButton();
        setMessage(rotationSteps > 0 ? "Labirent döndü! Çıkışa yürü" : "Şimdi çıkışa yürü!", Theme.TEXT);
        mazeView.repaint();
    }

    /**
     * Ekrandaki bir yön tuşunu labirentteki yöne çevirir: ters seviyede sağ ile sol
     * yer değiştirir, döndürülmüş görünümde ekran yönü dönüş kadar geri çevrilir.
     */
    private void moveOnScreen(int screenDirection) {
        if (phase != Phase.WALK) {
            return;
        }
        int dir = screenDirection;
        if (settings.reversed() && (dir == Maze.LEFT || dir == Maze.RIGHT)) {
            dir = Maze.opposite(dir);
        }
        tryMove(Math.floorMod(dir - rotationSteps, 4));
    }

    private void tryMove(int dir) {
        int nx = playerX + Maze.DX[dir];
        int ny = playerY + Maze.DY[dir];
        if (!maze.inside(nx, ny) || !maze.canMove(playerX, playerY, dir)) {
            bump(dir);
            return;
        }
        if (settings.walls() != Walls.HIDDEN) {
            checkDetour(nx, ny);
        }
        playerX = nx;
        playerY = ny;
        trail.add(new int[] {nx, ny});

        for (int i = 0; i < checkpoints.size(); i++) {
            int[] c = checkpoints.get(i);
            if (!collected[i] && c[0] == nx && c[1] == ny) {
                collected[i] = true;
                tones.playNote(4 + i);
                setMessage("Yıldız toplandı!", Theme.SUCCESS);
            }
        }
        if (nx == goalX && ny == goalY) {
            if (allCollected()) {
                mazeComplete();
            } else {
                setMessage("Önce bütün yıldızları topla!", Theme.ERROR);
            }
        }
        mazeView.repaint();
    }

    /**
     * Duvarlar görünürken yoldan sapmayı izler. Her sapma bir kez sayılır; oyuncu
     * geri dönmeye başlayınca yeniden doğru yolda kabul edilir.
     */
    private void checkDetour(int nx, int ny) {
        int[] next = buildRoute(playerX, playerY).get(1);
        boolean correct = next[0] == nx && next[1] == ny;
        if (!correct && !offRoute) {
            detours++;
            mistakesThisMaze++;
            setMessage("Yanlış yol, geri dön!", Theme.ERROR);
        } else if (correct && offRoute) {
            setMessage("Çıkışa yürü!", Theme.TEXT);
        }
        offRoute = !correct;
    }

    /** Görünmeyen bir duvara çarpıldı: can gider, duvar kırmızıyla görünür olur. */
    private void bump(int dir) {
        tones.playError();
        bumpedWalls.add(new int[] {playerX, playerY, dir});
        livesLeft--;
        mistakes++;
        mistakesThisMaze++;
        if (livesLeft <= 0) {
            setMessage("Canların bitti!", Theme.ERROR);
            finishLevel(false);
        } else {
            setMessage("Duvar! Kalan can: " + livesLeft + (hintsLeft > 0 ? "  ·  H: ipucu" : ""), Theme.ERROR);
        }
        mazeView.repaint();
    }

    private void mazeComplete() {
        phase = Phase.MAZE_DONE;
        walkMillis += (System.nanoTime() - walkStartNanos) / 1_000_000;
        mazesCompleted++;
        if (mistakesThisMaze == 0) {
            cleanMazes++;
        }
        tones.playNote(TonePlayer.noteCount() - 1);
        setMessage(mistakesThisMaze == 0 ? "Hatasız çıkış!" : "Çıkışa ulaştın!", Theme.SUCCESS);
        updateActionButton();
        betweenTimer.restart();
    }

    private void afterMaze() {
        if (mazeIndex + 1 < settings.mazes()) {
            startMaze(mazeIndex + 1);
        } else {
            finishLevel(true);
        }
    }

    private void finishLevel(boolean success) {
        completed = success;
        phase = Phase.FINISHED;
        tickTimer.stop();
        updateActionButton();
        mazeView.repaint();
        finishTimer.restart();
    }

    private void notifyFinished() {
        if (onFinish != null) {
            onFinish.run();
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private long previewElapsedMs() {
        return (System.nanoTime() - previewStartNanos) / 1_000_000;
    }

    private long hintElapsedMs() {
        return (System.nanoTime() - hintStartNanos) / 1_000_000;
    }

    private boolean allCollected() {
        for (boolean c : collected) {
            if (!c) {
                return false;
            }
        }
        return true;
    }

    private static boolean containsCell(List<int[]> cells, int x, int y) {
        for (int[] c : cells) {
            if (c[0] == x && c[1] == y) {
                return true;
            }
        }
        return false;
    }

    private void setMessage(String text, Color color) {
        message = text;
        messageColor = color;
    }

    private JButton arrowButton(String label, int screenDirection) {
        JButton button = new JButton(label);
        button.setFont(BUTTON_FONT);
        button.setFocusable(false);
        button.addActionListener(e -> moveOnScreen(screenDirection));
        return button;
    }

    /** Ok tuşları ve W A S D yürütür; Boşluk ezberlemeyi bitirir; H ipucu verir. */
    private void bindKeys() {
        int[][] keys = {
            {KeyEvent.VK_UP, Maze.UP}, {KeyEvent.VK_W, Maze.UP},
            {KeyEvent.VK_RIGHT, Maze.RIGHT}, {KeyEvent.VK_D, Maze.RIGHT},
            {KeyEvent.VK_DOWN, Maze.DOWN}, {KeyEvent.VK_S, Maze.DOWN},
            {KeyEvent.VK_LEFT, Maze.LEFT}, {KeyEvent.VK_A, Maze.LEFT}
        };
        for (int[] key : keys) {
            final int direction = key[1];
            bindKey(key[0], "move" + key[0], () -> moveOnScreen(direction));
        }
        bindKey(KeyEvent.VK_SPACE, "ready", this::ready);
        bindKey(KeyEvent.VK_H, "hint", this::showHint);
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

    /** Bilgi satırını, labirenti ve oyun sonu özetini çizen alan. */
    private class MazeView extends JPanel {

        private static final int GRID_TOP = 78;

        MazeView() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (maze == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (phase == Phase.FINISHED) {
                drawResults(g2);
            } else {
                drawInfo(g2);
                drawMaze(g2);
            }
            g2.dispose();
        }

        private void drawInfo(Graphics2D g) {
            int w = getWidth();
            g.setFont(INFO_FONT);
            g.setColor(Theme.TEXT);
            g.drawString("Labirent " + (mazeIndex + 1) + " / " + settings.mazes(), 0, 22);

            // Canlar: sağ üstte kalpler, kaybedilenler gri.
            for (int i = 0; i < settings.lives(); i++) {
                double cx = w - 14 - i * 26;
                g.setColor(i < livesLeft ? HEART : Theme.STAR_EMPTY);
                g.fill(heart(cx, 16, 10));
            }

            g.setFont(MESSAGE_FONT);
            g.setColor(messageColor);
            drawCentered(g, message, w / 2, 50);

            if (phase == Phase.PREVIEW && previewDurationMs > 0) {
                double left = 1 - Math.min(1, previewElapsedMs() / (double) previewDurationMs);
                int barWidth = Math.min(300, w - 40);
                int x = (w - barWidth) / 2;
                g.setColor(Theme.STAR_EMPTY);
                g.fillRoundRect(x, 60, barWidth, 6, 6, 6);
                g.setColor(Theme.ACCENT_NAVIGATION);
                g.fillRoundRect(x, 60, (int) (barWidth * left), 6, 6, 6);
            }
        }

        private void drawMaze(Graphics2D g) {
            int size = maze.size();
            int side = Math.min(getWidth(), getHeight() - GRID_TOP - 6);
            double cell = side / (double) size;
            double ox = (getWidth() - side) / 2.0;
            double oy = GRID_TOP;

            Graphics2D grid = (Graphics2D) g.create();
            if (phase != Phase.PREVIEW && rotationSteps > 0) {
                grid.rotate(Math.toRadians(90 * rotationSteps), ox + side / 2.0, oy + side / 2.0);
            }

            grid.setColor(Theme.SURFACE);
            grid.fillRoundRect((int) ox - 6, (int) oy - 6, side + 12, side + 12, 14, 14);
            fillCell(grid, 0, 0, ox, oy, cell, START_FILL);
            fillCell(grid, goalX, goalY, ox, oy, cell, GOAL_FILL);
            drawFlag(grid, ox + (goalX + 0.5) * cell, oy + (goalY + 0.5) * cell, cell);
            for (int i = 0; i < checkpoints.size(); i++) {
                if (!collected[i]) {
                    int[] c = checkpoints.get(i);
                    StarIcon.paintStar(grid, ox + (c[0] + 0.5) * cell, oy + (c[1] + 0.5) * cell, cell * 0.32, true);
                }
            }

            switch (phase) {
                case PREVIEW -> {
                    drawWalls(grid, ox, oy, cell, WALL, 3f);
                    if (settings.preview() == Preview.PATH) {
                        drawPath(grid, route, route.size(), ox, oy, cell, ROUTE, (float) (cell * 0.28));
                    } else if (settings.preview() == Preview.TRACE) {
                        int steps = (int) Math.min(route.size(), previewElapsedMs() / settings.previewMs() + 1);
                        drawPath(grid, route, steps, ox, oy, cell, ROUTE, (float) (cell * 0.28));
                    }
                }
                case WALK -> {
                    drawGridDots(grid, ox, oy, cell);
                    if (settings.walls() == Walls.ALL) {
                        drawWalls(grid, ox, oy, cell, WALL_WALKING, 2.5f);
                    } else if (settings.walls() == Walls.NEAR) {
                        drawVisitedWalls(grid, ox, oy, cell);
                    }
                }
                case HINT -> drawWalls(grid, ox, oy, cell, WALL, 3f);
                default -> drawWalls(grid, ox, oy, cell, WALL_FAINT, 2f);   // labirent bitti: duvarları göster
            }

            drawPath(grid, trail, trail.size(), ox, oy, cell, TRAIL, (float) (cell * 0.22));
            if (phase == Phase.HINT) {
                int steps = (int) Math.min(hintRoute.size(), hintElapsedMs() / HINT_STEP_MS + 1);
                drawPath(grid, hintRoute, steps, ox, oy, cell, HINT_ROUTE, (float) (cell * 0.28));
            }
            grid.setColor(BUMPED_WALL);
            grid.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int[] wall : bumpedWalls) {
                drawWall(grid, wall[0], wall[1], wall[2], ox, oy, cell);
            }

            double px = ox + (playerX + 0.5) * cell;
            double py = oy + (playerY + 0.5) * cell;
            double r = cell * 0.3;
            grid.setColor(Theme.ACCENT_NAVIGATION);
            grid.fill(new java.awt.geom.Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
            grid.setColor(Color.WHITE);
            grid.setStroke(new BasicStroke(2.5f));
            grid.draw(new java.awt.geom.Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
            grid.dispose();
        }

        private void fillCell(Graphics2D g, int x, int y, double ox, double oy, double cell, Color color) {
            g.setColor(color);
            g.fill(new java.awt.geom.Rectangle2D.Double(ox + x * cell, oy + y * cell, cell, cell));
        }

        /** Her hücrenin kapalı kenarlarını çizer. */
        private void drawWalls(Graphics2D g, double ox, double oy, double cell, Color color, float width) {
            g.setColor(color);
            g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int x = 0; x < maze.size(); x++) {
                for (int y = 0; y < maze.size(); y++) {
                    for (int dir = 0; dir < 4; dir++) {
                        if (!maze.canMove(x, y, dir)) {
                            drawWall(g, x, y, dir, ox, oy, cell);
                        }
                    }
                }
            }
        }

        /** Yalnızca oyuncunun geçtiği hücrelerin duvarlarını çizer. */
        private void drawVisitedWalls(Graphics2D g, double ox, double oy, double cell) {
            g.setColor(WALL_WALKING);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int[] c : trail) {
                for (int dir = 0; dir < 4; dir++) {
                    if (!maze.canMove(c[0], c[1], dir)) {
                        drawWall(g, c[0], c[1], dir, ox, oy, cell);
                    }
                }
            }
        }

        private void drawWall(Graphics2D g, int x, int y, int dir, double ox, double oy, double cell) {
            double left = ox + x * cell;
            double top = oy + y * cell;
            double right = left + cell;
            double bottom = top + cell;
            java.awt.geom.Line2D.Double line = switch (dir) {
                case Maze.UP -> new java.awt.geom.Line2D.Double(left, top, right, top);
                case Maze.RIGHT -> new java.awt.geom.Line2D.Double(right, top, right, bottom);
                case Maze.DOWN -> new java.awt.geom.Line2D.Double(left, bottom, right, bottom);
                default -> new java.awt.geom.Line2D.Double(left, top, left, bottom);
            };
            g.draw(line);
        }

        /** Yürürken duvarlar görünmez; hücreleri ayırt etmek için köşelerde küçük noktalar. */
        private void drawGridDots(Graphics2D g, double ox, double oy, double cell) {
            g.setColor(GRID_DOT);
            for (int x = 0; x <= maze.size(); x++) {
                for (int y = 0; y <= maze.size(); y++) {
                    g.fill(new java.awt.geom.Ellipse2D.Double(ox + x * cell - 2, oy + y * cell - 2, 4, 4));
                }
            }
        }

        /** Hücre merkezlerinden geçen kalın bir çizgi; ilk {@code count} hücre çizilir. */
        private void drawPath(Graphics2D g, List<int[]> cells, int count, double ox, double oy, double cell,
                              Color color, float width) {
            if (count < 2) {
                return;
            }
            Path2D.Double path = new Path2D.Double();
            for (int i = 0; i < count; i++) {
                int[] c = cells.get(i);
                double x = ox + (c[0] + 0.5) * cell;
                double y = oy + (c[1] + 0.5) * cell;
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            g.setColor(color);
            g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(path);
        }

        /** Çıkış bayrağı: bir direk ve üçgen bayrak. */
        private void drawFlag(Graphics2D g, double cx, double cy, double cell) {
            double h = cell * 0.55;
            double poleX = cx - cell * 0.15;
            g.setColor(WALL);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new java.awt.geom.Line2D.Double(poleX, cy - h / 2, poleX, cy + h / 2));
            Path2D.Double flag = new Path2D.Double();
            flag.moveTo(poleX, cy - h / 2);
            flag.lineTo(poleX + cell * 0.38, cy - h / 2 + h * 0.22);
            flag.lineTo(poleX, cy - h / 2 + h * 0.44);
            flag.closePath();
            g.setColor(Theme.SUCCESS);
            g.fill(flag);
        }

        private Shape heart(double cx, double cy, double r) {
            Path2D.Double path = new Path2D.Double();
            path.moveTo(cx, cy + r);
            path.curveTo(cx - r * 1.4, cy - r * 0.1, cx - r * 0.6, cy - r * 1.2, cx, cy - r * 0.4);
            path.curveTo(cx + r * 0.6, cy - r * 1.2, cx + r * 1.4, cy - r * 0.1, cx, cy + r);
            path.closePath();
            return path;
        }

        private void drawResults(Graphics2D g) {
            int cx = getWidth() / 2;
            int y = getHeight() / 2 - 70;
            g.setFont(RESULT_TITLE_FONT);
            g.setColor(completed ? Theme.SUCCESS : Theme.ERROR);
            drawCentered(g, completed ? "Bütün labirentler tamam!" : "Canların bitti", cx, y);

            g.setFont(RESULT_FONT);
            g.setColor(Theme.TEXT);
            drawCentered(g, "Tamamlanan labirent: " + mazesCompleted + " / " + settings.mazes(), cx, y + 42);
            drawCentered(g, "Duvara çarpma: " + mistakes + (detours > 0 ? "   ·   Yanlış yol: " + detours : "") + "   ·   Hatasız labirent: " + cleanMazes
                    + (hintsUsed > 0 ? "   ·   İpucu: " + hintsUsed : ""), cx, y + 72);
            g.setColor(Theme.TEXT_MUTED);
            if (mazesCompleted > 0) {
                drawCentered(g, "Ortalama yürüme süresi: "
                        + String.format("%.1f", walkMillis / 1000.0 / mazesCompleted).replace('.', ',') + " sn",
                        cx, y + 106);
            }
        }
    }
}
