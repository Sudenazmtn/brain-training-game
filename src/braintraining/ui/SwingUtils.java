package braintraining.ui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/** Oyunların ve ekranların ortak kullandığı küçük Swing yardımcıları. */
public final class SwingUtils {

    private SwingUtils() {
    }

    /** Bir kez çalışıp duran zamanlayıcı. */
    public static Timer oneShot(int delayMs, ActionListener action) {
        Timer timer = new Timer(delayMs, action);
        timer.setRepeats(false);
        return timer;
    }

    /** Bir tuşa iş bağlar ({@code KeyEvent.VK_...}). */
    public static void bindKey(JComponent component, int keyCode, Runnable action) {
        bindKey(component, KeyStroke.getKeyStroke(keyCode, 0), action);
    }

    /** Bir tuşa ya da tuş birleşimine iş bağlar; iş yalnızca bileşen ekrandayken çalışır. */
    public static void bindKey(JComponent component, KeyStroke key, Runnable action) {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, key.toString());
        component.getActionMap().put(key.toString(), new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (component.isShowing()) {
                    action.run();
                }
            }
        });
    }
}
