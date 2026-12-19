package com.teamdesk.ui.chat;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** The bar under the messages: File, Image, Task, the text box, and Send. */
public class MessageInputBar extends JPanel {

    private final ChatPanel chat;
    private final JTextField textField = new JTextField();
    private final JButton fileButton = new JButton("File");
    private final JButton imageButton = new JButton("Image");
    private final JButton taskButton = new JButton("Task");
    private final JButton sendButton = new JButton("Send");

    public MessageInputBar(ChatPanel chat) {
        super(new BorderLayout(6, 0));
        this.chat = chat;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        textField.putClientProperty("JTextField.placeholderText", "Type a message...");
        textField.addActionListener(e -> sendText());
        sendButton.addActionListener(e -> sendText());
        fileButton.addActionListener(e -> chooseFile(false));
        imageButton.addActionListener(e -> chooseFile(true));
        taskButton.addActionListener(e -> chat.shareTask());

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        left.add(fileButton);
        left.add(imageButton);
        left.add(taskButton);

        add(left, BorderLayout.WEST);
        add(textField, BorderLayout.CENTER);
        add(sendButton, BorderLayout.EAST);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        textField.setEnabled(enabled);
        fileButton.setEnabled(enabled);
        imageButton.setEnabled(enabled);
        taskButton.setEnabled(enabled);
        sendButton.setEnabled(enabled);
    }

    public void focusText() {
        textField.requestFocusInWindow();
    }

    private void sendText() {
        String text = textField.getText();
        if (text.isBlank()) {
            return;
        }
        chat.sendText(text, () -> textField.setText(""));
    }

    private void chooseFile(boolean image) {
        JFileChooser chooser = new JFileChooser();
        if (image) {
            chooser.setFileFilter(new FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif", "bmp"));
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            chat.sendFile(chooser.getSelectedFile(), image);
        }
    }
}
