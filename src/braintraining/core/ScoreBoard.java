package braintraining.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Her oyunun her seviyesindeki en iyi skoru bu bilgisayarda saklar.
 *
 * {@link ProgressStore} yıldızları, bu sınıf ise skorun kendisini ("12,4 sn", "18 hamle")
 * tutar. Günlük antrenmanın sonunda "En iyi" ve "Yeni rekor!" yazıları buradan gelir.
 * Her oyuncunun ayrı bir dosyası vardır.
 */
public class ScoreBoard {

    private Path file;
    private final Properties properties = new Properties();

    public ScoreBoard() {
        this(guestFile());
    }

    public ScoreBoard(Path file) {
        this.file = file.toAbsolutePath();
        load();
    }

    /** Başka bir oyuncunun skorlarına geçer. */
    public void switchTo(Path newFile) {
        file = newFile.toAbsolutePath();
        properties.clear();
        load();
    }

    /** Misafir oyuncunun skor dosyası. */
    public static Path guestFile() {
        return ProgressStore.dataFolder().resolve("scores.properties");
    }

    /** Giriş yapmış bir oyuncunun skor dosyası. */
    public static Path playerFile(String playerId) {
        return ProgressStore.dataFolder().resolve("scores-" + playerId.replaceAll("[^A-Za-z0-9-]", "") + ".properties");
    }

    private void load() {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("Skorlar okunamadı: " + e.getMessage());
            }
        }
    }

    /**
     * Biten oyunun skorunu değerlendirir; önceki en iyiden daha iyiyse kaydeder.
     * Geçilemeyen seviyelerin skoru sayılmaz.
     *
     * @return yeni bir rekor kırıldıysa {@code true}
     */
    public boolean submit(BrainGame game, int level) {
        if (game.getStars() <= 0 || !game.isAvailable()) {
            return false;
        }
        String key = key(game, level);
        int score = game.getScore();
        String old = properties.getProperty(key + ".score");
        if (old != null) {
            try {
                int best = Integer.parseInt(old.trim());
                if (game.isLowerScoreBetter() ? score >= best : score <= best) {
                    return false;
                }
            } catch (NumberFormatException ignored) {
                // kayıt bozuksa yeni skor onun yerine yazılır
            }
        }
        properties.setProperty(key + ".score", String.valueOf(score));
        properties.setProperty(key + ".text", game.getScoreText());
        save();
        return true;
    }

    /** Bir seviyedeki en iyi skorun yazısı; henüz yoksa "—". */
    public String getBestText(BrainGame game, int level) {
        return properties.getProperty(key(game, level) + ".text", "—");
    }

    private static String key(BrainGame game, int level) {
        return game.getId() + ".level." + level;
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, "Beyin Antrenmani en iyi skorlar");
            }
        } catch (IOException e) {
            System.err.println("Skorlar kaydedilemedi: " + e.getMessage());
        }
    }
}
