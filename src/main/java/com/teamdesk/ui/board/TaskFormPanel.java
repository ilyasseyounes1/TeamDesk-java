package com.teamdesk.ui.board;

import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Department;
import com.teamdesk.model.Priority;
import com.teamdesk.model.Task;
import com.teamdesk.model.TaskStatus;
import com.teamdesk.model.User;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** The task fields, shared by the "New task" dialog and the task page. */
public class TaskFormPanel extends JPanel {

    private final JTextField titleField = new JTextField(30);
    private final JComboBox<TaskStatus> statusBox = new JComboBox<>(TaskStatus.values());
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JComboBox<User> assigneeBox = new JComboBox<>();
    private final JComboBox<Department> departmentBox = new JComboBox<>();
    private final JTextField dueField = new JTextField(10);
    private final JTextArea descriptionArea = new JTextArea(5, 30);

    public TaskFormPanel(List<User> users, List<Department> departments) {
        super(new GridBagLayout());

        assigneeBox.addItem(null);
        users.forEach(assigneeBox::addItem);
        assigneeBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "Unassigned" : value,
                        index, selected, focus);
            }
        });
        departments.forEach(departmentBox::addItem);
        priorityBox.setSelectedItem(Priority.MEDIUM);
        dueField.setToolTipText("Example: 2026-12-20. Leave empty for no due date.");
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        addRow(0, "Title", titleField, null, null);
        addRow(1, "Status", statusBox, "Priority", priorityBox);
        addRow(2, "Assignee", assigneeBox, "Due date", dueField);
        addRow(3, "Department", departmentBox, null, null);

        GridBagConstraints c = constraints(0, 4);
        c.gridwidth = 4;
        add(new JLabel("Description"), c);
        c = constraints(0, 5);
        c.gridwidth = 4;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        add(new JScrollPane(descriptionArea), c);
    }

    public void setDefaults(int departmentId) {
        selectDepartment(departmentId);
    }

    public void fill(Task task) {
        titleField.setText(task.getTitle());
        statusBox.setSelectedItem(task.getStatus());
        priorityBox.setSelectedItem(task.getPriority());
        dueField.setText(task.getDueDate() == null ? "" : task.getDueDate().toString());
        descriptionArea.setText(task.getDescription());
        assigneeBox.setSelectedItem(null);
        for (int i = 1; i < assigneeBox.getItemCount(); i++) {
            if (Integer.valueOf(assigneeBox.getItemAt(i).getId()).equals(task.getAssigneeId())) {
                assigneeBox.setSelectedIndex(i);
            }
        }
        selectDepartment(task.getDepartmentId());
    }

    /** Copies the field values into the task. */
    public void readInto(Task task) throws ValidationException {
        task.setTitle(titleField.getText());
        task.setStatus((TaskStatus) statusBox.getSelectedItem());
        task.setPriority((Priority) priorityBox.getSelectedItem());
        task.setDescription(descriptionArea.getText().trim());

        User assignee = (User) assigneeBox.getSelectedItem();
        task.setAssigneeId(assignee == null ? null : assignee.getId());
        Department department = (Department) departmentBox.getSelectedItem();
        task.setDepartmentId(department == null ? 0 : department.getId());

        String due = dueField.getText().trim();
        try {
            task.setDueDate(due.isEmpty() ? null : LocalDate.parse(due));
        } catch (DateTimeParseException e) {
            throw new ValidationException("The due date must look like 2026-12-20.");
        }
    }

    private void selectDepartment(int departmentId) {
        for (int i = 0; i < departmentBox.getItemCount(); i++) {
            if (departmentBox.getItemAt(i).getId() == departmentId) {
                departmentBox.setSelectedIndex(i);
            }
        }
    }

    private void addRow(int row, String label1, Component field1, String label2, Component field2) {
        add(new JLabel(label1), constraints(0, row));
        GridBagConstraints c = constraints(1, row);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        if (label2 == null) {
            c.gridwidth = 3;
            add(field1, c);
            return;
        }
        add(field1, c);
        add(new JLabel(label2), constraints(2, row));
        c = constraints(3, row);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        add(field2, c);
    }

    private GridBagConstraints constraints(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 8);
        return c;
    }
}
