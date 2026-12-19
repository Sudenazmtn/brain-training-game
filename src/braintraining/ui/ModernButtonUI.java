package braintraining.ui;

import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Uygulamadaki bütün butonların görünümü: yuvarlak köşeli, düz renkli, gölgesiz.
 *
 * İki tür buton var:
 * <ul>
 *   <li><b>İkincil</b> (varsayılan): beyaz zemin, ince gri çerçeve, koyu yazı.</li>
 *   <li><b>Birincil</b>: koyu zemin, beyaz yazı. Bir ekranda en önemli eylem içindir.
 *       {@link #primary(AbstractButton)} ile seçilir.</li>
 * </ul>
 * Fare üstüne gelince ikincil buton hafifçe grileşir, birincil buton açılır.
 * Basılı tutulan aç/kapa butonu ({@code JToggleButton}) birincil gibi koyu görünür.
 *
 * {@link Theme#install()} bu sınıfı Swing'e tanıtır; böylece oyunların içindeki
 * butonlar da kod değiştirmeden bu görünümü alır.
 */
public class ModernButtonUI extends BasicButtonUI {

    private static final String PRIMARY_KEY = "braintraining.primary";
    private static final ModernButtonUI INSTANCE = new ModernButtonUI();

    /** Swing bu metodu çağırarak butonun görünüm nesnesini alır. */
    public static ComponentUI createUI(JComponent component) {
        return INSTANCE;
    }

    /** Butonu birincil (koyu) yapar ve aynı butonu geri döndürür. */
    public static <T extends AbstractButton> T primary(T button) {
        button.putClientProperty(PRIMARY_KEY, Boolean.TRUE);
        button.repaint();
        return button;
    }

    /** Butonu birincil ya da ikincil yapar (menüde fare satırın üstündeyken kullanılır). */
    public static void setPrimary(AbstractButton button, boolean primary) {
        if (button != null) {
            button.putClientProperty(PRIMARY_KEY, primary ? Boolean.TRUE : null);
            button.repaint();
        }
    }

    @Override
    protected void installDefaults(AbstractButton button) {
        super.installDefaults(button);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        if (button.getBorder() == null || button.getBorder() instanceof UIResource) {
            button.setBorder(new PaddingBorder());
        }
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public void paint(Graphics g, JComponent component) {
        AbstractButton button = (AbstractButton) component;
        ButtonModel model = button.getModel();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        boolean dark = Boolean.TRUE.equals(button.getClientProperty(PRIMARY_KEY)) || model.isSelected();
        boolean enabled = model.isEnabled();
        boolean hover = enabled && model.isRollover();
        boolean pressed = enabled && model.isArmed() && model.isPressed();

        Color fill;
        Color border;
        Color text;
        if (dark) {
            fill = !enabled ? Theme.BORDER_STRONG : (hover || pressed) ? Theme.INK_HOVER : Theme.TEXT;
            border = fill;
            text = Color.WHITE;
        } else {
            fill = pressed ? Theme.BORDER : hover ? Theme.HOVER : Theme.SURFACE;
            border = hover ? Theme.TEXT_SUBTLE : Theme.BORDER_STRONG;
            // Oyun yazı rengini kendisi seçtiyse (setForeground) o renk korunur.
            Color custom = button.getForeground();
            text = !enabled ? Theme.TEXT_SUBTLE : custom instanceof UIResource ? Theme.TEXT : custom;
        }

        // Kısa butonlar hap şeklinde, uzun ve yüksek butonlar yuvarlak köşeli dikdörtgen.
        double w = button.getWidth() - 1;
        double h = button.getHeight() - 1;
        double arc = Math.min(h, 28);
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, w - 0.5, h - 0.5, arc, arc);
        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(border);
        g2.draw(shape);

        paintLabel(g2, button, text);
        g2.dispose();
    }

    /** Yazıyı (ve varsa ikonu) Swing'in hesapladığı yere çizer. */
    private void paintLabel(Graphics2D g, AbstractButton button, Color color) {
        FontMetrics fm = button.getFontMetrics(button.getFont());
        Rectangle view = new Rectangle(button.getWidth(), button.getHeight());
        var insets = button.getInsets();
        view.x += insets.left;
        view.y += insets.top;
        view.width -= insets.left + insets.right;
        view.height -= insets.top + insets.bottom;
        Rectangle iconRect = new Rectangle();
        Rectangle textRect = new Rectangle();
        String text = SwingUtilities.layoutCompoundLabel(button, fm, button.getText(), button.getIcon(),
                button.getVerticalAlignment(), button.getHorizontalAlignment(),
                button.getVerticalTextPosition(), button.getHorizontalTextPosition(),
                view, iconRect, textRect, button.getText() == null ? 0 : button.getIconTextGap());

        if (button.getIcon() != null) {
            button.getIcon().paintIcon(button, g, iconRect.x, iconRect.y);
        }
        if (text != null && !text.isEmpty()) {
            if (button.getClientProperty(javax.swing.plaf.basic.BasicHTML.propertyKey) instanceof
                    javax.swing.text.View html) {
                html.paint(g, textRect);
            } else {
                g.setFont(button.getFont());
                g.setColor(color);
                g.drawString(text, textRect.x, textRect.y + fm.getAscent());
            }
        }
    }

    /** Yazının çevresindeki boşluk; kenarlık çizimini {@link #paint} yaptığı için yalnızca boşluktur. */
    private static final class PaddingBorder extends EmptyBorder implements UIResource {
        PaddingBorder() {
            super(8, 18, 8, 18);
        }
    }
}
