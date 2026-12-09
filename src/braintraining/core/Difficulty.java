package braintraining.core;

/**
 * Kaba zorluk grupları.
 *
 * Oyunlar artık numaralı seviyelerle çalışıyor. Bu enum, kendi seviye
 * formülünü henüz yazmamış bir oyunun seviye numarasını üç gruba
 * çevirmesi için bir geçiş yardımcısı olarak duruyor:
 *
 * <pre>
 *   Difficulty d = Difficulty.forLevel(level);   // 1-3 Kolay, 4-7 Orta, 8+ Zor
 * </pre>
 */
public enum Difficulty {
    EASY("Kolay"),
    MEDIUM("Orta"),
    HARD("Zor");

    private final String label;

    Difficulty(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Seviye numarasını kaba bir zorluk grubuna çevirir. */
    public static Difficulty forLevel(int level) {
        if (level <= 3) {
            return EASY;
        }
        if (level <= 7) {
            return MEDIUM;
        }
        return HARD;
    }

    @Override
    public String toString() {
        return label;
    }
}
