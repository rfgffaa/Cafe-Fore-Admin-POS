package com.pos.core.dao;

import com.pos.core.config.DatabaseConfig;
import com.pos.core.model.Category;
import com.pos.core.model.Product;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * DAO tabel `categories` (db_pos_app) dengan kolom `urutan` & soft delete `is_active`.
 */
public class CategoryDAO {

    public List<Category> findAll() {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT c.id_category, c.nama_kategori, c.urutan, c.is_active, "
                    + "COUNT(p.id_product) AS prod_count "
                    + "FROM categories c LEFT JOIN products p ON p.id_category = c.id_category "
                    + "GROUP BY c.id_category, c.nama_kategori, c.urutan, c.is_active "
                    + "ORDER BY c.urutan ASC, c.nama_kategori ASC";
            List<Category> list = new ArrayList<>();
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Category c = new Category(
                            rs.getInt("id_category"),
                            rs.getString("nama_kategori"),
                            rs.getInt("urutan"),
                            rs.getInt("is_active") == 1
                    );
                    c.setProductCount(rs.getInt("prod_count"));
                    list.add(c);
                }
                return list;
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        List<Category> list = new ArrayList<>();
        for (Category c : store.getCategories()) {
            Category copy = new Category(c.getIdCategory(), c.getNamaKategori(), c.getUrutan(), c.isActive());
            int count = 0;
            for (Product p : store.getProducts()) {
                if (p.getIdCategory() == c.getIdCategory()) {
                    count++;
                }
            }
            copy.setProductCount(count);
            list.add(copy);
        }
        list.sort(Comparator.comparingInt(Category::getUrutan)
                .thenComparing(Category::getNamaKategori, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public boolean isNameExists(String namaKategori, int excludeIdCategory) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT COUNT(*) FROM categories WHERE LOWER(nama_kategori) = LOWER(?) AND id_category <> ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, namaKategori.trim());
                ps.setInt(2, excludeIdCategory);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }
        for (Category c : LocalDataStore.getInstance().getCategories()) {
            if (c.getIdCategory() != excludeIdCategory
                    && c.getNamaKategori().equalsIgnoreCase(namaKategori.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean create(Category category) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "INSERT INTO categories (nama_kategori, urutan, is_active) VALUES (?, ?, ?)";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, category.getNamaKategori().trim());
                ps.setInt(2, category.getUrutan());
                ps.setInt(3, category.isActive() ? 1 : 0);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        Category c = new Category(store.nextCategoryId(),
                category.getNamaKategori().trim(), category.getUrutan(), category.isActive());
        store.getCategories().add(c);
        store.save();
        return true;
    }

    public boolean update(Category category) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE categories SET nama_kategori = ?, urutan = ?, is_active = ? WHERE id_category = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, category.getNamaKategori().trim());
                ps.setInt(2, category.getUrutan());
                ps.setInt(3, category.isActive() ? 1 : 0);
                ps.setInt(4, category.getIdCategory());
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (Category c : store.getCategories()) {
            if (c.getIdCategory() == category.getIdCategory()) {
                c.setNamaKategori(category.getNamaKategori().trim());
                c.setUrutan(category.getUrutan());
                c.setActive(category.isActive());
                for (Product p : store.getProducts()) {
                    if (p.getIdCategory() == c.getIdCategory()) {
                        p.setNamaKategori(c.getNamaKategori());
                    }
                }
                store.save();
                return true;
            }
        }
        return false;
    }

    public int countProductsInCategory(int idCategory) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT COUNT(*) FROM products WHERE id_category = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idCategory);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }
        int cnt = 0;
        for (Product p : LocalDataStore.getInstance().getProducts()) {
            if (p.getIdCategory() == idCategory) {
                cnt++;
            }
        }
        return cnt;
    }

    public boolean delete(int idCategory) {
        if (countProductsInCategory(idCategory) > 0) {
            return false; // ON DELETE RESTRICT sesuai ERD
        }
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "DELETE FROM categories WHERE id_category = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idCategory);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }
        LocalDataStore store = LocalDataStore.getInstance();
        boolean removed = store.getCategories().removeIf(c -> c.getIdCategory() == idCategory);
        if (removed) {
            store.save();
        }
        return removed;
    }
}
