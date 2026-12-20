package com.teamdesk.ui.board;

import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Attachment;
import com.teamdesk.model.Message;
import com.teamdesk.model.RoomType;
import com.teamdesk.model.Task;
import com.teamdesk.service.TaskService;
import com.teamdesk.ui.Async;
import com.teamdesk.ui.MainFrame;
import com.teamdesk.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/** The task page: all the task's information in one place. */
public class TaskDetailsDialog extends JDialog {

    private final MainFrame main;
    private final int taskId;
    private final TaskService service = new TaskService();
    private final TaskFormPanel form;
    private final JPanel attachmentsList = new JPanel();
    private final JPanel sharedList = new JPanel();
    private Task task;

    public TaskDetailsDialog(MainFrame main, int taskId) {
        super(main, "Task #" + taskId, true);
        this.main = main;
        this.taskId = taskId;
        form = new TaskFormPanel(main.getUsers(), main.getDepartments());

        attachmentsList.setLayout(new BoxLayout(attachmentsList, BoxLayout.Y_AXIS));
        sharedList.setLayout(new BoxLayout(sharedList, BoxLayout.Y_AXIS));

        JButton addFile = new JButton("Add file");
        addFile.addActionListener(e -> addFile());

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(left(form));
        body.add(Box.createVerticalStrut(8));
        body.add(sectionHeader("Attachments", addFile));
        body.add(left(attachmentsList));
        body.add(Box.createVerticalStrut(8));
        body.add(sectionHeader("Shared in chat", null));
        body.add(left(sharedList));

        // Keep each section at its natural height; extra space goes below.
        Ui.ScrollablePanel holder = new Ui.ScrollablePanel(new BorderLayout());
        holder.add(body, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        JButton delete = new JButton("Delete");
        delete.addActionListener(e -> delete());
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton save = new JButton("Save");
        save.addActionListener(e -> save());

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.add(delete, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.add(cancel);
        right.add(save);
        buttons.add(right, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(save);
        setSize(new Dimension(680, 640));
        setLocationRelativeTo(main);

        load();
    }

    private void load() {
        Async.run(this, () -> new PageData(
                service.findById(taskId),
                service.findAttachments(taskId),
                service.findSharedMessages(taskId, main.getMe().getId())
        ), data -> {
            task = data.task;
            setTitle("Task #" + task.getId() + " - " + task.getTitle());
            form.fill(task);
            showAttachments(data.files);
            showShared(data.shared);
        });
    }

    /** What the task page loads in the background. */
    private static final class PageData {
        final Task task;
        final List<Attachment> files;
        final List<Message> shared;

        PageData(Task task, List<Attachment> files, List<Message> shared) {
            this.task = task;
            this.files = files;
            this.shared = shared;
        }
    }

    private void showAttachments(List<Attachment> files) {
        attachmentsList.removeAll();
        if (files.isEmpty()) {
            attachmentsList.add(Ui.muted("No files yet."));
        }
        for (Attachment file : files) {
            JButton open = new JButton("Open");
            open.addActionListener(e -> Async.run(this, () -> service.loadAttachmentData(file.getId()),
                    data -> Ui.openBytes(this, file.getFileName(), data)));
            JButton save = new JButton("Save");
            save.addActionListener(e -> Async.run(this, () -> service.loadAttachmentData(file.getId()),
                    data -> Ui.saveBytes(this, file.getFileName(), data)));
            JButton remove = new JButton("Remove");
            remove.addActionListener(e -> removeFile(file));

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            buttons.add(open);
            buttons.add(save);
            buttons.add(remove);
            attachmentsList.add(row(new JLabel(file.getFileName() + "  ("
                    + Attachment.readableSize(file.getSizeBytes()) + ")"), buttons));
        }
        attachmentsList.revalidate();
        attachmentsList.repaint();
    }

    private void showShared(List<Message> shared) {
        sharedList.removeAll();
        if (shared.isEmpty()) {
            sharedList.add(Ui.muted("This task has not been shared in chat yet."));
        }
        for (Message m : shared) {
            String where = m.getRoomType() == RoomType.PRIVATE ? "Private chat" : "#" + m.getRoomName();
            JButton go = new JButton("Go to message");
            go.addActionListener(e -> {
                dispose();
                main.showChatMessage(m.getRoomId(), m.getId());
            });
            sharedList.add(row(new JLabel(where + " - " + m.getSenderName() + ", "
                    + Ui.formatTime(m.getSentAt())), go));
        }
        sharedList.revalidate();
        sharedList.repaint();
    }

    private void addFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Async.run(this, () -> {
            service.addAttachment(taskId, chooser.getSelectedFile(), main.getMe().getId());
            return service.findAttachments(taskId);
        }, this::showAttachments);
    }

    private void removeFile(Attachment file) {
        int answer = JOptionPane.showConfirmDialog(this, "Remove " + file.getFileName() + "?",
                "Remove file", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            service.deleteAttachment(file.getId());
            return service.findAttachments(taskId);
        }, this::showAttachments);
    }

    private void save() {
        if (task == null) {
            return;
        }
        try {
            form.readInto(task);
        } catch (ValidationException e) {
            Async.showError(this, e);
            return;
        }
        Async.run(this, () -> {
            service.update(task);
            return null;
        }, ignored -> dispose());
    }

    private void delete() {
        int answer = JOptionPane.showConfirmDialog(this, "Delete this task and its files?",
                "Delete task", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            service.delete(taskId);
            return null;
        }, ignored -> dispose());
    }

    private JPanel sectionHeader(String title, JButton button) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Ui.BORDER),
                BorderFactory.createEmptyBorder(8, 4, 4, 4)));
        header.add(Ui.bold(title), BorderLayout.WEST);
        if (button != null) {
            header.add(button, BorderLayout.EAST);
        }
        return left(header);
    }

    private JPanel row(Component text, Component action) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        row.add(text, BorderLayout.CENTER);
        row.add(action, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private static <T extends javax.swing.JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }
}
