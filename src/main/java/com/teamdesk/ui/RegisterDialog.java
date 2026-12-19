package com.teamdesk.ui;

import com.teamdesk.dao.DepartmentDao;
import com.teamdesk.model.Department;
import com.teamdesk.service.AuthService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

public class RegisterDialog extends JDialog {

    private final JTextField usernameField = new JTextField(18);
    private final JTextField fullNameField = new JTextField(18);
    private final JComboBox<Department> departmentBox = new JComboBox<>();
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);

    public RegisterDialog(LoginFrame owner) {
        super(owner, "Create account", true);

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));
        fields.add(new JLabel("Username"));
        fields.add(usernameField);
        fields.add(new JLabel("Full name"));
        fields.add(fullNameField);
        fields.add(new JLabel("Department"));
        fields.add(departmentBox);
        fields.add(new JLabel("Password"));
        fields.add(passwordField);
        fields.add(new JLabel("Confirm password"));
        fields.add(confirmField);

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton create = new JButton("Create");
        create.addActionListener(e -> create(owner, create));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(create);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 10, 16));
        content.add(fields, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(create);
        pack();
        setLocationRelativeTo(owner);

        Async.run(this, () -> new DepartmentDao().findAll(), list -> list.forEach(departmentBox::addItem));
    }

    private void create(LoginFrame owner, JButton button) {
        String username = usernameField.getText();
        button.setEnabled(false);
        Async.run(this, () -> {
            new AuthService().register(username, fullNameField.getText(),
                    (Department) departmentBox.getSelectedItem(),
                    new String(passwordField.getPassword()), new String(confirmField.getPassword()));
            return null;
        }, ignored -> {
            JOptionPane.showMessageDialog(this, "Account created. You can log in now.");
            owner.setUsername(username.trim().toLowerCase());
            dispose();
        }, () -> button.setEnabled(true));
    }
}
