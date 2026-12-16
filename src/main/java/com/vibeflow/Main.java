package com.vibeflow;

import com.vibeflow.database.DatabaseException;
import com.vibeflow.ui.DashboardFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for VibeFlow.
 */
public class Main {

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing Look and Feel if system L&F is unavailable.
        }

        SwingUtilities.invokeLater(() -> {
            try {
                DashboardFrame frame = new DashboardFrame();
                frame.setVisible(true);
            } catch (DatabaseException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "VibeFlow could not open its SQLite database:\n" + ex.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
