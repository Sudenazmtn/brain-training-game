package braintraining.ui;

import braintraining.data.Account;
import braintraining.data.Records.Player;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

import static braintraining.ui.Widgets.caps;
import static braintraining.ui.Widgets.centered;
import static braintraining.ui.Widgets.label;
import static braintraining.ui.Widgets.left;
import static braintraining.ui.Widgets.transparent;

/**
 * Açılış ekranı: giriş yap, yeni profil aç ya da misafir olarak oyna.
 *
 * Profil, ad ve şifreden oluşur (şifre en az 6 karakter). Yeni profilde şifre iki kez
 * yazılır ve oyuncu bir renk seçer; bu renk menüde ve sıralama tablosunda adının
 * yanındaki yuvarlakta görünür. Hatalar (profil yok, şifre yanlış, ad alınmış…)
 * formun altında açıkça yazılır.
 * Sunucuya bağlanma arka planda yapılır ({@link Background}); bu sırada butonlar kapanır.
 */
public class ProfilePanel extends JPanel {

    /** Yeni profilde seçilebilecek renkler (oyunların renkleri). */
    private static final Color[] COLORS = {
        Theme.ACCENT_MEMORY, Theme.ACCENT_ATTENTION, Theme.ACCENT_FOCUS, Theme.ACCENT_LOGIC,
        Theme.ACCENT_PLANNING, Theme.ACCENT_SPATIAL, Theme.ACCENT_NAVIGATION
    };

    private final Account account;
    private final Consumer<Player> onLoggedIn;

    private final JButton loginTab = new JButton("Giriş yap");
    private final JButton registerTab = new JButton("Yeni profil");
    private final JTextField nameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField repeatField = new JPasswordField();
    private final JLabel repeatTitle = label("Şifre (tekrar)", Font.PLAIN, 13, Theme.TEXT_MUTED);
    private final JLabel passwordHint = label("En az 6 karakter", Font.PLAIN, 12, Theme.TEXT_SUBTLE);
    private final Component repeatGap = Box.createVerticalStrut(10);
    private final JPanel colorRow = transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel colorTitle = label("Renk", Font.PLAIN, 13, Theme.TEXT_MUTED);
    private final JLabel message = label(" ", Font.PLAIN, 13, Theme.ERROR);
    private final JButton submit = ModernButtonUI.primary(new JButton("Giriş yap"));
    private final JButton guestButton = new JButton("Misafir olarak oyna");

    private boolean registerMode;
    private Color selectedColor = Theme.ACCENT_ATTENTION;

    /**
     * @param onLoggedIn giriş ya da kayıt başarılı olunca çalışır
     * @param onGuest    "Misafir olarak oyna"ya basılınca çalışır
     */
    public ProfilePanel(Account account, Consumer<Player> onLoggedIn, Runnable onGuest) {
        super(new GridBagLayout());
        this.account = account;
        this.onLoggedIn = onLoggedIn;
        setBackground(Theme.BACKGROUND);

        JPanel card = new RoundedPanel(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 34, 22, 34));

        card.add(centered(caps("YZ 203 · Günlük zihin egzersizi", Theme.TEXT_MUTED)));
        card.add(Box.createVerticalStrut(6));
        card.add(centered(label("Beyin Antrenmanı", Font.BOLD, 28, Theme.TEXT)));
        card.add(Box.createVerticalStrut(6));
        card.add(centered(label("Skorların kaydedilsin ve sıralamaya gir.", Font.PLAIN, 13, Theme.TEXT_MUTED)));
        card.add(Box.createVerticalStrut(16));
        card.add(centered(createTabs()));
        card.add(Box.createVerticalStrut(14));
        card.add(createForm());
        card.add(Box.createVerticalStrut(8));
        card.add(centered(message));
        card.add(Box.createVerticalStrut(8));

        submit.setFont(Theme.font(Font.BOLD, 15));
        submit.setFocusable(false);
        fullWidth(submit, 44);
        submit.addActionListener(e -> submitForm());
        card.add(centered(submit));

        card.add(Box.createVerticalStrut(14));
        JPanel line = new JPanel();
        line.setBackground(Theme.BORDER);
        line.setMaximumSize(new Dimension(320, 1));
        line.setPreferredSize(new Dimension(320, 1));
        card.add(centered(line));
        card.add(Box.createVerticalStrut(12));

        guestButton.setFont(Theme.mediumFont(13));
        guestButton.setFocusable(false);
        guestButton.addActionListener(e -> onGuest.run());
        card.add(centered(guestButton));
        card.add(Box.createVerticalStrut(6));
        card.add(centered(label("Misafirin skorları yalnızca bu cihazda kalır.", Font.PLAIN, 12,
                Theme.TEXT_SUBTLE)));

