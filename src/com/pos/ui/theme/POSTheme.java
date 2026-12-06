package com.pos.ui.theme;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Konfigurasi terpusat Tema FlatLaf 3.6.1 mengikuti Palet Warna Resmi Cafe Fore:
 *   1. Olive Forest    : #30561D (48, 86, 29)
 *   2. Leaf Green      : #2F7020 (47, 112, 32)
 *   3. Deep Emerald    : #135621 (19, 86, 33)
 *   4. Dark Espresso   : #291F1E (41, 31, 30)
 *   5. Deep Ocean Teal : #0D455C (13, 69, 92)
 *
 * Dilengkapi zebra striping tabel, pill status badge Java2D, dan efek hover tombol responsif.
 */
public final class POSTheme {

    // 5 Warna Resmi Palet Standar Kelompok
    public static final Color PALETTE_OLIVE = new Color(0x30, 0x56, 0x1D);    // #30561D
    public static final Color PALETTE_LEAF = new Color(0x2F, 0x70, 0x20);     // #2F7020
    public static final Color PALETTE_EMERALD = new Color(0x13, 0x56, 0x21);  // #135621
    public static final Color PALETTE_ESPRESSO = new Color(0x29, 0x1F, 0x1E); // #291F1E
    public static final Color PALETTE_TEAL = new Color(0x0D, 0x45, 0x5C);     // #0D455C

    // Mapping Semantik UI Back-Office
    public static final Color BG_APP = new Color(243, 246, 243);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color ROW_ALT = new Color(247, 250, 247);
    public static final Color ROW_SELECT = new Color(224, 241, 222);

    public static final Color SIDEBAR_BG = PALETTE_ESPRESSO;
    public static final Color SIDEBAR_HOVER = new Color(62, 49, 47);
    public static final Color SIDEBAR_ACTIVE = PALETTE_EMERALD;

    public static final Color PRIMARY = PALETTE_EMERALD;
    public static final Color PRIMARY_DARK = PALETTE_OLIVE;
    public static final Color PRIMARY_SOFT = new Color(233, 243, 231);

    public static final Color SUCCESS = PALETTE_LEAF;
    public static final Color SUCCESS_SOFT = new Color(220, 245, 217);

    public static final Color INFO = PALETTE_TEAL;
    public static final Color INFO_SOFT = new Color(219, 237, 245);

    public static final Color DANGER = new Color(185, 28, 28);
    public static final Color DANGER_SOFT = new Color(254, 226, 226);

    public static final Color WARNING = new Color(180, 83, 9);
    public static final Color WARNING_SOFT = new Color(254, 243, 199);

    public static final Color TEXT_PRIMARY = PALETTE_ESPRESSO;
    public static final Color TEXT_SECONDARY = new Color(92, 99, 94);
    public static final Color BORDER_COLOR = new Color(216, 224, 217);

    private POSTheme() {
    }

