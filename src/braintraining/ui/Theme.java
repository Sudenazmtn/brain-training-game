package braintraining.ui;

import java.awt.Color;
import java.awt.Font;

/** Uygulama genelinde kullanılan renkler ve yazı tipleri. */
public final class Theme {

    public static final Color BACKGROUND = new Color(244, 241, 234);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TOOLBAR = new Color(232, 229, 221);
    public static final Color BORDER = new Color(205, 202, 194);
    public static final Color TEXT = new Color(34, 34, 32);
    public static final Color TEXT_MUTED = new Color(110, 108, 102);
    public static final Color SUCCESS = new Color(59, 109, 17);
    public static final Color ERROR = new Color(190, 45, 45);
    public static final Color STAR = new Color(232, 168, 0);
    public static final Color STAR_EMPTY = new Color(214, 210, 200);
    public static final Color LOCKED = new Color(236, 234, 228);

    public static final Color ACCENT_MEMORY = new Color(163, 45, 45);
    public static final Color ACCENT_ATTENTION = new Color(24, 95, 165);
    public static final Color ACCENT_FOCUS = new Color(59, 109, 17);
    public static final Color ACCENT_LOGIC = new Color(127, 119, 221);
    public static final Color ACCENT_PLANNING = new Color(15, 130, 120);
    public static final Color ACCENT_SPATIAL = new Color(196, 98, 20);
    public static final Color ACCENT_NAVIGATION = new Color(70, 85, 150);
    public static final Color ACCENT_WORKING_MEMORY = new Color(168, 52, 120);

    private static final String FONT_FAMILY = "SansSerif";

    private Theme() {
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }
}
