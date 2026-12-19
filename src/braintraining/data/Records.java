package braintraining.data;

import java.time.Instant;

/**
 * Veritabanından gelen satırların Java karşılıkları. Hepsi değiştirilemeyen
 * {@code record}'lardır; yalnızca veri taşırlar.
 */
public final class Records {

    private Records() {
    }

    /** Giriş yapmış oyuncu. {@code token} sunucudaki oturumun anahtarıdır. */
    public record Player(String id, String name, String color, String token) {
    }

    /** Bir oyunun özeti: kaç kez oynandı, toplam süre, toplam yıldız, geçilen en yüksek seviye. */
    public record GameStat(String gameId, int plays, long totalMs, int stars, int bestLevel, Instant lastPlayed) {
    }

    /** Tek bir oynayış. */
    public record Play(String gameId, int level, int score, String scoreText, int stars, int durationMs,
                       Instant playedAt) {
    }

    /** Sıralama tablosunun bir satırı. */
    public record LeaderboardEntry(int rank, String name, String color, int stars, int bestLevel, long totalMs) {
    }

    /** Bir seviyede kazanılmış en iyi yıldız. */
    public record LevelStars(String gameId, int level, int stars) {
    }
}
