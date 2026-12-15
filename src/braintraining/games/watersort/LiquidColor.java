package braintraining.games.watersort;

import java.awt.Color;

/** Şişelerdeki sıvı renkleri. Bir seviyede ilk N renk kullanılır. */
enum LiquidColor {
    RED(new Color(222, 62, 62)),
    BLUE(new Color(48, 112, 222)),
    GREEN(new Color(58, 168, 82)),
    YELLOW(new Color(246, 202, 44)),
    PURPLE(new Color(142, 82, 204)),
    ORANGE(new Color(246, 138, 40)),
    PINK(new Color(240, 122, 182)),
    CYAN(new Color(56, 192, 204)),
    BROWN(new Color(132, 86, 52)),
    GRAY(new Color(150, 150, 150));

    private final Color color;

    LiquidColor(Color color) {
        this.color = color;
    }

    Color getColor() {
        return color;
    }

    static Color of(int index) {
        return values()[index].color;
    }
}
