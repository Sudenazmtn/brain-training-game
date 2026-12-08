package braintraining.core;

import javax.swing.JComponent;
import java.awt.Color;

/**
 * Paketteki her oyunun uyduğu ortak sözleşme.
 *
 * Menü ve pencere oyunları yalnızca bu arayüz üzerinden tanır; hangi oyunun
 * çalıştığını bilmez (polimorfizm). Yeni bir oyun, bu arayüzü uygulayan yeni
 * bir sınıftır.
 */
public interface BrainGame {

    /** Ekranda görünen ad, örneğin "Renk Sırası". */
    String getTitle();

    /** Oyunun çalıştırdığı beceri, örneğin "Hafıza". */
    String getSkill();

    /** Menüde ve sonuç ekranında oyunu temsil eden renk. */
    Color getAccentColor();

    /** Oyunun çizildiği bileşen. Pencere bunu ekrana yerleştirir. */
    JComponent getView();

    /**
     * Oyun başlamadan önce gösterilen kısa kural açıklaması.
     * Basit HTML kullanılabilir (örneğin {@code <b>kalın</b>}).
     * Varsayılan olarak boştur; her oyun kendi kuralını yazar.
     */
    default String getInstructions(Difficulty difficulty) {
        return "";
    }

    /** Oyunu verilen zorlukta sıfırdan başlatır. */
    void start(Difficulty difficulty);

    /** Oyunu yarıda keser ve tüm zamanlayıcıları durdurur. */
    void stop();

    /** Son oyunun puanı. */
    int getScore();

    /** Puanın ekranda gösterilecek hali, örneğin "8 tur" ya da "14.2 sn". */
    String getScoreText();

    /** Oyun kendiliğinden bittiğinde çağrılacak kod (callback). */
    void setOnFinish(Runnable onFinish);
}