    public static void setup() {
        try {
            UIManager.put("Button.arc", 12);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("CheckBox.arc", 6);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Component.accentColor", PRIMARY);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
            UIManager.put("Table.selectionBackground", ROW_SELECT);
            UIManager.put("Table.selectionForeground", TEXT_PRIMARY);

            FlatLightLaf.setup();
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignoredAgain) {
            }
        }
    }

    public static Font fontBold(int size) {
        return new Font("Segoe UI", Font.BOLD, size);
    }

    public static Font fontSemiBold(int size) {
        return new Font("Segoe UI Semibold", Font.PLAIN, size);
    }

    public static Font fontRegular(int size) {
        return new Font("Segoe UI", Font.PLAIN, size);
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY, PALETTE_OLIVE, Color.WHITE, fontBold(13));
    }

    public static JButton createSuccessButton(String text) {
        return createStyledButton(text, PALETTE_LEAF, PALETTE_EMERALD, Color.WHITE, fontBold(13));
    }

    public static JButton createTealButton(String text) {
        return createStyledButton(text, PALETTE_TEAL, new Color(8, 52, 70), Color.WHITE, fontBold(13));
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER_SOFT, new Color(252, 202, 202), DANGER, fontBold(12));
    }

    public static JButton createSecondaryButton(String text) {
        return createStyledButton(text, Color.WHITE, new Color(238, 244, 238), TEXT_PRIMARY, fontSemiBold(13));
    }

    private static JButton createStyledButton(String text, Color normalBg, Color hoverBg, Color fg, Font font) {
        JButton btn = new JButton(text);
        btn.setFont(font);
        btn.setBackground(normalBg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMargin(new Insets(8, 15, 8, 15));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(normalBg);
            }
        });
        return btn;
    }

    public static void styleTextField(JTextField field, String placeholder) {
        field.setFont(fontRegular(13));
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.putClientProperty("JTextField.showClearButton", true);
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 36));
    }

    public static void styleSearchField(JTextField field, String placeholder) {
        styleTextField(field, placeholder);
        field.setToolTipText("Ketik langsung untuk memfilter data secara real-time");
        field.setBackground(new Color(250, 252, 250));
    }

    public static void styleTable(JTable table, int rowHeight) {
        table.setRowHeight(rowHeight);
        table.setFont(fontRegular(13));
        table.setGridColor(new Color(232, 238, 233));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(ROW_SELECT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setIntercellSpacing(new Dimension(0, 1));

        // Zebra striping renderer default untuk seluruh kolom teks/angka
        table.setDefaultRenderer(Object.class, createZebraRenderer(SwingConstants.LEFT));
        table.setDefaultRenderer(Integer.class, createZebraRenderer(SwingConstants.CENTER));

        JTableHeader header = table.getTableHeader();
        header.setFont(fontBold(12));
        header.setBackground(new Color(241, 246, 241));
        header.setForeground(PALETTE_ESPRESSO);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
    }

    /**
     * Renderer tabel modern dengan warna baris berselang-seling (zebra striping) & padding lega.
     */
    public static DefaultTableCellRenderer createZebraRenderer(int horizontalAlignment) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                lbl.setHorizontalAlignment(horizontalAlignment);
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    lbl.setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                    lbl.setForeground(TEXT_PRIMARY);
                } else {
                    lbl.setBackground(ROW_SELECT);
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        };
    }

    /**
     * Renderer Status Badge berbentuk pil membulat (Java2D) untuk status stok, akun, dan order.
     */
    public static DefaultTableCellRenderer createStatusBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            private Color pillBg = PRIMARY_SOFT;
            private Color pillFg = PRIMARY;
            private String badgeText = "";

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
                badgeText = value == null ? "" : value.toString();
                String upper = badgeText.toUpperCase();

                if (upper.contains("TERSEDIA") || upper.contains("COMPLETED")
                        || upper.contains("PAID") || upper.equals("AKTIF")) {
                    pillBg = SUCCESS_SOFT;
                    pillFg = PALETTE_EMERALD;
                } else if (upper.contains("READY")) {
                    pillBg = INFO_SOFT;
                    pillFg = PALETTE_TEAL;
                } else if (upper.contains("UNPAID") || upper.contains("PREPARING")) {
                    pillBg = WARNING_SOFT;
                    pillFg = WARNING;
                } else if (upper.contains("HABIS") || upper.contains("CANCEL") || upper.contains("NONAKTIF")) {
                    pillBg = DANGER_SOFT;
                    pillFg = DANGER;
                } else {
                    pillBg = new Color(235, 240, 236);
                    pillFg = TEXT_SECONDARY;
                }

                setBackground(isSelected ? ROW_SELECT : (row % 2 == 0 ? Color.WHITE : ROW_ALT));
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (badgeText.isEmpty()) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                g2.setFont(fontBold(11));
                FontMetrics fm = g2.getFontMetrics();
                int textW = fm.stringWidth(badgeText);
                int pillW = Math.min(getWidth() - 10, textW + 18);
                int pillH = 22;
                int x = (getWidth() - pillW) / 2;
                int y = (getHeight() - pillH) / 2;

                g2.setColor(pillBg);
                g2.fillRoundRect(x, y, pillW, pillH, pillH, pillH);

                g2.setColor(pillFg);
                int tx = x + (pillW - textW) / 2;
                int ty = y + ((pillH - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(badgeText, tx, ty);
                g2.dispose();
            }
        };
    }

    public static ImageIcon loadRoundedThumbnail(String imagePath, int width, int height) {
        BufferedImage src = null;
        if (imagePath != null && !imagePath.isBlank()) {
            File f = new File(imagePath);
            if (f.exists()) {
                try {
                    src = ImageIO.read(f);
                } catch (Exception ignored) {
                }
            }
        }
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2.fill(new RoundRectangle2D.Double(0, 0, width, height, 14, 14));
        g2.setComposite(AlphaComposite.SrcIn);

        if (src != null) {
            Image scaled = src.getScaledInstance(width, height, Image.SCALE_SMOOTH);
            g2.drawImage(scaled, 0, 0, null);
        } else {
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setColor(new Color(224, 232, 226));
            g2.fill(new RoundRectangle2D.Double(0, 0, width, height, 14, 14));
            g2.setColor(TEXT_SECONDARY);
            g2.setFont(fontBold(10));
            String noImg = "NO IMG";
            int sw = g2.getFontMetrics().stringWidth(noImg);
            g2.drawString(noImg, (width - sw) / 2, height / 2 + 4);
        }
        g2.dispose();
        return new ImageIcon(out);
    }
}
