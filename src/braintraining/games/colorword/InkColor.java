package braintraining.games.colorword;

import java.awt.Color;

/**
 * Oyunda kullanılan renkler. Her renk hem ekranda yazılacak kelime hem de
 * yazının boyanacağı renk olarak kullanılabilir.
 * Seviyeye göre ilk 4 ya da 6 renk kullanılır (bkz. {@link LevelSettings}).
 */
enum InkColor {
    RED("KIRMIZI", "Kırmızı", new Color(205, 45, 45)),
    BLUE("MAVİ", "Mavi", new Color(30, 100, 200)),
    GREEN("YEŞİL", "Yeşil", new Color(45, 135, 35)),
    YELLOW("SARI", "Sarı", new Color(215, 160, 0)),
    PURPLE("MOR", "Mor", new Color(130, 60, 180)),
    ORANGE("TURUNCU", "Turuncu", new Color(235, 110, 15));

    private final String word;
    private final String buttonLabel;
    private final Color color;

    InkColor(String word, String buttonLabel, Color color) {
        this.word = word;
        this.buttonLabel = buttonLabel;
        this.color = color;
    }

    /** Ekranda büyük harfle yazılan kelime, örneğin "MAVİ". */
    String getWord() {
        return word;
    }

    /** Cevap butonundaki yazı, örneğin "Mavi". */
    String getButtonLabel() {
        return buttonLabel;
    }

    /** Yazının boyandığı gerçek renk. */
    Color getColor() {
        return color;
    }
}
