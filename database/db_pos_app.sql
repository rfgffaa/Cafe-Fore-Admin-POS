-- ============================================================================
-- DOKUMENTASI & SKRIP BASIS DATA TERSTANDARISASI — APLIKASI POS (3 ROLE)
-- Nama Database : db_pos_app
-- Struktur      : 6 Tabel Inti + 3 SQL View
-- Kompatibilitas: MySQL 8.x & MariaDB (XAMPP / Laragon)
-- ============================================================================
-- Konvensi Standar Tim:
--   1. Seluruh nominal Rupiah menggunakan tipe INT (tanpa desimal).
--   2. Harga dipisah ke tabel product_variants (SMALL, REGULAR, LARGE).
--   3. Password disimpan dalam bentuk SHA-256 pada kolom password_hash.
--   4. Transaksi awal Kiosk memiliki id_kasir = NULL, metode_bayar = NULL, status = 'UNPAID'.
--   5. Snapshot produk, ukuran, dan harga disimpan di order_items.
--   6. Soft delete menggunakan is_active = 0 (users, categories) & toggle cepat is_available = 0 (products, variants).
-- ============================================================================

DROP DATABASE IF EXISTS db_pos_app;
CREATE DATABASE db_pos_app
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE db_pos_app;

-- ============================================================================
-- 1. TABEL USERS — Akun Autentikasi Admin & Kasir
-- ============================================================================
CREATE TABLE users (
    id_user       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    nama_lengkap  VARCHAR(100) NOT NULL,
    role          ENUM('ADMIN', 'KASIR') NOT NULL DEFAULT 'KASIR',
    is_active     TINYINT(1) NOT NULL DEFAULT 1,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================================
-- 2. TABEL CATEGORIES — Pengelompokan Kategori Menu
-- ============================================================================
CREATE TABLE categories (
    id_category   INT AUTO_INCREMENT PRIMARY KEY,
    nama_kategori VARCHAR(50) NOT NULL UNIQUE,
    urutan        INT NOT NULL DEFAULT 0,
    is_active     TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB;

-- ============================================================================
-- 3. TABEL PRODUCTS — Data Induk Menu, Stok & Gambar
-- ============================================================================
CREATE TABLE products (
    id_product   INT AUTO_INCREMENT PRIMARY KEY,
    id_category  INT NOT NULL,
    nama_produk  VARCHAR(100) NOT NULL,
    deskripsi    TEXT NULL,
    stok         INT NOT NULL DEFAULT 0,
    is_available TINYINT(1) NOT NULL DEFAULT 1,
    gambar_path  VARCHAR(255) NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_category
        FOREIGN KEY (id_category) REFERENCES categories(id_category)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- 4. TABEL PRODUCT_VARIANTS — Variasi Ukuran (SMALL / REGULAR / LARGE) & Harga
-- ============================================================================
CREATE TABLE product_variants (
    id_variant   INT AUTO_INCREMENT PRIMARY KEY,
    id_product   INT NOT NULL,
    ukuran       ENUM('SMALL', 'REGULAR', 'LARGE') NOT NULL DEFAULT 'REGULAR',
    harga        INT NOT NULL,
    is_available TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT uq_product_ukuran UNIQUE (id_product, ukuran),
    CONSTRAINT fk_variants_product
        FOREIGN KEY (id_product) REFERENCES products(id_product)
        ON UPDATE CASCADE
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 5. TABEL ORDERS — Header Transaksi Kiosk & Kasir
-- ============================================================================
CREATE TABLE orders (
    id_order       INT AUTO_INCREMENT PRIMARY KEY,
    kode_order     VARCHAR(20) NOT NULL UNIQUE,
    nama_pelanggan VARCHAR(100) NOT NULL DEFAULT 'Pelanggan',
    sumber_order   ENUM('KIOSK', 'KASIR') NOT NULL DEFAULT 'KIOSK',
    id_kasir       INT NULL,
    total_harga    INT NOT NULL DEFAULT 0,
    metode_bayar   ENUM('TUNAI', 'QRIS', 'DEBIT') NULL,
    uang_bayar     INT NOT NULL DEFAULT 0,
    uang_kembalian INT NOT NULL DEFAULT 0,
    status         ENUM('UNPAID', 'PAID', 'PREPARING', 'READY', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'UNPAID',
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at        TIMESTAMP NULL,
    updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_kasir
        FOREIGN KEY (id_kasir) REFERENCES users(id_user)
        ON UPDATE CASCADE
        ON DELETE SET NULL
) ENGINE=InnoDB;

-- ============================================================================
-- 6. TABEL ORDER_ITEMS — Rincian Item, Ukuran & Kustomisasi (Snapshot)
-- ============================================================================
CREATE TABLE order_items (
    id_item              INT AUTO_INCREMENT PRIMARY KEY,
    id_order             INT NOT NULL,
    id_product           INT NULL,
    id_variant           INT NULL,
    nama_produk_snapshot VARCHAR(100) NOT NULL,
    ukuran_snapshot      ENUM('SMALL', 'REGULAR', 'LARGE') NOT NULL DEFAULT 'REGULAR',
    harga_satuan         INT NOT NULL,
    qty                  INT NOT NULL,
    catatan_kustom       VARCHAR(255) NULL,
    subtotal             INT NOT NULL,
    CONSTRAINT fk_items_order
        FOREIGN KEY (id_order) REFERENCES orders(id_order)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_items_product
        FOREIGN KEY (id_product) REFERENCES products(id_product)
        ON UPDATE CASCADE
        ON DELETE SET NULL,
    CONSTRAINT fk_items_variant
        FOREIGN KEY (id_variant) REFERENCES product_variants(id_variant)
        ON UPDATE CASCADE
        ON DELETE SET NULL
) ENGINE=InnoDB;

-- ============================================================================
-- 3 SQL VIEW RESMI (KONTRAK AKSES KIOSK, KASIR, ADMIN & OUTPUT)
-- ============================================================================

-- VIEW 1: v_katalog_menu (Dipakai App Kiosk — Habi)
CREATE OR REPLACE VIEW v_katalog_menu AS
SELECT
    p.id_product,
    p.id_category,
    c.nama_kategori,
    c.urutan AS urutan_kategori,
    p.nama_produk,
    p.deskripsi,
    p.stok,
    p.is_available,
    p.gambar_path,
    COALESCE(MIN(CASE WHEN pv.is_available = 1 THEN pv.harga END), MIN(pv.harga), 0) AS harga_mulai,
    COUNT(CASE WHEN pv.is_available = 1 THEN 1 END) AS jumlah_varian_aktif,
    CASE
        WHEN c.is_active = 1
             AND p.is_available = 1
             AND p.stok > 0
             AND COUNT(CASE WHEN pv.is_available = 1 THEN 1 END) > 0
        THEN 1
        ELSE 0
    END AS bisa_dipesan
FROM products p
JOIN categories c ON c.id_category = p.id_category
LEFT JOIN product_variants pv ON pv.id_product = p.id_product
GROUP BY
    p.id_product, p.id_category, c.nama_kategori, c.urutan, c.is_active,
    p.nama_produk, p.deskripsi, p.stok, p.is_available, p.gambar_path
ORDER BY c.urutan ASC, p.nama_produk ASC;

-- VIEW 2: v_menu_varian (Dipakai Kiosk & Kasir — Urutan SMALL -> REGULAR -> LARGE)
CREATE OR REPLACE VIEW v_menu_varian AS
SELECT
    pv.id_variant,
    p.id_product,
    p.id_category,
    c.nama_kategori,
    c.urutan AS urutan_kategori,
    p.nama_produk,
    p.deskripsi,
    p.stok,
    p.gambar_path,
    p.is_available AS product_available,
    pv.ukuran,
    pv.harga,
    pv.is_available AS variant_available,
    CASE
        WHEN c.is_active = 1 AND p.is_available = 1 AND p.stok > 0 AND pv.is_available = 1
        THEN 1
        ELSE 0
    END AS bisa_dipesan
FROM product_variants pv
JOIN products p ON p.id_product = pv.id_product
JOIN categories c ON c.id_category = p.id_category
ORDER BY c.urutan ASC, p.nama_produk ASC, FIELD(pv.ukuran, 'SMALL', 'REGULAR', 'LARGE') ASC;

-- VIEW 3: v_laporan_penjualan (Dipakai App Admin Giffa & Output Agung)
-- Otomatis menyaring pesanan UNPAID & CANCELLED agar perhitungan omzet selalu valid.
CREATE OR REPLACE VIEW v_laporan_penjualan AS
SELECT
    o.id_order,
    o.kode_order,
    o.nama_pelanggan,
    o.sumber_order,
    o.id_kasir,
    COALESCE(u.nama_lengkap, '-') AS nama_kasir,
    o.total_harga,
    o.metode_bayar,
    o.uang_bayar,
    o.uang_kembalian,
    o.status,
    o.created_at,
    o.paid_at,
    DATE(COALESCE(o.paid_at, o.created_at)) AS tanggal_transaksi
FROM orders o
LEFT JOIN users u ON u.id_user = o.id_kasir
WHERE o.status NOT IN ('UNPAID', 'CANCELLED');

-- ============================================================================
-- DATA AWAL (SEED DATA) — PASSWORD MENGGUNAKAN SHA-256
-- ============================================================================

INSERT INTO users (id_user, username, password_hash, nama_lengkap, role, is_active) VALUES
(1, 'admin',  SHA2('admin123', 256), 'Giffa (Administrator)', 'ADMIN', 1),
(2, 'haikal', SHA2('kasir123', 256), 'Haikal Pratama',        'KASIR', 1),
(3, 'nadia',  SHA2('kasir123', 256), 'Nadia Putri',           'KASIR', 1),
(4, 'reza',   SHA2('kasir123', 256), 'Reza Mahendra',         'KASIR', 0);

INSERT INTO categories (id_category, nama_kategori, urutan, is_active) VALUES
(1, 'Signature Coffee', 1, 1),
(2, 'Non-Coffee & Tea', 2, 1),
(3, 'Main Course',      3, 1),
(4, 'Pastry & Snack',   4, 1);

INSERT INTO products (id_product, id_category, nama_produk, deskripsi, stok, is_available, gambar_path) VALUES
(1, 1, 'Fore Aren Latte',             'Espresso house blend Cafe Fore dengan susu creamy dan gula aren organik', 45, 1, 'assets/images/menu/sample_kopi_senja.png'),
(2, 1, 'Caramel Macchiato',          'Espresso, steamed milk lembut, foam tipis, dan saus karamel',        30, 1, 'assets/images/menu/sample_caramel.png'),
(3, 1, 'Ice Americano Arabica',      'Single origin Arabica Gayo segar tanpa gula',                        50, 1, 'assets/images/menu/sample_americano.png'),
(4, 2, 'Uji Matcha Latte',           'Pure ceremonial grade matcha Jepang dengan fresh milk',              28, 1, 'assets/images/menu/sample_matcha.png'),
(5, 2, 'Belgian Dark Chocolate',     'Cokelat Belgia pekat disajikan dingin atau hangat',                   0, 0, 'assets/images/menu/sample_choco.png'),
(6, 2, 'Lychee Yakult Breeze',       'Perpaduan teh melati, buah leci asli, dan Yakult dingin',            24, 1, 'assets/images/menu/sample_lychee.png'),
(7, 3, 'Nasi Goreng Kampung Spesial','Nasi goreng rempah dengan ayam suwir, telur mata sapi, dan kerupuk', 18, 1, 'assets/images/menu/sample_nasgor.png'),
(8, 3, 'Chicken Katsu Curry Rice',   'Nasi hangat dengan ayam katsu renyah dan saus kari Jepang',          16, 1, 'assets/images/menu/sample_katsu.png'),
(9, 4, 'Butter Croissant Artisan',   'Croissant berlapis renyah dipanggang segar setiap pagi',             20, 1, 'assets/images/menu/sample_croissant.png'),
(10, 4,'Truffle French Fries',       'Kentang goreng crispy dengan taburan keju parmesan & minyak truffle', 8, 0, 'assets/images/menu/sample_fries.png');

-- Varian Ukuran & Harga (INT Rupiah): Minuman punya S/R/L, Makanan/Snack cukup 1 baris REGULAR
INSERT INTO product_variants (id_product, ukuran, harga, is_available) VALUES
(1, 'SMALL',   18000, 1), (1, 'REGULAR', 22000, 1), (1, 'LARGE',   26000, 1),
(2, 'SMALL',   24000, 1), (2, 'REGULAR', 28000, 1), (2, 'LARGE',   32000, 1),
(3, 'SMALL',   15000, 1), (3, 'REGULAR', 18000, 1), (3, 'LARGE',   21000, 1),
(4, 'SMALL',   22000, 1), (4, 'REGULAR', 26000, 1), (4, 'LARGE',   30000, 1),
(5, 'SMALL',   21000, 1), (5, 'REGULAR', 25000, 1), (5, 'LARGE',   29000, 0),
(6, 'REGULAR', 23000, 1), (6, 'LARGE',   27000, 1),
(7, 'REGULAR', 32000, 1),
(8, 'REGULAR', 35000, 1),
(9, 'REGULAR', 19000, 1),
(10,'REGULAR', 24000, 1);

-- Contoh Transaksi Awal
INSERT INTO orders (id_order, kode_order, nama_pelanggan, sumber_order, id_kasir, total_harga, metode_bayar, uang_bayar, uang_kembalian, status, created_at, paid_at) VALUES
(1, 'ORD-20261203-001', 'Budi Santoso', 'KIOSK', 2, 76000, 'TUNAI', 100000, 24000, 'COMPLETED', NOW() - INTERVAL 2 HOUR, NOW() - INTERVAL 115 MINUTE),
(2, 'ORD-20261203-002', 'Siti Rahma',   'KASIR', 3, 52000, 'QRIS',  52000,  0,     'READY',     NOW() - INTERVAL 45 MINUTE, NOW() - INTERVAL 44 MINUTE),
(3, 'ORD-20261203-003', 'Habi (Meja 4)','KIOSK', NULL, 44000, NULL, 0,      0,     'UNPAID',    NOW() - INTERVAL 10 MINUTE, NULL);

INSERT INTO order_items (id_order, id_product, id_variant, nama_produk_snapshot, ukuran_snapshot, harga_satuan, qty, catatan_kustom, subtotal) VALUES
(1, 1, 2,  'Fore Aren Latte',             'REGULAR', 22000, 2, 'Less sugar, normal ice', 44000),
(1, 7, 17, 'Nasi Goreng Kampung Spesial','REGULAR', 32000, 1, 'Pedas sedang',           32000),
(2, 4, 11, 'Uji Matcha Latte',           'REGULAR', 26000, 2, 'Oat milk, less ice',     52000),
(3, 1, 2,  'Fore Aren Latte',             'REGULAR', 22000, 2, 'Extra shot',             44000);
