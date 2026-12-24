package braintraining.games.maze;

/**
 * Gizli Labirent'in seviye ayarları. Her satır bir seviye; dengeyi değiştirmek
 * ya da seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param size        labirentin kenar uzunluğu (hücre)
 * @param preview     ezberleme sırasında ne gösterildiği
 * @param previewMs   ezberleme süresi (0: süre yok, oyuncu hazır olunca başlar);
 *                    TRACE'te yolun her adımının çizilme süresi
 * @param walls       yürürken duvarların ne kadarının göründüğü
 * @param maxTurns    yolda en çok kaç dönüş olabileceği; az dönüşlü yolu hatırlamak kolaydır
 * @param mazes       seviyedeki labirent sayısı
 * @param checkpoints çıkıştan önce toplanması gereken yıldız sayısı
 * @param reversed    sağ ve sol tuşları yer değiştirir
 * @param rotated     yürürken labirent döndürülmüş görünür (90°, 180° ya da 270°)
 * @param lives       kaç kez duvara çarpılabileceği
 * @param hints       seviye boyunca kaç kez ipucu alınabileceği; zor seviyelerde daha çok
 */
record LevelSettings(int size, Preview preview, int previewMs, Walls walls, int maxTurns, int mazes, int checkpoints,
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

    /** Yürürken duvarların görünürlüğü: kolaydan zora. */
    enum Walls {
        /** Bütün duvarlar silik görünür; yalnızca yol kaybolur. */
        ALL,
        /** Yalnızca geçilen hücrelerin duvarları silik görünür. */
        NEAR,
        /** Duvarlar görünmez. */
        HIDDEN
    }

    private static final boolean NO = false;
    private static final boolean YES = true;

    private static final LevelSettings[] LEVELS = {
        //                boyut gösterim         süre   duvarlar      dönüş labirent yıldız ters dönük can ipucu
        new LevelSettings(4, Preview.PATH,      0, Walls.ALL,     3, 1, 0, NO,  NO,  5, 3),   //  1 tanışma: süre yok, duvarlar görünür
        new LevelSettings(4, Preview.PATH,      0, Walls.NEAR,    4, 2, 0, NO,  NO,  5, 3),   //  2 yalnızca yakındaki duvarlar
        new LevelSettings(5, Preview.PATH,      0, Walls.NEAR,    5, 2, 0, NO,  NO,  5, 3),   //  3
        new LevelSettings(5, Preview.PATH,  10000, Walls.NEAR,    6, 2, 0, NO,  NO,  5, 3),   //  4 süre başlıyor
        new LevelSettings(4, Preview.PATH,  10000, Walls.HIDDEN,  4, 2, 0, NO,  NO,  5, 3),   //  5 duvarlar artık görünmez
        new LevelSettings(5, Preview.PATH,  10000, Walls.HIDDEN,  5, 2, 0, NO,  NO,  4, 3),   //  6
        new LevelSettings(5, Preview.PATH,  10000, Walls.NEAR,    8, 2, 1, NO,  NO,  4, 2),   //  7 yıldız topla
        new LevelSettings(5, Preview.WALLS, 12000, Walls.NEAR,    7, 2, 0, NO,  NO,  4, 2),   //  8 yolu kendin bul
        new LevelSettings(6, Preview.PATH,  10000, Walls.HIDDEN,  7, 2, 0, NO,  NO,  4, 2),   //  9
        new LevelSettings(5, Preview.TRACE,   400, Walls.HIDDEN,  6, 2, 0, NO,  NO,  4, 2),   // 10 yol bir kez çizilir
        new LevelSettings(5, Preview.PATH,  10000, Walls.NEAR,    6, 2, 0, YES, NO,  4, 2),   // 11 ters kontroller
        new LevelSettings(5, Preview.PATH,  10000, Walls.NEAR,    6, 2, 0, NO,  YES, 4, 2),   // 12 dönük labirent
        new LevelSettings(6, Preview.PATH,  10000, Walls.HIDDEN, 10, 2, 1, NO,  NO,  4, 3),   // 13
        new LevelSettings(6, Preview.WALLS, 12000, Walls.HIDDEN,  9, 2, 0, NO,  NO,  4, 3),   // 14
        new LevelSettings(7, Preview.PATH,  10000, Walls.HIDDEN, 14, 2, 2, NO,  YES, 4, 3),   // 15 hepsi bir arada
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }
}
