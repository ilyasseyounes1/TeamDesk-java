package com.teamdesk.ui.board;

import com.teamdesk.model.Task;
import com.teamdesk.model.TaskStatus;
import com.teamdesk.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.util.List;

/** One board column, such as "To Do". */
public class ColumnPanel extends JPanel {

    private final TaskStatus status;
    private final JLabel title;
    private final Ui.ScrollablePanel cards = new Ui.ScrollablePanel(null);

    public ColumnPanel(TaskStatus status) {
        super(new BorderLayout(0, 6));
        this.status = status;
        setBackground(Ui.PANEL_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Ui.BORDER),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));

        title = Ui.bold(status.toString().toUpperCase());
        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        cards.setOpaque(false);

        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        add(title, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    public void setTasks(List<Task> tasks, BoardPanel board) {
        title.setText(status.toString().toUpperCase() + " (" + tasks.size() + ")");
        cards.removeAll();
        for (Task task : tasks) {
            cards.add(new TaskCard(task, board));
            cards.add(Box.createVerticalStrut(8));
        }
        cards.revalidate();
        cards.repaint();
    }
}
