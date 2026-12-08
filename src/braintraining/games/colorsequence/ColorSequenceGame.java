package braintraining.games.colorsequence;

import braintraining.core.BrainGame;
import braintraining.core.Difficulty;
import braintraining.ui.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Random;

/**
 * Renk Sırası (Hafıza)
 *
 * Dört renkli kare sırayla yanar, oyuncu aynı sırayı tıklar. Her doğru turdan
 * sonra diziye bir renk eklenir; ilk hatada oyun biter.
 * Puan: hatasız tamamlanan en uzun dizi. Zorluk: karelerin yanma hızı.
 * Kareler fareyle ya da 1-4 tuşlarıyla seçilebilir.
 */
public class ColorSequenceGame extends JPanel implements BrainGame {

    /** Oyunun o anki durumu. Tıklamaların kabul edilip edilmeyeceğini belirler. */
    private enum Phase { SHOWING, INPUT, ROUND_COMPLETE, GAME_OVER }

    private static final int PAD_COUNT = 4;
    private static final int NO_PAD = -1;
    private static final int MAX_SEQUENCE_LENGTH = 100;

    private static final int FLASH_MS = 200;
    private static final int NEXT_ROUND_DELAY_MS = 800;
    private static final int GAME_OVER_DELAY_MS = 2600;

    private static final Color[] PAD_COLORS = {
        new Color(163, 45, 45), new Color(59, 109, 17), new Color(24, 95, 165), new Color(186, 117, 23)
    };
    private static final Color[] PAD_LIT_COLORS = {
        new Color(247, 120, 120), new Color(170, 225, 110), new Color(120, 185, 245), new Color(250, 205, 100)
    };

    private static final Font ROUND_FONT = Theme.font(Font.BOLD, 18);
    private static final Font MESSAGE_FONT = Theme.font(Font.BOLD, 20);
    private static final Font KEY_HINT_FONT = Theme.font(Font.BOLD, 16);
    private static final Font FOOTER_FONT = Theme.font(Font.PLAIN, 14);
    private static final Color KEY_HINT_COLOR = new Color(255, 255, 255, 170);
    private static final Color EXPECTED_OUTLINE = new Color(120, 230, 90);
    private static final int PAD_GAP = 16;
    private static final int PAD_ARC = 24;
    private static final int TOP_MARGIN = 90;

    private final Random random = new Random();
    private final int[] sequence = new int[MAX_SEQUENCE_LENGTH];

    private final Timer showTimer = new Timer(0, e -> showNextStep());
    private final Timer flashTimer = oneShotTimer(FLASH_MS, e -> setLitPad(NO_PAD));
    private final Timer nextRoundTimer = oneShotTimer(NEXT_ROUND_DELAY_MS, e -> startNextRound());
    private final Timer finishTimer = oneShotTimer(GAME_OVER_DELAY_MS, e -> notifyFinished());

    private Phase phase = Phase.GAME_OVER;
    private int length;
    private int showIndex;
    private int inputIndex;
    private int litPad = NO_PAD;
    private int wrongPad = NO_PAD;      // oyunu bitiren yanlış tıklama
    private int expectedPad = NO_PAD;   // o anda tıklanması gereken kare
    private int score;
    private String message = "";
    private Runnable onFinish;

