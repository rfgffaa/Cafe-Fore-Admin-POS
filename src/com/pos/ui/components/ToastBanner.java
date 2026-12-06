package com.pos.ui.components;

import com.pos.ui.theme.POSTheme;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Komponen notifikasi Toast non-blocking modern untuk umpan balik instan di Admin Back-Office.
 */
public class ToastBanner extends JPanel {

    public enum Type {
        SUCCESS, INFO, WARNING, ERROR
    }

    private final JLabel lblMessage = new JLabel();
    private Color bgColor = POSTheme.PALETTE_EMERALD;
    private final Timer hideTimer;

    public ToastBanner() {
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.LEFT, 12, 6));
        setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        setVisible(false);

        lblMessage.setFont(POSTheme.fontSemiBold(12));
        lblMessage.setForeground(Color.WHITE);
        add(lblMessage);

        hideTimer = new Timer(3200, e -> setVisible(false));
        hideTimer.setRepeats(false);
    }

    public void showToast(String message, Type type) {
        bgColor = switch (type) {
            case SUCCESS -> POSTheme.PALETTE_LEAF;
            case INFO -> POSTheme.PALETTE_TEAL;
            case WARNING -> POSTheme.WARNING;
            case ERROR -> POSTheme.DANGER;
        };
        String prefix = switch (type) {
            case SUCCESS -> "\u2713  ";
            case INFO -> "\u2139  ";
            case WARNING -> "\u26A0  ";
            case ERROR -> "\u2715  ";
        };
        lblMessage.setText(prefix + message);
        setVisible(true);
        repaint();
        hideTimer.restart();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(bgColor);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
        g2.dispose();
        super.paintComponent(g);
    }
}
