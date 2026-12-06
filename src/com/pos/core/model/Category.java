package com.pos.core.model;

import java.io.Serializable;

/**
 * Model entitas tabel `categories` (db_pos_app).
 */
public class Category implements Serializable {
    private static final long serialVersionUID = 2L;

    private int idCategory;
    private String namaKategori;
    private int urutan;
    private boolean active;
    private int productCount;

    public Category() {
        this.urutan = 0;
        this.active = true;
    }

    public Category(int idCategory, String namaKategori, int urutan, boolean active) {
        this.idCategory = idCategory;
        this.namaKategori = namaKategori;
        this.urutan = urutan;
        this.active = active;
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

    public int getUrutan() {
        return urutan;
    }

    public void setUrutan(int urutan) {
        this.urutan = urutan;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getProductCount() {
        return productCount;
    }

    public void setProductCount(int productCount) {
        this.productCount = productCount;
    }

    @Override
    public String toString() {
        return namaKategori;
    }
}
