# Aplikasi POS — Modul Admin (Back-Office) [Jobdesk Giffa]

Aplikasi **Back-Office Admin** berbasis **Java Swing + FlatLaf 3.6.1** yang telah distandarisasi penuh mengikuti **Dokumentasi Basis Data `db_pos_app` (Elfandy)** dan **Palet Warna Resmi Kelompok**.

---

## 1. Standarisasi Basis Data (`db_pos_app`)

Skrip lengkap tersedia di [database/db_pos_app.sql](database/db_pos_app.sql):
- **6 Tabel Inti**: `users`, `categories`, `products`, `product_variants`, `orders`, `order_items`.
- **3 SQL View Resmi**: `v_katalog_menu`, `v_menu_varian`, `v_laporan_penjualan`.
- **Konvensi Utama**:
  - Seluruh nominal Rupiah bertipe `INT` (tanpa desimal).
  - Harga & ketersediaan ukuran (`SMALL`, `REGULAR`, `LARGE`) disimpan di `product_variants`.
  - Password di-hash dengan **SHA-256** pada kolom `password_hash` (kompatibel 100% dengan MySQL `SHA2(?, 256)`).
  - *Soft Delete* memakai `is_active = 0` (`users`, `categories`) & toggle cepat `is_available = 0` (`products`, `product_variants`).
  - Laporan omzet menyaring `UNPAID` & `CANCELLED` sesuai view `v_laporan_penjualan` dengan acuan `paid_at`.

---

## 2. Standarisasi Palet Warna (`POSTheme.java`)

| Peran Warna | Kode Hex | Penggunaan UI |
| :--- | :--- | :--- |
| **Olive Forest** | `#30561D` | Aksen sekunder, gradasi grafik, tombol konfigurasi |
| **Leaf Green** | `#2F7020` | Status `TERSEDIA` / `AKTIF`, tombol ekspor & restock, progress bar |
| **Deep Emerald** | `#135621` | Tombol aksi utama (`Primary`), menu navigasi aktif, KPI omzet |
| **Dark Espresso** | `#291F1E` | Latar *Sidebar* Back-Office, teks utama, header hero |
| **Deep Ocean Teal** | `#0D455C` | Tombol sekunder/PDF, KPI rata-rata order, aksen harga & hover grafik |

---

## 3. Akun Login Siap Pakai (SHA-256)

| Role | Username | Password | Keterangan |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin` | `admin123` | **Gunakan akun ini untuk masuk ke App Admin (Giffa)** |
| **KASIR** | `haikal` | `kasir123` | Ditolak otomatis di App Admin (khusus App POS Kasir Haikal) |
| **KASIR** | `nadia` | `kasir123` | Akun kasir aktif |
| **KASIR** | `reza` | `kasir123` | Contoh akun kasir *soft delete* (`is_active = 0`) |

---

## 4. Cara Menjalankan
1. Buka proyek folder `PBO` di **Apache NetBeans** lalu tekan **`F6` (Run Project)**.
2. Jika ingin langsung terhubung ke MySQL XAMPP:
   - Import `database/db_pos_app.sql` melalui phpMyAdmin.
   - Tambahkan `mysql-connector-j.jar` ke *Libraries* proyek NetBeans.
   - Klik **Pengaturan Database** di aplikasi → klik **Simpan & Uji Koneksi**.
3. Apabila MySQL belum aktif, aplikasi otomatis berjalan di **Mode Lokal (`db_pos_app`)** lengkap dengan data sampel 10 produk bervarian S/R/L dan transaksi 10 hari terakhir.
