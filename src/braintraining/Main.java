package braintraining;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;
import braintraining.games.ComingSoonGame;
import braintraining.games.colorsequence.ColorSequenceGame;
import braintraining.games.colorword.ColorWordGame;
import braintraining.games.maze.MazeMemoryGame;
import braintraining.games.nback.NBackGame;
import braintraining.games.rotation.MentalRotationGame;
import braintraining.games.watersort.WaterSortGame;
import braintraining.ui.MainFrame;
import braintraining.ui.Theme;

import javax.swing.SwingUtilities;

/**
 * Uygulamanın giriş noktası.
 *
 * Oyun listesi tek bir yerde, burada kurulur. Yeni bir oyun eklemek ya da
 * geçici bir oyunu gerçeğiyle değiştirmek için yalnızca bu dizi düzenlenir.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BrainGame[] games = {
                new ColorSequenceGame(),
                new ColorWordGame(),
                new ComingSoonGame("Sayı Avı", "Odak", Theme.ACCENT_FOCUS),
                new ComingSoonGame("Kategori Kartları", "Mantık", Theme.ACCENT_LOGIC),
                new WaterSortGame(),
                new MentalRotationGame(),
                new MazeMemoryGame(),
                new NBackGame()
            };
            new MainFrame(games, new ProgressStore()).setVisible(true);
        });
    }
}
