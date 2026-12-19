package com.teamdesk.ui.board;

import com.teamdesk.model.Task;
import com.teamdesk.model.TaskStatus;
import com.teamdesk.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** One task on the board. Double-click opens the task page. */
public class TaskCard extends JPanel {

    public TaskCard(Task task, BoardPanel board) {
        super(new BorderLayout());
        Color color = Ui.priorityColor(task.getPriority());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Ui.BORDER),
                        BorderFactory.createMatteBorder(0, 4, 0, 0, color)),
                BorderFactory.createEmptyBorder(6, 8, 4, 6)));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Double-click to open");

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(Ui.bold("<html>" + escape(task.toString()) + "</html>"));
        JLabel priority = new JLabel(task.getPriority().toString());
        priority.setForeground(color.darker());
        info.add(priority);
        info.add(Ui.muted(task.getAssigneeName() == null ? "Unassigned" : task.getAssigneeName()));
        info.add(Ui.muted(dueText(task)));

        JButton left = smallButton("<");
        JButton right = smallButton(">");
        TaskStatus previous = task.getStatus().previous();
        TaskStatus next = task.getStatus().next();
        left.setEnabled(previous != null);
        right.setEnabled(next != null);
        left.setToolTipText(previous == null ? null : "Move to " + previous);
        right.setToolTipText(next == null ? null : "Move to " + next);
        left.addActionListener(e -> board.moveTask(task, previous));
        right.addActionListener(e -> board.moveTask(task, next));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        buttons.setOpaque(false);
        buttons.add(left);
        buttons.add(right);

        add(info, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    board.openTask(task);
                }
            }
        });
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private static String dueText(Task task) {
        if (task.getDueDate() == null) {
            return "No due date";
        }
        return (task.getStatus() == TaskStatus.DONE ? "Was due " : "Due ") + Ui.DAY.format(task.getDueDate());
    }

    private static JButton smallButton(String text) {
        JButton button = new JButton(text);
        button.setMargin(new Insets(0, 6, 0, 6));
        button.setFocusable(false);
        return button;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
