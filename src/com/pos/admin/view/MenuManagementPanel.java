package com.pos.admin.view;

import com.pos.core.config.AppConfig;
import com.pos.core.dao.CategoryDAO;
import com.pos.core.dao.ProductDAO;
import com.pos.core.model.Category;
import com.pos.core.model.Product;
import com.pos.core.model.ProductVariant;
import com.pos.ui.components.LiveSearchHelper;
import com.pos.ui.components.RoundedCardPanel;
import com.pos.ui.components.ToastBanner;
import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Modul CRUD Menu, Varian Ukuran (SMALL/REGULAR/LARGE), Kategori (Urutan), & Gambar — Jobdesk Giffa.
 * Dilengkapi Real-Time Instant Search (DocumentListener + TableRowSorter) di tab Menu & Kategori,
 * live preview harga varian, JSplitPane responsif, zebra table, dan pill status badges.
 */
public class MenuManagementPanel extends JPanel implements RefreshablePanel {

    private final Runnable onGlobalChange;
    private final BiConsumer<String, ToastBanner.Type> onToast;
    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    // --- State & Komponen Tab Menu + Varian ---
    private List<Product> allLoadedProducts = new ArrayList<>();
    private final DefaultTableModel menuTableModel;
    private final JTable tableMenu;
    private final TableRowSorter<DefaultTableModel> menuSorter;
    private final JComboBox<CategoryFilterItem> cmbFilterCategory = new JComboBox<>();
    private final JTextField txtSearchMenu = new JTextField(18);
    private final JLabel lblMenuCount = new JLabel("Menampilkan 0 produk");

    private Integer editingProductId = null;
    private String selectedImagePath = "";
    private final JLabel lblFormTitle = new JLabel("Tambah Menu Baru");
    private final JLabel lblImagePreview = new JLabel();
    private final JLabel lblImageFileName = new JLabel("Belum ada gambar dipilih");
    private final JComboBox<Category> cmbFormCategory = new JComboBox<>();
    private final JTextField txtMenuName = new JTextField();
    private final JSpinner spnStok = new JSpinner(new SpinnerNumberModel(20, 0, 9999, 1));
    private final JTextArea txtDescription = new JTextArea(2, 20);
    private final JCheckBox chkAvailable = new JCheckBox("Produk Aktif / Tersedia (is_available = 1)", true);

    private final JCheckBox chkUseSmall = new JCheckBox("SMALL", false);
    private final JTextField txtPriceSmall = new JTextField();
    private final JCheckBox chkAvailSmall = new JCheckBox("Ada", true);

    private final JCheckBox chkUseRegular = new JCheckBox("REGULAR", true);
    private final JTextField txtPriceRegular = new JTextField();
    private final JCheckBox chkAvailRegular = new JCheckBox("Ada", true);

    private final JCheckBox chkUseLarge = new JCheckBox("LARGE", false);
    private final JTextField txtPriceLarge = new JTextField();
    private final JCheckBox chkAvailLarge = new JCheckBox("Ada", true);

    private final JLabel lblLivePricePreview = new JLabel("Preview harga varian akan tampil otomatis");
    private final JButton btnDeleteMenu;

    // --- State & Komponen Tab Kategori ---
    private List<Category> categoryList = new ArrayList<>();
    private final DefaultTableModel categoryTableModel;
    private final JTable tableCategory;
    private final TableRowSorter<DefaultTableModel> categorySorter;
    private final JTextField txtSearchCategory = new JTextField(18);
    private final JLabel lblCategoryCount = new JLabel("Menampilkan 0 kategori");

    private Integer editingCategoryId = null;
    private final JLabel lblCatFormTitle = new JLabel("Tambah Kategori Baru");
    private final JTextField txtCatName = new JTextField();
    private final JSpinner spnCatUrutan = new JSpinner(new SpinnerNumberModel(1, 0, 999, 1));
    private final JCheckBox chkCatActive = new JCheckBox("Kategori Tampil di Katalog (is_active = 1)", true);
    private final JButton btnDeleteCategory;

    private boolean suppressFilterEvents = false;

    public MenuManagementPanel(Runnable onGlobalChange, BiConsumer<String, ToastBanner.Type> onToast) {
        this.onGlobalChange = onGlobalChange;
        this.onToast = onToast;
        setOpaque(false);
        setLayout(new BorderLayout());

        menuTableModel = new DefaultTableModel(new String[]{
            "Foto", "ID", "Nama Produk", "Kategori", "Varian & Harga (INT)", "Stok", "Status"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) {
                    return ImageIcon.class;
                }
                if (columnIndex == 1 || columnIndex == 5) {
                    return Integer.class;
                }
                return String.class;
            }
        };
        tableMenu = new JTable(menuTableModel);
        menuSorter = new TableRowSorter<>(menuTableModel);
        menuSorter.setSortable(0, false);
        tableMenu.setRowSorter(menuSorter);
        btnDeleteMenu = POSTheme.createDangerButton("Hapus Menu");

