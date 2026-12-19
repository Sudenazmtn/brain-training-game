package braintraining.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Oyuncunun ilerlemesini (her seviyede kazanılan en iyi yıldız sayısını) saklar.
 *
 * Kayıt, kullanıcının ev klasöründeki {@code .brain-training/progress.properties}
 * dosyasında tutulur; program kapanınca kaybolmaz.
 * Örnek satır: {@code ColorSequenceGame.level.4=2}
 *
 * Kayıt dosyasının yeri {@code braintraining.progressFile} sistem özelliğiyle
 * değiştirilebilir. Web sürümü bunu tarayıcının kalıcı klasörüne
 * ({@code /files/}) yönlendirir; böylece ilerleme sayfa kapanınca da kalır.
 */
public class ProgressStore {

    /** Kayıt dosyasının yerini değiştiren sistem özelliğinin adı. */
    public static final String FILE_PROPERTY = "braintraining.progressFile";

    private static final Path DEFAULT_FILE = defaultFile();

    private Path file;
    private final Properties properties = new Properties();

    public ProgressStore() {
        this(DEFAULT_FILE);
    }

    public ProgressStore(Path file) {
        this.file = file;
        load();
    }

    /** Kayıt dosyalarının bulunduğu klasör (oturum dosyası da buraya yazılır). */
    public static Path dataFolder() {
        return DEFAULT_FILE.getParent();
    }

    /** Misafir oyuncunun kayıt dosyası. */
    public static Path guestFile() {
        return DEFAULT_FILE;
    }

    /** Giriş yapmış bir oyuncunun bu bilgisayardaki kayıt dosyası. */
    public static Path playerFile(String playerId) {
        return dataFolder().resolve("progress-" + playerId.replaceAll("[^A-Za-z0-9-]", "") + ".properties");
    }

    /** Başka bir oyuncunun kaydına geçer: eski kayıt bellekten silinir, yenisi okunur. */
    public void switchTo(Path newFile) {
        file = newFile;
        properties.clear();
        load();
    }

    /**
     * Veritabanından gelen sonuçları kayda ekler. Her seviyede daha iyi olan sonuç kalır;
     * böylece başka bilgisayarda kazanılan yıldızlar da görünür.
     */
    public void mergeBest(String gameId, int level, int stars) {
        if (stars > getStars(gameId, level)) {
            properties.setProperty(key(gameId, level), String.valueOf(stars));
        }
    }

    /** {@link #mergeBest} ile yapılan değişiklikleri dosyaya yazar. */
    public void saveNow() {
        save();
    }

    private static Path defaultFile() {
        String custom = System.getProperty(FILE_PROPERTY);
        if (custom != null && !custom.isBlank()) {
            return Paths.get(custom);
        }
        return Paths.get(System.getProperty("user.home"), ".brain-training", "progress.properties");
    }

    /** Seviyede kazanılmış en iyi yıldız sayısı (hiç geçilmediyse 0). */
    public int getStars(String gameId, int level) {
        String value = properties.getProperty(key(gameId, level));
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** İlk seviye her zaman açıktır; diğerleri bir önceki seviye geçilince açılır. */
    public boolean isUnlocked(String gameId, int level) {
        return level == 1 || getStars(gameId, level - 1) > 0;
    }

    /** Açık olan en yüksek seviye. */
    public int getHighestUnlockedLevel(String gameId, int levelCount) {
        int highest = 1;
        for (int level = 2; level <= levelCount; level++) {
            if (isUnlocked(gameId, level)) {
                highest = level;
            }
        }
        return highest;
    }

    public int getTotalStars(String gameId, int levelCount) {
        int total = 0;
        for (int level = 1; level <= levelCount; level++) {
            total += getStars(gameId, level);
        }
        return total;
    }

    /** Sonucu kaydeder. Daha önce daha çok yıldız alındıysa eski sonuç korunur. */
    public void recordResult(String gameId, int level, int stars) {
        if (stars <= getStars(gameId, level)) {
            return;
        }
        properties.setProperty(key(gameId, level), String.valueOf(stars));
        save();
    }

    // ------------------------------------------------------------------ dosya işlemleri

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            System.err.println("İlerleme kaydı okunamadı: " + e.getMessage());
        }
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, "Beyin Antrenmani ilerleme kaydi");
            }
        } catch (IOException e) {
            System.err.println("İlerleme kaydedilemedi: " + e.getMessage());
        }
    }

    private static String key(String gameId, int level) {
        return gameId + ".level." + level;
    }
}
