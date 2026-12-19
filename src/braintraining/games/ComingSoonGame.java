package braintraining.games;

import braintraining.core.BrainGame;
import braintraining.ui.Theme;

import javax.swing.*;
import java.awt.*;

/**
 * Henüz yazılmamış bir oyunun yerini tutan geçici ekran.
 * Menü ve "Günlük antrenman" akışı, tüm oyunlar bitmeden test edilebilsin diye var.
 * Gerçek oyun hazır olduğunda Main sınıfındaki ilgili satır değiştirilir.
 */
public class ComingSoonGame extends JPanel implements BrainGame {

    private final String title;
    private final String skill;
    private final Color accentColor;
    private Runnable onFinish;

    public ComingSoonGame(String title, String skill, Color accentColor) {
        super(new GridBagLayout());
        this.title = title;
        this.skill = skill;
        this.accentColor = accentColor;
        setBackground(Theme.BACKGROUND);

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(Theme.font(Font.BOLD, 22));
        titleLabel.setForeground(Theme.TEXT);

        JLabel infoLabel = new JLabel("Bu oyun yapım aşamasında", SwingConstants.CENTER);
        infoLabel.setFont(Theme.font(Font.PLAIN, 16));
        infoLabel.setForeground(Theme.TEXT_MUTED);

        JButton skipButton = new JButton("Geç");
        skipButton.setFocusable(false);
        skipButton.addActionListener(e -> {
            if (onFinish != null) {
                onFinish.run();
            }
        });

        JPanel content = new JPanel(new GridLayout(3, 1, 0, 10));
        content.setOpaque(false);
        content.add(titleLabel);
        content.add(infoLabel);
        content.add(skipButton);
        add(content);
    }

    @Override public String getTitle() { return title; }
    @Override public String getSkill() { return skill; }
    @Override public Color getAccentColor() { return accentColor; }
    @Override public JComponent getView() { return this; }
    @Override public String getInstructions(int level) { return "Bu oyun henüz yapım aşamasında."; }
    @Override public boolean isAvailable() { return false; }
    @Override public void start(int level) { }

    /** Aynı sınıftan birden fazla geçici oyun olduğu için kayıtta başlığı kullanır. */
    @Override public String getId() { return "ComingSoon." + title; }
    @Override public void stop() { }
    @Override public int getScore() { return 0; }
    @Override public String getScoreText() { return "-"; }
    @Override public void setOnFinish(Runnable onFinish) { this.onFinish = onFinish; }
}
