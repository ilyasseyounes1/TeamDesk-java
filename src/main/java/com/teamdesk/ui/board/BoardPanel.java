package com.teamdesk.ui.board;

import com.teamdesk.model.Task;
import com.teamdesk.model.TaskFilter;
import com.teamdesk.model.TaskStatus;
import com.teamdesk.service.TaskService;
import com.teamdesk.ui.Async;
import com.teamdesk.ui.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The task board: a filter bar on top and four columns. */
public class BoardPanel extends JPanel {

    private final MainFrame main;
    private final TaskService service = new TaskService();
    private final FilterBar filterBar;
    private final Map<TaskStatus, ColumnPanel> columns = new EnumMap<>(TaskStatus.class);
    private List<Task> allTasks = new ArrayList<>();

    public BoardPanel(MainFrame main) {
        super(new BorderLayout(0, 10));
        this.main = main;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        filterBar = new FilterBar(main.getUsers(), main.getDepartments(), this::showTasks);

        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> reload());
        JButton newTask = new JButton("New task");
        newTask.putClientProperty("JButton.buttonType", "default");
        newTask.addActionListener(e -> new TaskFormDialog(main, this::reload).setVisible(true));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.add(refresh);
        actions.add(newTask);

        JPanel top = new JPanel(new BorderLayout());
        top.add(filterBar, BorderLayout.CENTER);
        top.add(actions, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(1, 4, 10, 0));
        for (TaskStatus status : TaskStatus.values()) {
            ColumnPanel column = new ColumnPanel(status);
            columns.put(status, column);
            grid.add(column);
        }

        add(top, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
        reload();
    }

    /** Loads all tasks from the database, then shows the ones that match the filters. */
    public void reload() {
        Async.run(this, service::findAll, tasks -> {
            allTasks = tasks;
            showTasks();
        });
    }

    void openTask(Task task) {
        main.openTask(task.getId());
    }

    void moveTask(Task task, TaskStatus newStatus) {
        Async.run(this, () -> {
            service.move(task, newStatus);
            return null;
        }, ignored -> reload());
    }

    private void showTasks() {
        TaskFilter filter = filterBar.getFilter();
        int myId = main.getMe().getId();
        Map<TaskStatus, List<Task>> byStatus = allTasks.stream()
                .filter(t -> filter.matches(t, myId))
                .collect(Collectors.groupingBy(Task::getStatus));
        for (TaskStatus status : TaskStatus.values()) {
            columns.get(status).setTasks(byStatus.getOrDefault(status, List.of()), this);
        }
    }
}
