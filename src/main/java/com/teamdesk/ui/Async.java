package com.teamdesk.ui;

import com.teamdesk.exception.ValidationException;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Runs database work on a background thread with a SwingWorker, then
 * hands the result back on the Swing event dispatch thread.
 */
public final class Async {

    private Async() {
    }

    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onSuccess) {
        run(parent, work, onSuccess, null);
    }

    /** Same as above; onFinished runs after success or failure. */
    public static <T> void run(Component parent, Callable<T> work, Consumer<T> onSuccess, Runnable onFinished) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    showError(parent, e.getCause());
                } finally {
                    if (onFinished != null) {
                        onFinished.run();
                    }
                }
            }
        }.execute();
    }

    public static void showError(Component parent, Throwable error) {
        if (error instanceof ValidationException) {
            JOptionPane.showMessageDialog(parent, error.getMessage(), "Check your input", JOptionPane.WARNING_MESSAGE);
        } else if (error instanceof SQLException) {
            JOptionPane.showMessageDialog(parent,
                    "Database error: " + error.getMessage()
                            + "\n\nCheck that MySQL is running and that db.properties is correct.",
                    "Database error", JOptionPane.ERROR_MESSAGE);
        } else {
            error.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Something went wrong: " + error.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}