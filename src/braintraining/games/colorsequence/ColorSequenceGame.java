package braintraining.games.colorsequence;

import braintraining.core.BrainGame;
import braintraining.core.Stars;
import braintraining.core.TonePlayer;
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
 * Renkli kareler sırayla yanar ve her kare kendi notasını çalar; oyuncu aynı sırayı
 * tıklar. Her doğru turdan sonra diziye bir renk eklenir; ilk hatada oyun biter.
 * Puan: hatasız tamamlanan en uzun dizi. Seviyeyi geçmek için hedef tura ulaşılır.
 *
 * Seviyeler ({@link LevelSettings} tablosunda):
 * <pre>
 *   1-3    4 kare
 *   4-6    6 kare
 *   7-8    6 kare, her turda hızlanır
 *   9-10   9 kare, hızlanır, dizi TERSTEN tekrarlanır
 *   11     dizi gösterildikten sonra karelerin yeri karışır
 *   12-14  SADECE SES: kareler yanmaz, dizi notalarla verilir
 *   15     sadece ses + tersten
 * </pre>
 *
 * Kareler fareyle ya da 1-9 tuşlarıyla seçilir. M tuşu sesi açıp kapatır.
 */
public class ColorSequenceGame extends JPanel implements BrainGame {

    /** Oyunun o anki durumu. Tıklamaların kabul edilip edilmeyeceğini belirler. */
    private enum Phase { PREVIEW, SHOWING, INPUT, ROUND_COMPLETE, GAME_OVER }

    private static final int MAX_PADS = 9;
    private static final int NO_PAD = -1;
    private static final int MAX_SEQUENCE_LENGTH = 100;

    private static final int FLASH_MS = 220;
    private static final int PREVIEW_STEP_MS = 550;
    private static final int NEXT_ROUND_DELAY_MS = 800;
    private static final int GAME_OVER_DELAY_MS = 2600;

    // Sıra: kırmızı, yeşil, mavi, sarı, mor, turkuaz, pembe, turuncu, kahverengi
    private static final Color[] PAD_COLORS = {
        new Color(163, 45, 45), new Color(59, 109, 17), new Color(24, 95, 165),
        new Color(186, 117, 23), new Color(110, 60, 170), new Color(15, 120, 120),
        new Color(190, 60, 120), new Color(210, 100, 20), new Color(110, 80, 55)
    };
    private static final Color[] PAD_LIT_COLORS = {
        new Color(247, 120, 120), new Color(170, 225, 110), new Color(120, 185, 245),
        new Color(250, 205, 100), new Color(185, 150, 240), new Color(100, 215, 210),
        new Color(245, 150, 195), new Color(255, 170, 90), new Color(190, 160, 130)
    };

    private static final Font ROUND_FONT = Theme.font(Font.BOLD, 18);
    private static final Font MESSAGE_FONT = Theme.font(Font.BOLD, 20);
    private static final Font KEY_HINT_FONT = Theme.font(Font.BOLD, 16);
    private static final Font NOTE_FONT = Theme.font(Font.PLAIN, 13);
    private static final Font FOOTER_FONT = Theme.font(Font.PLAIN, 14);
    private static final Color KEY_HINT_COLOR = new Color(255, 255, 255, 170);
    private static final Color EXPECTED_OUTLINE = new Color(120, 230, 90);
    private static final int PAD_GAP = 14;
    private static final int PAD_ARC = 24;
    private static final int TOP_MARGIN = 100;

    private final Random random = new Random();
    private final TonePlayer tones = new TonePlayer();
    private final int[] sequence = new int[MAX_SEQUENCE_LENGTH];
    private final int[] padAtSlot = new int[MAX_PADS];   // ekrandaki her yerde (slot) hangi kare var

    private final Timer previewTimer = new Timer(PREVIEW_STEP_MS, e -> previewStep());
    private final Timer showTimer = new Timer(0, e -> showNextStep());
    private final Timer flashTimer = oneShotTimer(FLASH_MS, e -> setLitPad(NO_PAD));
    private final Timer nextRoundTimer = oneShotTimer(NEXT_ROUND_DELAY_MS, e -> startNextRound());
    private final Timer finishTimer = oneShotTimer(GAME_OVER_DELAY_MS, e -> notifyFinished());

    private LevelSettings settings = LevelSettings.forLevel(1);
    private Phase phase = Phase.GAME_OVER;
    private int length;
    private int showIndex;
    private int previewIndex;
    private int inputIndex;
    private boolean stepOn;             // gösterimde şu an bir nota/kare çalıyor mu
    private int litPad = NO_PAD;
    private int wrongPad = NO_PAD;      // oyunu bitiren yanlış tıklama
    private int expectedPad = NO_PAD;   // o anda tıklanması gereken kare
    private int score;
    private String message = "";
    private Runnable onFinish;

