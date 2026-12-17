package braintraining.games.rotation;

import java.util.Random;

/**
 * Zihinden Döndürme'nin seviye ayarları. Her satır bir seviye; dengeyi değiştirmek
 * ya da seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param cells       şeklin kaç kareden oluştuğu (fazlası daha zor)
 * @param angles      hangi açılarla döndürüldüğü
 * @param bothRotated örnek şekil de döndürülmüş mü (düz durmaz)
 * @param choice      "Hangisi aynı?" modu: 3 seçenekten biri aynı, ikisi ayna
 * @param target      seviyeyi geçmek için gereken doğru sayısı
 * @param penalty     yanlış cevap süreden düşer mi
 * @param flashMs     şekillerin ekranda kalma süresi; 0 ise cevap verilene kadar görünür
 */
record LevelSettings(int cells, AngleSet angles, boolean bothRotated, boolean choice,
                     int target, boolean penalty, int flashMs) {

    static final int DURATION_MS = 45_000;
    static final int PENALTY_MS = 2_000;
    static final double MIN_ACCURACY = 0.8;

    /** Döndürme açılarının kümesi. */
    enum AngleSet {
        /** Yalnızca dik açılar: 0°, 90°, 180°, 270°. */
        RIGHT(90),
        /** 45°'nin katları. */
        STEP_45(45),
        /** Herhangi bir açı (15°'lik adımlarla). */
        ANY(15);

        private final int step;

        AngleSet(int step) {
            this.step = step;
        }

        int randomAngle(Random random) {
            return random.nextInt(360 / step) * step;
        }
    }

    private static final boolean NO = false;
    private static final boolean YES = true;

    private static final LevelSettings[] LEVELS = {
        //                kare açılar           ikisi-dönük seçmeli hedef ceza flaş
        new LevelSettings(4,  AngleSet.RIGHT,   NO,  NO,  8,  NO,  0),      //  1 tanışma
        new LevelSettings(5,  AngleSet.RIGHT,   NO,  NO,  9,  NO,  0),      //  2
        new LevelSettings(5,  AngleSet.RIGHT,   NO,  NO,  10, YES, 0),      //  3 ceza
        new LevelSettings(5,  AngleSet.STEP_45, NO,  NO,  9,  NO,  0),      //  4 45°
        new LevelSettings(6,  AngleSet.STEP_45, NO,  NO,  9,  YES, 0),      //  5
        new LevelSettings(6,  AngleSet.ANY,     NO,  NO,  9,  YES, 0),      //  6 her açı
        new LevelSettings(6,  AngleSet.ANY,     YES, NO,  9,  YES, 0),      //  7 örnek de dönük
        new LevelSettings(5,  AngleSet.RIGHT,   NO,  YES, 7,  NO,  0),      //  8 hangisi aynı?
        new LevelSettings(7,  AngleSet.ANY,     NO,  NO,  9,  YES, 0),      //  9
        new LevelSettings(6,  AngleSet.STEP_45, NO,  YES, 7,  YES, 0),      // 10
        new LevelSettings(6,  AngleSet.ANY,     NO,  NO,  8,  YES, 1500),   // 11 kısa görünüm
        new LevelSettings(7,  AngleSet.ANY,     YES, NO,  9,  YES, 0),      // 12
        new LevelSettings(7,  AngleSet.ANY,     YES, YES, 7,  YES, 0),      // 13
        new LevelSettings(8,  AngleSet.ANY,     NO,  NO,  8,  YES, 1200),   // 14
        new LevelSettings(8,  AngleSet.ANY,     YES, YES, 6,  YES, 1500),   // 15 hepsi bir arada
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }
}
