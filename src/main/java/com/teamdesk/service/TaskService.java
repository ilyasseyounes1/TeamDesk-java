package com.teamdesk.service;

import com.teamdesk.dao.AttachmentDao;
import com.teamdesk.dao.MessageDao;
import com.teamdesk.dao.TaskDao;
import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Attachment;
import com.teamdesk.model.Message;
import com.teamdesk.model.Task;
import com.teamdesk.model.TaskStatus;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class TaskService {

    private final TaskDao taskDao = new TaskDao();
    private final AttachmentDao attachmentDao = new AttachmentDao();
    private final MessageDao messageDao = new MessageDao();

    public List<Task> findAll() throws SQLException {
        return taskDao.findAll();
    }

    public Task findById(int id) throws SQLException, ValidationException {
        Task task = taskDao.findById(id);
        if (task == null) {
            throw new ValidationException("This task was deleted.");
        }
        return task;
    }

    public int create(Task task) throws ValidationException, SQLException {
        validate(task);
        return taskDao.insert(task);
    }

    public void update(Task task) throws ValidationException, SQLException {
        validate(task);
        taskDao.update(task);
    }

    public void move(Task task, TaskStatus newStatus) throws SQLException {
        if (newStatus != null) {
            taskDao.updateStatus(task.getId(), newStatus);
        }
    }

    public void delete(int taskId) throws SQLException {
        taskDao.delete(taskId);
    }

    public List<Attachment> findAttachments(int taskId) throws SQLException {
        return attachmentDao.findByTask(taskId);
    }

    public void addAttachment(int taskId, File file, int userId) throws ValidationException, IOException, SQLException {
        Attachment a = FileReader.read(file, userId);
        a.setTaskId(taskId);
        try (Connection c = DatabaseConnection.getConnection()) {
            attachmentDao.insert(c, a);
        }
    }

    public void deleteAttachment(int attachmentId) throws SQLException {
        attachmentDao.delete(attachmentId);
    }

    public byte[] loadAttachmentData(int attachmentId) throws SQLException, ValidationException {
        byte[] data = attachmentDao.loadData(attachmentId);
        if (data == null) {
            throw new ValidationException("This file was deleted.");
        }
        return data;
    }

    /** Chat messages that link this task, in rooms the user can see. */
    public List<Message> findSharedMessages(int taskId, int userId) throws SQLException {
        return messageDao.findByTask(taskId, userId);
    }

    private void validate(Task task) throws ValidationException {
        String title = task.getTitle() == null ? "" : task.getTitle().trim();
        if (title.isEmpty()) {
            throw new ValidationException("The title is required.");
        }
        if (title.length() > 150) {
            throw new ValidationException("The title must be 150 characters or less.");
        }
        if (task.getDepartmentId() <= 0) {
            throw new ValidationException("Choose a department.");
        }
        task.setTitle(title);
    }
}
