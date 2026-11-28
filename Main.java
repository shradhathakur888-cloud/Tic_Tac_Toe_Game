package crosswire;

import javax.swing.*;
import java.awt.*;

/** CrossWire Duel - a two-computer, real-time Tic-Tac-Toe built with Java Swing and sockets. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "true");
        SwingUtilities.invokeLater(() -> {
            UIManager.put("Button.disabledText", Theme.MUTED);
            UIManager.put("OptionPane.background", Theme.PANEL);
            UIManager.put("Panel.background", Theme.PANEL);
            UIManager.put("OptionPane.messageForeground", Theme.TEXT);
            UIManager.put("Label.foreground", Theme.TEXT);
            try {
                if (Taskbar.isTaskbarSupported()
                        && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                    Taskbar.getTaskbar().setIconImage(Logo.image(256));
                }
            } catch (Exception ignored) { }
            showLobby();
        });
    }

    static void showLobby() {
        new LobbyFrame().setVisible(true);
    }
}
