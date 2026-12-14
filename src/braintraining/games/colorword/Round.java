package braintraining.games.colorword;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Tek bir tur: ekranda ne gösterileceği ve doğru cevabın ne olduğu.
 *
 * Her turda iki olası cevap vardır:
 * <ul>
 *   <li>{@link #primaryAnswer()}: normal kuralda doğru olan (ör. yazının rengi)</li>
 *   <li>{@link #alternateAnswer()}: kural tersine döndüğünde doğru olan (ör. kelimenin kendisi)</li>
 * </ul>
 * İkisi farklıysa tur "çelişkili"dir; oyunun asıl zorluğu da buradan gelir.
 */
interface Round {

    int primaryAnswer();

    int alternateAnswer();

    /** Uyarıcıyı (kelime, ok, sayılar...) verilen alana çizer. */
    void draw(Graphics2D g, Rectangle area);

    default boolean isConflict() {
        return primaryAnswer() != alternateAnswer();
    }
}
