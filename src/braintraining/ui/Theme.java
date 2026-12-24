package braintraining.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

/**
 * Uygulama genelinde kullanılan renkler ve yazı tipleri.
 *
 * Görünüm sade ve modern: kırık beyaz zemin, neredeyse siyah yazı, ince çizgiler.
 * Oyunların renkleri yalnızca küçük vurgular (nokta, çizgi, çerçeve) olarak kullanılır.
 *
 * Yazı tipleri programla birlikte gelir ({@code ui/fonts} klasörü), böylece her
 * bilgisayarda ve tarayıcıda aynı görünür:
 * <ul>
 *   <li>Kalın yazılar ve başlıklar: <b>Manrope Bold</b></li>
 *   <li>Normal yazılar: <b>Inter Regular</b>, butonlar: <b>Inter Medium</b></li>
 * </ul>
 * Dosyalar bulunamazsa Java'nın standart yazı tipine dönülür.
 */
public final class Theme {

    // ------------------------------------------------------------------ zemin ve yazı

    public static final Color BACKGROUND = new Color(250, 250, 247);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TOOLBAR = BACKGROUND;
    public static final Color BORDER = new Color(228, 228, 224);
    public static final Color BORDER_STRONG = new Color(212, 212, 216);
    public static final Color TEXT = new Color(24, 24, 27);
    public static final Color TEXT_MUTED = new Color(113, 113, 122);
    public static final Color TEXT_SUBTLE = new Color(161, 161, 170);
    public static final Color HOVER = new Color(244, 244, 245);
    public static final Color INK_HOVER = new Color(63, 63, 70);
    public static final Color SUCCESS = new Color(21, 128, 61);
    public static final Color ERROR = new Color(190, 18, 60);
    public static final Color STAR = new Color(240, 165, 0);
    public static final Color STAR_EMPTY = new Color(228, 228, 231);
    public static final Color LOCKED = new Color(244, 244, 245);

    // ------------------------------------------------------------------ oyun renkleri

    public static final Color ACCENT_MEMORY = new Color(163, 45, 45);
    public static final Color ACCENT_ATTENTION = new Color(24, 95, 165);
    public static final Color ACCENT_FOCUS = new Color(59, 109, 17);
    public static final Color ACCENT_LOGIC = new Color(127, 119, 221);
    public static final Color ACCENT_PLANNING = new Color(15, 130, 120);
    public static final Color ACCENT_SPATIAL = new Color(196, 98, 20);
    public static final Color ACCENT_NAVIGATION = new Color(70, 85, 150);

    // ------------------------------------------------------------------ yazı tipleri

    private static final Font BOLD_BASE = load("Manrope-Bold.ttf", Font.BOLD);
    private static final Font REGULAR_BASE = load("Inter-Regular.ttf", Font.PLAIN);
    private static final Font MEDIUM_BASE = load("Inter-Medium.ttf", Font.PLAIN);

    /** Aynı boyuttaki yazı tipini her seferinde yeniden üretmemek için önbellek. */
    private static final Map<String, Font> CACHE = new HashMap<>();

    private Theme() {
    }

    /**
     * Yazı tipi döndürür.
     *
     * @param style {@link Font#BOLD} (Manrope Bold) ya da {@link Font#PLAIN} (Inter Regular)
     * @param size  punto
     */
    public static Font font(int style, int size) {
        boolean bold = (style & Font.BOLD) != 0;
        return derive(bold ? BOLD_BASE : REGULAR_BASE, bold ? "b" : "r", size);
    }

    /**
     * Küçük etiketler için harf aralığı açık yazı tipi ("HAFIZA", "YILDIZ" gibi).
     * Metin büyük harfle yazılır; bkz. {@link #caps(String)}.
     */
    public static Font capsFont(int size) {
        Font base = mediumFont(size);
        return CACHE.computeIfAbsent("c" + size,
                k -> base.deriveFont(Map.of(TextAttribute.TRACKING, 0.12f)));
    }

    /** Türkçe kurallarıyla büyük harfe çevirir (i → İ, ı → I). */
    public static String caps(String text) {
        return text.toUpperCase(Locale.forLanguageTag("tr"));
    }

    /** Butonlarda kullanılan orta kalınlıkta yazı tipi (Inter Medium). */
    public static Font mediumFont(int size) {
        return derive(MEDIUM_BASE, "m", size);
    }

    /**
     * Swing'in varsayılanlarını temaya uyarlar: bütün butonlar {@link ModernButtonUI} ile
     * çizilir, etiketler ve diyaloglar uygulamanın yazı tipini kullanır.
     * Pencere açılmadan önce bir kez çağrılır.
     */
    public static void install() {
        UIManager.put("ButtonUI", ModernButtonUI.class.getName());
        UIManager.put("ToggleButtonUI", ModernButtonUI.class.getName());
        UIManager.put("ScrollBarUI", ModernScrollBarUI.class.getName());

        FontUIResource regular = new FontUIResource(font(Font.PLAIN, 14));
        FontUIResource button = new FontUIResource(mediumFont(14));
        for (String key : new String[] {"Label.font", "OptionPane.messageFont", "ToolTip.font",
                "TextField.font", "Panel.font"}) {
            UIManager.put(key, regular);
        }
        UIManager.put("Button.font", button);
        UIManager.put("ToggleButton.font", button);
        UIManager.put("OptionPane.buttonFont", button);

        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("ToolTip.background", TEXT);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));
    }

    // ------------------------------------------------------------------ yardımcılar

    private static Font derive(Font base, String key, int size) {
        return CACHE.computeIfAbsent(key + size, k -> base.deriveFont((float) size));
    }

    /** Yazı tipi dosyasını programın içinden okur; olmazsa standart yazı tipine döner. */
    private static Font load(String file, int fallbackStyle) {
        try (InputStream in = Theme.class.getResourceAsStream("fonts/" + file)) {
            if (in != null) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                return font;
            }
        } catch (Exception e) {
            // Yazı tipi yüklenemezse oyun yine çalışsın: standart yazı tipine dönülür.
        }
        return new Font(Font.SANS_SERIF, fallbackStyle, 12);
    }
}
