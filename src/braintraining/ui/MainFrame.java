package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.Difficulty;

import javax.swing.*;
import java.awt.*;

/**
 * Ana pencere. Menü ile oyunlar arasındaki geçişleri ve
 * "Günlük antrenman" akışını (oyunları art arda oynatma) yönetir.
 */
public class MainFrame extends JFrame implements MenuPanel.Listener {

    private static final Dimension WINDOW_SIZE = new Dimension(560, 640);
    private static final Dimension MIN_WINDOW_SIZE = new Dimension(480, 560);

    private final BrainGame[] games;
    private final MenuPanel menuPanel;

    private boolean dailyMode;
    private int dailyIndex;
    private final String[] dailyResults;

    private GameScreen currentScreen;

    public MainFrame(BrainGame[] games) {
        super("Beyin Antrenmanı");
        this.games = games;
        this.dailyResults = new String[games.length];
        this.menuPanel = new MenuPanel(games, this);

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
    public void onPlay(int gameIndex) {
        dailyMode = false;
        openGame(gameIndex, null);
    }

    @Override
    public void onDailyTraining() {
        dailyMode = true;
        dailyIndex = 0;
        openGame(0, null);
    }

    // ------------------------------------------------------------------ ekran geçişleri

    /**
     * Oyunun ekranını açar. Oyun hemen başlamaz: önce kural kartı ve geri sayım gösterilir.
     *
     * @param previousResult günlük antrenmanda bir önceki oyunun sonucu; yoksa null
     */
    private void openGame(int index, String previousResult) {
        BrainGame game = games[index];
        Difficulty difficulty = menuPanel.getSelectedDifficulty();

        String progress = dailyMode ? "Oyun " + (index + 1) + "/" + games.length + " · " : "";
        String header = progress + game.getTitle() + " · Seviye: " + difficulty.getLabel();

        currentScreen = new GameScreen(game, difficulty, header, previousResult, () -> {
            dailyMode = false;
            showMenu();
        });
        showScreen(currentScreen);
    }

    private void showMenu() {
        showScreen(menuPanel);
    }

    private void showScreen(Container screen) {
        setContentPane(screen);
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------ oyun bitişi

    private void handleGameFinished(BrainGame game) {
        int index = indexOf(game);
        menuPanel.setLastScore(index, game.getScoreText());
        if (currentScreen != null) {
            currentScreen.markFinished();
        }

        if (!dailyMode) {
            showMenu();
            return;
        }

        dailyResults[dailyIndex] = game.getScoreText();
        dailyIndex++;

        if (dailyIndex < games.length) {
            String previousResult = "✓ " + game.getTitle() + " tamamlandı: " + game.getScoreText();
            openGame(dailyIndex, previousResult);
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

    private int indexOf(BrainGame game) {
        for (int i = 0; i < games.length; i++) {
            if (games[i] == game) {
                return i;
            }
        }
        throw new IllegalArgumentException("Bilinmeyen oyun: " + game.getTitle());
    }
}
