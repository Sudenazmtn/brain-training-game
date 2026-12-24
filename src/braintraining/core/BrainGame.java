package braintraining.core;

import javax.swing.JComponent;
import java.awt.Color;

/**
 * Paketteki her oyunun uyduğu ortak sözleşme.
 *
 * Menü ve pencere oyunları yalnızca bu arayüz üzerinden tanır; hangi oyunun
 * çalıştığını bilmez (polimorfizm). Yeni bir oyun, bu arayüzü uygulayan yeni
 * bir sınıftır.
 *
 * Her oyunun numaralı seviyeleri vardır (1, 2, 3, ...). Oyun, seviye
 * numarasından kendi ayarlarını (hız, süre, hedef...) hesaplar.
 */
public interface BrainGame {

    /** Varsayılan seviye sayısı. */
    int DEFAULT_LEVEL_COUNT = 10;

    /** Ekranda görünen ad, örneğin "Renk Sırası". */
    String getTitle();

    /** Oyunun çalıştırdığı beceri, örneğin "Hafıza". */
    String getSkill();

    /** Menüde ve seviye ekranında oyunu temsil eden renk. */
    Color getAccentColor();

    /** Oyunun çizildiği bileşen. Pencere bunu ekrana yerleştirir. */
    JComponent getView();

    /**
     * İlerleme kaydında oyunu tanımlayan, değişmeyen kısa ad.
     * Varsayılan olarak sınıfın adıdır.
     */
    default String getId() {
        return getClass().getSimpleName();
    }

    /**
     * Oyun oynanabilir durumda mı? Yapım aşamasındaki oyunlar menüde soluk ve
     * "Yakında" etiketiyle gösterilir.
     */
    default boolean isAvailable() {
        return true;
    }

    /** Oyunun kaç seviyesi olduğu. */
    default int getLevelCount() {
        return DEFAULT_LEVEL_COUNT;
    }

    /** Seviyeyi geçmek için gereken hedefin kısa açıklaması, örneğin "Hedef: 7 tur". */
    default String getLevelGoal(int level) {
        return "";
    }

    /**
     * Oyun başlamadan önce gösterilen kısa kural açıklaması.
     * Basit HTML kullanılabilir (örneğin {@code <b>kalın</b>}).
     */
    default String getInstructions(int level) {
        return "";
    }

    /** Oyunu verilen seviyede (1'den başlar) sıfırdan başlatır. */
    void start(int level);

    /** Oyunu yarıda keser ve tüm zamanlayıcıları durdurur. */
    void stop();

    /** Son oyunun puanı. */
    int getScore();

    /** Puanın ekranda gösterilecek hali, örneğin "8 tur" ya da "14.2 sn". */
    String getScoreText();

    /**
     * Son oyunda kazanılan yıldız sayısı.
     * 0: seviye geçilemedi, 1-3: seviye geçildi (bkz. {@link Stars}).
     * Varsayılan olarak her oyun geçilmiş sayılır; oyunlar kendi kuralını yazar.
     */
    default int getStars() {
        return 1;
    }

    /**
     * Bu oyunda düşük puan mı daha iyi? Süre ya da hamle sayan oyunlar {@code true} döndürür.
     * En iyi skoru bulurken kullanılır (bkz. {@link ScoreBoard}).
     */
    default boolean isLowerScoreBetter() {
        return false;
    }

    /** Oyun kendiliğinden bittiğinde çağrılacak kod (callback). */
    void setOnFinish(Runnable onFinish);
}
