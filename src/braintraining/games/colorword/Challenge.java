package braintraining.games.colorword;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * Bir oyun türü (renk, yön, sayı, konum, boyut...).
 *
 * Hepsi aynı fikre dayanır: ekrandaki iki bilgi birbiriyle çelişir, oyuncu
 * kurala göre doğru olana odaklanır. Yeni bir tür eklemek için bu sınıftan
 * türeyen bir sınıf yazmak ve {@link LevelSettings} tablosunda kullanmak yeterli.
 */
abstract class Challenge {

    /** Kısa ad; karışık seviyelerde ekranda gösterilir. Örnek: "Yön". */
    abstract String getName();

    /** Cevap butonlarının yazıları. Cevap numarası bu dizideki sıradır. */
    abstract String[] getAnswerLabels();

    /** Normal kural, her turda ekranın üstünde yazar. */
    abstract String getRuleText();

    /** Kural tersine döndüğünde gösterilen yazı. */
    abstract String getSwitchedRuleText();

    /** Kural kartındaki açıklama (basit HTML). */
    abstract String getInstructions();

    /**
     * Yeni bir tur üretir.
     *
     * @param matchingChance iki bilginin aynı olduğu (kolay, çelişkisiz) turların oranı
     */
    abstract Round newRound(Random random, double matchingChance);

    /** Ok tuşlarının hangi cevaba karşılık geldiği; desteklemiyorsa -1. */
    int answerForArrowKey(int keyCode) {
        return -1;
    }

    boolean supportsArrowKeys() {
        return false;
    }

    // ------------------------------------------------------------------ yardımcılar

    /**
     * {@code count} seçenek içinden iki değer seçer: {@code matchingChance} olasılıkla
     * ikisi aynı, aksi halde farklı olur. Dönen dizi: {birinci, ikinci}.
     */
    protected static int[] pickPair(Random random, int count, double matchingChance) {
        int first = random.nextInt(count);
        if (random.nextDouble() < matchingChance) {
            return new int[] {first, first};
        }
        int second;
        do {
            second = random.nextInt(count);
        } while (second == first);
        return new int[] {first, second};
    }

    protected static void drawCentered(Graphics2D g, String text, double centerX, double baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (float) (centerX - fm.stringWidth(text) / 2.0), (float) baselineY);
    }

    /** Yazının dikey ortasını verilen y'ye denk getirecek taban çizgisi. */
    protected static double baselineForCenter(Graphics2D g, double centerY) {
        FontMetrics fm = g.getFontMetrics();
        return centerY + (fm.getAscent() - fm.getDescent()) / 2.0;
    }
}
