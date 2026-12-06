package com.pos.core.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Model entitas tabel `products` (db_pos_app) beserta daftar varian ukuran (`product_variants`).
 */
public class Product implements Serializable {
    private static final long serialVersionUID = 2L;

    private int idProduct;
    private int idCategory;
    private String namaKategori;
    private String namaProduk;
    private String deskripsi;
    private int stok;
    private boolean available;
    private String gambarPath;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ProductVariant> variants = new ArrayList<>();

    public Product() {
        this.stok = 0;
        this.available = true;
        this.deskripsi = "";
        this.gambarPath = "";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Product(int idProduct, int idCategory, String namaKategori, String namaProduk,
                   String deskripsi, int stok, boolean available, String gambarPath) {
        this.idProduct = idProduct;
        this.idCategory = idCategory;
        this.namaKategori = namaKategori;
        this.namaProduk = namaProduk;
        this.deskripsi = deskripsi == null ? "" : deskripsi;
        this.stok = stok;
        this.available = available;
        this.gambarPath = gambarPath == null ? "" : gambarPath;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public int getHargaMulai() {
        int minActive = Integer.MAX_VALUE;
        int minAny = Integer.MAX_VALUE;
        for (ProductVariant v : variants) {
            if (v.getHarga() < minAny) {
                minAny = v.getHarga();
            }
            if (v.isAvailable() && v.getHarga() < minActive) {
                minActive = v.getHarga();
            }
        }
        if (minActive != Integer.MAX_VALUE) {
            return minActive;
        }
        return minAny == Integer.MAX_VALUE ? 0 : minAny;
    }

    public boolean isBisaDipesan() {
        if (!available || stok <= 0) {
            return false;
        }
        for (ProductVariant v : variants) {
            if (v.isAvailable()) {
                return true;
            }
        }
        return false;
    }

    public String getVariantSummary() {
        if (variants == null || variants.isEmpty()) {
            return "-";
        }
        List<ProductVariant> sorted = new ArrayList<>(variants);
        sorted.sort(Comparator.comparingInt(ProductVariant::getSizeOrder));
        StringBuilder sb = new StringBuilder();
        for (ProductVariant v : sorted) {
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append(v.getShortCode()).append(": ").append(v.getHarga() / 1000).append("k");
            if (!v.isAvailable()) {
                sb.append("(X)");
            }
        }
        return sb.toString();
    }

    public ProductVariant findVariantByUkuran(String ukuran) {
        for (ProductVariant v : variants) {
            if (v.getUkuran().equalsIgnoreCase(ukuran)) {
                return v;
            }
        }
        return null;
    }

    public int getIdProduct() {
        return idProduct;
    }

    public void setIdProduct(int idProduct) {
        this.idProduct = idProduct;
    }

    public int getIdCategory() {
        return idCategory;
    }

    public void setIdCategory(int idCategory) {
        this.idCategory = idCategory;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori;
    }

    public String getNamaProduk() {
        return namaProduk;
    }

    public void setNamaProduk(String namaProduk) {
        this.namaProduk = namaProduk;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public int getStok() {
        return stok;
    }

    public void setStok(int stok) {
        this.stok = stok;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getGambarPath() {
        return gambarPath;
    }

    public void setGambarPath(String gambarPath) {
        this.gambarPath = gambarPath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ProductVariant> getVariants() {
        return variants;
    }

    public void setVariants(List<ProductVariant> variants) {
        this.variants = variants == null ? new ArrayList<>() : variants;
    }
}
