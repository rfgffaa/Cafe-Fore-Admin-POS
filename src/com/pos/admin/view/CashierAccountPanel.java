package com.pos.admin.view;

import com.pos.core.config.AppConfig;
import com.pos.core.dao.UserDAO;
import com.pos.core.model.User;
import com.pos.ui.components.LiveSearchHelper;
import com.pos.ui.components.RoundedCardPanel;
import com.pos.ui.components.ToastBanner;
import com.pos.ui.theme.POSTheme;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Modul Manajemen Akun Kasir — Jobdesk Giffa (Standar tabel `users` pada `db_pos_app`).
 * Dilengkapi Real-Time Instant Search (DocumentListener + TableRowSorter),
 * JSplitPane responsif, zebra striping, pill status badges, dan toast feedback.
 */
public class CashierAccountPanel extends JPanel implements RefreshablePanel {

    private final User currentAdmin;
    private final Runnable onGlobalChange;
    private final BiConsumer<String, ToastBanner.Type> onToast;
    private final UserDAO userDAO = new UserDAO();

    private List<User> allLoadedCashiers = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable tableCashiers;
    private final TableRowSorter<DefaultTableModel> cashierSorter;

    private final JTextField txtSearch = new JTextField(18);
    private final JComboBox<String> cmbStatusFilter = new JComboBox<>(new String[]{
        "Semua Status", "Hanya Aktif", "Hanya Nonaktif"
    });
    private final JLabel lblSummary = new JLabel();

    private Integer editingCashierId = null;
    private int selectedHandledTxCount = 0;

    private final JLabel lblFormTitle = new JLabel("Tambah Akun Kasir Baru");
    private final JTextField txtFullName = new JTextField();
    private final JTextField txtUsername = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JPasswordField txtConfirmPassword = new JPasswordField();
    private final JLabel lblPassHint = new JLabel("Password Awal (disimpan SHA-256) *");
    private final JLabel lblConfirmHint = new JLabel("Konfirmasi Password *");
    private final JCheckBox chkActive = new JCheckBox("Akun Kasir Aktif (is_active = 1)", true);

    private final JButton btnResetPassword;
    private final JButton btnToggleQuickStatus;
    private final JButton btnDeleteCashier;

    public CashierAccountPanel(User currentAdmin, Runnable onGlobalChange,
                               BiConsumer<String, ToastBanner.Type> onToast) {
        this.currentAdmin = currentAdmin;
        this.onGlobalChange = onGlobalChange;
        this.onToast = onToast;
        setOpaque(false);
        setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(new String[]{
            "ID", "Nama Lengkap", "Username", "Role", "Dibuat Pada", "Transaksi", "Status"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Integer.class : String.class;
            }
        };
        tableCashiers = new JTable(tableModel);
        cashierSorter = new TableRowSorter<>(tableModel);
        tableCashiers.setRowSorter(cashierSorter);

        btnResetPassword = POSTheme.createSecondaryButton("Reset Password");
        btnToggleQuickStatus = POSTheme.createSecondaryButton("Nonaktifkan");
        btnDeleteCashier = POSTheme.createDangerButton("Hapus");

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildLeftTableCard(), buildRightFormCard());
        split.setOpaque(false);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setResizeWeight(0.65);
        split.setDividerSize(10);
        split.setContinuousLayout(true);

        add(split, BorderLayout.CENTER);

        // Pasang Real-Time Instant Search via DocumentListener
        LiveSearchHelper.attachDocumentListener(txtSearch, this::applyCashierLiveFilter);

