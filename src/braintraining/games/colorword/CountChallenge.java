package braintraining.games.colorword;

import braintraining.ui.Theme;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Random;

/**
 * Sayı türü: bir rakam birkaç kez yazılır (ör. "3 3 3 3"). Oyuncu rakamın
 * kendisini değil, kaç tane yazıldığını seçer (burada 4).
 */
class CountChallenge extends Challenge {

    private static final int MAX = 5;
    private static final Font DIGIT_FONT = Theme.font(Font.BOLD, 60);
    private static final String[] LABELS = {"1", "2", "3", "4", "5"};

    @Override String getName() { return "Sayı"; }
    @Override String[] getAnswerLabels() { return LABELS; }
    @Override String getRuleText() { return "Rakama değil, KAÇ TANE olduğuna bak"; }
    @Override String getSwitchedRuleText() { return "Şimdi RAKAMIN KENDİSİNİ seç!"; }

    @Override
    String getInstructions() {
        return "Ekranda bir rakam birkaç kez yazacak, örneğin <b>3 3 3 3</b>."
                + " Rakamın kendisini değil, <b>kaç tane</b> yazıldığını seç (bu örnekte 4).";
    }

    @Override
    Round newRound(Random random, double matchingChance) {
        int[] pair = pickPair(random, MAX, matchingChance);
        return new CountRound(pair[0] + 1, pair[1] + 1);
    }

    private static class CountRound implements Round {
        private final int count;
        private final int digit;

        CountRound(int count, int digit) {
            this.count = count;
            this.digit = digit;
        }

        @Override public int primaryAnswer() { return count - 1; }
        @Override public int alternateAnswer() { return digit - 1; }

        @Override
        public void draw(Graphics2D g, Rectangle area) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < count; i++) {
                if (i > 0) {
                    text.append("  ");
                }
                text.append(digit);
            }
            g.setFont(DIGIT_FONT);
            g.setColor(Theme.TEXT);
            drawCentered(g, text.toString(), area.getCenterX(), baselineForCenter(g, area.getCenterY()));
        }
    }
}
