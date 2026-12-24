package braintraining.data;

import braintraining.data.Records.GameStat;
import braintraining.data.Records.LeaderboardEntry;
import braintraining.data.Records.LevelStars;
import braintraining.data.Records.Play;
import braintraining.data.Records.Player;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Oyuncu hesabı: giriş, kayıt, çıkış ve oyuncunun verileri.
 *
 * Ekranlar veritabanını bilmez; yalnızca bu sınıfın metotlarını çağırır
 * ("veritabanı katmanı"). Metotlar internete bağlandığı için birkaç saniye
 * sürebilir; ekranlar bunları arka planda çağırır (bkz. {@code ui.Background}).
 *
 * Giriş yapan oyuncunun bilgisi bilgisayarda küçük bir dosyada
 * ({@code session.properties}) saklanır; böylece oyun bir dahaki açılışta
 * yeniden giriş istemez. Misafir oyuncunun hesabı yoktur, verileri yalnızca
 * bilgisayarda kalır.
 */
public class Account {

    private final CloudApi api;
    private final Path sessionFile;
    private volatile Player current;

    /**
     * @param api         veritabanı bağlantısı
     * @param sessionFile oturum bilgisinin saklanacağı dosya
     */
    public Account(CloudApi api, Path sessionFile) {
        this.api = api;
        this.sessionFile = sessionFile;
    }

    /** Giriş yapmış oyuncu; misafirse {@code null}. */
    public Player current() {
        return current;
    }

    public boolean isGuest() {
        return current == null;
    }

    // ------------------------------------------------------------------ giriş, kayıt, çıkış

    /** Yeni profil açar ve giriş yapar. Şifre en az 6 karakter olmalıdır (veritabanı kontrol eder). */
    public Player register(String name, String password, String color) throws CloudException {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("p_name", name);
        params.put("p_password", password);
        params.put("p_color", color);
        return startSession(api.call("register_player", params));
    }

    public Player login(String name, String password) throws CloudException {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("p_name", name);
        params.put("p_password", password);
        return startSession(api.call("login_player", params));
    }

    /** Çıkış yapar. Sunucuya ulaşılamasa bile bilgisayardaki oturum silinir. */
    public void logout() {
        Player player = current;
        current = null;
        try {
            Files.deleteIfExists(sessionFile);
        } catch (IOException ignored) {
            // silinemezse bir dahaki açılışta yine giriş yapılmış görünür; zararsız
        }
        if (player != null) {
            try {
                api.call("logout_player", Map.of("p_token", player.token()));
            } catch (CloudException ignored) {
                // oturum sunucuda kalırsa da bir sakıncası yok
            }
        }
    }

