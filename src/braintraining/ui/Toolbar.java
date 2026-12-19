package braintraining.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * Ekranların üstündeki ince çubuk: solda geri butonu, sağda kısa bilgi.
 * Seviye haritası ve oyun ekranı aynı çubuğu kullanır.
 */
class Toolbar extends JPanel {

    Toolbar(String backLabel, String infoText, Runnable onBack) {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 20)));

        JButton back = new JButton(backLabel);
        back.setFont(Theme.mediumFont(13));
        back.setFocusable(false);
        back.addActionListener(e -> onBack.run());

        JLabel info = new JLabel(infoText);
        info.setFont(Theme.font(Font.BOLD, 14));
        info.setForeground(Theme.TEXT);

        add(back, BorderLayout.WEST);
        add(info, BorderLayout.EAST);
    }
}
