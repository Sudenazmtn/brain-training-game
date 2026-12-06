package braintraining.core;

/**
 * Oyunların zorluk seviyeleri.
 * Her oyun seviyenin kendisi için ne anlama geldiğine kendi karar verir.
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

    /** Açılır listede Türkçe adının görünmesi için. */
    @Override
    public String toString() {
        return label;
    }
}
