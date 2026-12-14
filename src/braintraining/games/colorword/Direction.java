package braintraining.games.colorword;

import java.awt.event.KeyEvent;

/** Yön ve konum türlerinde kullanılan dört yön. Sıra, cevap butonlarının sırasıdır. */
enum Direction {
    UP("YUKARI", "Yukarı", KeyEvent.VK_UP, -Math.PI / 2),
    DOWN("AŞAĞI", "Aşağı", KeyEvent.VK_DOWN, Math.PI / 2),
    LEFT("SOL", "Sol", KeyEvent.VK_LEFT, Math.PI),
    RIGHT("SAĞ", "Sağ", KeyEvent.VK_RIGHT, 0);

    private final String word;
    private final String label;
    private final int keyCode;
    private final double angle;

    Direction(String word, String label, int keyCode, double angle) {
        this.word = word;
        this.label = label;
        this.keyCode = keyCode;
        this.angle = angle;
    }

    /** Ekranda büyük harfle yazılan kelime. */
    String getWord() {
        return word;
    }

    /** Buton yazısı. */
    String getLabel() {
        return label;
    }

    /** Okun sağa bakan halinden itibaren dönme açısı (radyan, ekranda y aşağı doğru). */
    double getAngle() {
        return angle;
    }

    static String[] labels() {
        Direction[] values = values();
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].label;
        }
        return labels;
    }

    /** Ok tuşu bu dört yönden birine karşılık geliyorsa o yönün sırası, değilse -1. */
    static int indexForKey(int keyCode) {
        for (Direction d : values()) {
            if (d.keyCode == keyCode) {
                return d.ordinal();
            }
        }
        return -1;
    }
}
