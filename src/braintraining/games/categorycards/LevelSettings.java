package braintraining.games.categorycards;

/**
 * Kategori Kartları'nın seviye ayarları ve kelimeleri.
 *
 * @param set         kullanılan kelime takımı (gruplar {@link #NAMES}, kelimeler {@link #ITEMS})
 * @param perCategory her gruptaki kelime kartı sayısı
 */
record LevelSettings(int set, int perCategory) {

    private static final String[][] NAMES = {
        {"Meyve", "Hayvan", "Renk"},
        {"Mutfak", "Ulaşım", "Müzik"},
        {"Bilim", "Edebiyat", "Coğrafya", "Teknoloji"}
    };

    private static final String[][][] ITEMS = {
        {
            {"Elma", "Armut", "Muz", "Çilek", "Kiraz", "Üzüm", "Şeftali", "Karpuz"},
            {"Kedi", "Köpek", "Aslan", "Kartal", "Balık", "At", "Tavşan", "Zürafa"},
            {"Kırmızı", "Mavi", "Yeşil", "Sarı", "Mor", "Turuncu", "Pembe", "Siyah"}
        },
        {
            {"Tava", "Tencere", "Kaşık", "Bıçak", "Çaydanlık", "Fırın", "Tabak", "Süzgeç"},
            {"Tren", "Otobüs", "Uçak", "Gemi", "Metro", "Bisiklet", "Tramvay", "Taksi"},
            {"Gitar", "Piyano", "Keman", "Davul", "Flüt", "Bağlama", "Nota", "Ney"}
        },
        {
            {"Atom", "Gen", "Hücre", "Yerçekimi", "Molekül", "Enerji", "Evrim", "Işık"},
            {"Roman", "Şiir", "Hikaye", "Destan", "Tiyatro", "Mesnevi", "Deneme", "Makale"},
            {"Nehir", "Dağ", "Ova", "Göl", "Yarımada", "Kıta", "Okyanus", "Plato"},
            {"Robot", "Yazılım", "İnternet", "Sensör", "Çip", "Drone", "Sunucu", "Bulut"}
        }
    };

    private static final LevelSettings[] LEVELS = {
        new LevelSettings(0, 3), new LevelSettings(0, 4), new LevelSettings(0, 5),
        new LevelSettings(1, 4), new LevelSettings(1, 5), new LevelSettings(1, 6),
        new LevelSettings(2, 4), new LevelSettings(2, 5), new LevelSettings(2, 6), new LevelSettings(2, 7)
    };

    static final int LEVEL_COUNT = LEVELS.length;

    static LevelSettings forLevel(int level) {
        return LEVELS[Math.max(1, Math.min(level, LEVEL_COUNT)) - 1];
    }

    String[] names() {
        return NAMES[set];
    }

    String[] items(int category) {
        return ITEMS[set][category];
    }

    int categories() {
        return NAMES[set].length;
    }

    int itemCount() {
        return categories() * perCategory;
    }

    int totalCards() {
        return itemCount() + categories();
    }

    /** En az hamle: her kart bir kez çekilir ve bir kez bırakılır. */
    int minMoves() {
        return totalCards() * 2;
    }

    /** En az hamleyle bitirene 3, en çok 2 fazla hamleyle 2, daha fazlasıyla 1 yıldız. */
    int starsFor(int moves) {
        int extra = moves - minMoves();
        return extra <= 0 ? 3 : extra <= 2 ? 2 : 1;
    }
}
