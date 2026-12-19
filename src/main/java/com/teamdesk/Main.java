package com.teamdesk;

import com.formdev.flatlaf.FlatLightLaf;
import com.teamdesk.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 6);
        UIManager.put("Component.arc", 6);
        UIManager.put("TextComponent.arc", 6);
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
