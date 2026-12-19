package com.teamdesk.ui;

import com.teamdesk.dao.DepartmentDao;
import com.teamdesk.dao.UserDao;
import com.teamdesk.model.Department;
import com.teamdesk.model.User;
import com.teamdesk.service.AuthService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

public class LoginFrame extends JFrame {

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Login");

    public LoginFrame() {
        super("TeamDesk - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel title = new JLabel("TeamDesk");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(Ui.muted("Sign in to your team"));
        fields.add(new JLabel("Username"));
        fields.add(usernameField);
        fields.add(new JLabel("Password"));
        fields.add(passwordField);

        JButton registerButton = new JButton("Create account");
        registerButton.addActionListener(e -> new RegisterDialog(this).setVisible(true));
        loginButton.addActionListener(e -> login());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(registerButton);
        buttons.add(loginButton);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        content.add(title, BorderLayout.NORTH);
        content.add(fields, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);

        setContentPane(content);
        getRootPane().setDefaultButton(loginButton);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    void setUsername(String username) {
        usernameField.setText(username);
        passwordField.requestFocusInWindow();
    }

    private void login() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        loginButton.setEnabled(false);

        Async.run(this, () -> {
            User me = new AuthService().login(username, password);
            return new LoginData(me, new UserDao().findAll(), new DepartmentDao().findAll());
        }, data -> {
            new MainFrame(data.me, data.users, data.departments).setVisible(true);
            dispose();
        }, () -> loginButton.setEnabled(true));
    }

    /** What the login loads before the main window opens. */
    private static final class LoginData {
        final User me;
        final List<User> users;
        final List<Department> departments;

        LoginData(User me, List<User> users, List<Department> departments) {
            this.me = me;
            this.users = users;
            this.departments = departments;
        }
    }
}
