package com.bombcat.ui;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public final class SwingMain {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { /* Portable Swing default remains available. */ }
            UiStyle.installFonts();
            BombCatPanel panel;
            try { panel = new BombCatPanel(); }
            catch (IllegalStateException error) {
                JOptionPane.showMessageDialog(null, error.getMessage(), "AI Cat could not join", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JFrame frame = new JFrame("BombCat — Midnight Card Club");
            frame.setContentPane(panel);
            frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) { panel.shutdown(); }
            });
            frame.setSize(1280, 900); frame.setMinimumSize(new java.awt.Dimension(1100, 820));
            frame.setLocationRelativeTo(null); frame.setVisible(true);
        });
    }
}
