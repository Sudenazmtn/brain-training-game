package braintraining.games.colorsequence;

/**
 * Renk Sırası'nın bir seviyedeki ayarları. Tüm değerler seviye numarasından hesaplanır;
 * seviye eklemek ya da dengeyi değiştirmek için yalnızca bu sınıf düzenlenir.
 *
 * @param padCount        kare sayısı (4, 6 ya da 9)
 * @param baseStepDelayMs bir karenin yanık kaldığı süre (ms)
 * @param targetRounds    seviyeyi geçmek için ulaşılması gereken tur
 * @param speedsUp        her turda biraz daha hızlanır mı
 * @param reversed        dizi tersten mi tekrarlanır
 */
record LevelSettings(int padCount, int baseStepDelayMs, int targetRounds,
                     boolean speedsUp, boolean reversed) {

    static final int LEVEL_COUNT = 10;

    private static final int SLOWEST_DELAY_MS = 750;
    private static final int FASTEST_DELAY_MS = 300;
    private static final int DELAY_STEP_PER_LEVEL_MS = 50;
    private static final int SPEED_UP_PER_ROUND_MS = 15;
    private static final int MIN_DELAY_MS = 200;

    static LevelSettings forLevel(int level) {
        int padCount = level <= 3 ? 4 : (level <= 8 ? 6 : 9);
        int delay = Math.max(FASTEST_DELAY_MS, SLOWEST_DELAY_MS - level * DELAY_STEP_PER_LEVEL_MS);
        int target = 3 + level;
        boolean speedsUp = level >= 7;
        boolean reversed = level >= 9;
        return new LevelSettings(padCount, delay, target, speedsUp, reversed);
    }

    /** Bu turda bir karenin yanık kalacağı süre. Hızlanan seviyelerde tur ilerledikçe azalır. */
    int stepDelayForRound(int round) {
        if (!speedsUp) {
            return baseStepDelayMs;
        }
        return Math.max(MIN_DELAY_MS, baseStepDelayMs - (round - 1) * SPEED_UP_PER_ROUND_MS);
    }

    int columns() {
        return padCount == 4 ? 2 : 3;
    }

    int rows() {
        return (padCount + columns() - 1) / columns();
    }
}
