package braintraining.games.watersort;

/**
 * Şişe Bulmacası oyununun seviye ayarları. Her satır bir seviye; dengeyi değiştirmek
 * ya da seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param colors       renk (dolu şişe) sayısı
 * @param emptyBottles başlangıçta boş olan şişe sayısı
 * @param capacity     bir şişeye kaç katman sığdığı
 * @param hidden       en üstteki hariç katmanlar "?" olarak gizli mi
 * @param moveLimit    hamle sınırı var mı (sınır = en kısa çözüm + {@link #MOVE_LIMIT_SLACK})
 * @param undoCount    kaç kez geri alma hakkı olduğu
 */
record LevelSettings(int colors, int emptyBottles, int capacity, boolean hidden,
                     boolean moveLimit, int undoCount) {

    /** Hamle sınırlı seviyelerde en kısa çözüme eklenen pay. */
    static final int MOVE_LIMIT_SLACK = 5;

    private static final boolean NO = false;
    private static final boolean YES = true;

    private static final LevelSettings[] LEVELS = {
        //                renk boş  kapasite gizli hamle-sınırı geri-al
        new LevelSettings(3,   2,   4,       NO,   NO,          5),   //  1 tanışma
        new LevelSettings(4,   2,   4,       NO,   NO,          5),   //  2
        new LevelSettings(5,   2,   4,       NO,   NO,          5),   //  3
        new LevelSettings(6,   2,   4,       NO,   NO,          5),   //  4
        new LevelSettings(5,   2,   4,       NO,   YES,         3),   //  5 hamle sınırı
        new LevelSettings(7,   2,   4,       NO,   NO,          5),   //  6
        new LevelSettings(5,   2,   4,       YES,  NO,          5),   //  7 gizli katmanlar
        new LevelSettings(4,   1,   4,       NO,   NO,          5),   //  8 tek boş şişe
        new LevelSettings(5,   2,   5,       NO,   NO,          5),   //  9 uzun şişeler
        new LevelSettings(8,   2,   4,       NO,   NO,          3),   // 10
        new LevelSettings(7,   2,   4,       YES,  NO,          3),   // 11
        new LevelSettings(7,   2,   4,       NO,   YES,         3),   // 12
        new LevelSettings(6,   2,   5,       YES,  NO,          3),   // 13
        new LevelSettings(9,   2,   4,       NO,   YES,         2),   // 14
        new LevelSettings(8,   2,   4,       YES,  YES,         0),   // 15 hepsi bir arada
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }

    int bottleCount() {
        return colors + emptyBottles;
    }
}
