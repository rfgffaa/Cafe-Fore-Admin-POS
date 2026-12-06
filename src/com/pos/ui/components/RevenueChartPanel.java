package com.pos.ui.components;

import com.pos.core.config.AppConfig;
import com.pos.core.model.ReportModels.DailyRevenuePoint;
import com.pos.ui.theme.POSTheme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/**
 * Grafik Batang Tren Omzet Harian (Java2D Anti-Aliased) menggunakan Palet Warna Standar Kelompok.
 */
public class RevenueChartPanel extends JPanel {

    private List<DailyRevenuePoint> dataPoints = new ArrayList<>();
    private final List<Rectangle> barBounds = new ArrayList<>();
    private int hoveredIndex = -1;

    public RevenueChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(520, 240));

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int found = -1;
                for (int i = 0; i < barBounds.size(); i++) {
                    if (barBounds.get(i).contains(e.getPoint())) {
                        found = i;
                        break;
                    }
                }
                if (found != hoveredIndex) {
                    hoveredIndex = found;
                    if (hoveredIndex >= 0 && hoveredIndex < dataPoints.size()) {
                        DailyRevenuePoint pt = dataPoints.get(hoveredIndex);
                        setToolTipText(pt.getDate().format(AppConfig.DATE_FMT)
                                + " — Omzet: " + AppConfig.formatRupiah(pt.getOmzet())
                                + " (" + pt.getTransactionCount() + " transaksi)");
                    } else {
                        setToolTipText(null);
                    }
                    repaint();
                }
            }
        });
    }

    public void setDataPoints(List<DailyRevenuePoint> points) {
        this.dataPoints = points == null ? new ArrayList<>() : new ArrayList<>(points);
        this.hoveredIndex = -1;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        barBounds.clear();
        int w = getWidth();
        int h = getHeight();

        if (dataPoints.isEmpty()) {
            g2.setFont(POSTheme.fontRegular(13));
            g2.setColor(POSTheme.TEXT_SECONDARY);
            String msg = "Belum ada data transaksi pada rentang filter ini.";
            int sw = g2.getFontMetrics().stringWidth(msg);
            g2.drawString(msg, (w - sw) / 2, h / 2);
            g2.dispose();
            return;
        }

        int leftPad = 68;
        int rightPad = 18;
        int topPad = 24;
        int bottomPad = 36;
        int chartW = Math.max(80, w - leftPad - rightPad);
        int chartH = Math.max(60, h - topPad - bottomPad);

        double maxVal = 0;
        for (DailyRevenuePoint pt : dataPoints) {
            if (pt.getOmzet() > maxVal) {
                maxVal = pt.getOmzet();
            }
        }
        if (maxVal <= 0) {
            maxVal = 100_000;
        } else {
            maxVal = Math.ceil(maxVal / 50_000.0) * 50_000.0;
        }

        int gridLines = 4;
        g2.setFont(POSTheme.fontRegular(11));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i <= gridLines; i++) {
            int y = topPad + chartH - (int) ((i / (double) gridLines) * chartH);
            g2.setColor(new Color(233, 240, 234));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(leftPad, y, leftPad + chartW, y);

            double labelVal = (i / (double) gridLines) * maxVal;
            String yLabel = formatCompactRupiah(labelVal);
            g2.setColor(POSTheme.TEXT_SECONDARY);
            g2.drawString(yLabel, leftPad - fm.stringWidth(yLabel) - 8, y + 4);
        }

        int n = dataPoints.size();
        double slotW = chartW / (double) n;
        int barW = Math.max(12, Math.min(36, (int) (slotW * 0.56)));

        for (int i = 0; i < n; i++) {
            DailyRevenuePoint pt = dataPoints.get(i);
            double ratio = pt.getOmzet() / maxVal;
            int barH = Math.max(pt.getOmzet() > 0 ? 6 : 2, (int) Math.round(ratio * chartH));

            int bx = leftPad + (int) Math.round(i * slotW + (slotW - barW) / 2.0);
            int by = topPad + chartH - barH;

            barBounds.add(new Rectangle(bx, topPad, barW, chartH));

            boolean hovered = (i == hoveredIndex);
            Color topColor = hovered ? POSTheme.PALETTE_TEAL : POSTheme.PALETTE_EMERALD;
            Color botColor = hovered ? POSTheme.PALETTE_LEAF : POSTheme.PALETTE_OLIVE;

            if (pt.getOmzet() == 0) {
                g2.setColor(new Color(216, 224, 217));
                g2.fillRoundRect(bx, topPad + chartH - 3, barW, 3, 3, 3);
            } else {
                g2.setPaint(new GradientPaint(bx, by, topColor, bx, by + barH, botColor));
                g2.fillRoundRect(bx, by, barW, barH, 10, 10);
            }

            String dateLbl = pt.getDate().format(AppConfig.SHORT_DATE_FMT);
            g2.setFont(hovered ? POSTheme.fontBold(11) : POSTheme.fontRegular(11));
            g2.setColor(hovered ? POSTheme.TEXT_PRIMARY : POSTheme.TEXT_SECONDARY);
            int dWidth = g2.getFontMetrics().stringWidth(dateLbl);
            g2.drawString(dateLbl, bx + (barW - dWidth) / 2, topPad + chartH + 20);

            if (hovered || (n <= 7 && pt.getOmzet() > 0)) {
                String valText = formatCompactRupiah(pt.getOmzet());
                g2.setFont(POSTheme.fontBold(10));
                int vw = g2.getFontMetrics().stringWidth(valText);
                g2.setColor(POSTheme.TEXT_PRIMARY);
                g2.drawString(valText, bx + (barW - vw) / 2, Math.max(14, by - 6));
            }
        }

        g2.dispose();
    }

    private String formatCompactRupiah(double v) {
        if (v >= 1_000_000) {
            return String.format(AppConfig.LOCALE_ID, "%.1f jt", v / 1_000_000.0);
        }
        if (v >= 1_000) {
            return String.format(AppConfig.LOCALE_ID, "%.0f rb", v / 1_000.0);
        }
        return "0";
    }
}
