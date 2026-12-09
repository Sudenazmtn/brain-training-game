package braintraining.core;

/**
 * Puandan yıldız hesaplayan ortak kural, böylece bütün oyunlarda aynı mantık geçerli olur.
 *
 * <pre>
 *   puan &lt; hedef        → 0 yıldız (seviye geçilemedi)
 *   puan ≥ hedef        → 1 yıldız
 *   puan ≥ hedef + 2    → 2 yıldız
 *   puan ≥ hedef + 4    → 3 yıldız
 * </pre>
 *
 * Süre gibi "düşük olanın iyi olduğu" puanlarda oyun kendi kuralını yazabilir.
 */
public final class Stars {

    public static final int MAX = 3;

    private static final int TWO_STAR_BONUS = 2;
    private static final int THREE_STAR_BONUS = 4;

    private Stars() {
    }

    public static int forScore(int score, int target) {
        if (score >= target + THREE_STAR_BONUS) {
            return 3;
        }
        if (score >= target + TWO_STAR_BONUS) {
            return 2;
        }
        if (score >= target) {
            return 1;
        }
        return 0;
    }
}
