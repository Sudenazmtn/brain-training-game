package braintraining.games.numberhunt;

/**
 * Sayı Avı'nın seviye ayarları. Her satır bir seviye.
 *
 * @param count         ızgaradaki sayı adedi
 * @param targetSeconds seviyeyi geçmek için en uzun süre
 */
record LevelSettings(int count, int targetSeconds) {

    private static final LevelSettings[] LEVELS = {
        new LevelSettings(9, 15),  new LevelSettings(9, 12),  new LevelSettings(9, 10),
        new LevelSettings(16, 18), new LevelSettings(16, 15), new LevelSettings(16, 12),
        new LevelSettings(25, 35), new LevelSettings(25, 30),
        new LevelSettings(36, 55), new LevelSettings(36, 48)
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        return LEVELS[Math.max(1, Math.min(level, LEVEL_COUNT)) - 1];
    }

    int columns() {
        return (int) Math.ceil(Math.sqrt(count));
    }

    int rows() {
        return (count + columns() - 1) / columns();
    }

    /** Hedef sürenin en çok %80'inde bitirene 3, %90'ında 2, hedefin içinde bitirene 1 yıldız. */
    int starsFor(long millis) {
        double ratio = millis / (targetSeconds * 1000.0);
        if (ratio <= 0.80) {
            return 3;
        }
        if (ratio <= 0.90) {
            return 2;
        }
        if (ratio <= 1.00) {
            return 1;
        }
        return 0;
    }
}
