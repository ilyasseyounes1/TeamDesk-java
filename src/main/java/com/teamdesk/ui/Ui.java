package com.teamdesk.ui;

import com.teamdesk.model.Priority;

import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small helpers shared by the screens. */
public final class Ui {

    public static final Color MUTED = new Color(110, 110, 110);
    public static final Color BORDER = new Color(210, 214, 220);
    public static final Color PANEL_BG = new Color(238, 240, 243);
    public static final Color HIGHLIGHT = new Color(255, 243, 196);

    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Ui() {
    }

    public static Color priorityColor(Priority priority) {
        switch (priority) {
            case HIGH:
                return new Color(217, 83, 79);
            case MEDIUM:
                return new Color(224, 168, 0);
            default:
                return new Color(76, 175, 80);
        }
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel bold(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    /** "10:02" for today, "Dec 14 10:02" for other days. */
    public static String formatTime(LocalDateTime time) {
        if (time.toLocalDate().equals(LocalDate.now())) {
            return TIME.format(time);
        }
        return DAY.format(time) + " " + TIME.format(time);
    }

    /** Asks where to save, then writes the bytes. */
    public static void saveBytes(Component parent, String fileName, byte[] data) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(fileName));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.write(chooser.getSelectedFile().toPath(), data);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Could not save the file: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Writes the bytes to a temporary file and opens it with the default program. */
    public static void openBytes(Component parent, String fileName, byte[] data) {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            JOptionPane.showMessageDialog(parent, "Opening files is not supported here. Use Save instead.");
            return;
        }
        try {
            Path folder = Files.createTempDirectory("teamdesk");
            Path file = folder.resolve(fileName);
            Files.write(file, data);
            file.toFile().deleteOnExit();
            folder.toFile().deleteOnExit();
            Desktop.getDesktop().open(file.toFile());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Could not open the file: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** A panel that fills the width of its scroll pane, so text can wrap. */
    public static class ScrollablePanel extends JPanel implements Scrollable {

        public ScrollablePanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}