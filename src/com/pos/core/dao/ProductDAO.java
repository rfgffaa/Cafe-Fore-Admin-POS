package com.pos.core.dao;

import com.pos.core.config.AppConfig;
import com.pos.core.config.DatabaseConfig;
import com.pos.core.model.Category;
import com.pos.core.model.Product;
import com.pos.core.model.ProductVariant;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO tabel `products` & `product_variants` (db_pos_app).
 * Mendukung CRUD produk + varian ukuran S/R/L transaksional (JDBC commit/rollback),
 * manajemen file gambar, update angka stok, serta Toggle Ketersediaan Real-Time (produk & per varian).
 */
public class ProductDAO {

    public List<Product> findAll() {
        if (DatabaseConfig.isUsingMySql()) {
            List<Product> dbList = queryAllMySql();
            if (dbList != null) {
                return dbList;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        List<Product> list = new ArrayList<>();
        for (Product p : store.getProducts()) {
            Product copy = new Product(
                    p.getIdProduct(), p.getIdCategory(),
                    resolveCategoryName(store, p.getIdCategory()),
                    p.getNamaProduk(), p.getDeskripsi(),
                    p.getStok(), p.isAvailable(), p.getGambarPath());
            copy.setCreatedAt(p.getCreatedAt());
            copy.setUpdatedAt(p.getUpdatedAt());
            List<ProductVariant> vCopies = new ArrayList<>();
            for (ProductVariant v : p.getVariants()) {
                vCopies.add(new ProductVariant(v.getIdVariant(), v.getIdProduct(),
                        v.getUkuran(), v.getHarga(), v.isAvailable()));
            }
            vCopies.sort(Comparator.comparingInt(ProductVariant::getSizeOrder));
            copy.setVariants(vCopies);
            list.add(copy);
        }
        list.sort(Comparator.comparingInt((Product p) -> resolveCategoryOrder(store, p.getIdCategory()))
                .thenComparing(Product::getNamaProduk, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    private List<Product> queryAllMySql() {
        String sqlProd = "SELECT p.id_product, p.id_category, c.nama_kategori, p.nama_produk, "
                + "p.deskripsi, p.stok, p.is_available, p.gambar_path, p.created_at, p.updated_at "
                + "FROM products p JOIN categories c ON c.id_category = p.id_category "
                + "ORDER BY c.urutan ASC, p.nama_produk ASC";
        String sqlVar = "SELECT id_variant, id_product, ukuran, harga, is_available "
                + "FROM product_variants "
                + "ORDER BY FIELD(ukuran, 'SMALL', 'REGULAR', 'LARGE') ASC";

        Map<Integer, Product> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement psP = conn.prepareStatement(sqlProd);
             ResultSet rsP = psP.executeQuery()) {
            while (rsP.next()) {
                Product p = new Product(
                        rsP.getInt("id_product"),
                        rsP.getInt("id_category"),
                        rsP.getString("nama_kategori"),
                        rsP.getString("nama_produk"),
                        rsP.getString("deskripsi"),
                        rsP.getInt("stok"),
                        rsP.getInt("is_available") == 1,
                        rsP.getString("gambar_path")
                );
                Timestamp cTs = rsP.getTimestamp("created_at");
                if (cTs != null) {
                    p.setCreatedAt(cTs.toLocalDateTime());
                }
                Timestamp uTs = rsP.getTimestamp("updated_at");
                if (uTs != null) {
                    p.setUpdatedAt(uTs.toLocalDateTime());
                }
                map.put(p.getIdProduct(), p);
            }
            try (PreparedStatement psV = conn.prepareStatement(sqlVar);
                 ResultSet rsV = psV.executeQuery()) {
                while (rsV.next()) {
                    Product parent = map.get(rsV.getInt("id_product"));
                    if (parent != null) {
                        parent.getVariants().add(new ProductVariant(
                                rsV.getInt("id_variant"),
                                rsV.getInt("id_product"),
                                rsV.getString("ukuran"),
                                rsV.getInt("harga"),
                                rsV.getInt("is_available") == 1
                        ));
                    }
                }
            }
            return new ArrayList<>(map.values());
        } catch (SQLException e) {
            DatabaseConfig.refreshConnectionState();
            return null;
        }
    }

    public boolean create(Product product) {
        if (product.getVariants() == null || product.getVariants().isEmpty()) {
            return false;
        }
        if (DatabaseConfig.isUsingMySql()) {
            String insertProd = "INSERT INTO products (id_category, nama_produk, deskripsi, stok, is_available, gambar_path) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            String insertVar = "INSERT INTO product_variants (id_product, ukuran, harga, is_available) VALUES (?, ?, ?, ?)";
            try (Connection conn = DatabaseConfig.getConnection()) {
                conn.setAutoCommit(false);
                try (PreparedStatement psP = conn.prepareStatement(insertProd, Statement.RETURN_GENERATED_KEYS)) {
                    psP.setInt(1, product.getIdCategory());
                    psP.setString(2, product.getNamaProduk().trim());
                    psP.setString(3, product.getDeskripsi().isBlank() ? null : product.getDeskripsi().trim());
                    psP.setInt(4, Math.max(0, product.getStok()));
                    psP.setInt(5, product.isAvailable() ? 1 : 0);
                    psP.setString(6, product.getGambarPath().isBlank() ? null : product.getGambarPath());
                    psP.executeUpdate();

                    int newId;
                    try (ResultSet keys = psP.getGeneratedKeys()) {
                        if (!keys.next()) {
                            conn.rollback();
                            return false;
                        }
                        newId = keys.getInt(1);
                    }

                    try (PreparedStatement psV = conn.prepareStatement(insertVar)) {
                        for (ProductVariant v : product.getVariants()) {
                            psV.setInt(1, newId);
                            psV.setString(2, v.getUkuran());
                            psV.setInt(3, v.getHarga());
                            psV.setInt(4, v.isAvailable() ? 1 : 0);
                            psV.addBatch();
                        }
                        psV.executeBatch();
                    }
                    conn.commit();
                    return true;
                } catch (SQLException ex) {
                    conn.rollback();
                    return false;
                }
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        int newId = store.nextProductId();
        Product p = new Product(
                newId, product.getIdCategory(), resolveCategoryName(store, product.getIdCategory()),
                product.getNamaProduk().trim(), product.getDeskripsi().trim(),
                Math.max(0, product.getStok()), product.isAvailable(), product.getGambarPath());
        List<ProductVariant> vList = new ArrayList<>();
        for (ProductVariant v : product.getVariants()) {
            vList.add(new ProductVariant(store.nextVariantId(), newId, v.getUkuran(), v.getHarga(), v.isAvailable()));
        }
        p.setVariants(vList);
        store.getProducts().add(p);
        store.save();
        return true;
    }

    public boolean update(Product product) {
        if (product.getVariants() == null || product.getVariants().isEmpty()) {
            return false;
        }
        if (DatabaseConfig.isUsingMySql()) {
            String updateProd = "UPDATE products SET id_category = ?, nama_produk = ?, deskripsi = ?, "
                    + "stok = ?, is_available = ?, gambar_path = ? WHERE id_product = ?";
            String upsertVar = "INSERT INTO product_variants (id_product, ukuran, harga, is_available) "
                    + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE harga = VALUES(harga), is_available = VALUES(is_available)";
            try (Connection conn = DatabaseConfig.getConnection()) {
                conn.setAutoCommit(false);
                try (PreparedStatement psP = conn.prepareStatement(updateProd)) {
                    psP.setInt(1, product.getIdCategory());
                    psP.setString(2, product.getNamaProduk().trim());
                    psP.setString(3, product.getDeskripsi().isBlank() ? null : product.getDeskripsi().trim());
                    psP.setInt(4, Math.max(0, product.getStok()));
                    psP.setInt(5, product.isAvailable() ? 1 : 0);
                    psP.setString(6, product.getGambarPath().isBlank() ? null : product.getGambarPath());
                    psP.setInt(7, product.getIdProduct());
                    psP.executeUpdate();

                    // Hapus ukuran yang tidak lagi dicentang
                    List<String> activeSizes = new ArrayList<>();
                    for (ProductVariant v : product.getVariants()) {
                        activeSizes.add(v.getUkuran());
                    }
                    StringBuilder placeholders = new StringBuilder();
                    for (int i = 0; i < activeSizes.size(); i++) {
                        if (i > 0) {
                            placeholders.append(',');
                        }
                        placeholders.append('?');
                    }
                    String delUnused = "DELETE FROM product_variants WHERE id_product = ? AND ukuran NOT IN (" + placeholders + ")";
                    try (PreparedStatement psDel = conn.prepareStatement(delUnused)) {
                        psDel.setInt(1, product.getIdProduct());
                        for (int i = 0; i < activeSizes.size(); i++) {
                            psDel.setString(i + 2, activeSizes.get(i));
                        }
                        psDel.executeUpdate();
                    }

                    try (PreparedStatement psV = conn.prepareStatement(upsertVar)) {
                        for (ProductVariant v : product.getVariants()) {
                            psV.setInt(1, product.getIdProduct());
                            psV.setString(2, v.getUkuran());
                            psV.setInt(3, v.getHarga());
                            psV.setInt(4, v.isAvailable() ? 1 : 0);
                            psV.addBatch();
                        }
                        psV.executeBatch();
                    }
                    conn.commit();
                    return true;
                } catch (SQLException ex) {
                    conn.rollback();
                    return false;
                }
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (Product p : store.getProducts()) {
            if (p.getIdProduct() == product.getIdProduct()) {
                p.setIdCategory(product.getIdCategory());
                p.setNamaKategori(resolveCategoryName(store, product.getIdCategory()));
                p.setNamaProduk(product.getNamaProduk().trim());
                p.setDeskripsi(product.getDeskripsi().trim());
                p.setStok(Math.max(0, product.getStok()));
                p.setAvailable(product.isAvailable());
                p.setGambarPath(product.getGambarPath());
                p.setUpdatedAt(LocalDateTime.now());

                List<ProductVariant> updatedVars = new ArrayList<>();
                for (ProductVariant v : product.getVariants()) {
                    ProductVariant existing = p.findVariantByUkuran(v.getUkuran());
                    int vId = existing != null ? existing.getIdVariant() : store.nextVariantId();
                    updatedVars.add(new ProductVariant(vId, p.getIdProduct(), v.getUkuran(), v.getHarga(), v.isAvailable()));
                }
                p.setVariants(updatedVars);
                store.save();
                return true;
            }
        }
        return false;
    }

    /**
     * Toggle Ketersediaan Produk Real-Time (`products.is_available`) tanpa mereset angka `stok`.
     */
    public boolean updateStockAvailability(int idProduct, boolean available) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE products SET is_available = ? WHERE id_product = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, available ? 1 : 0);
                ps.setInt(2, idProduct);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (Product p : store.getProducts()) {
            if (p.getIdProduct() == idProduct) {
                p.setAvailable(available);
                p.setUpdatedAt(LocalDateTime.now());
                store.save();
                return true;
            }
        }
        return false;
    }

    /**
     * Update angka sisa stok (`products.stok`) secara real-time.
     */
    public boolean updateStockCount(int idProduct, int newStok) {
        int safeStok = Math.max(0, newStok);
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE products SET stok = ? WHERE id_product = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, safeStok);
                ps.setInt(2, idProduct);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (Product p : store.getProducts()) {
            if (p.getIdProduct() == idProduct) {
                p.setStok(safeStok);
                p.setUpdatedAt(LocalDateTime.now());
                store.save();
                return true;
            }
        }
        return false;
    }

    /**
     * Toggle ketersediaan per ukuran (`product_variants.is_available`), misal cup LARGE habis.
     */
    public boolean updateVariantAvailability(int idVariant, boolean available) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE product_variants SET is_available = ? WHERE id_variant = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, available ? 1 : 0);
                ps.setInt(2, idVariant);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (Product p : store.getProducts()) {
            for (ProductVariant v : p.getVariants()) {
                if (v.getIdVariant() == idVariant) {
                    v.setAvailable(available);
                    p.setUpdatedAt(LocalDateTime.now());
                    store.save();
                    return true;
                }
            }
        }
        return false;
    }

    public int setAllStockByCategory(Integer idCategory, boolean available) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = idCategory == null
                    ? "UPDATE products SET is_available = ?"
                    : "UPDATE products SET is_available = ? WHERE id_category = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, available ? 1 : 0);
                if (idCategory != null) {
                    ps.setInt(2, idCategory);
                }
                return ps.executeUpdate();
            } catch (SQLException e) {
                return 0;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        int updated = 0;
        for (Product p : store.getProducts()) {
            if (idCategory == null || p.getIdCategory() == idCategory) {
                p.setAvailable(available);
                if (available && p.getStok() == 0) {
                    p.setStok(15);
                }
                p.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        if (updated > 0) {
            store.save();
        }
        return updated;
    }

    public boolean delete(int idProduct) {
        if (DatabaseConfig.isUsingMySql()) {
            // product_variants terhapus otomatis (ON DELETE CASCADE), order_items tetap aman (ON DELETE SET NULL)
            String sql = "DELETE FROM products WHERE id_product = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idProduct);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        boolean removed = store.getProducts().removeIf(p -> p.getIdProduct() == idProduct);
        if (removed) {
            store.save();
        }
        return removed;
    }

    public String copyMenuImageToAssets(File sourceFile) throws IOException {
        AppConfig.ensureDirectories();
        String originalName = sourceFile.getName();
        String ext = ".png";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0) {
            ext = originalName.substring(dot).toLowerCase();
        }
        String safeBase = originalName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (dot > 0) {
            safeBase = safeBase.substring(0, Math.min(dot, 24));
        }
        String targetFileName = "menu_" + System.currentTimeMillis() + "_" + safeBase + ext;
        File dest = new File(AppConfig.IMAGE_STORAGE_DIR, targetFileName);
        Files.copy(sourceFile.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return AppConfig.IMAGE_STORAGE_DIR + "/" + targetFileName;
    }

    private String resolveCategoryName(LocalDataStore store, int idCategory) {
        for (Category c : store.getCategories()) {
            if (c.getIdCategory() == idCategory) {
                return c.getNamaKategori();
            }
        }
        return "Tanpa Kategori";
    }

    private int resolveCategoryOrder(LocalDataStore store, int idCategory) {
        for (Category c : store.getCategories()) {
            if (c.getIdCategory() == idCategory) {
                return c.getUrutan();
            }
        }
        return 999;
    }
}
