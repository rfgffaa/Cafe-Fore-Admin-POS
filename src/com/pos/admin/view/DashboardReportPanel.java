package com.pos.admin.view;

import com.pos.core.config.AppConfig;
import com.pos.core.dao.ReportDAO;
import com.pos.core.dao.UserDAO;
import com.pos.core.model.Order;
import com.pos.core.model.OrderItem;
import com.pos.core.model.ReportModels.DailyRevenuePoint;
import com.pos.core.model.ReportModels.DashboardSummary;
import com.pos.core.model.ReportModels.ReportFilter;
import com.pos.core.model.ReportModels.TopProductStat;
import com.pos.core.model.User;
import com.pos.ui.components.DatePickerField;
import com.pos.ui.components.LiveSearchHelper;
import com.pos.ui.components.RevenueChartPanel;
import com.pos.ui.components.RoundedCardPanel;
import com.pos.ui.components.RoundedCardPanel.KpiStatCard;
import com.pos.ui.export.ReportExportService;
import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Modul Dashboard Omzet & Filter Laporan — Jobdesk Giffa (Standar db_pos_app).
 * Dilengkapi Real-Time Live Filter (DocumentListener + TableRowSorter),
 * filter bar 2-baris responsif, zebra table, dan JSplitPane proporsional.
 */
public class DashboardReportPanel extends JPanel implements RefreshablePanel {

    private final User currentAdmin;
    private final ReportDAO reportDAO = new ReportDAO();
    private final UserDAO userDAO = new UserDAO();

