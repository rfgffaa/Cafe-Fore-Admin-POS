package com.pos.ui.components;

import com.pos.ui.theme.POSTheme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Komponen Switch Toggle interaktif (Java2D) untuk fitur Toggle Stok Real-Time & Status Kasir.
 */
public class ModernToggleSwitch extends JComponent {

    private boolean selected;
    private String activeLabel = "TERSEDIA";
    private String inactiveLabel = "STOK HABIS";
    private Consumer<Boolean> onToggle;

    public ModernToggleSwitch(boolean initialSelected, Consumer<Boolean> onToggle) {
        this.selected = initialSelected;
        this.onToggle = onToggle;
        setPreferredSize(new Dimension(128, 30));
        setMinimumSize(new Dimension(118, 28));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(POSTheme.fontBold(11));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                selected = !selected;
                repaint();
                if (ModernToggleSwitch.this.onToggle != null) {
                    ModernToggleSwitch.this.onToggle.accept(selected);
                }
            }
        });
    }

    public void setLabels(String activeLabel, String inactiveLabel) {
        this.activeLabel = activeLabel;
        this.inactiveLabel = inactiveLabel;
        repaint();
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelectedQuietly(boolean selected) {
        this.selected = selected;
        repaint();
    }

    public void setOnToggle(Consumer<Boolean> onToggle) {
        this.onToggle = onToggle;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int pillH = Math.min(28, h - 2);
        int py = (h - pillH) / 2;

        Color trackColor = selected ? POSTheme.SUCCESS : POSTheme.DANGER;
        if (!isEnabled()) {
            trackColor = new Color(148, 163, 184);
        }

        g2.setColor(trackColor);
        g2.fillRoundRect(0, py, w, pillH, pillH, pillH);

        int knobSize = pillH - 6;
        int knobY = py + 3;
        int knobX = selected ? (w - knobSize - 4) : 4;

        g2.setColor(Color.WHITE);
        g2.fillOval(knobX, knobY, knobSize, knobSize);

        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        String text = selected ? activeLabel : inactiveLabel;
        int textAreaStart = selected ? 8 : (knobSize + 8);
        int textAreaWidth = w - knobSize - 12;
        int tx = textAreaStart + Math.max(0, (textAreaWidth - fm.stringWidth(text)) / 2);
        int ty = py + ((pillH - fm.getHeight()) / 2) + fm.getAscent();

        g2.drawString(text, tx, ty);
        g2.dispose();
    }
}