    public ColorSequenceGame() {
        setBackground(Theme.BACKGROUND);
        setPreferredSize(new Dimension(520, 520));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handlePad(padAt(e.getPoint()));
            }
        });
        bindPadKeys();
    }

    /** 1-4 tuşları (üst sıra ve sayısal tuş takımı) sırasıyla dört kareyi seçer. */
    private void bindPadKeys() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        for (int pad = 0; pad < PAD_COUNT; pad++) {
            String name = "pad" + pad;
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + pad, 0), name);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + pad, 0), name);
            final int selectedPad = pad;
            getActionMap().put(name, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (isShowing()) {
                        handlePad(selectedPad);
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Renk Sırası"; }
    @Override public String getSkill() { return "Hafıza"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_MEMORY; }
    @Override public JComponent getView() { return this; }
    @Override public int getScore() { return score; }
    @Override public String getScoreText() { return score + " tur"; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getInstructions(Difficulty difficulty) {
        return "Kareler sırayla yanacak. Sırayı aklında tut, sonra <b>aynı sırayla</b> tıkla."
                + "<br><br>Her doğru turda sıraya bir renk eklenir. İlk hatada oyun biter."
                + "<br><br>Kısayol: 1, 2, 3, 4 tuşları";
    }

    @Override
    public void start(Difficulty difficulty) {
        stop();
        int stepDelay = stepDelayFor(difficulty);
        showTimer.setDelay(stepDelay);
        showTimer.setInitialDelay(stepDelay);
        length = 0;
        score = 0;
        wrongPad = NO_PAD;
        expectedPad = NO_PAD;
        startNextRound();
    }

    @Override
    public void stop() {
        showTimer.stop();
        flashTimer.stop();
        nextRoundTimer.stop();
        finishTimer.stop();
        litPad = NO_PAD;
    }

    /** Bir karenin ne kadar süre yanık kalacağı (ms). */
    private static int stepDelayFor(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 700;
            case MEDIUM -> 500;
            case HARD -> 350;
        };
    }

    // ------------------------------------------------------------------ oyun akışı

    private void startNextRound() {
        if (length == MAX_SEQUENCE_LENGTH) {
            endGame("Tebrikler! En uzun diziye ulaştın");
            return;
        }
        sequence[length] = random.nextInt(PAD_COUNT);
        length++;
        showIndex = 0;
        inputIndex = 0;
        litPad = NO_PAD;
        phase = Phase.SHOWING;
        message = "İzle...";
        showTimer.restart();
        repaint();
    }

    /** Her tick'te sönük kare varsa sıradakini yakar, yanık kare varsa söndürür. */
    private void showNextStep() {
        if (litPad != NO_PAD) {
            setLitPad(NO_PAD);
            return;
        }
        if (showIndex < length) {
            setLitPad(sequence[showIndex]);
            showIndex++;
        } else {
            showTimer.stop();
            phase = Phase.INPUT;
            message = "Sıra sende: aynı sırayla tıkla";
            repaint();
        }
    }

    private void handlePad(int pad) {
        if (phase != Phase.INPUT || pad == NO_PAD) {
            return;
        }

        setLitPad(pad);
        flashTimer.restart();

        if (pad != sequence[inputIndex]) {
            wrongPad = pad;
            expectedPad = sequence[inputIndex];
            endGame("Yanlış! Ulaştığın tur: " + score);
            return;
        }

        inputIndex++;
        if (inputIndex == length) {
            score = length;
            phase = Phase.ROUND_COMPLETE;
            message = "Doğru! Yeni renk ekleniyor";
            nextRoundTimer.restart();
            repaint();
        }
    }

    private void endGame(String text) {
        phase = Phase.GAME_OVER;
        message = text;
        showTimer.stop();
        finishTimer.restart();
        repaint();
    }

    private void notifyFinished() {
        if (onFinish != null) {
            onFinish.run();
        }
    }

    private void setLitPad(int pad) {
        litPad = pad;
        repaint();
    }

    // ------------------------------------------------------------------ yerleşim

    /** Karelerin boyutu panelin boyutuna göre hesaplanır; pencere büyüyünce kareler de büyür. */
    private Rectangle padBounds(int pad) {
        int size = Math.min((getWidth() - 80 - PAD_GAP) / 2, (getHeight() - 150 - PAD_GAP) / 2);
        int total = 2 * size + PAD_GAP;
        int left = (getWidth() - total) / 2;
        int top = TOP_MARGIN + (getHeight() - 130 - total) / 2;
        int row = pad / 2;
        int col = pad % 2;
        return new Rectangle(left + col * (size + PAD_GAP), top + row * (size + PAD_GAP), size, size);
    }

    private int padAt(Point point) {
        for (int pad = 0; pad < PAD_COUNT; pad++) {
            if (padBounds(pad).contains(point)) {
                return pad;
            }
        }
        return NO_PAD;
    }

    // ------------------------------------------------------------------ çizim

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawRoundCounter(g2);
        drawPads(g2);
        drawMessage(g2);
        drawFooter(g2);
    }

    private void drawRoundCounter(Graphics2D g) {
        g.setColor(Theme.TEXT);
        g.setFont(ROUND_FONT);
        g.drawString("Tur: " + Math.max(length, 1), 20, 34);
    }

    private void drawPads(Graphics2D g) {
        for (int pad = 0; pad < PAD_COUNT; pad++) {
            Rectangle r = padBounds(pad);
            boolean lit = pad == litPad;
            g.setColor(lit ? PAD_LIT_COLORS[pad] : PAD_COLORS[pad]);
            g.fillRoundRect(r.x, r.y, r.width, r.height, PAD_ARC, PAD_ARC);
            if (lit) {
                drawOutline(g, r, Color.WHITE);
            }
            if (pad == wrongPad) {
                drawOutline(g, r, Theme.ERROR);
            } else if (pad == expectedPad) {
                drawOutline(g, r, EXPECTED_OUTLINE);
            }

            g.setFont(KEY_HINT_FONT);
            g.setColor(KEY_HINT_COLOR);
            g.drawString(String.valueOf(pad + 1), r.x + 14, r.y + 26);
        }
    }

    private void drawOutline(Graphics2D g, Rectangle r, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(5));
        g.drawRoundRect(r.x + 4, r.y + 4, r.width - 8, r.height - 8, PAD_ARC - 4, PAD_ARC - 4);
    }

    /** Oyun yanlış tıklamayla bittiyse doğru karenin hangisi olduğunu açıklar. */
    private void drawFooter(Graphics2D g) {
        if (phase != Phase.GAME_OVER || expectedPad == NO_PAD) {
            return;
        }
        String text = "Kırmızı çerçeve senin seçimin, yeşil çerçeve doğrusuydu.";
        g.setFont(FOOTER_FONT);
        g.setColor(Theme.TEXT_MUTED);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, getHeight() - 14);
    }

    private void drawMessage(Graphics2D g) {
        g.setFont(MESSAGE_FONT);
        g.setColor(switch (phase) {
            case GAME_OVER -> Theme.ERROR;
            case ROUND_COMPLETE -> Theme.SUCCESS;
            default -> Theme.TEXT;
        });
        FontMetrics fm = g.getFontMetrics();
        g.drawString(message, (getWidth() - fm.stringWidth(message)) / 2, 70);
    }

    // ------------------------------------------------------------------ yardımcılar

    private static Timer oneShotTimer(int delayMs, ActionListener action) {
        Timer timer = new Timer(delayMs, action);
        timer.setRepeats(false);
        return timer;
    }
}
