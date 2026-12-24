package braintraining.ui;

import braintraining.core.BrainGame;
import braintraining.core.ProgressStore;
import braintraining.core.ScoreBoard;
import braintraining.data.Account;
import braintraining.data.Records.LevelStars;
import braintraining.data.Records.Player;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Ana pencere. Ekranlar arasındaki geçişleri yönetir:
 *
 * <pre>
 *   Profil (giriş / yeni profil / misafir) → Menü
 *   Menü → Seviye haritası → Oyun (kural kartı, geri sayım, oyun, sonuç kartı)
 *   Menü → Günlük antrenman (her oyun, açılmış en yüksek seviyesinde, art arda)
 *   Menü → İstatistikler, Menü → Sıralama
 * </pre>
 *
 * Her oyunun sonucu {@link ProgressStore}'a (bu bilgisayar) ve oyuncu giriş yaptıysa
 * {@link Account} üzerinden online veritabanına kaydedilir. Her oyuncunun bu
 * bilgisayarda ayrı bir kayıt dosyası vardır.
 */
public class MainFrame extends JFrame implements MenuPanel.Listener {

    private static final Dimension WINDOW_SIZE = new Dimension(620, 700);
    /** Oyun tarayıcıda mı çalışıyor? docs/index.html bu ayarı CheerpJ'ye verir. */
    private static final boolean WEB = Boolean.getBoolean("braintraining.web");
    private static final Dimension MIN_WINDOW_SIZE = new Dimension(540, 600);

    private final BrainGame[] games;
    private final ProgressStore progress;
    private final Account account;
    private final MenuPanel menuPanel;

    private GameScreen currentScreen;
    private int currentGameIndex;
    private int currentLevel;

    private boolean dailyMode;
    private int dailyIndex;
    private final ResultPanel.Entry[] dailyResults;
    private final ScoreBoard scoreBoard = new ScoreBoard();

