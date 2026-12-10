package braintraining.games.colorsequence;

/**
 * Renk Sırası'nın seviye ayarları. Her satır bir seviye; dengeyi değiştirmek ya da
 * seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param padCount        kare sayısı (4, 6 ya da 9)
 * @param baseStepDelayMs bir karenin yanık kaldığı / notanın sürdüğü zaman (ms)
 * @param targetRounds    seviyeyi geçmek için ulaşılması gereken tur
 * @param speedsUp        her turda biraz daha hızlanır mı
 * @param reversed        dizi tersten mi tekrarlanır
 * @param soundOnly       kareler yanmaz, dizi yalnızca notalarla verilir
 * @param shufflesPads    dizi gösterildikten sonra karelerin yeri karışır
 */
record LevelSettings(int padCount, int baseStepDelayMs, int targetRounds,
                     boolean speedsUp, boolean reversed, boolean soundOnly, boolean shufflesPads) {

    private static final int SPEED_UP_PER_ROUND_MS = 15;
    private static final int MIN_DELAY_MS = 200;

    private static final boolean NO = false;
    private static final boolean YES = true;

    private static final LevelSettings[] LEVELS = {
        //                kare  hız  hedef hızlanır tersten sadeceSes karışır
        new LevelSettings(4,    700,  4,   NO,      NO,     NO,       NO),   //  1
        new LevelSettings(4,    650,  5,   NO,      NO,     NO,       NO),   //  2
        new LevelSettings(4,    600,  6,   NO,      NO,     NO,       NO),   //  3
        new LevelSettings(6,    550,  7,   NO,      NO,     NO,       NO),   //  4
        new LevelSettings(6,    500,  8,   NO,      NO,     NO,       NO),   //  5
        new LevelSettings(6,    450,  9,   NO,      NO,     NO,       NO),   //  6
        new LevelSettings(6,    400, 10,   YES,     NO,     NO,       NO),   //  7
        new LevelSettings(6,    350, 11,   YES,     NO,     NO,       NO),   //  8
        new LevelSettings(9,    300, 12,   YES,     YES,    NO,       NO),   //  9
        new LevelSettings(9,    300, 13,   YES,     YES,    NO,       NO),   // 10
        new LevelSettings(6,    500,  7,   NO,      NO,     NO,       YES),  // 11 karışan kareler
        new LevelSettings(4,    650,  4,   NO,      NO,     YES,      NO),   // 12 sadece ses
        new LevelSettings(4,    550,  5,   NO,      NO,     YES,      NO),   // 13 sadece ses, daha hızlı
        new LevelSettings(6,    600,  5,   NO,      NO,     YES,      NO),   // 14 sadece ses, 6 kare
        new LevelSettings(4,    650,  4,   NO,      YES,    YES,      NO),   // 15 sadece ses + tersten
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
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
