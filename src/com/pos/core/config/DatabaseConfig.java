package com.pos.core.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manajemen koneksi database terpusat ke MySQL `db_pos_app` (Standar Elfandy)
 * dengan fallback otomatis ke penyimpanan lokal apabila MySQL belum aktif.
 */
public final class DatabaseConfig {

    private static String host = "localhost";
    private static String port = "3306";
    private static String database = "db_pos_app";
    private static String username = "root";
    private static String password = "";
    private static boolean preferMySql = true;

    private static boolean mySqlAvailable = false;
    private static String lastStatusMessage = "Belum diperiksa";

    static {
        AppConfig.ensureDirectories();
        loadConfig();
        refreshConnectionState();
    }

    private DatabaseConfig() {
    }

    public static synchronized void loadConfig() {
        File file = new File(AppConfig.DB_PROPERTIES_FILE);
        if (!file.exists()) {
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(file)) {
            props.load(fis);
            host = props.getProperty("db.host", host);
            port = props.getProperty("db.port", port);
            database = props.getProperty("db.name", database);
            username = props.getProperty("db.user", username);
            password = props.getProperty("db.password", password);
            preferMySql = Boolean.parseBoolean(props.getProperty("db.preferMySql", "true"));
        } catch (IOException ignored) {
        }
    }

    public static synchronized void saveConfig(String newHost, String newPort, String newDb,
                                               String newUser, String newPass, boolean useMySql) {
        host = newHost.trim();
        port = newPort.trim();
        database = newDb.trim();
        username = newUser.trim();
        password = newPass;
        preferMySql = useMySql;

        Properties props = new Properties();
        props.setProperty("db.host", host);
        props.setProperty("db.port", port);
        props.setProperty("db.name", database);
        props.setProperty("db.user", username);
        props.setProperty("db.password", password);
        props.setProperty("db.preferMySql", String.valueOf(preferMySql));

        AppConfig.ensureDirectories();
        try (FileOutputStream fos = new FileOutputStream(AppConfig.DB_PROPERTIES_FILE)) {
            props.store(fos, "Konfigurasi Database POS Terpadu (db_pos_app)");
        } catch (IOException ignored) {
        }
        refreshConnectionState();
    }

    public static String getJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Makassar&connectTimeout=1500";
    }

    public static synchronized boolean refreshConnectionState() {
        if (!preferMySql) {
            mySqlAvailable = false;
            lastStatusMessage = "Mode Penyimpanan Lokal Aktif (Pilihan Manual)";
            return false;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            mySqlAvailable = false;
            lastStatusMessage = "Driver MySQL belum ditambahkan ke Libraries — Mode Lokal Aktif";
            return false;
        }

        DriverManager.setLoginTimeout(2);
        try (Connection conn = DriverManager.getConnection(getJdbcUrl(), username, password)) {
            mySqlAvailable = (conn != null && !conn.isClosed());
            lastStatusMessage = "Terhubung ke MySQL (" + host + ":" + port + "/" + database + ")";
            return mySqlAvailable;
        } catch (SQLException e) {
            mySqlAvailable = false;
            lastStatusMessage = "MySQL belum aktif (" + e.getMessage() + ") — Mode Lokal Aktif";
            return false;
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(getJdbcUrl(), username, password);
    }

    public static boolean isUsingMySql() {
        return mySqlAvailable;
    }

    public static String getLastStatusMessage() {
        return lastStatusMessage;
    }

    public static String getHost() {
        return host;
    }

    public static String getPort() {
        return port;
    }

    public static String getDatabase() {
        return database;
    }

    public static String getUsername() {
        return username;
    }

    public static String getPassword() {
        return password;
    }

    public static boolean isPreferMySql() {
        return preferMySql;
    }
}
