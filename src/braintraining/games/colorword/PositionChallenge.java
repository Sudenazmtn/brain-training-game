package braintraining.games.colorword;

import braintraining.ui.Theme;

import java.awt.*;
import java.util.Random;

/**
 * Konum türü: bir yön kelimesi ekranın bir kenarında yazar (ör. altta "YUKARI").
 * Oyuncu kelimenin anlamını değil, ekrandaki yerini seçer.
 */
class PositionChallenge extends Challenge {

    private static final Font WORD_FONT = Theme.font(Font.BOLD, 40);
    private static final int MARGIN = 22;

    @Override String getName() { return "Konum"; }
    @Override String[] getAnswerLabels() { return Direction.labels(); }
    @Override String getRuleText() { return "Anlamına değil, kelimenin YERİNE bak"; }
    @Override String getSwitchedRuleText() { return "Şimdi kelimenin ANLAMINI seç!"; }

    @Override
    String getInstructions() {
        return "Çerçevenin bir kenarında bir yön kelimesi göreceksin, örneğin altta <b>YUKARI</b>."
                + " Kelimenin anlamını değil, <b>çerçevede nerede durduğunu</b> seç (bu örnekte Aşağı).";
    }

    @Override
    Round newRound(Random random, double matchingChance) {
        int[] pair = pickPair(random, Direction.values().length, matchingChance);
        return new PositionRound(Direction.values()[pair[0]], Direction.values()[pair[1]]);
    }

    @Override boolean supportsArrowKeys() { return true; }
    @Override int answerForArrowKey(int keyCode) { return Direction.indexForKey(keyCode); }

    private static class PositionRound implements Round {
        private final Direction position;
        private final Direction word;

        PositionRound(Direction position, Direction word) {
            this.position = position;
            this.word = word;
        }

        @Override public int primaryAnswer() { return position.ordinal(); }
        @Override public int alternateAnswer() { return word.ordinal(); }

        @Override
        public void draw(Graphics2D g, Rectangle area) {
            Rectangle frame = new Rectangle(area.x + 30, area.y + 4, area.width - 60, area.height - 8);
            g.setColor(Theme.STAR_EMPTY);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(frame.x, frame.y, frame.width, frame.height, 24, 24);

            g.setFont(WORD_FONT);
            g.setColor(Theme.TEXT);
            FontMetrics fm = g.getFontMetrics();
            String text = word.getWord();
            int textWidth = fm.stringWidth(text);

            double centerX;
            double centerY;
            switch (position) {
                case UP -> {
                    centerX = frame.getCenterX();
                    centerY = frame.y + MARGIN + fm.getAscent() / 2.0;
                }
                case DOWN -> {
                    centerX = frame.getCenterX();
                    centerY = frame.getMaxY() - MARGIN - fm.getAscent() / 2.0;
                }
                case LEFT -> {
                    centerX = frame.x + MARGIN + textWidth / 2.0;
                    centerY = frame.getCenterY();
                }
                default -> {
                    centerX = frame.getMaxX() - MARGIN - textWidth / 2.0;
                    centerY = frame.getCenterY();
                }
            }
            drawCentered(g, text, centerX, baselineForCenter(g, centerY));
        }
    }
}
