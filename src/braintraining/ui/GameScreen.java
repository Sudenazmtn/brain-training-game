package braintraining.ui;

import braintraining.core.BrainGame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Bir oyunu, üstünde "Menü" butonu ve bilgi satırı olan bir çerçeve içinde gösterir. */
public class GameScreen extends JPanel {

    public GameScreen(BrainGame game, String headerText, Runnable onBack) {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        JButton backButton = new JButton("← Menü");
        backButton.setFocusable(false);
        backButton.addActionListener(e -> onBack.run());

        JLabel header = new JLabel(headerText);
        header.setFont(Theme.font(Font.BOLD, 15));
        header.setForeground(Theme.TEXT);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(Theme.TOOLBAR);
        toolbar.setBorder(new EmptyBorder(8, 10, 8, 16));
        toolbar.add(backButton, BorderLayout.WEST);
        toolbar.add(header, BorderLayout.EAST);

        add(toolbar, BorderLayout.NORTH);
        add(game.getView(), BorderLayout.CENTER);
    }
}
