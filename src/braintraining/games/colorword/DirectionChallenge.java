package braintraining.games.colorword;

import braintraining.ui.Theme;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.util.Random;

/**
 * Yön türü: büyük bir ok bir yöne bakar, üzerinde başka bir yön yazar
 * (ör. sağa bakan okun üstünde "SOL"). Oyuncu okun baktığı yönü seçer.
 */
class DirectionChallenge extends Challenge {

    private static final Font WORD_FONT = Theme.font(Font.BOLD, 26);
    private static final Color ARROW_COLOR = new Color(24, 95, 165);

    /** Sağa bakan ok, merkezi (0,0): gövde soldan, uç sağda. */
    private static final int[] ARROW_X = {-140, 40, 40, 140, 40, 40, -140};
    private static final int[] ARROW_Y = {-55, -55, -105, 0, 105, 55, 55};
    private static final double SHAFT_CENTER_X = -50;
    private static final double ARROW_SIZE = 300;

    @Override String getName() { return "Yön"; }
    @Override String[] getAnswerLabels() { return Direction.labels(); }
    @Override String getRuleText() { return "Kelimeye değil, okun YÖNÜNE bak"; }
    @Override String getSwitchedRuleText() { return "Şimdi okun üstündeki KELİMEYİ seç!"; }

    @Override
    String getInstructions() {
        return "Ekranda büyük bir ok göreceksin; üzerinde bir yön yazacak ama çoğu zaman okun"
                + " baktığı yön başka olacak. Yazıya değil, <b>okun baktığı yöne</b> göre cevap ver.";
    }

    @Override
    Round newRound(Random random, double matchingChance) {
        int[] pair = pickPair(random, Direction.values().length, matchingChance);
        return new DirectionRound(Direction.values()[pair[0]], Direction.values()[pair[1]]);
    }

    @Override boolean supportsArrowKeys() { return true; }
    @Override int answerForArrowKey(int keyCode) { return Direction.indexForKey(keyCode); }

    private static class DirectionRound implements Round {
        private final Direction arrow;
        private final Direction word;

        DirectionRound(Direction arrow, Direction word) {
            this.arrow = arrow;
            this.word = word;
        }

        @Override public int primaryAnswer() { return arrow.ordinal(); }
        @Override public int alternateAnswer() { return word.ordinal(); }

        @Override
        public void draw(Graphics2D g, Rectangle area) {
            double scale = Math.min(1.0, Math.min(area.width, area.height) / ARROW_SIZE);

            AffineTransform transform = new AffineTransform();
            transform.translate(area.getCenterX(), area.getCenterY());
            transform.scale(scale, scale);
            transform.rotate(arrow.getAngle());

            Shape shape = transform.createTransformedShape(new Polygon(ARROW_X, ARROW_Y, ARROW_X.length));
            g.setColor(ARROW_COLOR);
            g.fill(shape);

            // Yazı okun gövdesinin ortasına, her zaman düz (dönmeden) yazılır.
            Point2D textCenter = transform.transform(new Point2D.Double(SHAFT_CENTER_X, 0), null);
            g.setFont(WORD_FONT);
            g.setColor(Color.WHITE);
            drawCentered(g, word.getWord(), textCenter.getX(), baselineForCenter(g, textCenter.getY()));
        }
    }
}
