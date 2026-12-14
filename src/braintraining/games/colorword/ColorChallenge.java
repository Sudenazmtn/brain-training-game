package braintraining.games.colorword;

import braintraining.ui.Theme;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Random;

/**
 * Renk türü (klasik Stroop testi): bir renk adı başka bir renkle yazılır,
 * oyuncu yazının rengini seçer.
 */
class ColorChallenge extends Challenge {

    private static final Font WORD_FONT = Theme.font(Font.BOLD, 64);

    private final InkColor[] colors;
    private final String[] labels;

    ColorChallenge(int colorCount) {
        InkColor[] all = InkColor.values();
        colors = new InkColor[colorCount];
        labels = new String[colorCount];
        for (int i = 0; i < colorCount; i++) {
            colors[i] = all[i];
            labels[i] = all[i].getButtonLabel();
        }
    }

    @Override String getName() { return "Renk"; }
    @Override String[] getAnswerLabels() { return labels; }
    @Override String getRuleText() { return "Kelimeyi değil, yazının RENGİNİ seç"; }
    @Override String getSwitchedRuleText() { return "Şimdi KELİMEYİ seç!"; }

    @Override
    String getInstructions() {
        return "Ekranda bir renk adı göreceksin, ama çoğu zaman başka bir renkle yazılmış olacak."
                + " Kelimeyi değil, <b>yazının rengini</b> seç. Bu seviyede <b>" + colors.length + " renk</b> var.";
    }

    @Override
    Round newRound(Random random, double matchingChance) {
        int[] pair = pickPair(random, colors.length, matchingChance);
        int ink = pair[0];
        int word = pair[1];
        return new ColorRound(ink, word);
    }

    private class ColorRound implements Round {
        private final int ink;
        private final int word;

        ColorRound(int ink, int word) {
            this.ink = ink;
            this.word = word;
        }

        @Override public int primaryAnswer() { return ink; }
        @Override public int alternateAnswer() { return word; }

        @Override
        public void draw(Graphics2D g, Rectangle area) {
            g.setFont(WORD_FONT);
            g.setColor(colors[ink].getColor());
            drawCentered(g, colors[word].getWord(), area.getCenterX(), baselineForCenter(g, area.getCenterY()));
        }
    }
}
