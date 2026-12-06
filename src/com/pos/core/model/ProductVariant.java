package com.pos.core.model;

import java.io.Serializable;

/**
 * Model entitas tabel `product_variants` (db_pos_app).
 * Menyimpan variasi ukuran SMALL / REGULAR / LARGE beserta harga INT (Rupiah) dan toggle ketersediaan per ukuran.
 */
public class ProductVariant implements Serializable {
    private static final long serialVersionUID = 2L;

    public static final String SIZE_SMALL = "SMALL";
    public static final String SIZE_REGULAR = "REGULAR";
    public static final String SIZE_LARGE = "LARGE";

    private int idVariant;
    private int idProduct;
    private String ukuran; // SMALL | REGULAR | LARGE
    private int harga;
    private boolean available;

    public ProductVariant() {
        this.ukuran = SIZE_REGULAR;
        this.harga = 0;
        this.available = true;
    }

    public ProductVariant(int idVariant, int idProduct, String ukuran, int harga, boolean available) {
        this.idVariant = idVariant;
        this.idProduct = idProduct;
        this.ukuran = ukuran;
        this.harga = harga;
        this.available = available;
    }

    public int getSizeOrder() {
        return switch (ukuran == null ? "" : ukuran.toUpperCase()) {
            case SIZE_SMALL -> 1;
            case SIZE_REGULAR -> 2;
            case SIZE_LARGE -> 3;
            default -> 9;
        };
    }

    public String getShortCode() {
        return switch (ukuran == null ? "" : ukuran.toUpperCase()) {
            case SIZE_SMALL -> "S";
            case SIZE_REGULAR -> "R";
            case SIZE_LARGE -> "L";
            default -> "?";
        };
    }

    public int getIdVariant() {
        return idVariant;
    }

    public void setIdVariant(int idVariant) {
        this.idVariant = idVariant;
    }

    public int getIdProduct() {
        return idProduct;
    }

    public void setIdProduct(int idProduct) {
        this.idProduct = idProduct;
    }

    public String getUkuran() {
        return ukuran;
    }

    public void setUkuran(String ukuran) {
        this.ukuran = ukuran;
    }

    public int getHarga() {
        return harga;
    }

    public void setHarga(int harga) {
        this.harga = harga;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
