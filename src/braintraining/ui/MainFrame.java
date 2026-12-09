package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;

import javax.swing.*;
import java.awt.*;

/**
 * Ana pencere. Ekranlar arasındaki geçişleri yönetir:
 *
 * <pre>
 *   Menü → Seviye haritası → Oyun (kural kartı, geri sayım, oyun, sonuç kartı)
 *   Menü → Günlük antrenman (her oyun, açılmış en yüksek seviyesinde, art arda)
 * </pre>
 *
 * Her oyunun sonucu {@link ProgressStore}'a kaydedilir.
 */
public class MainFrame extends JFrame implements MenuPanel.Listener {

    private static final Dimension WINDOW_SIZE = new Dimension(600, 680);
    private static final Dimension MIN_WINDOW_SIZE = new Dimension(540, 600);

    private final BrainGame[] games;
    private final ProgressStore progress;
    private final MenuPanel menuPanel;

    private GameScreen currentScreen;
    private int currentGameIndex;
    private int currentLevel;

    private boolean dailyMode;
    private int dailyIndex;
    private final String[] dailyResults;

    public MainFrame(BrainGame[] games, ProgressStore progress) {
        super("Beyin Antrenmanı");
        this.games = games;
        this.progress = progress;
        this.dailyResults = new String[games.length];
        this.menuPanel = new MenuPanel(games, progress, this);

        for (BrainGame game : games) {
            game.setOnFinish(() -> handleGameFinished(game));
        }

        setContentPane(menuPanel);
        setSize(WINDOW_SIZE);
        setMinimumSize(MIN_WINDOW_SIZE);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    // ------------------------------------------------------------------ menü olayları

    @Override
    public void onOpenGame(int gameIndex) {
        dailyMode = false;
        showLevelSelect(gameIndex);
    }

    @Override
    public void onDailyTraining() {
        dailyMode = true;
        dailyIndex = 0;
        openGame(0, highestLevel(0), null);
    }

    // ------------------------------------------------------------------ ekran geçişleri

    private void showMenu() {
        menuPanel.refresh();
        showScreen(menuPanel);
    }

    private void showLevelSelect(int gameIndex) {
        showScreen(new LevelSelectPanel(games[gameIndex], progress,
                level -> openGame(gameIndex, level, null),
                this::showMenu));
    }

    /**
     * Oyunun ekranını açar. Oyun hemen başlamaz: önce kural kartı ve geri sayım gösterilir.
     *
     * @param previousResult günlük antrenmanda bir önceki oyunun sonucu; yoksa null
     */
    private void openGame(int gameIndex, int level, String previousResult) {
        BrainGame game = games[gameIndex];
        currentGameIndex = gameIndex;
        currentLevel = level;

        String progressText = dailyMode ? "Oyun " + (gameIndex + 1) + "/" + games.length + " · " : "";
        String header = progressText + game.getTitle() + " · Seviye " + level;
        String backLabel = dailyMode ? "← Menü" : "← Seviyeler";

        currentScreen = new GameScreen(game, level, backLabel, header, previousResult, () -> {
            if (dailyMode) {
                dailyMode = false;
                showMenu();
            } else {
                showLevelSelect(gameIndex);
            }
        });
        showScreen(currentScreen);
    }

    private void showScreen(Container screen) {
        setContentPane(screen);
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------ oyun bitişi

    private void handleGameFinished(BrainGame game) {
        int gameIndex = currentGameIndex;
        int level = currentLevel;
        String id = game.getId();
        int stars = game.getStars();

        boolean hasNextLevel = level < game.getLevelCount();
        boolean nextWasLocked = hasNextLevel && !progress.isUnlocked(id, level + 1);
        progress.recordResult(id, level, stars);
        boolean nextLevelUnlocked = nextWasLocked && progress.isUnlocked(id, level + 1);

        if (currentScreen != null) {
            currentScreen.markFinished();
        }

        if (dailyMode) {
            continueDailyTraining(game, level, stars);
            return;
        }

        GameScreen.Result result = new GameScreen.Result(level, stars, game.getScoreText(),
                game.getLevelGoal(level), nextLevelUnlocked, hasNextLevel);
        currentScreen.showResult(result,
                () -> openGame(gameIndex, level, null),
                () -> openGame(gameIndex, level + 1, null),
                () -> showLevelSelect(gameIndex));
    }

    private void continueDailyTraining(BrainGame game, int level, int stars) {
        String outcome = stars > 0 ? stars + " yıldız" : "geçilemedi";
        dailyResults[dailyIndex] = "Seviye " + level + " · " + game.getScoreText() + " · " + outcome;
        dailyIndex++;

        if (dailyIndex < games.length) {
            String previous = "✓ " + game.getTitle() + " (Seviye " + level + "): "
                    + game.getScoreText() + " · " + outcome;
            openGame(dailyIndex, highestLevel(dailyIndex), previous);
        } else {
            dailyMode = false;
            showMenu();
            showDailySummary();
        }
    }

    /** Geçici özet penceresi. Sonuç ekranı (ResultPanel) hazır olunca onunla değiştirilecek. */
    private void showDailySummary() {
        StringBuilder summary = new StringBuilder("Bugünkü sonuçların\n\n");
        for (int i = 0; i < games.length; i++) {
            summary.append(games[i].getSkill())
                   .append(" (").append(games[i].getTitle()).append("): ")
                   .append(dailyResults[i]).append('\n');
        }
        JOptionPane.showMessageDialog(this, summary.toString(),
                "Günlük antrenman bitti", JOptionPane.INFORMATION_MESSAGE);
    }

    private int highestLevel(int gameIndex) {
        BrainGame game = games[gameIndex];
        return progress.getHighestUnlockedLevel(game.getId(), game.getLevelCount());
    }
}