    /** Bilgisayarda kayıtlı bir oturum varsa onu geri yükler (internete bağlanmaz). */
    public Player restoreSession() {
        if (!Files.exists(sessionFile)) {
            return null;
        }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(sessionFile)) {
            p.load(reader);
        } catch (IOException e) {
            return null;
        }
        String token = p.getProperty("token");
        String id = p.getProperty("id");
        if (token == null || id == null) {
            return null;
        }
        current = new Player(id, p.getProperty("name", "Oyuncu"), p.getProperty("color", "#185FA5"), token);
        return current;
    }

    private Player startSession(Object response) throws CloudException {
        if (!(response instanceof Map<?, ?> map)) {
            throw new CloudException("Sunucudan beklenmeyen bir cevap geldi.");
        }
        // Yanlış şifrede veritabanı hata fırlatmaz, {"error": "..."} döndürür
        // (fırlatsaydı yanlış deneme sayacı da geri alınırdı).
        if (map.get("error") instanceof String error) {
            throw new CloudException(error);
        }
        current = new Player(str(map, "id"), str(map, "name"), str(map, "color"), str(map, "token"));
        saveSession(current);
        return current;
    }

    private void saveSession(Player player) {
        Properties p = new Properties();
        p.setProperty("id", player.id());
        p.setProperty("name", player.name());
        p.setProperty("color", player.color());
        p.setProperty("token", player.token());
        try {
            Files.createDirectories(sessionFile.getParent());
            try (Writer writer = Files.newBufferedWriter(sessionFile)) {
                p.store(writer, "Beyin Antrenmani oturum");
            }
        } catch (IOException e) {
            System.err.println("Oturum kaydedilemedi: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ oyun verileri

    /** Bir seviyenin sonucunu veritabanına yazar. Misafirse hiçbir şey yapmaz. */
    public void recordPlay(String gameId, int level, int score, String scoreText, int stars, long durationMs)
            throws CloudException {
        Player player = current;
        if (player == null) {
            return;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("p_token", player.token());
        params.put("p_game", gameId);
        params.put("p_level", level);
        params.put("p_score", Math.max(0, score));
        params.put("p_score_text", scoreText);
        params.put("p_stars", stars);
        params.put("p_duration_ms", (int) Math.min(Integer.MAX_VALUE, Math.max(0, durationMs)));
        api.call("record_play", params);
    }

    /** Oyuncunun her seviyedeki en iyi yıldızı. */
    public List<LevelStars> progress() throws CloudException {
        List<LevelStars> result = new ArrayList<>();
        for (Map<?, ?> row : rows(api.call("get_progress", tokenParam()))) {
            result.add(new LevelStars(str(row, "game_id"), num(row, "level"), num(row, "stars")));
        }
        return result;
    }

    /** Oyun başına özet. */
    public List<GameStat> stats() throws CloudException {
        List<GameStat> result = new ArrayList<>();
        for (Map<?, ?> row : rows(api.call("get_player_stats", tokenParam()))) {
            result.add(new GameStat(str(row, "game_id"), num(row, "plays"), lng(row, "total_ms"),
                    num(row, "stars"), num(row, "best_level"), time(row, "last_played")));
        }
        return result;
    }

    /** Son oynayışlar, en yeni önce. */
    public List<Play> recentPlays(int limit) throws CloudException {
        Map<String, Object> params = tokenParam();
        params.put("p_limit", limit);
        List<Play> result = new ArrayList<>();
        for (Map<?, ?> row : rows(api.call("get_recent_plays", params))) {
            result.add(new Play(str(row, "game_id"), num(row, "level"), num(row, "score"),
                    str(row, "score_text"), num(row, "stars"), num(row, "duration_ms"), time(row, "played_at")));
        }
        return result;
    }

    /**
     * Sıralama tablosu.
     *
     * @param gameId bir oyunun kimliği; {@code null} ise bütün oyunların toplamı
     */
    public List<LeaderboardEntry> leaderboard(String gameId) throws CloudException {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("p_game", gameId);
        params.put("p_limit", 20);
        List<LeaderboardEntry> result = new ArrayList<>();
        for (Map<?, ?> row : rows(api.call("get_leaderboard", params))) {
            result.add(new LeaderboardEntry(num(row, "rank"), str(row, "name"), str(row, "color"),
                    num(row, "stars"), num(row, "best_level"), lng(row, "total_ms")));
        }
        return result;
    }

    // ------------------------------------------------------------------ yardımcılar

    private Map<String, Object> tokenParam() throws CloudException {
        Player player = current;
        if (player == null) {
            throw new CloudException("Bunun için giriş yapmalısın.");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("p_token", player.token());
        return params;
    }

    /** Fonksiyonun döndürdüğü tabloyu satır listesine çevirir. */
    private static List<Map<?, ?>> rows(Object response) {
        List<Map<?, ?>> rows = new ArrayList<>();
        if (response instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    rows.add(map);
                }
            }
        }
        return rows;
    }

    private static String str(Map<?, ?> row, String key) {
        Object value = row.get(key);
        return value == null ? "" : value.toString();
    }

    private static int num(Map<?, ?> row, String key) {
        return (int) lng(row, key);
    }

    private static long lng(Map<?, ?> row, String key) {
        return row.get(key) instanceof Number n ? n.longValue() : 0;
    }

    private static Instant time(Map<?, ?> row, String key) {
        try {
            return row.get(key) instanceof String s ? OffsetDateTime.parse(s).toInstant() : null;
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
