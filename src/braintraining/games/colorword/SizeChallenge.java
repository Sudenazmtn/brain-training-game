package braintraining.games.colorword;

import braintraining.ui.Theme;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Random;

/**
 * Boyut türü: iki sayı yan yana yazılır, biri büyük biri küçük harfle
 * (ör. büyük bir "2" ve küçük bir "8"). Oyuncu görünüşü değil, değeri büyük olanı seçer.
 */
class SizeChallenge extends Challenge {

    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    private static final Font BIG_FONT = Theme.font(Font.BOLD, 110);
    private static final Font SMALL_FONT = Theme.font(Font.BOLD, 42);
    private static final String[] LABELS = {"Sol", "Sağ"};

    @Override String getName() { return "Boyut"; }
    @Override String[] getAnswerLabels() { return LABELS; }
    @Override String getRuleText() { return "Görünüşe değil, DEĞERİ büyük olana bak"; }
    @Override String getSwitchedRuleText() { return "Şimdi BÜYÜK YAZILANI seç!"; }

    @Override
    String getInstructions() {
        return "Yan yana iki sayı göreceksin, biri büyük biri küçük yazılmış olacak."
                + " Büyük yazılanı değil, <b>değeri büyük olanı</b> seç (Sol ya da Sağ).";
    }

    @Override
    Round newRound(Random random, double matchingChance) {
        int smaller = 1 + random.nextInt(8);              // 1..8
        int larger = smaller + 1 + random.nextInt(9 - smaller); // smaller+1..9
        int largerSide = random.nextBoolean() ? LEFT : RIGHT;
        boolean sameSide = random.nextDouble() < matchingChance;
        int bigFontSide = sameSide ? largerSide : 1 - largerSide;

        int leftValue = largerSide == LEFT ? larger : smaller;
        int rightValue = largerSide == LEFT ? smaller : larger;
        return new SizeRound(leftValue, rightValue, largerSide, bigFontSide);
    }

    @Override boolean supportsArrowKeys() { return true; }

    @Override
    int answerForArrowKey(int keyCode) {
        if (keyCode == KeyEvent.VK_LEFT) {
            return LEFT;
        }
        if (keyCode == KeyEvent.VK_RIGHT) {
            return RIGHT;
        }
        return -1;
    }

    private static class SizeRound implements Round {
        private final int leftValue;
        private final int rightValue;
        private final int largerSide;
        private final int bigFontSide;

        SizeRound(int leftValue, int rightValue, int largerSide, int bigFontSide) {
            this.leftValue = leftValue;
            this.rightValue = rightValue;
            this.largerSide = largerSide;
            this.bigFontSide = bigFontSide;
        }

        @Override public int primaryAnswer() { return largerSide; }
        @Override public int alternateAnswer() { return bigFontSide; }

        @Override
        public void draw(Graphics2D g, Rectangle area) {
            g.setColor(Theme.TEXT);
            drawNumber(g, leftValue, bigFontSide == LEFT, area.x + area.width * 0.3, area.getCenterY());
            drawNumber(g, rightValue, bigFontSide == RIGHT, area.x + area.width * 0.7, area.getCenterY());
        }

        private static void drawNumber(Graphics2D g, int value, boolean big, double centerX, double centerY) {
            g.setFont(big ? BIG_FONT : SMALL_FONT);
            drawCentered(g, String.valueOf(value), centerX, baselineForCenter(g, centerY));
        }
    }
}
