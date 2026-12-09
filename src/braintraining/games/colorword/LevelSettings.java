package braintraining.games.colorword;

/**
 * Renk mi Kelime mi?'nin bir seviyedeki ayarları. Tüm değerler seviye numarasından
 * hesaplanır; seviye eklemek ya da dengeyi değiştirmek için yalnızca bu sınıf düzenlenir.
 *
 * @param colorCount       kullanılan renk sayısı (4 ya da 6)
 * @param matchingChance   kelime ile rengin aynı olduğu (kolay) turların oranı
 * @param targetCorrect    seviyeyi geçmek için gereken doğru cevap sayısı
 * @param wrongPenalty     yanlış cevap süreden düşer mi
 * @param shuffleButtons   butonların yeri her turda karışır mı
 * @param ruleSwitchChance "KELİMEYİ seç" turlarının oranı (0 ise hiç olmaz)
 */
record LevelSettings(int colorCount, double matchingChance, int targetCorrect,
                     boolean wrongPenalty, boolean shuffleButtons, double ruleSwitchChance) {

    static final int LEVEL_COUNT = 10;
    static final int DURATION_MS = 30_000;
    static final int PENALTY_MS = 2_000;
    static final double MIN_ACCURACY = 0.8;

    private static final int[] TARGETS = {12, 14, 15, 17, 18, 20, 21, 23, 24, 26};

    static LevelSettings forLevel(int level) {
        int index = Math.min(level, TARGETS.length) - 1;
        int colorCount = level <= 4 ? 4 : 6;
        double matching = level <= 2 ? 0.5 : (level <= 6 ? 0.25 : 0.15);
        boolean penalty = level >= 5;
        boolean shuffle = level >= 7;
        double ruleSwitch = level >= 9 ? 0.3 : 0.0;
        return new LevelSettings(colorCount, matching, TARGETS[index], penalty, shuffle, ruleSwitch);
    }

    boolean hasRuleSwitch() {
        return ruleSwitchChance > 0;
    }
}
