package com.pos.ui.components;

import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Panel kartu bersudut membulat (Rounded Card) & komponen KPI Stat Card.
 */
public class RoundedCardPanel extends JPanel {

    private final int arc;
    private Color accentTopColor;

    public RoundedCardPanel() {
        this(new BorderLayout(), 18, null);
    }

    public RoundedCardPanel(LayoutManager layout) {
        this(layout, 18, null);
    }

    public RoundedCardPanel(LayoutManager layout, int arc, Color accentTopColor) {
        super(layout);
        this.arc = arc;
        this.accentTopColor = accentTopColor;
        setOpaque(false);
        setBackground(POSTheme.BG_CARD);
    }

    public void setAccentTopColor(Color accentTopColor) {
        this.accentTopColor = accentTopColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);

        if (accentTopColor != null) {
            g2.setColor(accentTopColor);
            g2.fillRoundRect(0, 0, w - 1, 6, arc, arc);
            g2.fillRect(0, 3, w - 1, 3);
        }

        g2.setColor(POSTheme.BORDER_COLOR);
        g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

        g2.dispose();
        super.paintComponent(g);
    }

    /**
     * Komponen kartu ringkasan KPI untuk Dashboard Admin.
     */
    public static class KpiStatCard extends RoundedCardPanel {
        private final JLabel lblTitle;
        private final JLabel lblValue;
        private final JLabel lblSub;

        public KpiStatCard(String title, String initialValue, String subtitle, Color accentColor) {
            super(new BorderLayout(), 16, accentColor);
            setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

            lblTitle = new JLabel(title);
            lblTitle.setFont(POSTheme.fontBold(12));
            lblTitle.setForeground(POSTheme.TEXT_SECONDARY);

            lblValue = new JLabel(initialValue);
            lblValue.setFont(POSTheme.fontBold(21));
            lblValue.setForeground(POSTheme.TEXT_PRIMARY);

            lblSub = new JLabel(subtitle);
            lblSub.setFont(POSTheme.fontRegular(11));
            lblSub.setForeground(accentColor.darker());

            content.add(lblTitle);
            content.add(Box.createVerticalStrut(6));
            content.add(lblValue);
            content.add(Box.createVerticalStrut(4));
            content.add(lblSub);

            add(content, BorderLayout.CENTER);
        }

        public void updateStat(String value, String subtitle) {
            lblValue.setText(value);
            lblSub.setText(subtitle);
        }
    }
}
