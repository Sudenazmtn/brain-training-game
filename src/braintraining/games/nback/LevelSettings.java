package braintraining.games.nback;

/**
 * N-Geri'nin seviye ayarları. Her satır bir seviye; dengeyi değiştirmek ya da
 * seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param n      kaç adım geriyle karşılaştırılacağı (1, 2, 3, 4)
 * @param mode   takip edilen bilgi: yer, ses ya da ikisi birden
 * @param trials adım sayısı
 * @param stepMs iki adım arasındaki süre
 */
record LevelSettings(int n, Mode mode, int trials, int stepMs) {

    /** Hangi bilginin takip edildiği. */
    enum Mode {
        /** Yalnızca yanan karenin yeri. */
        POSITION,
        /** Yalnızca çalan nota. */
        SOUND,
        /** Yer ve nota birlikte (çift N-Geri). */
        DUAL;

        boolean usesPosition() {
            return this != SOUND;
        }

        boolean usesSound() {
            return this != POSITION;
        }
    }

    /** Eşleşme oranı: adımların yaklaşık %30'unda N adım önceyle aynı şey gelir. */
    static final double MATCH_CHANCE = 0.3;

    /** Puan eşikleri (%): 1, 2 ve 3 yıldız. */
    static final int ONE_STAR = 60;
    static final int TWO_STARS = 75;
    static final int THREE_STARS = 90;

    private static final LevelSettings[] LEVELS = {
        //                n  takip           adım hız(ms)
        new LevelSettings(1, Mode.POSITION, 20, 2500),   //  1 tanışma
        new LevelSettings(1, Mode.POSITION, 24, 2100),   //  2
        new LevelSettings(2, Mode.POSITION, 22, 2800),   //  3 2-geri
        new LevelSettings(2, Mode.POSITION, 24, 2400),   //  4
        new LevelSettings(1, Mode.SOUND,    20, 2500),   //  5 yalnızca ses
        new LevelSettings(2, Mode.SOUND,    22, 2800),   //  6
        new LevelSettings(1, Mode.DUAL,     20, 2800),   //  7 çift: yer + ses
        new LevelSettings(2, Mode.POSITION, 26, 2000),   //  8 hızlı
        new LevelSettings(2, Mode.DUAL,     22, 3000),   //  9
        new LevelSettings(3, Mode.POSITION, 24, 2800),   // 10 3-geri
        new LevelSettings(2, Mode.DUAL,     26, 2500),   // 11
        new LevelSettings(3, Mode.POSITION, 26, 2300),   // 12
        new LevelSettings(3, Mode.SOUND,    24, 2800),   // 13
        new LevelSettings(3, Mode.DUAL,     24, 3000),   // 14
        new LevelSettings(4, Mode.POSITION, 26, 2800),   // 15 4-geri
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }
}
