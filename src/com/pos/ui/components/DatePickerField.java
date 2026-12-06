package com.pos.ui.components;

import com.pos.core.config.AppConfig;
import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

/**
 * Komponen Pemilih Tanggal Kalender Modern (Popup Calendar Picker) tanpa input manual.
 * Mendukung pemilihan Bulan, Tahun, dan Tanggal secara visual mengikuti palet warna Cafe Fore.
 */
public class DatePickerField extends JPanel {

    private static final String[] MONTH_NAMES = {
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };
    private static final String[] DAY_HEADERS = {"Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};

    private LocalDate selectedDate;
    private Consumer<LocalDate> onDateSelected;

    private final JLabel lblDisplay = new JLabel();
    private final JButton btnCalendar = new JButton();

    public DatePickerField(LocalDate initialDate, Consumer<LocalDate> onDateSelected) {
        this.selectedDate = initialDate;
        this.onDateSelected = onDateSelected;

        setLayout(new BorderLayout(4, 0));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(POSTheme.BORDER_COLOR, 1, true),
                BorderFactory.createEmptyBorder(2, 10, 2, 4)
        ));
        setPreferredSize(new Dimension(152, 34));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        lblDisplay.setFont(POSTheme.fontSemiBold(12));
        lblDisplay.setForeground(POSTheme.TEXT_PRIMARY);

        btnCalendar.setIcon(new CalendarVectorIcon());
        btnCalendar.setBorderPainted(false);
        btnCalendar.setContentAreaFilled(false);
        btnCalendar.setFocusPainted(false);
        btnCalendar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCalendar.setToolTipText("Buka Kalender");

        add(lblDisplay, BorderLayout.CENTER);
        add(btnCalendar, BorderLayout.EAST);

