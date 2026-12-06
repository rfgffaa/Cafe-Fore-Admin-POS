package com.pos.admin.view;

import com.pos.core.config.AppConfig;
import com.pos.core.config.DatabaseConfig;
import com.pos.core.dao.ProductDAO;
import com.pos.core.model.Product;
import com.pos.core.model.User;
import com.pos.ui.components.ToastBanner;
import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Jendela Utama Back-Office Admin — Jobdesk Giffa (Standar db_pos_app & Palet Warna Kelompok).
 */
public class AdminMainFrame extends JFrame {

    public static final String VIEW_DASHBOARD = "DASHBOARD";
    public static final String VIEW_MENU = "MENU";
    public static final String VIEW_STOCK = "STOCK";
    public static final String VIEW_CASHIER = "CASHIER";

    private final User currentAdmin;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, RefreshablePanel> registeredPanels = new LinkedHashMap<>();

    private final JLabel lblPageTitle = new JLabel();
    private final JLabel lblPageSubtitle = new JLabel();
    private final JLabel lblDbModeBadge = new JLabel();
    private final ToastBanner toastBanner = new ToastBanner();
    private String currentViewKey = VIEW_DASHBOARD;

    public AdminMainFrame(User currentAdmin) {
        this.currentAdmin = currentAdmin;

        setTitle(AppConfig.BRAND_NAME + " — Admin Back-Office (" + currentAdmin.getNamaLengkap() + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 810);
        setMinimumSize(new Dimension(1140, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(POSTheme.BG_APP);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel rightMain = new JPanel(new BorderLayout());
        rightMain.setBackground(POSTheme.BG_APP);
        rightMain.add(buildTopHeader(), BorderLayout.NORTH);

        contentArea.setOpaque(false);
        contentArea.setBorder(BorderFactory.createEmptyBorder(16, 22, 20, 22));
        initFeaturePanels();
        rightMain.add(contentArea, BorderLayout.CENTER);

        root.add(rightMain, BorderLayout.CENTER);
        setContentPane(root);

        switchView(VIEW_DASHBOARD);
        updateDbBadgeAndStockCounter();
    }

    private void initFeaturePanels() {
        DashboardReportPanel dashboardPanel = new DashboardReportPanel(currentAdmin);
        MenuManagementPanel menuPanel = new MenuManagementPanel(this::notifyGlobalDataChanged, this::showToast);
        StockRealtimePanel stockPanel = new StockRealtimePanel(this::notifyGlobalDataChanged, this::showToast);
        CashierAccountPanel cashierPanel = new CashierAccountPanel(currentAdmin, this::notifyGlobalDataChanged, this::showToast);

        registerView(VIEW_DASHBOARD, dashboardPanel, dashboardPanel);
        registerView(VIEW_MENU, menuPanel, menuPanel);
        registerView(VIEW_STOCK, stockPanel, stockPanel);
        registerView(VIEW_CASHIER, cashierPanel, cashierPanel);
    }

    private void registerView(String key, JPanel component, RefreshablePanel refreshable) {
        contentArea.add(component, key);
        registeredPanels.put(key, refreshable);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(POSTheme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 18, 16));

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(BorderFactory.createEmptyBorder(0, 8, 22, 8));

        JLabel badge = new JLabel("BACK-OFFICE ADMIN • db_pos_app");
        badge.setFont(POSTheme.fontBold(10));
        badge.setForeground(new Color(148, 214, 134));

        JLabel brandName = new JLabel(AppConfig.BRAND_NAME);
        brandName.setFont(POSTheme.fontBold(19));
        brandName.setForeground(Color.WHITE);

        brandBox.add(badge);
        brandBox.add(Box.createVerticalStrut(4));
        brandBox.add(brandName);

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        addNavButton(navList, VIEW_DASHBOARD, "Dashboard & Laporan");
        navList.add(Box.createVerticalStrut(6));
        addNavButton(navList, VIEW_MENU, "Menu, Varian S/R/L & Kategori");
        navList.add(Box.createVerticalStrut(6));
        addNavButton(navList, VIEW_STOCK, "Toggle Stok Real-Time");
        navList.add(Box.createVerticalStrut(6));
        addNavButton(navList, VIEW_CASHIER, "Kelola Akun Kasir");

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setOpaque(false);
        topSection.add(brandBox, BorderLayout.NORTH);
        topSection.add(navList, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(75, 62, 60)));

        JLabel adminLbl = new JLabel(currentAdmin.getNamaLengkap());
        adminLbl.setFont(POSTheme.fontBold(13));
        adminLbl.setForeground(Color.WHITE);
        adminLbl.setBorder(BorderFactory.createEmptyBorder(14, 6, 2, 6));

        JLabel roleLbl = new JLabel("@" + currentAdmin.getUsername() + " • Role: ADMIN");
        roleLbl.setFont(POSTheme.fontRegular(11));
        roleLbl.setForeground(new Color(186, 196, 188));
        roleLbl.setBorder(BorderFactory.createEmptyBorder(0, 6, 12, 6));

        JButton btnDbSettings = new JButton("Pengaturan Database");
        btnDbSettings.setFont(POSTheme.fontSemiBold(12));
        btnDbSettings.setForeground(Color.WHITE);
        btnDbSettings.setBackground(POSTheme.PALETTE_TEAL);
        btnDbSettings.setFocusPainted(false);
        btnDbSettings.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnDbSettings.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDbSettings.addActionListener(e -> {
            DatabaseSettingsDialog dlg = new DatabaseSettingsDialog(this, this::notifyGlobalDataChanged);
            dlg.setVisible(true);
        });

        JButton btnLogout = new JButton("Keluar (Logout)");
        btnLogout.setFont(POSTheme.fontBold(12));
        btnLogout.setForeground(new Color(254, 202, 202));
        btnLogout.setBackground(new Color(115, 29, 29));
        btnLogout.setFocusPainted(false);
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnLogout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLogout.addActionListener(e -> handleLogout());

        footer.add(adminLbl);
        footer.add(roleLbl);
        footer.add(btnDbSettings);
        footer.add(Box.createVerticalStrut(8));
        footer.add(btnLogout);

        sidebar.add(topSection, BorderLayout.NORTH);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel container, String key, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(POSTheme.fontSemiBold(13));
        btn.setForeground(new Color(214, 222, 216));
        btn.setBackground(POSTheme.SIDEBAR_BG);
        btn.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> switchView(key));
        navButtons.put(key, btn);
        container.add(btn);
    }

    private JPanel buildTopHeader() {
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(Color.WHITE);
        topbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, POSTheme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)
        ));

        JPanel titleBox = new JPanel(new BorderLayout(0, 2));
        titleBox.setOpaque(false);
        lblPageTitle.setFont(POSTheme.fontBold(20));
        lblPageTitle.setForeground(POSTheme.TEXT_PRIMARY);
        lblPageSubtitle.setFont(POSTheme.fontRegular(12));
        lblPageSubtitle.setForeground(POSTheme.TEXT_SECONDARY);
        titleBox.add(lblPageTitle, BorderLayout.NORTH);
        titleBox.add(lblPageSubtitle, BorderLayout.SOUTH);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        rightActions.setOpaque(false);

        lblDbModeBadge.setOpaque(true);
        lblDbModeBadge.setFont(POSTheme.fontBold(11));
        lblDbModeBadge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        JButton btnRefreshAll = POSTheme.createSecondaryButton("Sinkronkan Data");
        btnRefreshAll.addActionListener(e -> {
            notifyGlobalDataChanged();
            showToast("Data berhasil disinkronkan dengan penyimpanan.", ToastBanner.Type.INFO);
        });

        rightActions.add(toastBanner);
        rightActions.add(lblDbModeBadge);
        rightActions.add(btnRefreshAll);

        topbar.add(titleBox, BorderLayout.WEST);
        topbar.add(rightActions, BorderLayout.EAST);
        return topbar;
    }

    public void switchView(String viewKey) {
        this.currentViewKey = viewKey;
        cardLayout.show(contentArea, viewKey);

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(viewKey);
            JButton btn = entry.getValue();
            btn.setBackground(active ? POSTheme.SIDEBAR_ACTIVE : POSTheme.SIDEBAR_BG);
            btn.setForeground(active ? Color.WHITE : new Color(214, 222, 216));
            btn.setFont(active ? POSTheme.fontBold(13) : POSTheme.fontSemiBold(13));
        }

        switch (viewKey) {
            case VIEW_DASHBOARD -> {
                lblPageTitle.setText("Dashboard Omzet & Filter Laporan");
                lblPageSubtitle.setText("Analitik pendapatan berdasarkan view v_laporan_penjualan, grafik tren, dan ekspor CSV/PDF");
            }
            case VIEW_MENU -> {
                lblPageTitle.setText("Manajemen Menu, Varian Ukuran (S/R/L) & Kategori");
                lblPageSubtitle.setText("Kelola produk, stok awal, harga varian SMALL/REGULAR/LARGE, urutan kategori, dan foto menu");
            }
            case VIEW_STOCK -> {
                lblPageTitle.setText("Kontrol Stok & Toggle Ketersediaan Real-Time");
                lblPageSubtitle.setText("Ubah jumlah stok, sakelar produk (is_available), maupun ukuran cup per varian secara instan");
            }
            case VIEW_CASHIER -> {
                lblPageTitle.setText("Manajemen Akun Kasir");
                lblPageSubtitle.setText("Kelola akun role KASIR (password_hash SHA-256) & soft delete is_active agar riwayat order aman");
            }
        }

        RefreshablePanel activePanel = registeredPanels.get(viewKey);
        if (activePanel != null) {
            activePanel.refreshData();
        }
        updateDbBadgeAndStockCounter();
    }

    public void notifyGlobalDataChanged() {
        RefreshablePanel activePanel = registeredPanels.get(currentViewKey);
        if (activePanel != null) {
            activePanel.refreshData();
        }
        updateDbBadgeAndStockCounter();
    }

    private void updateDbBadgeAndStockCounter() {
        if (DatabaseConfig.isUsingMySql()) {
            lblDbModeBadge.setText("\u25CF MySQL: " + DatabaseConfig.getDatabase());
            lblDbModeBadge.setBackground(POSTheme.SUCCESS_SOFT);
            lblDbModeBadge.setForeground(POSTheme.PALETTE_EMERALD);
        } else {
            lblDbModeBadge.setText("\u25CF Mode Lokal (db_pos_app)");
            lblDbModeBadge.setBackground(POSTheme.INFO_SOFT);
            lblDbModeBadge.setForeground(POSTheme.PALETTE_TEAL);
        }

        List<Product> products = new ProductDAO().findAll();
        int outCount = 0;
        for (Product p : products) {
            if (!p.isBisaDipesan()) {
                outCount++;
            }
        }
        JButton stockBtn = navButtons.get(VIEW_STOCK);
        if (stockBtn != null) {
            stockBtn.setText(outCount > 0
                    ? "Toggle Stok Real-Time  (" + outCount + " Habis)"
                    : "Toggle Stok Real-Time");
        }
    }

    public void showToast(String message, ToastBanner.Type type) {
        toastBanner.showToast(message, type);
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Apakah Anda yakin ingin keluar dari sesi Admin Back-Office?",
                "Konfirmasi Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            new AdminLoginFrame().setVisible(true);
            dispose();
        }
    }
}
