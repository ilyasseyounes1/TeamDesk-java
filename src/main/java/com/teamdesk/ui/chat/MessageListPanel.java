package com.teamdesk.ui.chat;

import com.teamdesk.model.Attachment;
import com.teamdesk.model.Message;
import com.teamdesk.service.ChatService;
import com.teamdesk.ui.Async;
import com.teamdesk.ui.MainFrame;
import com.teamdesk.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shows the messages of the open room. */
public class MessageListPanel extends JPanel {

    private static final int THUMB_WIDTH = 240;
    private static final int THUMB_HEIGHT = 160;

    private final MainFrame main;
    private final ChatService service;
    private final Ui.ScrollablePanel content = new Ui.ScrollablePanel(null);
    private final JScrollPane scroll;
    private final Map<Integer, JComponent> rows = new HashMap<>();

    public MessageListPanel(MainFrame main, ChatService service) {
        super(new BorderLayout());
        this.main = main;
        this.service = service;
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);
    }

    public void clear() {
        rows.clear();
        content.removeAll();
        content.revalidate();
        content.repaint();
    }

    /** Adds messages that are not shown yet, then scrolls to the bottom. */
    public void append(List<Message> messages) {
        boolean added = false;
        for (Message m : messages) {
            if (!rows.containsKey(m.getId())) {
                JComponent row = buildRow(m);
                rows.put(m.getId(), row);
                content.add(row);
                added = true;
            }
        }
        if (added) {
            content.revalidate();
            content.repaint();
            SwingUtilities.invokeLater(() -> {
                JScrollBar bar = scroll.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            });
        }
    }

    /** Scrolls to one message and colors it, for "Go to message". */
    public void highlight(int messageId) {
        JComponent row = rows.get(messageId);
        if (row == null) {
            return;
        }
        row.setOpaque(true);
        row.setBackground(Ui.HIGHLIGHT);
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(
                () -> content.scrollRectToVisible(row.getBounds())));
    }

    private JComponent buildRow(Message m) {
        JPanel row = new JPanel(new BorderLayout(0, 2)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 4));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel header = new JLabel("<html><b>" + escape(m.getSenderName()) + "</b>&nbsp;&nbsp;<font color='#888888'>"
                + Ui.formatTime(m.getSentAt()) + "</font></html>");
        row.add(header, BorderLayout.NORTH);
        row.add(buildBody(m), BorderLayout.CENTER);
        return row;
    }

    private JComponent buildBody(Message m) {
        switch (m.getType()) {
            case IMAGE:
                return m.getAttachmentId() == null ? Ui.muted("Image deleted") : imageBody(m);
            case FILE:
                return m.getAttachmentId() == null ? Ui.muted("File deleted") : fileBody(m);
            case TASK:
                return m.getTaskId() == null ? Ui.muted("Task deleted") : taskBody(m);
            default:
                JTextArea text = new JTextArea(m.getBody());
                text.setEditable(false);
                text.setLineWrap(true);
                text.setWrapStyleWord(true);
                text.setOpaque(false);
                text.setBorder(BorderFactory.createEmptyBorder());
                return text;
        }
    }

    private JComponent imageBody(Message m) {
        JLabel image = new JLabel("Loading " + m.getAttachmentName() + "...");
        image.setBorder(BorderFactory.createLineBorder(Ui.BORDER));
        image.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        image.setToolTipText("Click to open " + m.getAttachmentName());

        Async.run(this, () -> {
            byte[] data = service.loadAttachmentData(m.getAttachmentId());
            return ImageIO.read(new ByteArrayInputStream(data));
        }, picture -> {
            if (picture == null) {
                image.setText(m.getAttachmentName() + " (cannot be shown)");
                return;
            }
            image.setText(null);
            image.setIcon(new ImageIcon(thumbnail(picture)));
            image.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showFullImage(m.getAttachmentName(), picture);
                }
            });
            content.revalidate();
        });
        return wrap(image);
    }

    private JComponent fileBody(Message m) {
        JButton save = new JButton("Save");
        save.addActionListener(e -> Async.run(this, () -> service.loadAttachmentData(m.getAttachmentId()),
                data -> Ui.saveBytes(this, m.getAttachmentName(), data)));

        JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        box.setBackground(new Color(250, 251, 252));
        box.setBorder(BorderFactory.createLineBorder(Ui.BORDER));
        box.add(new JLabel(m.getAttachmentName()));
        box.add(Ui.muted(Attachment.readableSize(m.getAttachmentSize())));
        box.add(save);
        return wrap(box);
    }

    private JComponent taskBody(Message m) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(250, 251, 252));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Ui.BORDER),
                        BorderFactory.createMatteBorder(0, 4, 0, 0, new Color(47, 111, 190))),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        card.add(Ui.bold("#" + m.getTaskId() + " " + m.getTaskTitle()));
        card.add(Ui.muted(m.getTaskStatus() + "  -  click to open"));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                main.openTask(m.getTaskId());
            }
        });
        return wrap(card);
    }

    private void showFullImage(String name, BufferedImage picture) {
        JDialog dialog = new JDialog(main, name, false);
        dialog.add(new JScrollPane(new JLabel(new ImageIcon(picture))));
        dialog.setSize(Math.min(picture.getWidth() + 40, 1000), Math.min(picture.getHeight() + 60, 750));
        dialog.setLocationRelativeTo(main);
        dialog.setVisible(true);
    }

    private static Image thumbnail(BufferedImage picture) {
        double scale = Math.min(1.0, Math.min(
                (double) THUMB_WIDTH / picture.getWidth(), (double) THUMB_HEIGHT / picture.getHeight()));
        int w = Math.max(1, (int) (picture.getWidth() * scale));
        int h = Math.max(1, (int) (picture.getHeight() * scale));
        return picture.getScaledInstance(w, h, Image.SCALE_SMOOTH);
    }

    /** Keeps a component at its natural size instead of stretching it. */
    private static JComponent wrap(JComponent component) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        panel.setOpaque(false);
        panel.add(component);
        return panel;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}