package com.pos.core.dao;

import com.pos.core.config.DatabaseConfig;
import com.pos.core.config.PasswordUtil;
import com.pos.core.model.Order;
import com.pos.core.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * DAO tabel `users` (db_pos_app) menggunakan password_hash SHA-256 & soft-delete `is_active`.
 */
public class UserDAO {

    public static class AuthResult {
        private final boolean success;
        private final String message;
        private final User user;

        public AuthResult(boolean success, String message, User user) {
            this.success = success;
            this.message = message;
            this.user = user;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public User getUser() {
            return user;
        }
    }

    public AuthResult authenticateAdmin(String username, String plainPassword) {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            return new AuthResult(false, "Username dan password wajib diisi.", null);
        }
        User found = findByUsername(username.trim());
        if (found == null || !PasswordUtil.verify(plainPassword, found.getPasswordHash())) {
            return new AuthResult(false, "Username atau password salah.", null);
        }
        if (!found.isActive()) {
            return new AuthResult(false, "Akun ini sedang dinonaktifkan (is_active = 0).", null);
        }
        if (!"ADMIN".equalsIgnoreCase(found.getRole())) {
            return new AuthResult(false,
                    "Akses ditolak: Akun @" + found.getUsername() + " memiliki role KASIR. Silakan masuk di App POS Kasir.",
                    null);
        }
        return new AuthResult(true, "Login Admin berhasil.", found);
    }

    public User findByUsername(String username) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT id_user, username, password_hash, nama_lengkap, role, is_active, created_at "
                    + "FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
                return null;
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }

        for (User u : LocalDataStore.getInstance().getUsers()) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return copyUser(u);
            }
        }
        return null;
    }

    public List<User> findAllCashiers() {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT u.id_user, u.username, u.password_hash, u.nama_lengkap, u.role, "
                    + "u.is_active, u.created_at, COUNT(o.id_order) AS tx_count "
                    + "FROM users u LEFT JOIN orders o ON o.id_kasir = u.id_user "
                    + "WHERE u.role = 'KASIR' "
                    + "GROUP BY u.id_user, u.username, u.password_hash, u.nama_lengkap, u.role, u.is_active, u.created_at "
                    + "ORDER BY u.is_active DESC, u.nama_lengkap ASC";
            List<User> result = new ArrayList<>();
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User u = mapRow(rs);
                    u.setHandledTransactions(rs.getInt("tx_count"));
                    result.add(u);
                }
                return result;
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        List<User> list = new ArrayList<>();
        for (User u : store.getUsers()) {
            if ("KASIR".equalsIgnoreCase(u.getRole())) {
                User copy = copyUser(u);
                int txCount = 0;
                for (Order o : store.getOrders()) {
                    if (o.getIdKasir() != null && o.getIdKasir() == u.getIdUser()) {
                        txCount++;
                    }
                }
                copy.setHandledTransactions(txCount);
                list.add(copy);
            }
        }
        list.sort(Comparator.comparing(User::isActive).reversed()
                .thenComparing(User::getNamaLengkap, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public boolean isUsernameTaken(String username, int excludeIdUser) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?) AND id_user <> ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username.trim());
                ps.setInt(2, excludeIdUser);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }
        for (User u : LocalDataStore.getInstance().getUsers()) {
            if (u.getIdUser() != excludeIdUser && u.getUsername().equalsIgnoreCase(username.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean createCashier(User cashier, String plainPassword) {
        String hash = PasswordUtil.sha256(plainPassword);
        cashier.setRole("KASIR");
        cashier.setPasswordHash(hash);

        if (DatabaseConfig.isUsingMySql()) {
            String sql = "INSERT INTO users (username, password_hash, nama_lengkap, role, is_active) "
                    + "VALUES (?, ?, ?, 'KASIR', ?)";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cashier.getUsername().trim());
                ps.setString(2, hash);
                ps.setString(3, cashier.getNamaLengkap().trim());
                ps.setInt(4, cashier.isActive() ? 1 : 0);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        User newUser = copyUser(cashier);
        newUser.setIdUser(store.nextUserId());
        store.getUsers().add(newUser);
        store.save();
        return true;
    }

    public boolean updateCashierProfile(User cashier) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE users SET username = ?, nama_lengkap = ?, is_active = ? "
                    + "WHERE id_user = ? AND role = 'KASIR'";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cashier.getUsername().trim());
                ps.setString(2, cashier.getNamaLengkap().trim());
                ps.setInt(3, cashier.isActive() ? 1 : 0);
                ps.setInt(4, cashier.getIdUser());
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (User u : store.getUsers()) {
            if (u.getIdUser() == cashier.getIdUser() && "KASIR".equalsIgnoreCase(u.getRole())) {
                u.setUsername(cashier.getUsername().trim());
                u.setNamaLengkap(cashier.getNamaLengkap().trim());
                u.setActive(cashier.isActive());
                for (Order o : store.getOrders()) {
                    if (o.getIdKasir() != null && o.getIdKasir() == u.getIdUser()) {
                        o.setNamaKasir(u.getNamaLengkap());
                    }
                }
                store.save();
                return true;
            }
        }
        return false;
    }

    public boolean resetPassword(int idUser, String newPlainPassword) {
        String hash = PasswordUtil.sha256(newPlainPassword);
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE users SET password_hash = ? WHERE id_user = ?";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, hash);
                ps.setInt(2, idUser);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (User u : store.getUsers()) {
            if (u.getIdUser() == idUser) {
                u.setPasswordHash(hash);
                store.save();
                return true;
            }
        }
        return false;
    }

    public boolean setCashierActive(int idUser, boolean active) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "UPDATE users SET is_active = ? WHERE id_user = ? AND role = 'KASIR'";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, active ? 1 : 0);
                ps.setInt(2, idUser);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        for (User u : store.getUsers()) {
            if (u.getIdUser() == idUser && "KASIR".equalsIgnoreCase(u.getRole())) {
                u.setActive(active);
                store.save();
                return true;
            }
        }
        return false;
    }

    public boolean deleteCashier(int idUser) {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "DELETE FROM users WHERE id_user = ? AND role = 'KASIR'";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idUser);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                return false;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        boolean removed = store.getUsers().removeIf(
                u -> u.getIdUser() == idUser && "KASIR".equalsIgnoreCase(u.getRole()));
        if (removed) {
            for (Order o : store.getOrders()) {
                if (o.getIdKasir() != null && o.getIdKasir() == idUser) {
                    o.setIdKasir(null);
                }
            }
            store.save();
        }
        return removed;
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setIdUser(rs.getInt("id_user"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setNamaLengkap(rs.getString("nama_lengkap"));
        u.setRole(rs.getString("role"));
        u.setActive(rs.getInt("is_active") == 1);
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            u.setCreatedAt(ts.toLocalDateTime());
        }
        return u;
    }

    private User copyUser(User src) {
        User c = new User(src.getIdUser(), src.getUsername(), src.getPasswordHash(),
                src.getNamaLengkap(), src.getRole(), src.isActive());
        c.setCreatedAt(src.getCreatedAt());
        c.setHandledTransactions(src.getHandledTransactions());
        return c;
    }
}
