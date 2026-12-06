package com.pos.admin.view;

import com.pos.core.config.AppConfig;
import com.pos.core.dao.CategoryDAO;
import com.pos.core.dao.ProductDAO;
import com.pos.core.model.Category;
import com.pos.core.model.Product;
import com.pos.core.model.ProductVariant;
import com.pos.ui.components.LiveSearchHelper;
import com.pos.ui.components.ModernToggleSwitch;
import com.pos.ui.components.RoundedCardPanel;
import com.pos.ui.components.ToastBanner;
import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Timer;

/**
 * Modul Kontrol Stok & Toggle Ketersediaan Real-Time — Jobdesk Giffa (Standar db_pos_app).
 * Dilengkapi Real-Time Instant Search (DocumentListener) & Grid Kartu Responsif Adaptif.
 */
public class StockRealtimePanel extends JPanel implements RefreshablePanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Runnable onGlobalChange;
    private final BiConsumer<String, ToastBanner.Type> onToast;
    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private final JComboBox<CategoryOpt> cmbCategory = new JComboBox<>();
    private final JComboBox<String> cmbStockState = new JComboBox<>(new String[]{
        "Semua Status Stok", "Hanya Bisa Dipesan", "Hanya Habis / Nonaktif"
    });
    private final JTextField txtSearch = new JTextField(18);
    private final JCheckBox chkAutoSync = new JCheckBox("Auto-Refresh Sinkronisasi (5 dtk)", true);
    private final JLabel lblCounterSummary = new JLabel();

    private final GridLayout cardsGridLayout = new GridLayout(0, 3, 14, 14);
    private final JPanel cardsGrid = new JPanel(cardsGridLayout);
    private final DefaultListModel<String> activityLogModel = new DefaultListModel<>();
    private final Timer autoSyncTimer;
    private boolean suppressEvents = false;

    public StockRealtimePanel(Runnable onGlobalChange, BiConsumer<String, ToastBanner.Type> onToast) {
        this.onGlobalChange = onGlobalChange;
        this.onToast = onToast;
        setOpaque(false);
        setLayout(new BorderLayout(0, 12));

        add(buildControlHeader(), BorderLayout.NORTH);

        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.setOpaque(false);
        cardsGrid.setOpaque(false);
        gridWrapper.add(cardsGrid, BorderLayout.NORTH);

        JScrollPane scrollCards = new JScrollPane(gridWrapper);
        scrollCards.setBorder(BorderFactory.createEmptyBorder());
        scrollCards.setOpaque(false);
        scrollCards.getViewport().setOpaque(false);
        scrollCards.getVerticalScrollBar().setUnitIncrement(16);

        // Responsif: otomatis ubah jumlah kolom kartu saat ukuran jendela berubah
        scrollCards.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int w = scrollCards.getViewport().getWidth();
                int cols = w < 740 ? 2 : (w > 1180 ? 4 : 3);
                if (cardsGridLayout.getColumns() != cols) {
                    cardsGridLayout.setColumns(cols);
                    cardsGrid.revalidate();
                }
            }
        });

        add(scrollCards, BorderLayout.CENTER);
        add(buildActivityLogFooter(), BorderLayout.SOUTH);

        // Real-Time Instant Search via DocumentListener
        LiveSearchHelper.attachDocumentListener(txtSearch, this::renderStockCards);

        autoSyncTimer = new Timer(5000, e -> {
            if (isShowing() && chkAutoSync.isSelected()) {
                renderStockCards();
            }
        });
        autoSyncTimer.start();

        logActivity("Kontrol stok real-time aktif. Ketik huruf untuk filter instan atau klik switch untuk ubah stok seketika.");
        refreshData();
    }

    private RoundedCardPanel buildControlHeader() {
        RoundedCardPanel bar = new RoundedCardPanel(new BorderLayout(8, 8), 16, null);
        bar.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftFilters.setOpaque(false);

        cmbCategory.setFont(POSTheme.fontRegular(12));
        cmbCategory.addActionListener(e -> {
            if (!suppressEvents) {
                renderStockCards();
            }
        });

        cmbStockState.setFont(POSTheme.fontRegular(12));
        cmbStockState.addActionListener(e -> renderStockCards());

        POSTheme.styleSearchField(txtSearch, "Cari produk / kategori langsung...");

        leftFilters.add(new JLabel("Kategori:"));
        leftFilters.add(cmbCategory);
        leftFilters.add(cmbStockState);
        leftFilters.add(txtSearch);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);

        chkAutoSync.setOpaque(false);
        chkAutoSync.setFont(POSTheme.fontSemiBold(12));
        chkAutoSync.setForeground(POSTheme.PALETTE_EMERALD);

        JButton btnAllReady = POSTheme.createSuccessButton("Set Semua Tersedia");
        btnAllReady.addActionListener(e -> handleBulkStockUpdate(true));

        rightActions.add(chkAutoSync);
        rightActions.add(btnAllReady);

        topRow.add(leftFilters, BorderLayout.WEST);
        topRow.add(rightActions, BorderLayout.EAST);

        lblCounterSummary.setFont(POSTheme.fontSemiBold(12));
        lblCounterSummary.setForeground(POSTheme.TEXT_SECONDARY);
        lblCounterSummary.setBorder(BorderFactory.createEmptyBorder(2, 8, 0, 0));

        bar.add(topRow, BorderLayout.NORTH);
        bar.add(lblCounterSummary, BorderLayout.SOUTH);
        return bar;
    }

    private RoundedCardPanel buildActivityLogFooter() {
        RoundedCardPanel logCard = new RoundedCardPanel(new BorderLayout(0, 6), 14, null);
        logCard.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        logCard.setPreferredSize(new Dimension(0, 106));

        JLabel title = new JLabel("Log Perubahan Stok & Varian Real-Time (Sesi Ini)");
        title.setFont(POSTheme.fontBold(12));
        title.setForeground(POSTheme.TEXT_PRIMARY);

        JList<String> logList = new JList<>(activityLogModel);
        logList.setFont(POSTheme.fontRegular(12));
        logList.setForeground(POSTheme.TEXT_SECONDARY);
        JScrollPane sp = new JScrollPane(logList);
        sp.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR));

        logCard.add(title, BorderLayout.NORTH);
        logCard.add(sp, BorderLayout.CENTER);
        return logCard;
    }

    @Override
    public void refreshData() {
        suppressEvents = true;
        CategoryOpt prev = (CategoryOpt) cmbCategory.getSelectedItem();
        Integer prevId = prev != null ? prev.id : null;

        cmbCategory.removeAllItems();
        cmbCategory.addItem(new CategoryOpt(null, "Semua Kategori"));
        for (Category c : categoryDAO.findAll()) {
            cmbCategory.addItem(new CategoryOpt(c.getIdCategory(), c.getNamaKategori()));
        }
        if (prevId != null) {
            for (int i = 0; i < cmbCategory.getItemCount(); i++) {
                if (prevId.equals(cmbCategory.getItemAt(i).id)) {
                    cmbCategory.setSelectedIndex(i);
                    break;
                }
            }
        }
        suppressEvents = false;
        renderStockCards();
    }

    private void renderStockCards() {
        List<Product> allProducts = productDAO.findAll();
        CategoryOpt catOpt = (CategoryOpt) cmbCategory.getSelectedItem();
        Integer catId = catOpt != null ? catOpt.id : null;
        int stateIdx = cmbStockState.getSelectedIndex();
        String kw = txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase();

        int orderableTotal = 0;
        int outTotal = 0;
        for (Product p : allProducts) {
            if (p.isBisaDipesan()) {
                orderableTotal++;
            } else {
                outTotal++;
            }
        }

        cardsGrid.removeAll();
        int shown = 0;
        for (Product p : allProducts) {
            if (catId != null && p.getIdCategory() != catId) {
                continue;
            }
            if (stateIdx == 1 && !p.isBisaDipesan()) {
                continue;
            }
            if (stateIdx == 2 && p.isBisaDipesan()) {
                continue;
            }
            if (!kw.isEmpty()) {
                boolean matchName = p.getNamaProduk().toLowerCase().contains(kw);
                boolean matchCat = p.getNamaKategori() != null && p.getNamaKategori().toLowerCase().contains(kw);
                if (!matchName && !matchCat) {
                    continue;
                }
            }
            cardsGrid.add(createProductStockCard(p));
            shown++;
        }

        if (shown == 0) {
            JLabel empty = new JLabel("Tidak ada produk yang cocok dengan pencarian '" + txtSearch.getText().trim() + "'.");
            empty.setFont(POSTheme.fontSemiBold(13));
            empty.setForeground(POSTheme.TEXT_SECONDARY);
            empty.setBorder(BorderFactory.createEmptyBorder(28, 12, 28, 12));
            cardsGrid.add(empty);
        }

        lblCounterSummary.setText(String.format(
                "Menampilkan %d dari %d Produk  •  Bisa Dipesan: %d  •  Habis / Tutup Sementara: %d",
                shown, allProducts.size(), orderableTotal, outTotal));

        cardsGrid.revalidate();
        cardsGrid.repaint();
    }

    private RoundedCardPanel createProductStockCard(Product product) {
        boolean orderable = product.isBisaDipesan();
        Color topAccent = orderable ? POSTheme.PALETTE_LEAF : POSTheme.DANGER;
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(10, 8), 16, topAccent);
        card.setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));

        JLabel thumb = new JLabel(POSTheme.loadRoundedThumbnail(product.getGambarPath(), 72, 62));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JLabel catTag = new JLabel("#" + product.getIdProduct() + " • " + product.getNamaKategori());
        catTag.setFont(POSTheme.fontSemiBold(11));
        catTag.setForeground(POSTheme.TEXT_SECONDARY);

        JLabel nameLbl = new JLabel(product.getNamaProduk());
        nameLbl.setFont(POSTheme.fontBold(14));
        nameLbl.setForeground(POSTheme.TEXT_PRIMARY);

        JLabel priceLbl = new JLabel("Mulai " + AppConfig.formatRupiah(product.getHargaMulai()));
        priceLbl.setFont(POSTheme.fontBold(12));
        priceLbl.setForeground(POSTheme.PALETTE_TEAL);

        info.add(catTag);
        info.add(Box.createVerticalStrut(2));
        info.add(nameLbl);
        info.add(Box.createVerticalStrut(3));
        info.add(priceLbl);

        JPanel topContent = new JPanel(new BorderLayout(10, 0));
        topContent.setOpaque(false);
        topContent.add(thumb, BorderLayout.WEST);
        topContent.add(info, BorderLayout.CENTER);

        JPanel middleControls = new JPanel(new BorderLayout(6, 4));
        middleControls.setOpaque(false);

        JPanel stockStepper = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        stockStepper.setOpaque(false);
        JLabel lblStokTitle = new JLabel("Stok:");
        lblStokTitle.setFont(POSTheme.fontSemiBold(11));

        JButton btnMinus = createTinyButton("-1");
        JLabel lblStokVal = new JLabel(String.valueOf(product.getStok()));
        lblStokVal.setFont(POSTheme.fontBold(12));
        lblStokVal.setForeground(product.getStok() > 0 ? POSTheme.PALETTE_EMERALD : POSTheme.DANGER);
        lblStokVal.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        JButton btnPlus = createTinyButton("+1");

        btnMinus.addActionListener(e -> {
            int next = Math.max(0, product.getStok() - 1);
            if (productDAO.updateStockCount(product.getIdProduct(), next)) {
                logActivity("Stok '" + product.getNamaProduk() + "' dikurangi menjadi " + next + ".");
                notifyToast("Stok " + product.getNamaProduk() + " -> " + next, ToastBanner.Type.INFO);
                renderStockCards();
                if (onGlobalChange != null) {
                    onGlobalChange.run();
                }
            }
        });
        btnPlus.addActionListener(e -> {
            int next = product.getStok() + 1;
            if (productDAO.updateStockCount(product.getIdProduct(), next)) {
                logActivity("Stok '" + product.getNamaProduk() + "' ditambah menjadi " + next + ".");
                notifyToast("Stok " + product.getNamaProduk() + " -> " + next, ToastBanner.Type.SUCCESS);
                renderStockCards();
                if (onGlobalChange != null) {
                    onGlobalChange.run();
                }
            }
        });

        stockStepper.add(lblStokTitle);
        stockStepper.add(btnMinus);
        stockStepper.add(lblStokVal);
        stockStepper.add(btnPlus);

        JPanel variantChips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        variantChips.setOpaque(false);
        for (ProductVariant v : product.getVariants()) {
            JButton chip = new JButton(v.getShortCode());
            chip.setToolTipText("Klik untuk toggle ukuran " + v.getUkuran() + " (" + AppConfig.formatRupiah(v.getHarga()) + ")");
            chip.setFont(POSTheme.fontBold(10));
            chip.setMargin(new Insets(2, 7, 2, 7));
            chip.setFocusPainted(false);
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (v.isAvailable()) {
                chip.setBackground(POSTheme.SUCCESS_SOFT);
                chip.setForeground(POSTheme.PALETTE_EMERALD);
            } else {
                chip.setBackground(POSTheme.DANGER_SOFT);
                chip.setForeground(POSTheme.DANGER);
            }
            chip.addActionListener(e -> {
                boolean nextVarState = !v.isAvailable();
                if (productDAO.updateVariantAvailability(v.getIdVariant(), nextVarState)) {
                    logActivity("Ukuran " + v.getUkuran() + " pada '" + product.getNamaProduk() + "' -> "
                            + (nextVarState ? "TERSEDIA" : "HABIS") + ".");
                    notifyToast(product.getNamaProduk() + " (" + v.getUkuran() + ") "
                            + (nextVarState ? "TERSEDIA" : "HABIS"),
                            nextVarState ? ToastBanner.Type.SUCCESS : ToastBanner.Type.WARNING);
                    renderStockCards();
                    if (onGlobalChange != null) {
                        onGlobalChange.run();
                    }
                }
            });
            variantChips.add(chip);
        }

        middleControls.add(stockStepper, BorderLayout.WEST);
        middleControls.add(variantChips, BorderLayout.EAST);

        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);
        bottomBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(233, 240, 234)));

        JLabel updatedLbl = new JLabel(product.getUpdatedAt() != null
                ? "Update: " + product.getUpdatedAt().format(DateTimeFormatter.ofPattern("HH:mm"))
                : "Real-Time");
        updatedLbl.setFont(POSTheme.fontRegular(11));
        updatedLbl.setForeground(POSTheme.TEXT_SECONDARY);

        ModernToggleSwitch toggle = new ModernToggleSwitch(product.isAvailable(), null);
        toggle.setOnToggle(newState -> {
            if (productDAO.updateStockAvailability(product.getIdProduct(), newState)) {
                logActivity("Toggle produk '" + product.getNamaProduk() + "' -> is_available = "
                        + (newState ? "1 (TERSEDIA)" : "0 (TUTUP SEMENTARA)") + ".");
                notifyToast(product.getNamaProduk() + " -> " + (newState ? "TERSEDIA" : "STOK HABIS"),
                        newState ? ToastBanner.Type.SUCCESS : ToastBanner.Type.WARNING);
                renderStockCards();
                if (onGlobalChange != null) {
                    onGlobalChange.run();
                }
            } else {
                toggle.setSelectedQuietly(!newState);
                JOptionPane.showMessageDialog(this, "Gagal memperbarui status stok ke database.",
                        "Kesalahan", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel toggleWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        toggleWrap.setOpaque(false);
        toggleWrap.add(toggle);

        bottomBar.add(updatedLbl, BorderLayout.WEST);
        bottomBar.add(toggleWrap, BorderLayout.EAST);

        JPanel bodyStack = new JPanel(new BorderLayout(0, 8));
        bodyStack.setOpaque(false);
        bodyStack.add(topContent, BorderLayout.NORTH);
        bodyStack.add(middleControls, BorderLayout.SOUTH);

        card.add(bodyStack, BorderLayout.CENTER);
        card.add(bottomBar, BorderLayout.SOUTH);
        return card;
    }

    private JButton createTinyButton(String text) {
        JButton b = new JButton(text);
        b.setFont(POSTheme.fontBold(10));
        b.setMargin(new Insets(1, 6, 1, 6));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void handleBulkStockUpdate(boolean available) {
        CategoryOpt catOpt = (CategoryOpt) cmbCategory.getSelectedItem();
        Integer catId = catOpt != null ? catOpt.id : null;
        String scope = catOpt != null ? catOpt.label : "Semua Kategori";

        int confirm = JOptionPane.showConfirmDialog(this,
                "Tandai seluruh menu pada '" + scope + "' menjadi TERSEDIA?",
                "Konfirmasi Restock Massal", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            int count = productDAO.setAllStockByCategory(catId, available);
            logActivity("Restock massal berhasil: " + count + " produk pada '" + scope + "' diset TERSEDIA.");
            notifyToast("Restock massal berhasil (" + count + " produk tersedia).", ToastBanner.Type.SUCCESS);
            renderStockCards();
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        }
    }

    private void logActivity(String message) {
        String entry = "[" + LocalTime.now().format(TIME_FMT) + "]  " + message;
        activityLogModel.add(0, entry);
        if (activityLogModel.size() > 50) {
            activityLogModel.removeElementAt(activityLogModel.size() - 1);
        }
    }

    private void notifyToast(String msg, ToastBanner.Type type) {
        if (onToast != null) {
            onToast.accept(msg, type);
        }
    }

    private static class CategoryOpt {
        final Integer id;
        final String label;

        CategoryOpt(Integer id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
