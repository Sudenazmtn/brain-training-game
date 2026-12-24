package braintraining.games.maze;

/**
 * Gizli Labirent'in seviye ayarları. Her satır bir seviye; dengeyi değiştirmek
 * ya da seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param size        labirentin kenar uzunluğu (hücre)
 * @param preview     ezberleme sırasında ne gösterildiği
 * @param previewMs   ezberleme süresi; TRACE'te yolun her adımının çizilme süresi
 * @param mazes       seviyedeki labirent sayısı
 * @param checkpoints çıkıştan önce toplanması gereken yıldız sayısı
 * @param reversed    sağ ve sol tuşları yer değiştirir
 * @param rotated     yürürken labirent döndürülmüş görünür (90°, 180° ya da 270°)
 * @param lives       kaç kez duvara çarpılabileceği
 * @param hints       seviye boyunca kaç kez ipucu alınabileceği; zor seviyelerde daha çok
 */
record LevelSettings(int size, Preview preview, int previewMs, int mazes, int checkpoints,
                     boolean reversed, boolean rotated, int lives, int hints) {

    /** Ezberleme aşamasında gösterilen bilgi. */
    enum Preview {
        /** Duvarlar ve çıkışa giden yol birlikte gösterilir. */
        PATH,
        /** Yol bir kez adım adım çizilir. */
        TRACE,
        /** Yalnızca duvarlar gösterilir; yolu oyuncu kendisi bulur. */
        WALLS
    }

    private static final boolean NO = false;
    private static final boolean YES = true;

    private static final LevelSettings[] LEVELS = {
        //                boyut gösterim         süre  labirent yıldız ters dönük can ipucu
        new LevelSettings(5, Preview.PATH,  6000, 2, 0, NO,  NO,  3, 1),   //  1 tanışma
        new LevelSettings(6, Preview.PATH,  6000, 2, 0, NO,  NO,  3, 1),   //  2
        new LevelSettings(7, Preview.PATH,  6000, 2, 0, NO,  NO,  3, 1),   //  3
        new LevelSettings(7, Preview.PATH,  4000, 2, 0, NO,  NO,  3, 1),   //  4 kısa süre
        new LevelSettings(8, Preview.PATH,  6000, 2, 1, NO,  NO,  3, 2),   //  5 yıldız topla
        new LevelSettings(6, Preview.WALLS, 7000, 2, 0, NO,  NO,  3, 2),   //  6 yolu kendin bul
        new LevelSettings(7, Preview.TRACE,  300, 2, 0, NO,  NO,  3, 2),   //  7 yol bir kez çizilir
        new LevelSettings(8, Preview.PATH,  6000, 2, 2, NO,  NO,  3, 2),   //  8 iki yıldız
        new LevelSettings(7, Preview.PATH,  5000, 2, 0, YES, NO,  3, 2),   //  9 ters kontroller
        new LevelSettings(7, Preview.WALLS, 8000, 2, 1, NO,  NO,  3, 2),   // 10
        new LevelSettings(6, Preview.PATH,  6000, 2, 0, NO,  YES, 3, 3),   // 11 dönük labirent
        new LevelSettings(9, Preview.PATH,  5000, 2, 2, NO,  NO,  4, 3),   // 12
        new LevelSettings(8, Preview.TRACE,  250, 2, 1, NO,  NO,  3, 3),   // 13
        new LevelSettings(7, Preview.PATH,  6000, 2, 1, YES, YES, 4, 3),   // 14
        new LevelSettings(8, Preview.WALLS, 9000, 2, 2, NO,  YES, 4, 3),   // 15 hepsi bir arada
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }
}
