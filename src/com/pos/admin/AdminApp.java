package com.pos.admin;

import com.pos.admin.view.AdminLoginFrame;
import com.pos.core.dao.LocalDataStore;
import com.pos.ui.theme.POSTheme;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Entry Point Utama — Aplikasi Admin (Back-Office) Cafe Fore
 * Dilengkapi global uncaught exception handler agar aplikasi tangguh dan tidak mudah crash.
 */
public class AdminApp {

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) ->
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        null,
                        "Terjadi kesalahan tak terduga:\n" + throwable.getMessage(),
                        "Peringatan Sistem Cafe Fore",
                        JOptionPane.ERROR_MESSAGE
                ))
        );

        POSTheme.setup();
        LocalDataStore.getInstance();

        SwingUtilities.invokeLater(() -> {
            AdminLoginFrame loginFrame = new AdminLoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