        resetFormToCreateMode();
        refreshData();
    }

    private RoundedCardPanel buildLeftTableCard() {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(0, 10), 16, null);
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel topBar = new JPanel(new BorderLayout(8, 6));
        topBar.setOpaque(false);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterRow.setOpaque(false);

        POSTheme.styleSearchField(txtSearch, "Cari nama / @username langsung...");
        cmbStatusFilter.setFont(POSTheme.fontRegular(12));
        cmbStatusFilter.addActionListener(e -> applyCashierLiveFilter());

        filterRow.add(txtSearch);
        filterRow.add(cmbStatusFilter);

        JPanel actionRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionRight.setOpaque(false);

        JButton btnChangeAdminPass = POSTheme.createTealButton("Ubah Password Admin");
        btnChangeAdminPass.addActionListener(e -> showChangeAdminPasswordDialog());

        JButton btnAddCashier = POSTheme.createPrimaryButton("+ Akun Kasir Baru");
        btnAddCashier.addActionListener(e -> {
            tableCashiers.clearSelection();
            resetFormToCreateMode();
        });

        actionRight.add(btnChangeAdminPass);
        actionRight.add(btnAddCashier);

        lblSummary.setFont(POSTheme.fontSemiBold(12));
        lblSummary.setForeground(POSTheme.TEXT_SECONDARY);
        lblSummary.setBorder(BorderFactory.createEmptyBorder(2, 8, 0, 0));

        topBar.add(filterRow, BorderLayout.WEST);
        topBar.add(actionRight, BorderLayout.EAST);
        topBar.add(lblSummary, BorderLayout.SOUTH);

        POSTheme.styleTable(tableCashiers, 40);
        tableCashiers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableCashiers.getColumnModel().getColumn(0).setMaxWidth(55);
        tableCashiers.getColumnModel().getColumn(1).setPreferredWidth(185);
        tableCashiers.getColumnModel().getColumn(2).setPreferredWidth(120);
        tableCashiers.getColumnModel().getColumn(3).setPreferredWidth(75);
        tableCashiers.getColumnModel().getColumn(4).setPreferredWidth(135);
        tableCashiers.getColumnModel().getColumn(5).setPreferredWidth(90);
        tableCashiers.getColumnModel().getColumn(6).setPreferredWidth(100);

        tableCashiers.getColumnModel().getColumn(3).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        tableCashiers.getColumnModel().getColumn(5).setCellRenderer(POSTheme.createZebraRenderer(SwingConstants.CENTER));
        tableCashiers.getColumnModel().getColumn(6).setCellRenderer(POSTheme.createStatusBadgeRenderer());

        tableCashiers.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = tableCashiers.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = tableCashiers.convertRowIndexToModel(viewRow);
                    if (modelRow >= 0 && modelRow < allLoadedCashiers.size()) {
                        populateEditForm(allLoadedCashiers.get(modelRow));
                    }
                }
            }
        });

        JScrollPane sp = new JScrollPane(tableCashiers);
        sp.setBorder(BorderFactory.createLineBorder(POSTheme.BORDER_COLOR));

        card.add(topBar, BorderLayout.NORTH);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    private RoundedCardPanel buildRightFormCard() {
        RoundedCardPanel card = new RoundedCardPanel(new BorderLayout(0, 12), 16, POSTheme.PALETTE_EMERALD);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        card.setMinimumSize(new Dimension(350, 380));

        lblFormTitle.setFont(POSTheme.fontBold(16));
        lblFormTitle.setForeground(POSTheme.TEXT_PRIMARY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;
        int r = 0;

        fields.add(createLabel("Nama Lengkap Kasir (nama_lengkap) *"), row(gbc, r++));
        POSTheme.styleTextField(txtFullName, "Contoh: Haikal Pratama");
        fields.add(txtFullName, row(gbc, r++));

        fields.add(createLabel("Username Login (username) *"), row(gbc, r++));
        POSTheme.styleTextField(txtUsername, "Contoh: haikal (tanpa spasi)");
        fields.add(txtUsername, row(gbc, r++));

        lblPassHint.setFont(POSTheme.fontSemiBold(12));
        fields.add(lblPassHint, row(gbc, r++));
        txtPassword.setFont(POSTheme.fontRegular(13));
        txtPassword.putClientProperty("JTextField.placeholderText", "Minimal 5 karakter");
        txtPassword.setPreferredSize(new Dimension(100, 36));
        fields.add(txtPassword, row(gbc, r++));

        lblConfirmHint.setFont(POSTheme.fontSemiBold(12));
        fields.add(lblConfirmHint, row(gbc, r++));
        txtConfirmPassword.setFont(POSTheme.fontRegular(13));
        txtConfirmPassword.putClientProperty("JTextField.placeholderText", "Ulangi password");
        txtConfirmPassword.setPreferredSize(new Dimension(100, 36));
        fields.add(txtConfirmPassword, row(gbc, r++));

        chkActive.setOpaque(false);
        chkActive.setFont(POSTheme.fontSemiBold(12));
        fields.add(chkActive, row(gbc, r++));

        JLabel softNote = new JLabel("<html><i>Sesuai Kamus Data: nonaktifkan kasir (is_active = 0) agar nama kasir tetap utuh di histori transaksi & struk lama.</i></html>");
        softNote.setFont(POSTheme.fontRegular(11));
        softNote.setForeground(POSTheme.TEXT_SECONDARY);
        fields.add(softNote, row(gbc, r));

        JPanel formTopAlign = new JPanel(new BorderLayout());
        formTopAlign.setOpaque(false);
        formTopAlign.add(fields, BorderLayout.NORTH);

        JPanel extraActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        extraActions.setOpaque(false);

        btnResetPassword.setFont(POSTheme.fontSemiBold(12));
        btnResetPassword.addActionListener(e -> handleResetCashierPassword());

        btnToggleQuickStatus.setFont(POSTheme.fontSemiBold(12));
        btnToggleQuickStatus.addActionListener(e -> handleQuickToggleActive());

        extraActions.add(btnResetPassword);
        extraActions.add(btnToggleQuickStatus);

        JPanel bottomSaveRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomSaveRow.setOpaque(false);

        btnDeleteCashier.addActionListener(e -> handleDeleteCashier());
        JButton btnSave = POSTheme.createPrimaryButton("Simpan Akun Kasir");
        btnSave.addActionListener(e -> handleSaveCashier());

        bottomSaveRow.add(btnDeleteCashier);
        bottomSaveRow.add(btnSave);

        JPanel footerBox = new JPanel(new BorderLayout(0, 8));
        footerBox.setOpaque(false);
        footerBox.add(extraActions, BorderLayout.NORTH);
        footerBox.add(bottomSaveRow, BorderLayout.SOUTH);

        card.add(lblFormTitle, BorderLayout.NORTH);
        card.add(formTopAlign, BorderLayout.CENTER);
        card.add(footerBox, BorderLayout.SOUTH);
        return card;
    }

    private GridBagConstraints row(GridBagConstraints base, int y) {
        GridBagConstraints c = (GridBagConstraints) base.clone();
        c.gridy = y;
        return c;
    }

    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(POSTheme.fontSemiBold(12));
        lbl.setForeground(POSTheme.TEXT_PRIMARY);
        return lbl;
    }

    @Override
    public void refreshData() {
        reloadTable();
    }

    private void reloadTable() {
        allLoadedCashiers = userDAO.findAllCashiers();
        tableModel.setRowCount(0);

        for (User c : allLoadedCashiers) {
            tableModel.addRow(new Object[]{
                c.getIdUser(),
                c.getNamaLengkap(),
                "@" + c.getUsername(),
                c.getRole(),
                c.getCreatedAt() != null ? c.getCreatedAt().format(AppConfig.DATETIME_FMT) : "-",
                c.getHandledTransactions() + " order",
                c.isActive() ? "AKTIF" : "NONAKTIF"
            });
        }
        applyCashierLiveFilter();
    }

    private void applyCashierLiveFilter() {
        List<RowFilter<DefaultTableModel, Object>> filters = new ArrayList<>();

        int statusIdx = cmbStatusFilter.getSelectedIndex();
        if (statusIdx == 1) {
            filters.add(RowFilter.regexFilter("^AKTIF$", 6));
        } else if (statusIdx == 2) {
            filters.add(RowFilter.regexFilter("^NONAKTIF$", 6));
        }

        RowFilter<DefaultTableModel, Object> searchFilter =
                LiveSearchHelper.createContainsFilter(txtSearch.getText(), 0, 1, 2, 6);
        if (searchFilter != null) {
            filters.add(searchFilter);
        }

        if (filters.isEmpty()) {
            cashierSorter.setRowFilter(null);
        } else if (filters.size() == 1) {
            cashierSorter.setRowFilter(filters.get(0));
        } else {
            cashierSorter.setRowFilter(RowFilter.andFilter(filters));
        }

        int activeCnt = 0;
        for (User u : allLoadedCashiers) {
            if (u.isActive()) {
                activeCnt++;
            }
        }
        int shown = tableCashiers.getRowCount();
        lblSummary.setText(String.format(
                "Menampilkan %d dari %d Kasir  •  Aktif: %d  •  Nonaktif: %d",
                shown, allLoadedCashiers.size(), activeCnt, allLoadedCashiers.size() - activeCnt));
    }

    private void resetFormToCreateMode() {
        editingCashierId = null;
        selectedHandledTxCount = 0;
        lblFormTitle.setText("Tambah Akun Kasir Baru");
        txtFullName.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        txtConfirmPassword.setText("");
        txtPassword.setEnabled(true);
        txtConfirmPassword.setEnabled(true);
        lblPassHint.setText("Password Awal (disimpan SHA-256) *");
        lblConfirmHint.setText("Konfirmasi Password *");
        chkActive.setSelected(true);

        btnResetPassword.setEnabled(false);
        btnToggleQuickStatus.setEnabled(false);
        btnDeleteCashier.setEnabled(false);
    }

    private void populateEditForm(User c) {
        editingCashierId = c.getIdUser();
        selectedHandledTxCount = c.getHandledTransactions();
        lblFormTitle.setText("Edit Kasir — @" + c.getUsername());
        txtFullName.setText(c.getNamaLengkap());
        txtUsername.setText(c.getUsername());

        txtPassword.setText("");
        txtConfirmPassword.setText("");
        txtPassword.setEnabled(false);
        txtConfirmPassword.setEnabled(false);
        lblPassHint.setText("Password (gunakan tombol Reset Password)");
        lblConfirmHint.setText("Konfirmasi Password");
        chkActive.setSelected(c.isActive());

        btnResetPassword.setEnabled(true);
        btnToggleQuickStatus.setEnabled(true);
        btnToggleQuickStatus.setText(c.isActive() ? "Nonaktifkan (Soft Delete)" : "Aktifkan Kembali");
        btnDeleteCashier.setEnabled(true);
    }

    private void handleSaveCashier() {
        String fullName = txtFullName.getText().trim();
        String username = txtUsername.getText().trim();

        if (fullName.isEmpty() || username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama Lengkap dan Username wajib diisi.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (username.contains(" ")) {
            JOptionPane.showMessageDialog(this, "Username tidak boleh mengandung spasi.",
                    "Username Tidak Valid", JOptionPane.WARNING_MESSAGE);
            txtUsername.requestFocusInWindow();
            return;
        }

        int excludeId = editingCashierId == null ? -1 : editingCashierId;
        if (userDAO.isUsernameTaken(username, excludeId)) {
            JOptionPane.showMessageDialog(this, "Username '@" + username + "' sudah digunakan.",
                    "Username Duplikat", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (editingCashierId == null) {
            String pass = new String(txtPassword.getPassword());
            String confirm = new String(txtConfirmPassword.getPassword());
            if (pass.length() < 5) {
                JOptionPane.showMessageDialog(this, "Password awal minimal 5 karakter.",
                        "Validasi Password", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!pass.equals(confirm)) {
                JOptionPane.showMessageDialog(this, "Konfirmasi password tidak cocok.",
                        "Validasi Password", JOptionPane.WARNING_MESSAGE);
                return;
            }

            User newCashier = new User(0, username, "", fullName, "KASIR", chkActive.isSelected());
            if (userDAO.createCashier(newCashier, pass)) {
                tableCashiers.clearSelection();
                resetFormToCreateMode();
                reloadTable();
                notifyToast("Akun kasir @" + username + " berhasil ditambahkan!", ToastBanner.Type.SUCCESS);
                if (onGlobalChange != null) {
                    onGlobalChange.run();
                }
            }
        } else {
            User updated = new User(editingCashierId, username, "", fullName, "KASIR", chkActive.isSelected());
            if (userDAO.updateCashierProfile(updated)) {
                tableCashiers.clearSelection();
                resetFormToCreateMode();
                reloadTable();
                notifyToast("Profil kasir @" + username + " berhasil diperbarui!", ToastBanner.Type.SUCCESS);
                if (onGlobalChange != null) {
                    onGlobalChange.run();
                }
            }
        }
    }

    private void handleResetCashierPassword() {
        if (editingCashierId == null) {
            return;
        }
        JPasswordField pf1 = new JPasswordField();
        JPasswordField pf2 = new JPasswordField();
        Object[] message = {
            "Masukkan password baru untuk kasir @" + txtUsername.getText() + ":", pf1,
            "Konfirmasi password baru:", pf2
        };
        int option = JOptionPane.showConfirmDialog(this, message,
                "Reset Password Kasir (SHA-256)", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (option == JOptionPane.OK_OPTION) {
            String p1 = new String(pf1.getPassword());
            String p2 = new String(pf2.getPassword());
            if (p1.length() < 5 || !p1.equals(p2)) {
                JOptionPane.showMessageDialog(this,
                        "Password baru minimal 5 karakter dan konfirmasi harus cocok.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (userDAO.resetPassword(editingCashierId, p1)) {
                notifyToast("Password kasir @" + txtUsername.getText() + " berhasil direset!", ToastBanner.Type.SUCCESS);
            }
        }
    }

    private void handleQuickToggleActive() {
        if (editingCashierId == null) {
            return;
        }
        boolean nextState = !chkActive.isSelected();
        if (userDAO.setCashierActive(editingCashierId, nextState)) {
            chkActive.setSelected(nextState);
            btnToggleQuickStatus.setText(nextState ? "Nonaktifkan (Soft Delete)" : "Aktifkan Kembali");
            reloadTable();
            notifyToast("Akun @" + txtUsername.getText() + (nextState ? " diaktifkan kembali." : " dinonaktifkan."),
                    nextState ? ToastBanner.Type.SUCCESS : ToastBanner.Type.WARNING);
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        }
    }

    private void handleDeleteCashier() {
        if (editingCashierId == null) {
            return;
        }
        String delUser = txtUsername.getText();
        String warnText = selectedHandledTxCount > 0
                ? "Kasir '" + txtFullName.getText() + "' tercatat menangani " + selectedHandledTxCount + " transaksi.\n"
                  + "Sesuai Kamus Data, disarankan memakai Soft Delete (is_active = 0) agar nama kasir tetap terbaca.\n\n"
                  + "Tetap hapus permanen? (orders.id_kasir akan menjadi NULL — ON DELETE SET NULL)"
                : "Yakin ingin menghapus akun kasir '" + txtFullName.getText() + "' (@" + delUser + ")?";

        int confirm = JOptionPane.showConfirmDialog(this, warnText,
                "Konfirmasi Hapus Akun Kasir", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION && userDAO.deleteCashier(editingCashierId)) {
            tableCashiers.clearSelection();
            resetFormToCreateMode();
            reloadTable();
            notifyToast("Akun kasir @" + delUser + " berhasil dihapus.", ToastBanner.Type.WARNING);
            if (onGlobalChange != null) {
                onGlobalChange.run();
            }
        }
    }

    private void showChangeAdminPasswordDialog() {
        JPasswordField pfNew = new JPasswordField();
        JPasswordField pfConfirm = new JPasswordField();
        Object[] msg = {
            "Ubah password akun Admin (@" + currentAdmin.getUsername() + "):",
            "Password Baru:", pfNew,
            "Ulangi Password Baru:", pfConfirm
        };
        if (JOptionPane.showConfirmDialog(this, msg, "Ubah Password Admin",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String p1 = new String(pfNew.getPassword());
            String p2 = new String(pfConfirm.getPassword());
            if (p1.length() < 5 || !p1.equals(p2)) {
                JOptionPane.showMessageDialog(this,
                        "Password minimal 5 karakter dan konfirmasi harus cocok.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (userDAO.resetPassword(currentAdmin.getIdUser(), p1)) {
                notifyToast("Password Admin berhasil diperbarui (SHA-256).", ToastBanner.Type.SUCCESS);
            }
        }
    }

    private void notifyToast(String msg, ToastBanner.Type type) {
        if (onToast != null) {
            onToast.accept(msg, type);
        }
    }
}
