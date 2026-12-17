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
 * @param seconds     seviyenin süresi (saniye); açıklama animasyonu sırasında süre durur
 * @param target      seviyeyi geçmek için gereken doğru sayısı
 * @param penalty     yanlış cevap süreden düşer mi
 * @param flashMs     şekillerin ekranda kalma süresi; 0 ise cevap verilene kadar görünür
 * @param explain     her cevaptan sonra doğru cevap animasyonla gösterilir (öğrenme seviyeleri);
 *                    diğer seviyelerde yalnızca yanlış cevaplardan sonra gösterilir
 */
record LevelSettings(int cells, AngleSet angles, boolean bothRotated, boolean choice,
                     int seconds, int target, boolean penalty, int flashMs, boolean explain) {

    static final int PENALTY_MS = 2_000;
    static final double MIN_ACCURACY = 0.8;

    /** Döndürme açılarının kümesi. */
    enum AngleSet {
        /** Döndürme yok: şekiller aynı yönde durur, yalnızca ayna farkı aranır. */
        NONE(360),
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
        //                kare açılar           ikisi-dönük seçmeli süre hedef ceza flaş   açıklama
        new LevelSettings(4,  AngleSet.NONE,    NO,  NO,  20, 6,  NO,  0,     YES),   //  1 döndürme yok: sadece ayna farkı
        new LevelSettings(4,  AngleSet.RIGHT,   NO,  NO,  25, 7,  NO,  0,     YES),   //  2 dik açılar, her cevap açıklanır
        new LevelSettings(5,  AngleSet.RIGHT,   NO,  NO,  25, 8,  NO,  0,     YES),   //  3
        new LevelSettings(5,  AngleSet.RIGHT,   NO,  NO,  30, 9,  NO,  0,     NO),    //  4 açıklama yalnızca hatada
        new LevelSettings(5,  AngleSet.STEP_45, NO,  NO,  30, 9,  NO,  0,     NO),    //  5 45°
        new LevelSettings(6,  AngleSet.STEP_45, NO,  NO,  30, 9,  YES, 0,     NO),    //  6 ceza
        new LevelSettings(6,  AngleSet.ANY,     NO,  NO,  35, 9,  YES, 0,     NO),    //  7 her açı
        new LevelSettings(5,  AngleSet.RIGHT,   NO,  YES, 30, 7,  NO,  0,     YES),   //  8 hangisi aynı? (tanıtım)
        new LevelSettings(6,  AngleSet.ANY,     YES, NO,  35, 9,  YES, 0,     NO),    //  9 örnek de dönük
        new LevelSettings(6,  AngleSet.STEP_45, NO,  YES, 35, 7,  YES, 0,     NO),    // 10
        new LevelSettings(7,  AngleSet.ANY,     NO,  NO,  40, 9,  YES, 0,     NO),    // 11
        new LevelSettings(6,  AngleSet.ANY,     NO,  NO,  40, 8,  YES, 1500,  NO),    // 12 kısa görünüm
        new LevelSettings(7,  AngleSet.ANY,     YES, YES, 40, 7,  YES, 0,     NO),    // 13
        new LevelSettings(8,  AngleSet.ANY,     NO,  NO,  45, 8,  YES, 1500,  NO),    // 14
        new LevelSettings(8,  AngleSet.ANY,     YES, YES, 45, 6,  YES, 1500,  NO),    // 15 hepsi bir arada
    };

    static final int LEVEL_COUNT = LEVELS.length;

    int durationMs() {
        return seconds * 1000;
    }

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }
}
