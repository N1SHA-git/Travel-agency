package travelagency.ui;

import travelagency.AppContext;
import travelagency.security.UserSession;
import travelagency.ui.support.BackgroundRunner;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Окно входа в систему. */
public final class LoginFrame extends JFrame {

    private final AppContext context;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Войти");

    public LoginFrame(AppContext context) {
        super("Туристическое агентство - вход");
        this.context = context;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(buildContent());
        getRootPane().setDefaultButton(loginButton);
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel("Автоматизация туристического агентства");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        root.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, "Логин:", usernameField);
        addRow(form, 1, "Пароль:", passwordField);
        root.add(form, BorderLayout.CENTER);

        loginButton.addActionListener(e -> login());
        JPanel buttons = new JPanel();
        buttons.add(loginButton);
        root.add(buttons, BorderLayout.SOUTH);
        return root;
    }

    private static void addRow(JPanel panel, int row, String label, java.awt.Component field) {
        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = row;
        l.anchor = GridBagConstraints.WEST;
        l.insets = new Insets(4, 0, 4, 8);
        panel.add(new JLabel(label), l);
        GridBagConstraints f = new GridBagConstraints();
        f.gridx = 1;
        f.gridy = row;
        f.insets = new Insets(4, 0, 4, 0);
        panel.add(field, f);
    }

    private void login() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        loginButton.setEnabled(false);
        BackgroundRunner.run(this, () -> context.authService().login(username, password), session -> {
            loginButton.setEnabled(true);
            openMain(session);
        }, () -> loginButton.setEnabled(true));
    }

    private void openMain(UserSession session) {
        passwordField.setText("");
        new MainFrame(context, session, this).setVisible(true);
        setVisible(false);
    }
}
