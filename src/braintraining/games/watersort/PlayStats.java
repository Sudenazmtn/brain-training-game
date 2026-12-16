package braintraining.games.watersort;

/**
 * Bir denemenin planlama istatistikleri.
 *
 * Psikolojide benzer bulmacalarla (ör. Londra Kulesi testi) planlama becerisi
 * ölçülürken en çok bakılan şeyler: ilk hamleden önce ne kadar düşünüldüğü,
 * toplam hamle sayısının en kısa çözüme yakınlığı ve kaç kez geri dönüldüğü.
 */
final class PlayStats {

    private final long startNanos = System.nanoTime();
    private long firstMoveNanos = -1;
    private long endNanos = -1;
    private int undos;

    void recordMove() {
        if (firstMoveNanos < 0) {
            firstMoveNanos = System.nanoTime();
        }
    }

    void recordUndo() {
        undos++;
    }

    void finish() {
        if (endNanos < 0) {
            endNanos = System.nanoTime();
        }
    }

    int getUndos() {
        return undos;
    }

    /** İlk dökmeden önce geçen süre (saniye). Hiç hamle yapılmadıysa toplam süre. */
    double thinkingSeconds() {
        long until = firstMoveNanos >= 0 ? firstMoveNanos : end();
        return (until - startNanos) / 1e9;
    }

    double totalSeconds() {
        return (end() - startNanos) / 1e9;
    }

    private long end() {
        return endNanos >= 0 ? endNanos : System.nanoTime();
    }

    /** "6,2 sn" ya da "1 dk 12 sn" biçiminde süre. */
    static String formatSeconds(double seconds) {
        if (seconds < 60) {
            return String.format("%.1f sn", seconds).replace('.', ',');
        }
        int whole = (int) Math.round(seconds);
        return whole / 60 + " dk " + whole % 60 + " sn";
    }

    /** Oyuncunun planlama alışkanlığına göre kısa bir geri bildirim. */
    String advice(boolean solved, int moves, int shortest) {
        if (!solved) {
            return "Bir dahakine başlamadan önce birkaç hamle ilerisini düşünmeyi dene.";
        }
        if (moves <= shortest + 1) {
            return "Neredeyse en kısa çözüm! Planlaman çok iyi.";
        }
        if (thinkingSeconds() >= 5) {
            return "Önce düşünüp sonra başladın; bu iyi bir planlama alışkanlığı.";
        }
        if (undos >= 3) {
            return "Çok geri aldın. Başlamadan önce biraz düşünmek hamleleri azaltır.";
        }
        return "Başlamadan önce birkaç saniye düşünmek daha kısa bir çözüm bulmanı sağlar.";
    }
}