        MouseAdapter openPopup = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showCalendarPopup();
            }
        };
        addMouseListener(openPopup);
        lblDisplay.addMouseListener(openPopup);
        btnCalendar.addActionListener(e -> showCalendarPopup());

        refreshDisplayText();
    }

    public LocalDate getDate() {
        return selectedDate;
    }

    public void setDateQuietly(LocalDate date) {
        this.selectedDate = date;
        refreshDisplayText();
    }

    public void setOnDateSelected(Consumer<LocalDate> onDateSelected) {
        this.onDateSelected = onDateSelected;
    }

    private void refreshDisplayText() {
        if (selectedDate == null) {
            lblDisplay.setText("Semua Tanggal");
            lblDisplay.setForeground(POSTheme.TEXT_SECONDARY);
        } else {
            lblDisplay.setText(selectedDate.format(AppConfig.DATE_FMT));
            lblDisplay.setForeground(POSTheme.TEXT_PRIMARY);
        }
    }

    private void showCalendarPopup() {
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(POSTheme.PALETTE_EMERALD, 1));
        popup.setBackground(Color.WHITE);

        LocalDate base = selectedDate != null ? selectedDate : LocalDate.now();
        final YearMonth[] viewingYm = {YearMonth.from(base)};
        final boolean[] updatingControls = {false};

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.setPreferredSize(new Dimension(286, 286));

        // Header: [<] [Bulan v] [Tahun ^v] [>]
        JPanel navHeader = new JPanel(new BorderLayout(4, 0));
        navHeader.setBackground(POSTheme.PALETTE_ESPRESSO);
        navHeader.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JButton btnPrev = createNavArrow("<");
        JButton btnNext = createNavArrow(">");

        JComboBox<String> cmbMonth = new JComboBox<>(MONTH_NAMES);
        cmbMonth.setFont(POSTheme.fontSemiBold(12));
        cmbMonth.setSelectedIndex(viewingYm[0].getMonthValue() - 1);

        JSpinner spnYear = new JSpinner(new SpinnerNumberModel(viewingYm[0].getYear(), 2015, 2040, 1));
        spnYear.setFont(POSTheme.fontBold(12));
        spnYear.setEditor(new JSpinner.NumberEditor(spnYear, "#"));
        spnYear.setPreferredSize(new Dimension(68, 26));

        JPanel centerPickers = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        centerPickers.setOpaque(false);
        centerPickers.add(cmbMonth);
        centerPickers.add(spnYear);

        navHeader.add(btnPrev, BorderLayout.WEST);
        navHeader.add(centerPickers, BorderLayout.CENTER);
        navHeader.add(btnNext, BorderLayout.EAST);

        // Grid Kalender
        JPanel daysGrid = new JPanel(new GridLayout(7, 7, 3, 3));
        daysGrid.setBackground(Color.WHITE);

        Runnable rebuildDays = () -> {
            daysGrid.removeAll();
            for (String dh : DAY_HEADERS) {
                JLabel lbl = new JLabel(dh, SwingConstants.CENTER);
                lbl.setFont(POSTheme.fontBold(11));
                lbl.setForeground("Min".equals(dh) ? POSTheme.DANGER : POSTheme.TEXT_SECONDARY);
                daysGrid.add(lbl);
            }

            YearMonth ym = viewingYm[0];
            LocalDate firstOfMonth = ym.atDay(1);
            int startOffset = firstOfMonth.getDayOfWeek().getValue() % 7; // Minggu = 0
            int daysInMonth = ym.lengthOfMonth();
            LocalDate today = LocalDate.now();

            for (int i = 0; i < startOffset; i++) {
                daysGrid.add(new JLabel(""));
            }

            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate current = ym.atDay(day);
                JButton btnDay = new JButton(String.valueOf(day));
                btnDay.setFont(POSTheme.fontSemiBold(12));
                btnDay.setMargin(new Insets(2, 2, 2, 2));
                btnDay.setFocusPainted(false);
                btnDay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                boolean isSelected = current.equals(selectedDate);
                boolean isToday = current.equals(today);

                if (isSelected) {
                    btnDay.setBackground(POSTheme.PALETTE_EMERALD);
                    btnDay.setForeground(Color.WHITE);
                } else if (isToday) {
                    btnDay.setBackground(POSTheme.INFO_SOFT);
                    btnDay.setForeground(POSTheme.PALETTE_TEAL);
                    btnDay.setBorder(BorderFactory.createLineBorder(POSTheme.PALETTE_TEAL, 1));
                } else {
                    btnDay.setBackground(Color.WHITE);
                    btnDay.setForeground(POSTheme.TEXT_PRIMARY);
                }

                btnDay.addActionListener(e -> {
                    selectedDate = current;
                    refreshDisplayText();
                    popup.setVisible(false);
                    if (onDateSelected != null) {
                        onDateSelected.accept(selectedDate);
                    }
                });
                daysGrid.add(btnDay);
            }

            int filled = 7 + startOffset + daysInMonth;
            while (filled < 49) {
                daysGrid.add(new JLabel(""));
                filled++;
            }
            daysGrid.revalidate();
            daysGrid.repaint();
        };

        Runnable syncHeaderAndGrid = () -> {
            updatingControls[0] = true;
            cmbMonth.setSelectedIndex(viewingYm[0].getMonthValue() - 1);
            spnYear.setValue(viewingYm[0].getYear());
            updatingControls[0] = false;
            rebuildDays.run();
        };

        btnPrev.addActionListener(e -> {
            viewingYm[0] = viewingYm[0].minusMonths(1);
            syncHeaderAndGrid.run();
        });
        btnNext.addActionListener(e -> {
            viewingYm[0] = viewingYm[0].plusMonths(1);
            syncHeaderAndGrid.run();
        });
        cmbMonth.addActionListener(e -> {
            if (!updatingControls[0]) {
                viewingYm[0] = YearMonth.of((Integer) spnYear.getValue(), cmbMonth.getSelectedIndex() + 1);
                rebuildDays.run();
            }
        });
        spnYear.addChangeListener(e -> {
            if (!updatingControls[0]) {
                viewingYm[0] = YearMonth.of((Integer) spnYear.getValue(), cmbMonth.getSelectedIndex() + 1);
                rebuildDays.run();
            }
        });

        // Footer: Hari Ini & Kosongkan
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        footer.setBackground(Color.WHITE);

        JButton btnClear = POSTheme.createSecondaryButton("Semua");
        btnClear.setFont(POSTheme.fontSemiBold(11));
        btnClear.setMargin(new Insets(4, 10, 4, 10));
        btnClear.addActionListener(e -> {
            selectedDate = null;
            refreshDisplayText();
            popup.setVisible(false);
            if (onDateSelected != null) {
                onDateSelected.accept(null);
            }
        });

        JButton btnToday = POSTheme.createPrimaryButton("Hari Ini");
        btnToday.setFont(POSTheme.fontBold(11));
        btnToday.setMargin(new Insets(4, 10, 4, 10));
        btnToday.addActionListener(e -> {
            selectedDate = LocalDate.now();
            refreshDisplayText();
            popup.setVisible(false);
            if (onDateSelected != null) {
                onDateSelected.accept(selectedDate);
            }
        });

        footer.add(btnClear);
        footer.add(btnToday);

        rebuildDays.run();

        root.add(navHeader, BorderLayout.NORTH);
        root.add(daysGrid, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        popup.add(root);
        popup.show(this, 0, getHeight() + 2);
    }

    private JButton createNavArrow(String text) {
        JButton b = new JButton(text);
        b.setFont(POSTheme.fontBold(12));
        b.setForeground(Color.WHITE);
        b.setBackground(POSTheme.PALETTE_EMERALD);
        b.setMargin(new Insets(2, 8, 2, 8));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /**
     * Ikon kalender vektor Java2D agar selalu tajam tanpa bergantung font emoji OS.
     */
    private static class CalendarVectorIcon implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(POSTheme.PALETTE_EMERALD);
            g2.drawRoundRect(x + 1, y + 3, 13, 11, 3, 3);
            g2.fillRect(x + 1, y + 3, 13, 4);
            g2.fillRect(x + 4, y + 1, 2, 3);
            g2.fillRect(x + 10, y + 1, 2, 3);
            g2.setColor(POSTheme.PALETTE_TEAL);
            g2.fillRect(x + 4, y + 9, 2, 2);
            g2.fillRect(x + 7, y + 9, 2, 2);
            g2.fillRect(x + 10, y + 9, 2, 2);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }
}