    public MainFrame(BrainGame[] games, ProgressStore progress, Account account) {
        super("Beyin Antrenmanı");
        this.games = games;
        this.progress = progress;
        this.account = account;
        this.dailyResults = new ResultPanel.Entry[games.length];
        this.menuPanel = new MenuPanel(games, progress, this);

        for (BrainGame game : games) {
            game.setOnFinish(() -> handleGameFinished(game));
        }

        // Daha önce giriş yapıldıysa doğrudan menü, yapılmadıysa profil ekranı açılır.
        Player saved = account.restoreSession();
        if (saved != null) {
            startPlaying(saved);
        } else {
            showProfile();
        }
        if (WEB) {
            fillBrowserArea();
        } else {
            setSize(WINDOW_SIZE);
            setMinimumSize(MIN_WINDOW_SIZE);
            setLocationRelativeTo(null);
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    /**
     * Web sürümünde pencere, başlık çubuğu olmadan sayfadaki oyun kutusunu tam doldurur;
     * böylece oyun ayrı bir pencere gibi değil, sayfanın parçası gibi görünür.
     * Tarayıcıda "ekran", CheerpJ'ye verilen kutunun kendisidir.
     */
    private void fillBrowserArea() {
        Dimension area = Toolkit.getDefaultToolkit().getScreenSize();
        setUndecorated(true);
        setResizable(false);
        setBounds(0, 0, area.width, area.height);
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

    @Override
    public void onShowStats() {
        showScreen(new StatsPanel(games, account, this::showMenu));
    }

    @Override
    public void onShowLeaderboard() {
        showScreen(new LeaderboardPanel(games, account, this::showMenu));
    }

    @Override
    public void onSwitchPlayer() {
        if (!account.isGuest()) {
            int answer = JOptionPane.showOptionDialog(this, "Çıkış yapmak istiyor musun?", "Çıkış",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                    new String[] {"Çıkış yap", "Vazgeç"}, "Vazgeç");
            if (answer != 0) {
                return;
            }
            Background.run(() -> {
                account.logout();
                return null;
            }, done -> { }, error -> { });
        }
        showProfile();
    }

    // ------------------------------------------------------------------ oyuncu

    private void showProfile() {
        dailyMode = false;
        if (currentScreen != null) {
            currentScreen.abort();   // oturum oyun sırasında bittiyse oyun arkada sürmesin
        }
        showScreen(new ProfilePanel(account, this::startPlaying, this::startAsGuest));
    }

    /** Giriş yapan oyuncunun kaydına geçer ve veritabanındaki yıldızlarını bu bilgisayara getirir. */
    private void startPlaying(Player player) {
        progress.switchTo(ProgressStore.playerFile(player.id()));
        scoreBoard.switchTo(ScoreBoard.playerFile(player.id()));
        menuPanel.setPlayer(player.name(), Widgets.parseColor(player.color()), false);
        showMenu();
        Background.run(account::progress, cloud -> {
            if (player.equals(account.current())) {   // cevap gelene kadar oyuncu değişmiş olabilir
                mergeCloudProgress(cloud);
            }
        }, this::handleCloudError);
    }

    private void startAsGuest() {
        progress.switchTo(ProgressStore.guestFile());
        scoreBoard.switchTo(ScoreBoard.guestFile());
        menuPanel.setPlayer("Misafir", Theme.TEXT_SUBTLE, true);
        showMenu();
    }

    private void mergeCloudProgress(List<LevelStars> cloud) {
        for (LevelStars row : cloud) {
            progress.mergeBest(row.gameId(), row.level(), row.stars());
        }
        progress.save();
        menuPanel.refresh();
    }

    /** Sonucu veritabanına arka planda yazar; internet yoksa sonuç bu bilgisayarda yine de kayıtlıdır. */
    private void sendResult(BrainGame game, int level, int stars, long durationMs) {
        if (account.isGuest()) {
            return;   // misafirin sonucu yalnızca bu bilgisayarda kalır
        }
        String id = game.getId();
        int score = game.getScore();
        String scoreText = game.getScoreText();
        Background.run(() -> {
            account.recordPlay(id, level, score, scoreText, stars, durationMs);
            return null;
        }, done -> { }, this::handleCloudError);
    }

    /**
     * İnternet yoksa sessizce bu bilgisayardaki kayıtla devam edilir. Oturum geçersizse
     * (örneğin profil silindiyse) oyuncu çıkış yapmış sayılır ve giriş ekranı açılır.
     */
    private void handleCloudError(String error) {
        System.err.println("Veritabanı: " + error);
        if (error.startsWith("Oturum") && !account.isGuest()) {
            Background.run(() -> {
                account.logout();
                return null;
            }, done -> { }, ignored -> { });
            JOptionPane.showMessageDialog(this, error, "Oturum", JOptionPane.INFORMATION_MESSAGE);
            showProfile();
        }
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
        boolean newRecord = scoreBoard.submit(game, level);
        boolean nextLevelUnlocked = nextWasLocked && progress.isUnlocked(id, level + 1);

        if (currentScreen != null) {
            currentScreen.markFinished();
            sendResult(game, level, stars, currentScreen.playDurationMs());
        }

        if (dailyMode) {
            continueDailyTraining(game, level, stars, newRecord);
            return;
        }

        GameScreen.Result result = new GameScreen.Result(level, stars, game.getScoreText(),
                game.getLevelGoal(level), nextLevelUnlocked, hasNextLevel);
        currentScreen.showResult(result,
                () -> openGame(gameIndex, level, null),
                () -> openGame(gameIndex, level + 1, null),
                () -> showLevelSelect(gameIndex));
    }

    private void continueDailyTraining(BrainGame game, int level, int stars, boolean newRecord) {
        String outcome = stars > 0 ? stars + " yıldız" : "geçilemedi";
        dailyResults[dailyIndex] = new ResultPanel.Entry(game.getSkill(), game.getAccentColor(),
                level, stars, game.getScoreText(), scoreBoard.getBestText(game, level), newRecord);
        dailyIndex++;

        if (dailyIndex < games.length) {
            String previous = "✓ " + game.getTitle() + " (Seviye " + level + "): "
                    + game.getScoreText() + " · " + outcome;
            openGame(dailyIndex, highestLevel(dailyIndex), previous);
        } else {
            dailyMode = false;
            showScreen(new ResultPanel(dailyResults.clone(), this::onDailyTraining, this::showMenu));
        }
    }

    private int highestLevel(int gameIndex) {
        BrainGame game = games[gameIndex];
        return progress.getHighestUnlockedLevel(game.getId(), game.getLevelCount());
    }
}