    private final JComboBox<String> cmbPreset = new JComboBox<>(new String[]{
        "10 Hari Terakhir", "Hari Ini", "7 Hari Terakhir", "30 Hari Terakhir", "Bulan Ini", "Semua Waktu", "Rentang Kustom"
    });
    private final DatePickerField dpStartDate = new DatePickerField(LocalDate.now().minusDays(9), null);
    private final DatePickerField dpEndDate = new DatePickerField(LocalDate.now(), null);
    private final JComboBox<CashierFilterOption> cmbCashier = new JComboBox<>();
    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{
        "SEMUA", "LUNAS", "UNPAID", "PAID", "PREPARING", "READY", "COMPLETED", "CANCELLED"
    });
    private final JTextField txtSearch = new JTextField(18);

    private final KpiStatCard cardOmzet = new KpiStatCard(
            "TOTAL OMZET BERSIH", "Rp 0", "Dari v_laporan_penjualan", POSTheme.PALETTE_EMERALD);
    private final KpiStatCard cardPaidTx = new KpiStatCard(
            "TRANSAKSI LUNAS", "0 Order", "PAID / PREPARING / READY / COMPLETED", POSTheme.PALETTE_LEAF);
    private final KpiStatCard cardAvgOrder = new KpiStatCard(
            "RATA-RATA TRANSAKSI", "Rp 0", "Nilai rata-rata per struk", POSTheme.PALETTE_TEAL);
    private final KpiStatCard cardUnpaidQueue = new KpiStatCard(
            "ANTREAN KIOSK (UNPAID)", "0 Antrean", "Menunggu bayar di Kasir", POSTheme.PALETTE_OLIVE);
    private final KpiStatCard cardOutStock = new KpiStatCard(
            "MENU TIDAK TERSEDIA", "0 Menu", "Stok 0 atau toggle off", POSTheme.DANGER);

    private final RevenueChartPanel revenueChart = new RevenueChartPanel();
    private final JPanel topProductsContainer = new JPanel();

    private final DefaultTableModel tableModel;
    private final JTable tableOrders;
    private final TableRowSorter<DefaultTableModel> orderSorter;
    private final JLabel lblTableSummary = new JLabel("Menampilkan 0 transaksi");

    private List<Order> currentOrders = new ArrayList<>();
    private ReportFilter lastAppliedFilter;
    private DashboardSummary lastSummary;
    private boolean suppressEvents = false;

    public DashboardReportPanel(User currentAdmin) {
        this.currentAdmin = currentAdmin;
        setOpaque(false);
        setLayout(new BorderLayout(0, 12));

        tableModel = new DefaultTableModel(new String[]{
            "Kode Order", "Waktu Transaksi", "Sumber", "Pelanggan", "Kasir", "Metode", "Status", "Total Harga"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableOrders = new JTable(tableModel);
        orderSorter = new TableRowSorter<>(tableModel);
        tableOrders.setRowSorter(orderSorter);
        configureTableAppearance();

        applyPresetDates("10 Hari Terakhir");

        JPanel topStack = new JPanel(new BorderLayout(0, 10));
        topStack.setOpaque(false);
        topStack.add(buildFilterBar(), BorderLayout.NORTH);
        topStack.add(buildKpiGrid(), BorderLayout.CENTER);

        JPanel centerSplitCharts = new JPanel(new GridBagLayout());
        centerSplitCharts.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 7);
        centerSplitCharts.add(buildChartCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 7, 0, 0);
        centerSplitCharts.add(buildTopProductsCard(), gbc);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, centerSplitCharts, buildReportTableCard());
        mainSplit.setOpaque(false);
        mainSplit.setBorder(BorderFactory.createEmptyBorder());
        mainSplit.setResizeWeight(0.42);
        mainSplit.setDividerSize(8);
        mainSplit.setContinuousLayout(true);

        add(topStack, BorderLayout.NORTH);
        add(mainSplit, BorderLayout.CENTER);

        // Pasang Real-Time Instant Search (DocumentListener + TableRowSorter)
        LiveSearchHelper.bindInstantTableSearch(txtSearch, orderSorter, this::updateLiveTableSummary, 0, 2, 3, 4, 5, 6);

        populateCashierCombo();
        refreshData();
    }

    private RoundedCardPanel buildFilterBar() {
        RoundedCardPanel filterCard = new RoundedCardPanel(new GridLayout(2, 1, 0, 4), 16, null);
        filterCard.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        // Baris 1: Periode & Rentang Tanggal
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row1.setOpaque(false);

        cmbPreset.setFont(POSTheme.fontRegular(12));
        cmbPreset.addActionListener(e -> {
            if (suppressEvents) {
                return;
            }
            String sel = (String) cmbPreset.getSelectedItem();
            if (sel != null && !"Rentang Kustom".equals(sel)) {
                applyPresetDates(sel);
                applyFilterAndReload();
            }
        });

        dpStartDate.setOnDateSelected(d -> {
            if (!suppressEvents) {
                suppressEvents = true;
                cmbPreset.setSelectedItem("Rentang Kustom");
                suppressEvents = false;
                applyFilterAndReload();
            }
        });
        dpEndDate.setOnDateSelected(d -> {
            if (!suppressEvents) {
                suppressEvents = true;
                cmbPreset.setSelectedItem("Rentang Kustom");
                suppressEvents = false;
                applyFilterAndReload();
            }
        });

        JButton btnReset = POSTheme.createSecondaryButton("Reset Filter");
        btnReset.addActionListener(e -> {
            suppressEvents = true;
            cmbPreset.setSelectedItem("10 Hari Terakhir");
            applyPresetDates("10 Hari Terakhir");
            if (cmbCashier.getItemCount() > 0) {
                cmbCashier.setSelectedIndex(0);
            }
            cmbStatus.setSelectedIndex(0);
            txtSearch.setText("");
            suppressEvents = false;
            applyFilterAndReload();
        });

        row1.add(createSmallLabel("Periode:"));
        row1.add(cmbPreset);
        row1.add(createSmallLabel("Dari:"));
        row1.add(dpStartDate);
        row1.add(createSmallLabel("Sampai:"));
        row1.add(dpEndDate);
        row1.add(btnReset);

        // Baris 2: Filter Kasir, Status & Real-Time Instant Search
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row2.setOpaque(false);

        cmbCashier.setFont(POSTheme.fontRegular(12));
        cmbCashier.addActionListener(e -> {
            if (!suppressEvents) {
                applyFilterAndReload();
            }
        });

        cmbStatus.setFont(POSTheme.fontRegular(12));
        cmbStatus.addActionListener(e -> {
            if (!suppressEvents) {
                applyFilterAndReload();
            }
        });

        POSTheme.styleSearchField(txtSearch, "Cari langsung: kode order, pelanggan, kasir, metode...");

        row2.add(createSmallLabel("Kasir:"));
        row2.add(cmbCashier);
        row2.add(createSmallLabel("Status:"));
        row2.add(cmbStatus);
        row2.add(createSmallLabel("Live Search:"));
        row2.add(txtSearch);

        filterCard.add(row1);
        filterCard.add(row2);
        return filterCard;
    }

    private JLabel createSmallLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(POSTheme.fontSemiBold(12));
        lbl.setForeground(POSTheme.TEXT_SECONDARY);
        return lbl;
    }

    private JPanel buildKpiGrid() {
        JPanel grid = new JPanel(new GridLayout(1, 5, 12, 0));
        grid.setOpaque(false);
        grid.add(cardOmzet);
        grid.add(cardPaidTx);
        grid.add(cardAvgOrder);
        grid.add(cardUnpaidQueue);
        grid.add(cardOutStock);
        return grid;
    }

    private RoundedCardPanel buildChartCard() {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(0, 8), 16, null);
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        card.setMinimumSize(new Dimension(380, 195));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel title = new JLabel("Grafik Tren Omzet Harian");
        title.setFont(POSTheme.fontBold(14));
        title.setForeground(POSTheme.TEXT_PRIMARY);
        JLabel sub = new JLabel("Arahkan kursor ke batang grafik untuk rincian transaksi");
        sub.setFont(POSTheme.fontRegular(11));
        sub.setForeground(POSTheme.TEXT_SECONDARY);
        head.add(title, BorderLayout.WEST);
        head.add(sub, BorderLayout.EAST);

        card.add(head, BorderLayout.NORTH);
        card.add(revenueChart, BorderLayout.CENTER);
        return card;
    }

    private RoundedCardPanel buildTopProductsCard() {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(0, 8), 16, null);
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        card.setMinimumSize(new Dimension(260, 195));

        JLabel title = new JLabel("Top 5 Menu & Varian Terlaris");
        title.setFont(POSTheme.fontBold(14));
        title.setForeground(POSTheme.TEXT_PRIMARY);

        topProductsContainer.setOpaque(false);
        topProductsContainer.setLayout(new BoxLayout(topProductsContainer, BoxLayout.Y_AXIS));

        JScrollPane sp = new JScrollPane(topProductsContainer);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);

        card.add(title, BorderLayout.NORTH);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    private RoundedCardPanel buildReportTableCard() {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(0, 10), 16, null);
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JPanel leftTitle = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftTitle.setOpaque(false);
        JLabel title = new JLabel("Daftar Laporan Transaksi");
        title.setFont(POSTheme.fontBold(14));
        title.setForeground(POSTheme.TEXT_PRIMARY);
        lblTableSummary.setFont(POSTheme.fontRegular(12));
        lblTableSummary.setForeground(POSTheme.TEXT_SECONDARY);
        leftTitle.add(title);
        leftTitle.add(lblTableSummary);

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightButtons.setOpaque(false);

        JButton btnDetail = POSTheme.createSecondaryButton("Lihat Detail Item");
        btnDetail.addActionListener(e -> showSelectedOrderDetails());

        JButton btnExportCsv = POSTheme.createSuccessButton("Export CSV");
        btnExportCsv.addActionListener(e -> {
            if (lastAppliedFilter != null && lastSummary != null) {
                ReportExportService.exportOrdersToCsv(this, getVisibleOrdersForExport(), lastAppliedFilter, lastSummary);
            }
        });

        JButton btnPrintPdf = POSTheme.createTealButton("Cetak / Simpan PDF");
        btnPrintPdf.addActionListener(e -> {
            if (lastAppliedFilter != null && lastSummary != null) {
                ReportExportService.printReportToPdfOrPrinter(
                        this, getVisibleOrdersForExport(), lastAppliedFilter, lastSummary, currentAdmin.getNamaLengkap());
            }
        });

        rightButtons.add(btnDetail);
        rightButtons.add(btnExportCsv);
        rightButtons.add(btnPrintPdf);

        topBar.add(leftTitle, BorderLayout.WEST);
        topBar.add(rightButtons, BorderLayout.EAST);

        JScrollPane scrollPane = new JScrollPane(tableOrders);
        scrollPane.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR));

        card.add(topBar, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private List<Order> getVisibleOrdersForExport() {
        List<Order> visible = new ArrayList<>();
        for (int v = 0; v < tableOrders.getRowCount(); v++) {
            int m = tableOrders.convertRowIndexToModel(v);
            if (m >= 0 && m < currentOrders.size()) {
                visible.add(currentOrders.get(m));
            }
        }
        return visible;
    }

    private void configureTableAppearance() {
        POSTheme.styleTable(tableOrders, 38);
        tableOrders.getColumnModel().getColumn(0).setPreferredWidth(140);
        tableOrders.getColumnModel().getColumn(1).setPreferredWidth(130);
        tableOrders.getColumnModel().getColumn(2).setPreferredWidth(80);
        tableOrders.getColumnModel().getColumn(3).setPreferredWidth(145);
        tableOrders.getColumnModel().getColumn(4).setPreferredWidth(135);
        tableOrders.getColumnModel().getColumn(5).setPreferredWidth(85);
        tableOrders.getColumnModel().getColumn(6).setPreferredWidth(105);
        tableOrders.getColumnModel().getColumn(7).setPreferredWidth(120);

        tableOrders.getColumnModel().getColumn(2).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        tableOrders.getColumnModel().getColumn(5).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        tableOrders.getColumnModel().getColumn(6).setCellRenderer(POSTheme.createStatusBadgeRenderer());
        tableOrders.getColumnModel().getColumn(7).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.RIGHT));

        tableOrders.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tableOrders.getSelectedRow() >= 0) {
                    showSelectedOrderDetails();
                }
            }
        });
    }

    private void applyPresetDates(String preset) {
        LocalDate today = LocalDate.now();
        switch (preset) {
            case "Hari Ini" -> {
                dpStartDate.setDateQuietly(today);
                dpEndDate.setDateQuietly(today);
            }
            case "7 Hari Terakhir" -> {
                dpStartDate.setDateQuietly(today.minusDays(6));
                dpEndDate.setDateQuietly(today);
            }
            case "10 Hari Terakhir" -> {
                dpStartDate.setDateQuietly(today.minusDays(9));
                dpEndDate.setDateQuietly(today);
            }
            case "30 Hari Terakhir" -> {
                dpStartDate.setDateQuietly(today.minusDays(29));
                dpEndDate.setDateQuietly(today);
            }
            case "Bulan Ini" -> {
                dpStartDate.setDateQuietly(today.withDayOfMonth(1));
                dpEndDate.setDateQuietly(today);
            }
            case "Semua Waktu" -> {
                dpStartDate.setDateQuietly(null);
                dpEndDate.setDateQuietly(null);
            }
        }
    }

    private void populateCashierCombo() {
        suppressEvents = true;
        CashierFilterOption previous = (CashierFilterOption) cmbCashier.getSelectedItem();
        Integer prevId = previous != null ? previous.idKasir : null;

        cmbCashier.removeAllItems();
        cmbCashier.addItem(new CashierFilterOption(null, "Semua Kasir"));
        for (User c : userDAO.findAllCashiers()) {
            cmbCashier.addItem(new CashierFilterOption(c.getIdUser(), c.getNamaLengkap()));
        }
        cmbCashier.addItem(new CashierFilterOption(-1, "Antrean Kiosk (id_kasir NULL)"));

        if (prevId != null) {
            for (int i = 0; i < cmbCashier.getItemCount(); i++) {
                if (prevId.equals(cmbCashier.getItemAt(i).idKasir)) {
                    cmbCashier.setSelectedIndex(i);
                    break;
                }
            }
        }
        suppressEvents = false;
    }

    @Override
    public void refreshData() {
        populateCashierCombo();
        applyFilterAndReload();
    }

    private void applyFilterAndReload() {
        LocalDate start = dpStartDate.getDate();
        LocalDate end = dpEndDate.getDate();

        if (start != null && end != null && start.isAfter(end)) {
            JOptionPane.showMessageDialog(this,
                    "Tanggal 'Dari' tidak boleh melebihi tanggal 'Sampai'.",
                    "Rentang Tanggal Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        CashierFilterOption cashierOpt = (CashierFilterOption) cmbCashier.getSelectedItem();
        Integer idKasir = cashierOpt != null ? cashierOpt.idKasir : null;
        String status = (String) cmbStatus.getSelectedItem();

        // Filter DB berdasarkan rentang tanggal, kasir, status; pencarian teks ditangani instant oleh TableRowSorter
        lastAppliedFilter = new ReportFilter(start, end, idKasir, status, "");
        lastSummary = reportDAO.calculateSummary(lastAppliedFilter);
        currentOrders = reportDAO.findOrders(lastAppliedFilter);
        List<DailyRevenuePoint> trendPoints = reportDAO.getDailyRevenueTrend(lastAppliedFilter);
        List<TopProductStat> topProducts = reportDAO.getTopSellingProducts(lastAppliedFilter, 5);

        cardOmzet.updateStat(
                AppConfig.formatRupiah(lastSummary.getTotalOmzet()),
                "Pendapatan bersih (non-UNPAID/CANCELLED)");
        cardPaidTx.updateStat(
                lastSummary.getPaidTransactions() + " Order",
                "Dari total " + currentOrders.size() + " data periode");
        cardAvgOrder.updateStat(
                AppConfig.formatRupiah(lastSummary.getAverageOrderValue()),
                "Rata-rata nominal per struk");
        cardUnpaidQueue.updateStat(
                lastSummary.getUnpaidKioskOrders() + " Pesanan",
                "Menunggu pembayaran di Kasir");
        cardOutStock.updateStat(
                lastSummary.getOutOfStockMenus() + " / " + lastSummary.getTotalMenus() + " Menu",
                lastSummary.getOutOfStockMenus() > 0 ? "Stok 0 atau dinonaktifkan" : "Seluruh menu bisa dipesan");

        revenueChart.setDataPoints(trendPoints);
        renderTopProducts(topProducts);

        tableModel.setRowCount(0);
        for (Order o : currentOrders) {
            tableModel.addRow(new Object[]{
                o.getKodeOrder(),
                o.getEffectiveReportTime().format(AppConfig.DATETIME_FMT),
                o.getSumberOrder(),
                o.getNamaPelanggan(),
                o.getNamaKasir() == null || o.getNamaKasir().isBlank() ? "-" : o.getNamaKasir(),
                o.getMetodeBayar() == null ? "-" : o.getMetodeBayar(),
                o.getStatus(),
                AppConfig.formatRupiah(o.getTotalHarga())
            });
        }

        // Terapkan kembali live filter pencarian teks jika sedang terisi
        orderSorter.setRowFilter(LiveSearchHelper.createContainsFilter(txtSearch.getText(), 0, 2, 3, 4, 5, 6));
        updateLiveTableSummary();
    }

    private void updateLiveTableSummary() {
        int shown = tableOrders.getRowCount();
        int total = currentOrders.size();
        if (shown == total) {
            lblTableSummary.setText("• Menampilkan " + total + " transaksi (klik 2x baris untuk detail item)");
        } else {
            lblTableSummary.setText("• Live Filter: " + shown + " dari " + total + " transaksi cocok");
        }
    }

    private void renderTopProducts(List<TopProductStat> topStats) {
        topProductsContainer.removeAll();
        if (topStats.isEmpty()) {
            JLabel empty = new JLabel("Belum ada item terjual pada filter ini.");
            empty.setFont(POSTheme.fontRegular(12));
            empty.setForeground(POSTheme.TEXT_SECONDARY);
            topProductsContainer.add(Box.createVerticalStrut(24));
            topProductsContainer.add(empty);
        } else {
            int maxQty = Math.max(1, topStats.get(0).getQuantitySold());
            int rank = 1;
            for (TopProductStat stat : topStats) {
                JPanel row = new JPanel(new BorderLayout(8, 3));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createEmptyBorder(3, 0, 7, 4));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

                JLabel lblName = new JLabel("#" + (rank++) + "  " + stat.getProductName() + " (" + stat.getSizeInfo() + ")");
                lblName.setFont(POSTheme.fontSemiBold(12));
                lblName.setForeground(POSTheme.TEXT_PRIMARY);

                JLabel lblRight = new JLabel(stat.getQuantitySold() + "x  •  " + AppConfig.formatRupiah(stat.getRevenue()));
                lblRight.setFont(POSTheme.fontBold(11));
                lblRight.setForeground(POSTheme.PALETTE_TEAL);

                JPanel topLine = new JPanel(new BorderLayout());
                topLine.setOpaque(false);
                topLine.add(lblName, BorderLayout.WEST);
                topLine.add(lblRight, BorderLayout.EAST);

                JProgressBar bar = new JProgressBar(0, maxQty);
                bar.setValue(stat.getQuantitySold());
                bar.setPreferredSize(new Dimension(100, 6));
                bar.setForeground(POSTheme.PALETTE_LEAF);
                bar.setBackground(new Color(233, 240, 234));
                bar.setBorderPainted(false);

                row.add(topLine, BorderLayout.NORTH);
                row.add(bar, BorderLayout.CENTER);
                topProductsContainer.add(row);
            }
        }
        topProductsContainer.revalidate();
        topProductsContainer.repaint();
    }

    private void showSelectedOrderDetails() {
        int viewRow = tableOrders.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this,
                    "Pilih salah satu baris transaksi pada tabel terlebih dahulu.",
                    "Pilih Transaksi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = tableOrders.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= currentOrders.size()) {
            return;
        }
        Order order = currentOrders.get(modelRow);

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Rincian Pesanan — " + order.getKodeOrder(), JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(660, 440);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(0, 10));
        dlg.getContentPane().setBackground(Color.WHITE);

        JPanel infoHeader = new JPanel(new GridLayout(3, 2, 12, 4));
        infoHeader.setBackground(new Color(244, 248, 244));
        infoHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, POSTheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)
        ));
        infoHeader.add(createDetailMeta("Kode Order:", order.getKodeOrder() + " (" + order.getSumberOrder() + ")"));
        infoHeader.add(createDetailMeta("Waktu Bayar/Buat:", order.getEffectiveReportTime().format(AppConfig.DATETIME_FMT)));
        infoHeader.add(createDetailMeta("Nama Pelanggan:", order.getNamaPelanggan()));
        infoHeader.add(createDetailMeta("Petugas Kasir:", order.getNamaKasir() == null ? "-" : order.getNamaKasir()));
        infoHeader.add(createDetailMeta("Status Order:", order.getStatus()));
        infoHeader.add(createDetailMeta("Metode Bayar:", order.getMetodeBayar() == null ? "Belum Bayar (NULL)" : order.getMetodeBayar()));

        DefaultTableModel itemModel = new DefaultTableModel(new String[]{
            "Menu (Snapshot)", "Ukuran", "Harga Satuan", "Qty", "Catatan Kustom", "Subtotal"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (OrderItem it : order.getItems()) {
            itemModel.addRow(new Object[]{
                it.getNamaProdukSnapshot(),
                it.getUkuranSnapshot(),
                AppConfig.formatRupiah(it.getHargaSatuan()),
                it.getQty(),
                it.getCatatanKustom() == null || it.getCatatanKustom().isBlank() ? "-" : it.getCatatanKustom(),
                AppConfig.formatRupiah(it.getSubtotal())
            });
        }
        JTable itemTable = new JTable(itemModel);
        POSTheme.styleTable(itemTable, 34);
        itemTable.getColumnModel().getColumn(1).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        itemTable.getColumnModel().getColumn(2).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.RIGHT));
        itemTable.getColumnModel().getColumn(3).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        itemTable.getColumnModel().getColumn(5).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.RIGHT));

        JScrollPane sp = new JScrollPane(itemTable);
        sp.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(244, 248, 244));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, POSTheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        JLabel totals = new JLabel(String.format(
                "<html><b>Total Harga: %s</b> &nbsp;|&nbsp; Uang Bayar: %s &nbsp;|&nbsp; Kembalian: %s</html>",
                AppConfig.formatRupiah(order.getTotalHarga()),
                AppConfig.formatRupiah(order.getUangBayar()),
                AppConfig.formatRupiah(order.getUangKembalian())
        ));
        totals.setFont(POSTheme.fontRegular(13));

        JButton btnClose = POSTheme.createPrimaryButton("Tutup");
        btnClose.addActionListener(e -> dlg.dispose());

        footer.add(totals, BorderLayout.WEST);
        footer.add(btnClose, BorderLayout.EAST);

        dlg.add(infoHeader, BorderLayout.NORTH);
        dlg.add(sp, BorderLayout.CENTER);
        dlg.add(footer, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private JLabel createDetailMeta(String key, String value) {
        JLabel lbl = new JLabel("<html><span style='color:#5c635e;'>" + key + "</span> <b>" + value + "</b></html>");
        lbl.setFont(POSTheme.fontRegular(12));
        return lbl;
    }

    private static class CashierFilterOption {
        final Integer idKasir;
        final String label;

        CashierFilterOption(Integer idKasir, String label) {
            this.idKasir = idKasir;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
