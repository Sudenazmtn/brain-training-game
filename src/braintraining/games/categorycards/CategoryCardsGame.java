package braintraining.games.categorycards;

import braintraining.core.BrainGame;
import braintraining.core.TonePlayer;
import braintraining.ui.DrawUtils;
import braintraining.ui.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Kategori Kartları (Mantık)
 *
 * Oyuncu desteden kart çeker ve ait olduğu gruba sürükler. Grup kartı ("Meyve") boş bir
 * alana konur; kelime kartları ("Elma") o grubun altına eklenir. Bir grubun kelimeleri
 * destede hep grup kartından sonra gelir, yani çekilen her kartın gidebileceği bir yer vardır.
 *
 * Kart çekmek ve bırakmak birer hamledir; yanlış gruba bırakmak fazladan hamle demektir.
 * Yıldızlar hamle sayısına göre verilir ({@link LevelSettings#starsFor}).
 */
public class CategoryCardsGame extends JPanel implements BrainGame {

    private static final int FLASH_MS = 400;
    private static final int FINISH_DELAY_MS = 900;
    private static final int MARGIN = 16;
    private static final int GAP = 10;
    private static final int TOP = 100;
    private static final int HAND_H = 60;
    private static final int HEADER_H = 40;
    private static final Color[] GROUP_COLORS = {
        Theme.ACCENT_MEMORY, Theme.ACCENT_ATTENTION, Theme.ACCENT_LOGIC, Theme.ACCENT_PLANNING
    };

    private record Card(int category, boolean header, String text) {
    }

    private LevelSettings settings = LevelSettings.forLevel(1);
    private final List<Card> deck = new ArrayList<>();
    private final List<List<Card>> columns = new ArrayList<>();
    private final int[] columnCategory = new int[4];
    private Card hand;
    private int moves;
    private int placed;
    private boolean playing;
    private boolean finished;
    private boolean dragging;
    private int dragX;
    private int dragY;
    private int dragDX;
    private int dragDY;
    private int flashColumn = -1;
    private Color flashColor;
    private Runnable onFinish;

    private final TonePlayer tones = new TonePlayer();
    private final JLabel moveLabel = new JLabel();
    private final JLabel leftLabel = new JLabel();
    private final Timer flashTimer = new Timer(FLASH_MS, e -> {
        flashColumn = -1;
        repaint();
    });
    private final Timer finishTimer = new Timer(FINISH_DELAY_MS, e -> {
        if (onFinish != null) {
            onFinish.run();
        }
    });

    public CategoryCardsGame() {
        super(new BorderLayout(0, 12));
        flashTimer.setRepeats(false);
        finishTimer.setRepeats(false);
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        moveLabel.setFont(Theme.font(Font.BOLD, 18));
        moveLabel.setForeground(Theme.TEXT);
        leftLabel.setFont(Theme.font(Font.BOLD, 18));
        leftLabel.setForeground(Theme.TEXT_MUTED);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(moveLabel, BorderLayout.WEST);
        top.add(leftLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(new Board(), BorderLayout.CENTER);

        JLabel hint = new JLabel("Desteye tıkla, açılan kartı sürükleyip bırak", SwingConstants.CENTER);
        hint.setFont(Theme.font(Font.BOLD, 14));
        hint.setForeground(Theme.TEXT_MUTED);
        add(hint, BorderLayout.SOUTH);
        resetState();
    }

    @Override public String getTitle() { return "Kategori Kartları"; }
    @Override public String getSkill() { return "Mantık"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_LOGIC; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return moves; }
    @Override public boolean isLowerScoreBetter() { return true; }
    @Override public String getScoreText() { return moves + " hamle"; }
    @Override public int getStars() { return finished ? settings.starsFor(moves) : 0; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getLevelGoal(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        return "Hedef: " + s.itemCount() + " kartı gruplara ayır · 3★: " + s.minMoves() + " hamle";
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        return "Desteye tıklayıp bir kart çek. <b>Grup kartını</b> boş bir alana, <b>diğer kartları</b> ait oldukları gruba sürükle."
                + "<br><br>Bu seviyede <b>" + s.categories() + " grup</b> ve <b>" + s.itemCount() + " kart</b> var."
                + "<br>Kart çekmek de bırakmak da (yanlış olsa bile) <b>1 hamle</b>. En az hamleyle bitirmeye çalış.";
    }

    @Override
    public void start(int level) {
        stop();
        settings = LevelSettings.forLevel(level);
        tones.preloadAnswerSounds();
        resetState();
        playing = true;
        repaint();
    }

    @Override
    public void stop() {
        playing = false;
        dragging = false;
        flashColumn = -1;
        flashTimer.stop();
        finishTimer.stop();
    }

    private void resetState() {
        moves = 0;
        placed = 0;
        finished = false;
        hand = null;
        dragging = false;
        columns.clear();
        for (int i = 0; i < settings.categories(); i++) {
            columns.add(new ArrayList<>());
        }
        Arrays.fill(columnCategory, -1);
        buildDeck();
        updateLabels();
    }

    /** Desteyi karıştırır, sonra her grubun kartını o grubun kelimelerinden öne alır. */
    private void buildDeck() {
        Random random = new Random();
        deck.clear();
        for (int c = 0; c < settings.categories(); c++) {
            deck.add(new Card(c, true, settings.names()[c]));
            List<String> items = new ArrayList<>(Arrays.asList(settings.items(c)));
            Collections.shuffle(items, random);
            for (int i = 0; i < settings.perCategory(); i++) {
                deck.add(new Card(c, false, items.get(i)));
            }
        }
        Collections.shuffle(deck, random);
        for (int c = 0; c < settings.categories(); c++) {
            int nameIndex = -1;
            int first = -1;
            for (int i = 0; i < deck.size(); i++) {
                Card card = deck.get(i);
                if (card.category() != c) {
                    continue;
                }
                if (card.header()) {
                    nameIndex = i;
                }
                if (first < 0) {
                    first = i;
                }
            }
            if (nameIndex > first) {
                Collections.swap(deck, nameIndex, first);
            }
        }
    }

    private void updateLabels() {
        moveLabel.setText("Hamle: " + moves);
        leftLabel.setText("Kalan kart: " + (settings.totalCards() - placed));
    }

    private void flash(int column, Color color) {
        flashColumn = column;
        flashColor = color;
        flashTimer.restart();
    }

    /** Eldeki kart bir alana bırakıldı: doğruysa yerleşir, yanlışsa elde kalır. */
    private void drop(int column) {
        moves++;
        boolean ok = hand.header() ? columnCategory[column] == -1 : columnCategory[column] == hand.category();
        if (ok) {
            if (hand.header()) {
                columnCategory[column] = hand.category();
            }
            columns.get(column).add(hand);
            hand = null;
            placed++;
            flash(column, Theme.SUCCESS);
            if (placed == settings.totalCards()) {
                finished = true;
                playing = false;
                finishTimer.restart();
                tones.playComplete();
            } else {
                tones.playCorrect();
            }
        } else {
            tones.playError();
            flash(column, Theme.ERROR);
        }
        updateLabels();
    }

    /** Desteyi, eldeki kartı ve grupları çizer; sürükle bırakı dinler. */
    private class Board extends JComponent {

        Board() {
            setPreferredSize(new Dimension(520, 480));
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!playing || !SwingUtilities.isLeftMouseButton(e)) {
                        return;
                    }
                    Point p = e.getPoint();
                    if (hand == null) {
                        if (!deck.isEmpty() && deckRect().contains(p)) {
                            hand = deck.remove(0);
                            moves++;
                            updateLabels();
                            repaint();
                        }
                    } else if (handHome().contains(p)) {
                        dragging = true;
                        dragDX = p.x - handHome().x;
                        dragDY = p.y - handHome().y;
                        dragX = handHome().x;
                        dragY = handHome().y;
                    }
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (!dragging) {
                        return;
                    }
                    dragX = e.getX() - dragDX;
                    dragY = e.getY() - dragDY;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (!dragging) {
                        return;
                    }
                    dragging = false;
                    for (int i = 0; i < columns.size(); i++) {
                        if (columnRect(i).contains(e.getPoint())) {
                            drop(i);
                            break;
                        }
                    }
                    repaint();
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private int columnWidth() {
            int n = settings.categories();
            return (getWidth() - 2 * MARGIN - (n - 1) * GAP) / n;
        }

        private Rectangle columnRect(int i) {
            int w = columnWidth();
            return new Rectangle(MARGIN + i * (w + GAP), TOP, w, getHeight() - TOP - MARGIN);
        }

        private Rectangle deckRect() {
            return new Rectangle(MARGIN, 14, columnWidth(), HAND_H);
        }

        private Rectangle handHome() {
            return new Rectangle(MARGIN + columnWidth() + 30, 14, columnWidth(), HAND_H);
        }

        private Rectangle handRect() {
            Rectangle home = handHome();
            return dragging ? new Rectangle(dragX, dragY, home.width, home.height) : home;
        }

        private Rectangle cardRect(int column, int index) {
            Rectangle col = columnRect(column);
            int x = col.x + 6;
            int w = col.width - 12;
            if (index == 0) {
                return new Rectangle(x, col.y + 8, w, HEADER_H);
            }
            int itemH = Math.max(18, Math.min(32, (col.height - HEADER_H - 26) / settings.perCategory() - 4));
            return new Rectangle(x, col.y + 8 + HEADER_H + 6 + (index - 1) * (itemH + 4), w, itemH);
        }

        private void drawCard(Graphics2D g, Rectangle r, Card card, boolean inGroup) {
            Color fill = card.header() ? GROUP_COLORS[card.category()] : Theme.SURFACE;
            Color border = card.header() ? null : inGroup ? GROUP_COLORS[card.category()] : Theme.BORDER;
            DrawUtils.roundRect(g, r, 12, fill, border);
            DrawUtils.centeredText(g, card.text(), r, Theme.font(Font.BOLD, card.header() ? 15 : 14),
                    card.header() ? Color.WHITE : Theme.TEXT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = DrawUtils.prepare(g);

            for (int i = 0; i < columns.size(); i++) {
                Rectangle col = columnRect(i);
                DrawUtils.roundRect(g2, col, 16, new Color(255, 255, 255, 140), Theme.BORDER);
                if (i == flashColumn) {
                    DrawUtils.roundRect(g2, col, 16, new Color(flashColor.getRed(), flashColor.getGreen(),
                            flashColor.getBlue(), 70), flashColor);
                }
                if (columns.get(i).isEmpty()) {
                    DrawUtils.centeredText(g2, "Boş alan", col, Theme.font(Font.PLAIN, 14), Theme.TEXT_MUTED);
                }
                for (int k = 0; k < columns.get(i).size(); k++) {
                    drawCard(g2, cardRect(i, k), columns.get(i).get(k), true);
                }
            }

            Rectangle deckRect = deckRect();
            if (deck.isEmpty()) {
                DrawUtils.roundRect(g2, deckRect, 12, Theme.TOOLBAR, Theme.BORDER);
                DrawUtils.centeredText(g2, "Deste bitti", deckRect, Theme.font(Font.PLAIN, 14), Theme.TEXT_MUTED);
            } else {
                DrawUtils.roundRect(g2, deckRect, 12, Theme.TEXT, null);
                DrawUtils.centeredText(g2, "Kart çek (" + deck.size() + ")", deckRect,
                        Theme.font(Font.BOLD, 14), Color.WHITE);
            }

            Rectangle home = handHome();
            if (hand == null) {
                DrawUtils.roundRect(g2, home, 12, Theme.TOOLBAR, Theme.BORDER);
            } else if (dragging) {
                DrawUtils.roundRect(g2, home, 12, Theme.TOOLBAR, Theme.BORDER);
                drawCard(g2, handRect(), hand, false);
            } else {
                drawCard(g2, home, hand, false);
            }
            g2.dispose();
        }
    }
}