        categoryTableModel = new DefaultTableModel(new String[]{
            "ID", "Urutan", "Nama Kategori", "Jumlah Produk", "Status (is_active)"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return (columnIndex == 0 || columnIndex == 1) ? Integer.class : String.class;
            }
        };
        tableCategory = new JTable(categoryTableModel);
        categorySorter = new TableRowSorter<>(categoryTableModel);
        tableCategory.setRowSorter(categorySorter);
        btnDeleteCategory = POSTheme.createDangerButton("Hapus Kategori");

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(POSTheme.fontBold(13));
        tabs.addTab("  Katalog Menu, Varian S/R/L & Gambar  ", buildMenuCrudTab());
        tabs.addTab("  Kategori Menu & Urutan Tampil  ", buildCategoryCrudTab());

        add(tabs, BorderLayout.CENTER);

        setupVariantLiveListeners();
        setupLiveSearchBindings();
        resetMenuForm();
        resetCategoryForm();
        refreshData();
    }

    private void setupLiveSearchBindings() {
        LiveSearchHelper.attachDocumentListener(txtSearchMenu, this::applyMenuLiveFilter);
        LiveSearchHelper.bindInstantTableSearch(
                txtSearchCategory, categorySorter, this::updateCategoryMatchCounter, 0, 1, 2, 4);
    }

    private void setupVariantLiveListeners() {
        chkUseSmall.addActionListener(e -> {
            syncVariantRowEnabled(chkUseSmall, txtPriceSmall, chkAvailSmall);
            updateLiveVariantPreview();
        });
        chkUseRegular.addActionListener(e -> {
            syncVariantRowEnabled(chkUseRegular, txtPriceRegular, chkAvailRegular);
            updateLiveVariantPreview();
        });
        chkUseLarge.addActionListener(e -> {
            syncVariantRowEnabled(chkUseLarge, txtPriceLarge, chkAvailLarge);
            updateLiveVariantPreview();
        });
        chkAvailSmall.addActionListener(e -> updateLiveVariantPreview());
        chkAvailRegular.addActionListener(e -> updateLiveVariantPreview());
        chkAvailLarge.addActionListener(e -> updateLiveVariantPreview());

        LiveSearchHelper.attachDocumentListener(txtPriceSmall, this::updateLiveVariantPreview);
        LiveSearchHelper.attachDocumentListener(txtPriceRegular, this::updateLiveVariantPreview);
        LiveSearchHelper.attachDocumentListener(txtPriceLarge, this::updateLiveVariantPreview);
    }

    private void syncVariantRowEnabled(JCheckBox useBox, JTextField priceField, JCheckBox availBox) {
        boolean on = useBox.isSelected();
        priceField.setEnabled(on);
        availBox.setEnabled(on);
        if (!on) {
            priceField.setText("");
        }
    }

    private void updateLiveVariantPreview() {
        List<String> parts = new ArrayList<>();
        boolean hasInvalid = false;

        hasInvalid |= appendVariantPreview(parts, "S", chkUseSmall, txtPriceSmall, chkAvailSmall);
        hasInvalid |= appendVariantPreview(parts, "R", chkUseRegular, txtPriceRegular, chkAvailRegular);
        hasInvalid |= appendVariantPreview(parts, "L", chkUseLarge, txtPriceLarge, chkAvailLarge);

        if (hasInvalid) {
            lblLivePricePreview.setText("Format harga harus angka bulat positif (contoh: 22000)");
            lblLivePricePreview.setForeground(POSTheme.DANGER);
        } else if (parts.isEmpty()) {
            lblLivePricePreview.setText("Centang minimal 1 ukuran (misal REGULAR) dan isi harga");
            lblLivePricePreview.setForeground(POSTheme.WARNING);
        } else {
            lblLivePricePreview.setText("Preview: " + String.join("  •  ", parts));
            lblLivePricePreview.setForeground(POSTheme.PALETTE_EMERALD);
        }
    }

    private boolean appendVariantPreview(List<String> parts, String code,
                                         JCheckBox useBox, JTextField field, JCheckBox availBox) {
        if (!useBox.isSelected()) {
            return false;
        }
        String raw = field.getText().trim().replace(".", "").replace(",", "");
        if (raw.isEmpty()) {
            parts.add(code + ": belum diisi");
            return false;
        }
        try {
            int val = Integer.parseInt(raw);
            if (val <= 0) {
                return true;
            }
            parts.add(code + " " + AppConfig.formatRupiah(val) + (availBox.isSelected() ? "" : " (Habis)"));
            return false;
        } catch (NumberFormatException ex) {
            return true;
        }
    }

    private JPanel buildMenuCrudTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setOpaque(false);
        tab.setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        RoundedCardPanel leftCard = new RoundedCardPanel(new BorderLayout(0, 10), 16, null);
        leftCard.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel filterBar = new JPanel(new BorderLayout(8, 4));
        filterBar.setOpaque(false);

        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftControls.setOpaque(false);
        cmbFilterCategory.setFont(POSTheme.fontRegular(13));
        cmbFilterCategory.addActionListener(e -> {
            if (!suppressFilterEvents) {
                applyMenuLiveFilter();
            }
        });

        POSTheme.styleSearchField(txtSearchMenu, "Cari produk langsung (ketik huruf)...");

        leftControls.add(new JLabel("Kategori:"));
        leftControls.add(cmbFilterCategory);
        leftControls.add(txtSearchMenu);

        JButton btnNewMode = POSTheme.createPrimaryButton("+ Menu Baru");
        btnNewMode.addActionListener(e -> {
            tableMenu.clearSelection();
            resetMenuForm();
        });

        lblMenuCount.setFont(POSTheme.fontSemiBold(11));
        lblMenuCount.setForeground(POSTheme.TEXT_SECONDARY);
        lblMenuCount.setBorder(BorderFactory.createEmptyBorder(2, 8, 0, 0));

        filterBar.add(leftControls, BorderLayout.WEST);
        filterBar.add(btnNewMode, BorderLayout.EAST);
        filterBar.add(lblMenuCount, BorderLayout.SOUTH);

        POSTheme.styleTable(tableMenu, 56);
        tableMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableMenu.getColumnModel().getColumn(0).setPreferredWidth(70);
        tableMenu.getColumnModel().getColumn(0).setMaxWidth(78);
        tableMenu.getColumnModel().getColumn(1).setMaxWidth(48);
        tableMenu.getColumnModel().getColumn(2).setPreferredWidth(185);
        tableMenu.getColumnModel().getColumn(3).setPreferredWidth(120);
        tableMenu.getColumnModel().getColumn(4).setPreferredWidth(195);
        tableMenu.getColumnModel().getColumn(5).setPreferredWidth(58);
        tableMenu.getColumnModel().getColumn(6).setPreferredWidth(100);

        tableMenu.getColumnModel().getColumn(6).setCellRenderer(POSTheme.createStatusBadgeRenderer());

        tableMenu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = tableMenu.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = tableMenu.convertRowIndexToModel(viewRow);
                    if (modelRow >= 0 && modelRow < allLoadedProducts.size()) {
                        populateMenuForm(allLoadedProducts.get(modelRow));
                    }
                }
            }
        });

        JScrollPane spMenu = new JScrollPane(tableMenu);
        spMenu.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR));

        leftCard.add(filterBar, BorderLayout.NORTH);
        leftCard.add(spMenu, BorderLayout.CENTER);

        RoundedCardPanel rightFormCard = buildMenuFormCard();
        rightFormCard.setMinimumSize(new Dimension(370, 420));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightFormCard);
        split.setOpaque(false);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setResizeWeight(0.64);
        split.setDividerSize(10);
        split.setContinuousLayout(true);

        tab.add(split, BorderLayout.CENTER);
        return tab;
    }

    private RoundedCardPanel buildMenuFormCard() {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(0, 10), 16, POSTheme.PALETTE_EMERALD);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        lblFormTitle.setFont(POSTheme.fontBold(16));
        lblFormTitle.setForeground(POSTheme.TEXT_PRIMARY);

        JPanel formBody = new JPanel();
        formBody.setOpaque(false);
        formBody.setLayout(new BoxLayout(formBody, BoxLayout.Y_AXIS));

        JPanel imageBox = new JPanel(new BorderLayout(0, 6));
        imageBox.setOpaque(false);
        imageBox.setAlignmentX(LEFT_ALIGNMENT);

        lblImagePreview.setHorizontalAlignment(SwingConstants.CENTER);
        lblImagePreview.setPreferredSize(new Dimension(210, 114));
        lblImagePreview.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR, 1, true));

        lblImageFileName.setFont(POSTheme.fontRegular(11));
        lblImageFileName.setForeground(POSTheme.TEXT_SECONDARY);
        lblImageFileName.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel imgBtnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        imgBtnRow.setOpaque(false);
        JButton btnBrowseImg = POSTheme.createSecondaryButton("Pilih Gambar...");
        btnBrowseImg.setFont(POSTheme.fontSemiBold(12));
        btnBrowseImg.addActionListener(e -> chooseMenuImage());

        JButton btnClearImg = POSTheme.createSecondaryButton("Reset");
        btnClearImg.setFont(POSTheme.fontRegular(12));
        btnClearImg.addActionListener(e -> {
            selectedImagePath = "";
            updateImagePreview();
        });
        imgBtnRow.add(btnBrowseImg);
        imgBtnRow.add(btnClearImg);

        imageBox.add(lblImagePreview, BorderLayout.NORTH);
        imageBox.add(lblImageFileName, BorderLayout.CENTER);
        imageBox.add(imgBtnRow, BorderLayout.SOUTH);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        fields.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 4, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;
        int r = 0;

        fields.add(createFieldLabel("Kategori Menu (id_category) *"), rowGbc(gbc, r++));
        cmbFormCategory.setFont(POSTheme.fontRegular(13));
        fields.add(cmbFormCategory, rowGbc(gbc, r++));

        fields.add(createFieldLabel("Nama Produk (nama_produk) *"), rowGbc(gbc, r++));
        POSTheme.styleTextField(txtMenuName, "Contoh: Fore Aren Latte");
        fields.add(txtMenuName, rowGbc(gbc, r++));

        JPanel stockRow = new JPanel(new GridLayout(1, 2, 10, 0));
        stockRow.setOpaque(false);
        JPanel spnWrap = new JPanel(new BorderLayout(0, 3));
        spnWrap.setOpaque(false);
        spnWrap.add(createFieldLabel("Jumlah Stok (INT) *"), BorderLayout.NORTH);
        spnStok.setFont(POSTheme.fontRegular(13));
        spnWrap.add(spnStok, BorderLayout.CENTER);

        chkAvailable.setOpaque(false);
        chkAvailable.setFont(POSTheme.fontSemiBold(11));
        stockRow.add(spnWrap);
        stockRow.add(chkAvailable);
        fields.add(stockRow, rowGbc(gbc, r++));

        fields.add(createFieldLabel("Deskripsi Singkat (deskripsi)"), rowGbc(gbc, r++));
        txtDescription.setFont(POSTheme.fontRegular(12));
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        JScrollPane spDesc = new JScrollPane(txtDescription);
        spDesc.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR));
        fields.add(spDesc, rowGbc(gbc, r++));

        JPanel variantCard = new JPanel(new GridBagLayout());
        variantCard.setBackground(new Color(244, 248, 244));
        variantCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(POSTheme.BORDER_COLOR, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        GridBagConstraints vg = new GridBagConstraints();
        vg.insets = new Insets(3, 4, 3, 4);
        vg.fill = GridBagConstraints.HORIZONTAL;

        JLabel varHeader = new JLabel("Varian Ukuran & Harga Rupiah INT (min. 1 ukuran)");
        varHeader.setFont(POSTheme.fontBold(12));
        varHeader.setForeground(POSTheme.PALETTE_EMERALD);
        vg.gridx = 0;
        vg.gridy = 0;
        vg.gridwidth = 3;
        variantCard.add(varHeader, vg);

        vg.gridwidth = 1;
        addVariantInputRow(variantCard, vg, 1, chkUseSmall, txtPriceSmall, chkAvailSmall, "18000");
        addVariantInputRow(variantCard, vg, 2, chkUseRegular, txtPriceRegular, chkAvailRegular, "22000");
        addVariantInputRow(variantCard, vg, 3, chkUseLarge, txtPriceLarge, chkAvailLarge, "26000");

        lblLivePricePreview.setFont(POSTheme.fontSemiBold(11));
        vg.gridx = 0;
        vg.gridy = 4;
        vg.gridwidth = 3;
        variantCard.add(lblLivePricePreview, vg);

        fields.add(variantCard, rowGbc(gbc, r));

        formBody.add(imageBox);
        formBody.add(Box.createVerticalStrut(8));
        formBody.add(fields);

        JScrollPane formScroll = new JScrollPane(formBody);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);

        JPanel actionFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionFooter.setOpaque(false);

        btnDeleteMenu.addActionListener(e -> handleDeleteMenu());
        JButton btnSaveMenu = POSTheme.createPrimaryButton("Simpan Menu & Varian");
        btnSaveMenu.addActionListener(e -> handleSaveMenu());

        actionFooter.add(btnDeleteMenu);
        actionFooter.add(btnSaveMenu);

        card.add(lblFormTitle, BorderLayout.NORTH);
        card.add(formScroll, BorderLayout.CENTER);
        card.add(actionFooter, BorderLayout.SOUTH);
        return card;
    }

    private void addVariantInputRow(JPanel container, GridBagConstraints vg, int row,
                                    JCheckBox chkUse, JTextField txtHarga, JCheckBox chkAvail, String placeholder) {
        chkUse.setOpaque(false);
        chkUse.setFont(POSTheme.fontBold(12));
        chkAvail.setOpaque(false);
        chkAvail.setFont(POSTheme.fontRegular(11));

        POSTheme.styleTextField(txtHarga, "Rp " + placeholder);
        txtHarga.setPreferredSize(new Dimension(110, 30));

        vg.gridy = row;
        vg.gridx = 0;
        vg.weightx = 0.30;
        container.add(chkUse, vg);

        vg.gridx = 1;
        vg.weightx = 0.50;
        container.add(txtHarga, vg);

        vg.gridx = 2;
        vg.weightx = 0.20;
        container.add(chkAvail, vg);
    }

    private JPanel buildCategoryCrudTab() {
        JPanel tab = new JPanel(new BorderLayout());
        tab.setOpaque(false);
        tab.setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        RoundedCardPanel leftCard = new RoundedCardPanel(new BorderLayout(0, 10), 16, null);
        leftCard.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel topBar = new JPanel(new BorderLayout(8, 4));
        topBar.setOpaque(false);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.setOpaque(false);
        POSTheme.styleSearchField(txtSearchCategory, "Cari kategori langsung (ketik huruf)...");
        searchRow.add(new JLabel("Live Search:"));
        searchRow.add(txtSearchCategory);

        JButton btnAddCat = POSTheme.createPrimaryButton("+ Kategori Baru");
        btnAddCat.addActionListener(e -> {
            tableCategory.clearSelection();
            resetCategoryForm();
        });

        lblCategoryCount.setFont(POSTheme.fontSemiBold(11));
        lblCategoryCount.setForeground(POSTheme.TEXT_SECONDARY);
        lblCategoryCount.setBorder(BorderFactory.createEmptyBorder(2, 8, 0, 0));

        topBar.add(searchRow, BorderLayout.WEST);
        topBar.add(btnAddCat, BorderLayout.EAST);
        topBar.add(lblCategoryCount, BorderLayout.SOUTH);

        POSTheme.styleTable(tableCategory, 40);
        tableCategory.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableCategory.getColumnModel().getColumn(0).setMaxWidth(60);
        tableCategory.getColumnModel().getColumn(1).setMaxWidth(75);
        tableCategory.getColumnModel().getColumn(2).setPreferredWidth(220);
        tableCategory.getColumnModel().getColumn(3).setPreferredWidth(110);
        tableCategory.getColumnModel().getColumn(4).setPreferredWidth(115);

        tableCategory.getColumnModel().getColumn(3).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        tableCategory.getColumnModel().getColumn(4).setCellRenderer(POSTheme.createStatusBadgeRenderer());

        tableCategory.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = tableCategory.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = tableCategory.convertRowIndexToModel(viewRow);
                    if (modelRow >= 0 && modelRow < categoryList.size()) {
                        populateCategoryForm(categoryList.get(modelRow));
                    }
                }
            }
        });

        JScrollPane spCat = new JScrollPane(tableCategory);
        spCat.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR));
        leftCard.add(topBar, BorderLayout.NORTH);
        leftCard.add(spCat, BorderLayout.CENTER);

        RoundedCardPanel rightCatForm = new RoundedCardPanel(new BorderLayout(0, 12), 16, POSTheme.PALETTE_TEAL);
        rightCatForm.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        rightCatForm.setMinimumSize(new Dimension(330, 320));

        lblCatFormTitle.setFont(POSTheme.fontBold(16));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        fields.add(createFieldLabel("Nama Kategori (nama_kategori) *"), rowGbc(gbc, 0));
        POSTheme.styleTextField(txtCatName, "Contoh: Signature Coffee");
        fields.add(txtCatName, rowGbc(gbc, 1));

        fields.add(createFieldLabel("Prioritas Urutan Tampil (urutan — angka kecil di awal)"), rowGbc(gbc, 2));
        spnCatUrutan.setFont(POSTheme.fontRegular(13));
        fields.add(spnCatUrutan, rowGbc(gbc, 3));

        chkCatActive.setOpaque(false);
        chkCatActive.setFont(POSTheme.fontSemiBold(12));
        fields.add(chkCatActive, rowGbc(gbc, 4));

        JLabel softDelHint = new JLabel("<html><i>Catatan ERD (ON DELETE RESTRICT): kategori yang masih memiliki produk cukup dinonaktifkan via is_active = 0.</i></html>");
        softDelHint.setFont(POSTheme.fontRegular(11));
        softDelHint.setForeground(POSTheme.TEXT_SECONDARY);
        fields.add(softDelHint, rowGbc(gbc, 5));

        JPanel pushTop = new JPanel(new BorderLayout());
        pushTop.setOpaque(false);
        pushTop.add(fields, BorderLayout.NORTH);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        btnDeleteCategory.addActionListener(e -> handleDeleteCategory());
        JButton btnSaveCat = POSTheme.createPrimaryButton("Simpan Kategori");
        btnSaveCat.addActionListener(e -> handleSaveCategory());
        footer.add(btnDeleteCategory);
        footer.add(btnSaveCat);

        rightCatForm.add(lblCatFormTitle, BorderLayout.NORTH);
        rightCatForm.add(pushTop, BorderLayout.CENTER);
        rightCatForm.add(footer, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCatForm);
        split.setOpaque(false);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setResizeWeight(0.65);
        split.setDividerSize(10);
        split.setContinuousLayout(true);

        tab.add(split, BorderLayout.CENTER);
        return tab;
    }

    private GridBagConstraints rowGbc(GridBagConstraints base, int row) {
        GridBagConstraints c = (GridBagConstraints) base.clone();
        c.gridy = row;
        return c;
    }

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(POSTheme.fontSemiBold(12));
        lbl.setForeground(POSTheme.TEXT_PRIMARY);
        return lbl;
    }

    @Override
    public void refreshData() {
        suppressFilterEvents = true;
        CategoryFilterItem prevFilter = (CategoryFilterItem) cmbFilterCategory.getSelectedItem();
        Integer prevCatFilterId = prevFilter != null ? prevFilter.idCategory : null;

        Category prevFormCat = (Category) cmbFormCategory.getSelectedItem();
        Integer prevFormCatId = prevFormCat != null ? prevFormCat.getIdCategory() : null;

        categoryList = categoryDAO.findAll();

        cmbFilterCategory.removeAllItems();
        cmbFilterCategory.addItem(new CategoryFilterItem(null, "Semua Kategori"));
        cmbFormCategory.removeAllItems();

        for (Category c : categoryList) {
            cmbFilterCategory.addItem(new CategoryFilterItem(c.getIdCategory(), c.getNamaKategori()));
            cmbFormCategory.addItem(c);
        }

        if (prevCatFilterId != null) {
            for (int i = 0; i < cmbFilterCategory.getItemCount(); i++) {
                if (prevCatFilterId.equals(cmbFilterCategory.getItemAt(i).idCategory)) {
                    cmbFilterCategory.setSelectedIndex(i);
                    break;
                }
            }
        }
        if (prevFormCatId != null) {
            selectFormCategoryById(prevFormCatId);
        }

        suppressFilterEvents = false;
        reloadMenuTable();
        reloadCategoryTable();
    }

    private void reloadMenuTable() {
        allLoadedProducts = productDAO.findAll();
        menuTableModel.setRowCount(0);

        for (Product p : allLoadedProducts) {
            menuTableModel.addRow(new Object[]{
                POSTheme.loadRoundedThumbnail(p.getGambarPath(), 60, 44),
                p.getIdProduct(),
                p.getNamaProduk(),
                p.getNamaKategori(),
                p.getVariantSummary(),
                p.getStok(),
                p.isBisaDipesan() ? "TERSEDIA" : "STOK HABIS"
            });
        }
        applyMenuLiveFilter();
    }

    private void applyMenuLiveFilter() {
        List<RowFilter<DefaultTableModel, Object>> filters = new ArrayList<>();

        CategoryFilterItem catOpt = (CategoryFilterItem) cmbFilterCategory.getSelectedItem();
        if (catOpt != null && catOpt.idCategory != null) {
            String exactCat = "^" + java.util.regex.Pattern.quote(catOpt.label) + "$";
            filters.add(RowFilter.regexFilter(exactCat, 3));
        }

        RowFilter<DefaultTableModel, Object> searchFilter =
                LiveSearchHelper.createContainsFilter(txtSearchMenu.getText(), 1, 2, 3, 4, 6);
        if (searchFilter != null) {
            filters.add(searchFilter);
        }

        if (filters.isEmpty()) {
            menuSorter.setRowFilter(null);
        } else if (filters.size() == 1) {
            menuSorter.setRowFilter(filters.get(0));
        } else {
            menuSorter.setRowFilter(RowFilter.andFilter(filters));
        }

        int shown = tableMenu.getRowCount();
        int total = allLoadedProducts.size();
        lblMenuCount.setText(shown == total
                ? "Menampilkan seluruh " + total + " produk (klik judul kolom untuk mengurutkan)"
                : "Live Filter: " + shown + " dari " + total + " produk cocok");
    }

    private void reloadCategoryTable() {
        categoryTableModel.setRowCount(0);
        for (Category c : categoryList) {
            categoryTableModel.addRow(new Object[]{
                c.getIdCategory(),
                c.getUrutan(),
                c.getNamaKategori(),
                c.getProductCount() + " produk",
                c.isActive() ? "AKTIF" : "NONAKTIF"
            });
        }
        categorySorter.setRowFilter(LiveSearchHelper.createContainsFilter(txtSearchCategory.getText(), 0, 1, 2, 4));
        updateCategoryMatchCounter();
    }

    private void updateCategoryMatchCounter() {
        int shown = tableCategory.getRowCount();
        int total = categoryList.size();
        lblCategoryCount.setText(shown == total
                ? "Menampilkan seluruh " + total + " kategori"
                : "Live Filter: " + shown + " dari " + total + " kategori cocok");
    }

    private void chooseMenuImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Foto / Gambar Menu");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Berkas Gambar (*.png, *.jpg, *.jpeg, *.gif)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File chosen = chooser.getSelectedFile();
            try {
                selectedImagePath = productDAO.copyMenuImageToAssets(chosen);
                updateImagePreview();
                notifyToast("Gambar menu berhasil dipilih: " + chosen.getName(), ToastBanner.Type.INFO);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Gagal menyalin gambar ke folder proyek: " + ex.getMessage(),
                        "Kesalahan Gambar", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void updateImagePreview() {
        lblImagePreview.setIcon(POSTheme.loadRoundedThumbnail(selectedImagePath, 196, 108));
        if (selectedImagePath == null || selectedImagePath.isBlank()) {
            lblImageFileName.setText("Belum ada gambar (menggunakan placeholder)");
        } else {
            lblImageFileName.setText(new File(selectedImagePath).getName());
        }
    }

    private void resetMenuForm() {
        editingProductId = null;
        lblFormTitle.setText("Tambah Menu & Varian Baru");
        selectedImagePath = "";
        updateImagePreview();
        txtMenuName.setText("");
        spnStok.setValue(20);
        txtDescription.setText("");
        chkAvailable.setSelected(true);

        chkUseSmall.setSelected(false);
        txtPriceSmall.setText("");
        chkAvailSmall.setSelected(true);
        syncVariantRowEnabled(chkUseSmall, txtPriceSmall, chkAvailSmall);

        chkUseRegular.setSelected(true);
        txtPriceRegular.setText("");
        chkAvailRegular.setSelected(true);
        syncVariantRowEnabled(chkUseRegular, txtPriceRegular, chkAvailRegular);

        chkUseLarge.setSelected(false);
        txtPriceLarge.setText("");
        chkAvailLarge.setSelected(true);
        syncVariantRowEnabled(chkUseLarge, txtPriceLarge, chkAvailLarge);

        btnDeleteMenu.setEnabled(false);
        updateLiveVariantPreview();
    }

    private void populateMenuForm(Product p) {
        editingProductId = p.getIdProduct();
        lblFormTitle.setText("Edit Produk #" + p.getIdProduct());
        selectedImagePath = p.getGambarPath();
        updateImagePreview();
        selectFormCategoryById(p.getIdCategory());
        txtMenuName.setText(p.getNamaProduk());
        spnStok.setValue(Math.max(0, p.getStok()));
        txtDescription.setText(p.getDeskripsi());
        chkAvailable.setSelected(p.isAvailable());

        loadVariantIntoRow(p.findVariantByUkuran(ProductVariant.SIZE_SMALL), chkUseSmall, txtPriceSmall, chkAvailSmall);
        loadVariantIntoRow(p.findVariantByUkuran(ProductVariant.SIZE_REGULAR), chkUseRegular, txtPriceRegular, chkAvailRegular);
        loadVariantIntoRow(p.findVariantByUkuran(ProductVariant.SIZE_LARGE), chkUseLarge, txtPriceLarge, chkAvailLarge);

        btnDeleteMenu.setEnabled(true);
        updateLiveVariantPreview();
    }

    private void loadVariantIntoRow(ProductVariant v, JCheckBox useBox, JTextField priceField, JCheckBox availBox) {
        if (v != null) {
            useBox.setSelected(true);
            priceField.setEnabled(true);
            priceField.setText(String.valueOf(v.getHarga()));
            availBox.setEnabled(true);
            availBox.setSelected(v.isAvailable());
        } else {
            useBox.setSelected(false);
            priceField.setText("");
            priceField.setEnabled(false);
            availBox.setSelected(true);
            availBox.setEnabled(false);
        }
    }

    private void selectFormCategoryById(int idCategory) {
        for (int i = 0; i < cmbFormCategory.getItemCount(); i++) {
            if (cmbFormCategory.getItemAt(i).getIdCategory() == idCategory) {
                cmbFormCategory.setSelectedIndex(i);
                return;
            }
        }
    }

    private void handleSaveMenu() {
        Category cat = (Category) cmbFormCategory.getSelectedItem();
        if (cat == null) {
            JOptionPane.showMessageDialog(this, "Tambahkan minimal satu kategori terlebih dahulu.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = txtMenuName.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama produk wajib diisi.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtMenuName.requestFocusInWindow();
            return;
        }

        List<ProductVariant> variants = new ArrayList<>();
        try {
            collectVariantIfChecked(variants, ProductVariant.SIZE_SMALL, chkUseSmall, txtPriceSmall, chkAvailSmall);
            collectVariantIfChecked(variants, ProductVariant.SIZE_REGULAR, chkUseRegular, txtPriceRegular, chkAvailRegular);
            collectVariantIfChecked(variants, ProductVariant.SIZE_LARGE, chkUseLarge, txtPriceLarge, chkAvailLarge);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Harga Varian Tidak Valid", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (variants.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Minimal satu varian ukuran (misal REGULAR) harus dicentang dan diisi harganya.",
                    "Validasi Varian", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Product product = new Product();
        product.setIdCategory(cat.getIdCategory());
        product.setNamaKategori(cat.getNamaKategori());
        product.setNamaProduk(name);
        product.setDeskripsi(txtDescription.getText().trim());
        product.setStok((Integer) spnStok.getValue());
        product.setAvailable(chkAvailable.isSelected());
        product.setGambarPath(selectedImagePath);
        product.setVariants(variants);

        boolean isCreate = (editingProductId == null);
        boolean ok;
        if (isCreate) {
            ok = productDAO.create(product);
        } else {
            product.setIdProduct(editingProductId);
            ok = productDAO.update(product);
        }

        if (ok) {
            tableMenu.clearSelection();
            resetMenuForm();
            refreshData();
            notifyToast(isCreate ? "Produk '" + name + "' berhasil ditambahkan!" : "Perubahan '" + name + "' berhasil disimpan!", ToastBanner.Type.SUCCESS);
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        } else {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan produk ke database.",
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void collectVariantIfChecked(List<ProductVariant> target, String ukuran,
                                         JCheckBox useBox, JTextField priceField, JCheckBox availBox) {
        if (!useBox.isSelected()) {
            return;
        }
        String raw = priceField.getText().trim().replace(".", "").replace(",", "");
        if (raw.isEmpty()) {
            throw new IllegalArgumentException("Harga varian " + ukuran + " wajib diisi.");
        }
        int harga;
        try {
            harga = Integer.parseInt(raw);
            if (harga <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Harga varian " + ukuran + " harus berupa bilangan bulat INT positif (contoh: 22000).");
        }
        target.add(new ProductVariant(0, editingProductId == null ? 0 : editingProductId, ukuran, harga, availBox.isSelected()));
    }

    private void handleDeleteMenu() {
        if (editingProductId == null) {
            return;
        }
        String delName = txtMenuName.getText();
        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus produk '" + delName + "'?\n"
                + "Seluruh varian S/R/L akan ikut terhapus (CASCADE), sementara riwayat transaksi tetap aman (snapshot).",
                "Konfirmasi Hapus Produk", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION && productDAO.delete(editingProductId)) {
            tableMenu.clearSelection();
            resetMenuForm();
            refreshData();
            notifyToast("Produk '" + delName + "' berhasil dihapus.", ToastBanner.Type.WARNING);
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        }
    }

    private void resetCategoryForm() {
        editingCategoryId = null;
        lblCatFormTitle.setText("Tambah Kategori Baru");
        txtCatName.setText("");
        spnCatUrutan.setValue(categoryList.size() + 1);
        chkCatActive.setSelected(true);
        btnDeleteCategory.setEnabled(false);
    }

    private void populateCategoryForm(Category c) {
        editingCategoryId = c.getIdCategory();
        lblCatFormTitle.setText("Edit Kategori #" + c.getIdCategory());
        txtCatName.setText(c.getNamaKategori());
        spnCatUrutan.setValue(c.getUrutan());
        chkCatActive.setSelected(c.isActive());
        btnDeleteCategory.setEnabled(true);
    }

    private void handleSaveCategory() {
        String name = txtCatName.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama kategori wajib diisi.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            txtCatName.requestFocusInWindow();
            return;
        }
        int excludeId = editingCategoryId == null ? -1 : editingCategoryId;
        if (categoryDAO.isNameExists(name, excludeId)) {
            JOptionPane.showMessageDialog(this, "Nama kategori '" + name + "' sudah terdaftar.",
                    "Kategori Duplikat", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean isCreate = (editingCategoryId == null);
        Category c = new Category(
                isCreate ? 0 : editingCategoryId,
                name,
                (Integer) spnCatUrutan.getValue(),
                chkCatActive.isSelected()
        );
        boolean ok = isCreate ? categoryDAO.create(c) : categoryDAO.update(c);

        if (ok) {
            tableCategory.clearSelection();
            resetCategoryForm();
            refreshData();
            notifyToast(isCreate ? "Kategori '" + name + "' berhasil ditambahkan!" : "Kategori '" + name + "' berhasil diperbarui!", ToastBanner.Type.SUCCESS);
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        }
    }

    private void handleDeleteCategory() {
        if (editingCategoryId == null) {
            return;
        }
        int usedCount = categoryDAO.countProductsInCategory(editingCategoryId);
        if (usedCount > 0) {
            JOptionPane.showMessageDialog(this,
                    "Sesuai aturan ERD (ON DELETE RESTRICT), kategori ini tidak dapat dihapus karena masih memiliki "
                    + usedCount + " produk.\nSolusi: hilangkan centang 'Kategori Tampil di Katalog (is_active)' lalu klik Simpan.",
                    "Proteksi Foreign Key (RESTRICT)", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String delCat = txtCatName.getText();
        int confirm = JOptionPane.showConfirmDialog(this,
                "Hapus kategori '" + delCat + "' secara permanen?",
                "Konfirmasi Hapus Kategori", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION && categoryDAO.delete(editingCategoryId)) {
            tableCategory.clearSelection();
            resetCategoryForm();
            refreshData();
            notifyToast("Kategori '" + delCat + "' berhasil dihapus.", ToastBanner.Type.WARNING);
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        }
    }

    private void notifyToast(String msg, ToastBanner.Type type) {
        if (onToast != null) {
            onToast.accept(msg, type);
        }
    }

    private static class CategoryFilterItem {
        final Integer idCategory;
        final String label;

        CategoryFilterItem(Integer idCategory, String label) {
            this.idCategory = idCategory;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
