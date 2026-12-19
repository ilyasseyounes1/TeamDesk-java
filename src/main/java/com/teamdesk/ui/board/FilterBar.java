package com.teamdesk.ui.board;

import com.teamdesk.model.Department;
import com.teamdesk.model.Priority;
import com.teamdesk.model.TaskFilter;
import com.teamdesk.model.User;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

/** Filters for the board. Every change calls onChange. */
public class FilterBar extends JPanel {

    private final JComboBox<User> assigneeBox = new JComboBox<>();
    private final JComboBox<Department> departmentBox = new JComboBox<>();
    private final JComboBox<Priority> priorityBox = new JComboBox<>();
    private final JTextField searchField = new JTextField(14);
    private final JCheckBox mineBox = new JCheckBox("My tasks");

    public FilterBar(List<User> users, List<Department> departments, Runnable onChange) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 0));

        assigneeBox.addItem(null);
        users.forEach(assigneeBox::addItem);
        departmentBox.addItem(null);
        departments.forEach(departmentBox::addItem);
        priorityBox.addItem(null);
        for (Priority p : Priority.values()) {
            priorityBox.addItem(p);
        }
        assigneeBox.setRenderer(allRenderer());
        departmentBox.setRenderer(allRenderer());
        priorityBox.setRenderer(allRenderer());
        searchField.putClientProperty("JTextField.placeholderText", "Search title...");

        assigneeBox.addActionListener(e -> onChange.run());
        departmentBox.addActionListener(e -> onChange.run());
        priorityBox.addActionListener(e -> onChange.run());
        mineBox.addActionListener(e -> onChange.run());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onChange.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onChange.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onChange.run();
            }
        });

        add(new JLabel("Assignee"));
        add(assigneeBox);
        add(new JLabel("Department"));
        add(departmentBox);
        add(new JLabel("Priority"));
        add(priorityBox);
        add(searchField);
        add(mineBox);
    }

    public TaskFilter getFilter() {
        User assignee = (User) assigneeBox.getSelectedItem();
        Department department = (Department) departmentBox.getSelectedItem();
        return new TaskFilter(
                assignee == null ? null : assignee.getId(),
                department == null ? null : department.getId(),
                (Priority) priorityBox.getSelectedItem(),
                searchField.getText(),
                mineBox.isSelected());
    }

    private static DefaultListCellRenderer allRenderer() {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "All" : value,
                        index, selected, focus);
            }
        };
    }
}