        add(card);
        setRegisterMode(false);
    }

    // ------------------------------------------------------------------ yerleşim

    private JComponent createTabs() {
        for (JButton tab : new JButton[] {loginTab, registerTab}) {
            tab.setFont(Theme.mediumFont(13));
            tab.setFocusable(false);
            tab.setPreferredSize(new Dimension(150, 36));
        }
        loginTab.addActionListener(e -> setRegisterMode(false));
        registerTab.addActionListener(e -> setRegisterMode(true));
        JPanel tabs = transparent(new GridLayout(1, 2, 8, 0));
        tabs.add(loginTab);
        tabs.add(registerTab);
        tabs.setMaximumSize(new Dimension(320, 36));
        return tabs;
    }

    private JComponent createForm() {
        styleField(nameField);
        styleField(passwordField);
        styleField(repeatField);
        passwordField.setEchoChar('•');
        repeatField.setEchoChar('•');
        nameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> {
            if (registerMode) {
                repeatField.requestFocusInWindow();
            } else {
                submitForm();
            }
        });
        repeatField.addActionListener(e -> submitForm());

        for (Color color : COLORS) {
            colorRow.add(new ColorDot(color));
        }

        JPanel form = transparent(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(left(label("Ad", Font.PLAIN, 13, Theme.TEXT_MUTED)));
        form.add(Box.createVerticalStrut(4));
        form.add(left(nameField));
        form.add(Box.createVerticalStrut(12));
        form.add(left(passwordTitle()));
        form.add(Box.createVerticalStrut(4));
        form.add(left(passwordField));
        form.add(repeatGap);
        form.add(left(repeatTitle));
        form.add(Box.createVerticalStrut(4));
        form.add(left(repeatField));
        form.add(Box.createVerticalStrut(10));
        form.add(left(colorTitle));
        form.add(Box.createVerticalStrut(6));
        form.add(left(colorRow));
        form.setMaximumSize(new Dimension(320, Integer.MAX_VALUE));
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        return form;
    }

    /** "Şifre" başlığı ve sağında (yeni profilde) "En az 6 karakter" ipucu. */
    private JComponent passwordTitle() {
        JPanel row = transparent(new BorderLayout());
        row.add(label("Şifre", Font.PLAIN, 13, Theme.TEXT_MUTED), BorderLayout.WEST);
        row.add(passwordHint, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(320, 20));
        row.setPreferredSize(new Dimension(320, 20));
        return row;
    }

    private static void styleField(JTextField field) {
        field.setFont(Theme.font(Font.PLAIN, 15));
        field.setForeground(Theme.TEXT);
        field.setBackground(Theme.SURFACE);
        field.setCaretColor(Theme.TEXT);
        field.setBorder(new Widgets.FieldBorder());
        fullWidth(field, 40);
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                field.repaint();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                field.repaint();
            }
        });
    }

    private static void fullWidth(JComponent component, int height) {
        Dimension size = new Dimension(320, height);
        component.setPreferredSize(size);
        component.setMaximumSize(size);
    }

    // ------------------------------------------------------------------ davranış

    private void setRegisterMode(boolean register) {
        registerMode = register;
        ModernButtonUI.setPrimary(loginTab, !register);
        ModernButtonUI.setPrimary(registerTab, register);
        colorTitle.setVisible(register);
        colorRow.setVisible(register);
        repeatGap.setVisible(register);
        repeatTitle.setVisible(register);
        repeatField.setVisible(register);
        passwordHint.setVisible(register);
        repeatField.setText("");
        submit.setText(register ? "Profili oluştur" : "Giriş yap");
        showMessage(" ", Theme.ERROR);
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
    }

    private void submitForm() {
        String name = nameField.getText().trim();
        String password = new String(passwordField.getPassword());

        // Önce basit hatalar burada yakalanır; geri kalanını (ad alınmış, profil yok,
        // şifre yanlış…) veritabanı söyler.
        String problem = null;
        if (name.isEmpty()) {
            problem = "Adını yazmalısın.";
        } else if (name.length() < 2) {
            problem = "Ad en az 2 karakter olmalı.";
        } else if (name.length() > 20) {
            problem = "Ad en fazla 20 karakter olabilir.";
        } else if (password.isEmpty()) {
            problem = "Şifreni yazmalısın.";
        } else if (registerMode && password.length() < 6) {
            problem = "Şifre en az 6 karakter olmalı.";
        } else if (registerMode && !password.equals(new String(repeatField.getPassword()))) {
            problem = "İki şifre aynı değil.";
        }
        if (problem != null) {
            showMessage(problem, Theme.ERROR);
            return;
        }

        setBusy(true);
        showMessage(registerMode ? "Profil oluşturuluyor…" : "Giriş yapılıyor…", Theme.TEXT_MUTED);
        boolean register = registerMode;
        String color = Widgets.toHex(selectedColor);
        Background.run(
                () -> register ? account.register(name, password, color) : account.login(name, password),
                player -> {
                    setBusy(false);
                    onLoggedIn.accept(player);
                },
                error -> {
                    setBusy(false);
                    showMessage(error, Theme.ERROR);
                    passwordField.setText("");
                    repeatField.setText("");
                    passwordField.requestFocusInWindow();
                });
    }

    private void setBusy(boolean busy) {
        for (JComponent c : new JComponent[] {submit, guestButton, loginTab, registerTab, nameField,
                passwordField, repeatField}) {
            c.setEnabled(!busy);
        }
    }

    private void showMessage(String text, Color color) {
        // HTML, uzun mesajın kartı genişletmek yerine alt satıra geçmesini sağlar.
        message.setText(text.isBlank() ? " "
                : "<html><div style='text-align:center; width:300px'>" + text.replace("<", "&lt;") + "</div></html>");
        message.setForeground(color);
    }

    // ------------------------------------------------------------------ küçük bileşenler

    /** Renk seçimindeki tıklanabilir yuvarlak. */
    private class ColorDot extends JComponent {
        private final Color color;

        ColorDot(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(28, 28));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectedColor = ColorDot.this.color;
                    colorRow.repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (color.equals(selectedColor)) {
                g2.setColor(Theme.TEXT);
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(1, 1, 25, 25);
            }
            g2.setColor(color);
            g2.fillOval(5, 5, 18, 18);
            g2.dispose();
        }
    }
}
