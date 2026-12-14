package braintraining.games.colorword;

/**
 * Renk mi Kelime mi?'nin seviye ayarları. Her satır bir seviye; dengeyi değiştirmek
 * ya da seviye eklemek için yalnızca aşağıdaki tablo düzenlenir.
 *
 * @param challenges       bu seviyede oynanan tür(ler); birden fazlaysa her turda biri rastgele seçilir
 * @param matchingChance   iki bilginin aynı olduğu (kolay, çelişkisiz) turların oranı
 * @param targetCorrect    seviyeyi geçmek için gereken doğru cevap sayısı
 * @param wrongPenalty     yanlış cevap süreden düşer mi
 * @param shuffleButtons   butonların yeri her turda karışır mı
 * @param ruleSwitchChance kuralın tersine döndüğü turların oranı (0 ise hiç olmaz)
 * @param flashMs          uyarıcının ekranda kalma süresi; 0 ise cevap verilene kadar görünür
 */
record LevelSettings(Challenge[] challenges, double matchingChance, int targetCorrect,
                     boolean wrongPenalty, boolean shuffleButtons, double ruleSwitchChance, int flashMs) {

    static final int DURATION_MS = 30_000;
    static final int PENALTY_MS = 2_000;
    static final double MIN_ACCURACY = 0.8;

    private static final Challenge COLOR_4 = new ColorChallenge(4);
    private static final Challenge COLOR_6 = new ColorChallenge(6);
    private static final Challenge DIRECTION = new DirectionChallenge();
    private static final Challenge COUNT = new CountChallenge();
    private static final Challenge POSITION = new PositionChallenge();
    private static final Challenge SIZE = new SizeChallenge();

    private static final boolean NO = false;
    private static final boolean YES = true;

    private static final LevelSettings[] LEVELS = {
        //                tür(ler)                                    kolay  hedef ceza karışık kural  flaş
        new LevelSettings(of(COLOR_4),                                 0.50, 12,   NO,  NO,     0.0,   0),   //  1 Renk
        new LevelSettings(of(COLOR_4),                                 0.25, 15,   NO,  NO,     0.0,   0),   //  2
        new LevelSettings(of(COLOR_6),                                 0.25, 17,   YES, NO,     0.0,   0),   //  3
        new LevelSettings(of(DIRECTION),                               0.25, 15,   NO,  NO,     0.0,   0),   //  4 Yön
        new LevelSettings(of(DIRECTION),                               0.15, 17,   YES, NO,     0.0,   0),   //  5
        new LevelSettings(of(COUNT),                                   0.25, 13,   NO,  NO,     0.0,   0),   //  6 Sayı
        new LevelSettings(of(COUNT),                                   0.15, 15,   YES, NO,     0.0,   0),   //  7
        new LevelSettings(of(POSITION),                                0.25, 15,   YES, NO,     0.0,   0),   //  8 Konum
        new LevelSettings(of(SIZE),                                    0.25, 15,   YES, NO,     0.0,   0),   //  9 Boyut
        new LevelSettings(of(COLOR_6),                                 0.15, 19,   YES, YES,    0.0,   0),   // 10 karışan butonlar
        new LevelSettings(of(DIRECTION),                               0.15, 16,   YES, NO,     0.3,   0),   // 11 kural değişir
        new LevelSettings(of(POSITION),                                0.15, 15,   YES, NO,     0.0, 700),   // 12 kısa görünüm
        new LevelSettings(of(COLOR_6),                                 0.15, 20,   YES, YES,    0.3,   0),   // 13
        new LevelSettings(of(COLOR_4, DIRECTION, COUNT),               0.20, 15,   YES, NO,     0.0,   0),   // 14 karışık
        new LevelSettings(of(COLOR_6, DIRECTION, COUNT, POSITION, SIZE), 0.15, 15, YES, YES,    0.25,  0),   // 15 hepsi bir arada
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        int index = Math.max(1, Math.min(level, LEVEL_COUNT)) - 1;
        return LEVELS[index];
    }

    boolean isMixed() {
        return challenges.length > 1;
    }

    boolean hasRuleSwitch() {
        return ruleSwitchChance > 0;
    }

    boolean supportsArrowKeys() {
        for (Challenge challenge : challenges) {
            if (challenge.supportsArrowKeys()) {
                return true;
            }
        }
        return false;
    }

    /** En fazla kaç cevap butonu gerekebilir (klavye kısayolu ipucu için). */
    int maxAnswerCount() {
        int max = 0;
        for (Challenge challenge : challenges) {
            max = Math.max(max, challenge.getAnswerLabels().length);
        }
        return max;
    }

    private static Challenge[] of(Challenge... challenges) {
        return challenges;
    }
}
