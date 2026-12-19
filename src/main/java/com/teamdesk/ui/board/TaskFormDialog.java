package com.teamdesk.ui.board;

import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Task;
import com.teamdesk.service.TaskService;
import com.teamdesk.ui.Async;
import com.teamdesk.ui.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** The "New task" dialog. */
public class TaskFormDialog extends JDialog {

    private final TaskFormPanel form;

    public TaskFormDialog(MainFrame main, Runnable onCreated) {
        super(main, "New task", true);
        form = new TaskFormPanel(main.getUsers(), main.getDepartments());
        form.setDefaults(main.getMe().getDepartmentId());

        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton create = new JButton("Create");
        create.addActionListener(e -> create(main, create, onCreated));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(create);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        content.add(form, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(create);
        pack();
        setLocationRelativeTo(main);
    }

    private void create(MainFrame main, JButton button, Runnable onCreated) {
        Task task = new Task();
        task.setCreatedBy(main.getMe().getId());
        try {
            form.readInto(task);
        } catch (ValidationException e) {
            Async.showError(this, e);
            return;
        }
        button.setEnabled(false);
        Async.run(this, () -> new TaskService().create(task), id -> {
            dispose();
            onCreated.run();
        }, () -> button.setEnabled(true));
    }
}