    public ColorSequenceGame() {
        setBackground(Theme.BACKGROUND);
        setPreferredSize(new Dimension(520, 520));
        resetSlots();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleSlot(slotAt(e.getPoint()));
            }
        });
        bindKeys();
    }

    // ------------------------------------------------------------------ BrainGame

    @Override public String getTitle() { return "Renk Sırası"; }
    @Override public String getSkill() { return "Hafıza"; }
    @Override public Color getAccentColor() { return Theme.ACCENT_MEMORY; }
    @Override public JComponent getView() { return this; }
    @Override public int getLevelCount() { return LevelSettings.LEVEL_COUNT; }
    @Override public int getScore() { return score; }
    @Override public String getScoreText() { return score + " tur"; }
    @Override public int getStars() { return Stars.forScore(score, settings.targetRounds()); }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }

    @Override
    public String getLevelGoal(int level) {
        return "Hedef: " + LevelSettings.forLevel(level).targetRounds() + " tur";
    }

    @Override
    public String getInstructions(int level) {
        LevelSettings s = LevelSettings.forLevel(level);
        StringBuilder text = new StringBuilder();

        if (s.soundOnly()) {
            text.append("<b>Sadece ses seviyesi!</b> Kareler yanmayacak; dizi yalnızca <b>notalarla</b> çalınacak.")
                .append(" Başlamadan önce her karenin sesini bir kez dinleyeceksin.");
        } else {
            text.append("Kareler sırayla yanacak ve her biri kendi notasını çalacak.");
        }
        text.append(" Sırayı aklında tut, sonra ")
            .append(s.reversed() ? "<b>TERSTEN</b> (sondan başa) tıkla." : "<b>aynı sırayla</b> tıkla.");

        text.append("<br><br>Bu seviyede <b>").append(s.padCount()).append(" kare</b> var.");
        if (s.speedsUp()) {
            text.append(" Her turda biraz daha <b>hızlanır</b>.");
        }
        if (s.shufflesPads()) {
            text.append(" Dizi gösterildikten sonra karelerin <b>yeri karışır</b>:"
                    + " sırayı konumdan değil, renkten ve sesten hatırla.");
        }
        text.append("<br>Her doğru turda sıraya bir renk eklenir. İlk hatada oyun biter.");
        text.append("<br><br>Kısayol: 1-").append(s.padCount()).append(" tuşları");
        if (s.soundOnly()) {
            text.append(" · Sesin açık olduğundan emin ol!");
        } else {
            text.append(" · M: sesi aç/kapat");
        }
        return text.toString();
    }

    @Override
    public void start(int level) {
        stop();
        settings = LevelSettings.forLevel(level);
        tones.preload(settings.padCount());
        length = 0;
        score = 0;
        wrongPad = NO_PAD;
        expectedPad = NO_PAD;
        resetSlots();

        if (settings.soundOnly() && soundWorks()) {
            startPreview();
        } else {
            startNextRound();
        }
    }

    @Override
    public void stop() {
        previewTimer.stop();
        showTimer.stop();
        flashTimer.stop();
        nextRoundTimer.stop();
        finishTimer.stop();
        litPad = NO_PAD;
        stepOn = false;
    }

    // ------------------------------------------------------------------ oyun akışı

    /** Sadece-ses seviyelerinde, oyun başlamadan her karenin notasını sırayla tanıtır. */
    private void startPreview() {
        phase = Phase.PREVIEW;
        previewIndex = 0;
        stepOn = false;
        message = "Önce sesleri tanı: her karenin kendi notası var";
        previewTimer.restart();
        repaint();
    }

    private void previewStep() {
        if (stepOn) {
            stepOn = false;
            setLitPad(NO_PAD);
            return;
        }
        if (previewIndex < settings.padCount()) {
            stepOn = true;
            tones.playNote(previewIndex);
            setLitPad(previewIndex);
            previewIndex++;
        } else {
            previewTimer.stop();
            nextRoundTimer.restart();   // kısa bir duraklamadan sonra ilk tur başlar
            message = "Hazır ol, dizi başlıyor...";
            repaint();
        }
    }

    private void startNextRound() {
        if (length == MAX_SEQUENCE_LENGTH) {
            endGame("Tebrikler! En uzun diziye ulaştın");
            return;
        }
        sequence[length] = random.nextInt(settings.padCount());
        length++;
        showIndex = 0;
        inputIndex = 0;
        litPad = NO_PAD;
        stepOn = false;
        phase = Phase.SHOWING;
        message = isListeningMode() ? "Dinle..." : "İzle...";

        int delay = settings.stepDelayForRound(length);
        showTimer.setDelay(delay);
        showTimer.setInitialDelay(delay);
        showTimer.restart();
        repaint();
    }

    /**
     * Her tick'te: bir nota çalıyorsa susturur; çalmıyorsa dizideki sıradaki notayı çalar.
     * Sadece-ses seviyelerinde kare yakılmaz.
     */
    private void showNextStep() {
        if (stepOn) {
            stepOn = false;
            setLitPad(NO_PAD);
            return;
        }
        if (showIndex < length) {
            int pad = sequence[showIndex];
            showIndex++;
            stepOn = true;
            tones.playNote(pad);
            setLitPad(isListeningMode() ? NO_PAD : pad);
        } else {
            showTimer.stop();
            beginInput();
        }
    }

    private void beginInput() {
        phase = Phase.INPUT;
        String order = settings.reversed() ? "TERSTEN tıkla" : "aynı sırayla tıkla";
        if (settings.shufflesPads()) {
            shuffleSlots();
            message = "Kareler yer değiştirdi! Şimdi " + order;
        } else {
            message = "Sıra sende: " + order;
        }
        repaint();
    }

    /** Oyuncunun şu anda tıklaması gereken kare (ters modda sondan başa). */
    private int expectedPadNow() {
        int position = settings.reversed() ? length - 1 - inputIndex : inputIndex;
        return sequence[position];
    }

    private void handleSlot(int slot) {
        if (phase != Phase.INPUT || slot == NO_PAD || slot >= settings.padCount()) {
            return;
        }
        int pad = padAtSlot[slot];

        int expected = expectedPadNow();
        if (pad != expected) {
            tones.playError();
            setLitPad(pad);
            flashTimer.restart();
            wrongPad = pad;
            expectedPad = expected;
            endGame("Yanlış! Ulaştığın tur: " + score);
            return;
        }

        tones.playNote(pad);
        setLitPad(pad);
        flashTimer.restart();

        inputIndex++;
        if (inputIndex == length) {
            score = length;
            phase = Phase.ROUND_COMPLETE;
            message = score == settings.targetRounds()
                    ? "Hedefe ulaştın! Devam et, yıldız topla"
                    : "Doğru! Yeni renk ekleniyor";
            nextRoundTimer.restart();
            repaint();
        }
    }

    private void endGame(String text) {
        phase = Phase.GAME_OVER;
        message = text;
        showTimer.stop();
        previewTimer.stop();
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

    /**
     * Dizi yalnızca sesle mi veriliyor? Ses aygıtı yoksa sadece-ses seviyesi oynanamaz;
     * o durumda kareler yine yanar.
     */
    private boolean isListeningMode() {
        return settings.soundOnly() && soundWorks();
    }

    private boolean soundWorks() {
        return tones.isAvailable() && !tones.isMuted();
    }

    private void toggleSound() {
        if (settings.soundOnly()) {
            return;   // bu seviyeler sessiz oynanamaz
        }
        tones.setMuted(!tones.isMuted());
        repaint();
    }

    // ------------------------------------------------------------------ yerler (slot)

    private void resetSlots() {
        for (int i = 0; i < MAX_PADS; i++) {
            padAtSlot[i] = i;
        }
    }

    /** Karelerin ekrandaki yerlerini karıştırır (Fisher-Yates). Renk ve nota karede kalır. */
    private void shuffleSlots() {
        for (int i = settings.padCount() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = padAtSlot[i];
            padAtSlot[i] = padAtSlot[j];
            padAtSlot[j] = tmp;
        }
    }

    /**
     * Bir yerin ekrandaki dikdörtgeni. Kare sayısına göre 2x2, 3x2 ya da 3x3 dizilir;
     * boyut panelin boyutuna göre hesaplanır.
     */
    private Rectangle slotBounds(int slot) {
        int cols = settings.columns();
        int rows = settings.rows();
        int size = Math.min((getWidth() - 80 - (cols - 1) * PAD_GAP) / cols,
                            (getHeight() - 160 - (rows - 1) * PAD_GAP) / rows);
        int totalWidth = cols * size + (cols - 1) * PAD_GAP;
        int totalHeight = rows * size + (rows - 1) * PAD_GAP;
        int left = (getWidth() - totalWidth) / 2;
        int top = TOP_MARGIN + (getHeight() - 140 - totalHeight) / 2;
        int row = slot / cols;
        int col = slot % cols;
        return new Rectangle(left + col * (size + PAD_GAP), top + row * (size + PAD_GAP), size, size);
    }

    private int slotAt(Point point) {
        for (int slot = 0; slot < settings.padCount(); slot++) {
            if (slotBounds(slot).contains(point)) {
                return slot;
            }
        }
        return NO_PAD;
    }

    /** 1-9 tuşları ekrandaki yerleri seçer; M sesi açıp kapatır. */
    private void bindKeys() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        for (int slot = 0; slot < MAX_PADS; slot++) {
            String name = "slot" + slot;
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + slot, 0), name);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + slot, 0), name);
            final int selected = slot;
            bindAction(name, () -> handleSlot(selected));
        }
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0), "toggleSound");
        bindAction("toggleSound", this::toggleSound);
    }

    private void bindAction(String name, Runnable action) {
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    action.run();
                }
            }
        });
    }

    // ------------------------------------------------------------------ çizim

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawRoundCounter(g2);
        drawMessage(g2);
        drawListeningIndicator(g2);
        drawPads(g2);
        drawFooter(g2);
    }

    private void drawRoundCounter(Graphics2D g) {
        g.setFont(ROUND_FONT);
        g.setColor(Theme.TEXT);
        g.drawString("Tur: " + Math.max(length, 1), 20, 34);

        String goal = "Hedef: " + settings.targetRounds();
        FontMetrics fm = g.getFontMetrics();
        g.setColor(score >= settings.targetRounds() ? Theme.SUCCESS : Theme.TEXT_MUTED);
        g.drawString(goal, getWidth() - 20 - fm.stringWidth(goal), 34);
    }

    private void drawMessage(Graphics2D g) {
        g.setFont(MESSAGE_FONT);
        g.setColor(switch (phase) {
            case GAME_OVER -> Theme.ERROR;
            case ROUND_COMPLETE -> Theme.SUCCESS;
            default -> Theme.TEXT;
        });
        FontMetrics fm = g.getFontMetrics();
        g.drawString(message, (getWidth() - fm.stringWidth(message)) / 2, 66);
    }

    /**
     * Sadece-ses gösteriminde dizinin kaç notadan oluştuğunu noktalarla gösterir:
     * çalınan notalar dolu, çalıyor olan büyük, kalanlar boş.
     */
    private void drawListeningIndicator(Graphics2D g) {
        if (phase != Phase.SHOWING || !isListeningMode()) {
            return;
        }
        int dot = 12;
        int gap = 8;
        int total = length * dot + (length - 1) * gap;
        int x = (getWidth() - total) / 2;
        int y = 80;
        for (int i = 0; i < length; i++) {
            boolean playing = stepOn && i == showIndex - 1;
            boolean played = i < showIndex;
            int size = playing ? dot + 6 : dot;
            int offset = (size - dot) / 2;
            g.setColor(played ? Theme.ACCENT_MEMORY : Theme.STAR_EMPTY);
            g.fillOval(x - offset, y - offset, size, size);
            x += dot + gap;
        }
    }

    private void drawPads(Graphics2D g) {
        for (int slot = 0; slot < settings.padCount(); slot++) {
            int pad = padAtSlot[slot];
            Rectangle r = slotBounds(slot);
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

            g.setColor(KEY_HINT_COLOR);
            g.setFont(KEY_HINT_FONT);
            g.drawString(String.valueOf(slot + 1), r.x + 14, r.y + 26);
            g.setFont(NOTE_FONT);
            String note = TonePlayer.noteName(pad);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(note, r.x + r.width - 12 - fm.stringWidth(note), r.y + r.height - 12);
        }
    }

    private void drawOutline(Graphics2D g, Rectangle r, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(5));
        g.drawRoundRect(r.x + 4, r.y + 4, r.width - 8, r.height - 8, PAD_ARC - 4, PAD_ARC - 4);
    }

    /** Altta: oyun bittiyse doğru karenin açıklaması, değilse ses durumu. */
    private void drawFooter(Graphics2D g) {
        String text;
        if (phase == Phase.GAME_OVER && expectedPad != NO_PAD) {
            text = "Kırmızı çerçeve senin seçimin, yeşil çerçeve doğrusuydu.";
        } else if (!tones.isAvailable()) {
            text = settings.soundOnly()
                    ? "Ses aygıtı bulunamadı: bu seviyede kareler yine yanacak."
                    : "Ses aygıtı bulunamadı, oyun sessiz oynanıyor.";
        } else if (settings.soundOnly()) {
            text = "Bu seviye sesle oynanır, sesin açık olsun.";
        } else {
            text = tones.isMuted() ? "Ses kapalı · açmak için M" : "Ses açık · kapatmak için M";
        }
        g.setFont(FOOTER_FONT);
        g.setColor(Theme.TEXT_MUTED);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, getHeight() - 14);
    }

    // ------------------------------------------------------------------ yardımcılar

    private static Timer oneShotTimer(int delayMs, ActionListener action) {
        Timer timer = new Timer(delayMs, action);
        timer.setRepeats(false);
        return timer;
    }
}
