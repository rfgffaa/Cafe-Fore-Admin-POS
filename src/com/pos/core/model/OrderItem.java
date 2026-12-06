package com.pos.core.model;

import java.io.Serializable;

/**
 * Model entitas tabel `order_items` (db_pos_app) dengan snapshot produk, ukuran, dan harga INT.
 */
public class OrderItem implements Serializable {
    private static final long serialVersionUID = 2L;

    private int idItem;
    private int idOrder;
    private Integer idProduct;
    private Integer idVariant;
    private String namaProdukSnapshot;
    private String ukuranSnapshot; // SMALL | REGULAR | LARGE
    private int hargaSatuan;
    private int qty;
    private String catatanKustom;
    private int subtotal;

    public OrderItem() {
        this.ukuranSnapshot = ProductVariant.SIZE_REGULAR;
        this.catatanKustom = "";
    }

    public OrderItem(int idItem, int idOrder, Integer idProduct, Integer idVariant,
                     String namaProdukSnapshot, String ukuranSnapshot,
                     int hargaSatuan, int qty, String catatanKustom) {
        this.idItem = idItem;
        this.idOrder = idOrder;
        this.idProduct = idProduct;
        this.idVariant = idVariant;
        this.namaProdukSnapshot = namaProdukSnapshot;
        this.ukuranSnapshot = ukuranSnapshot == null ? ProductVariant.SIZE_REGULAR : ukuranSnapshot;
        this.hargaSatuan = hargaSatuan;
        this.qty = qty;
        this.catatanKustom = catatanKustom == null ? "" : catatanKustom;
        this.subtotal = hargaSatuan * qty;
    }

    public int getIdItem() {
        return idItem;
    }

    public void setIdItem(int idItem) {
        this.idItem = idItem;
    }

    public int getIdOrder() {
        return idOrder;
    }

    public void setIdOrder(int idOrder) {
        this.idOrder = idOrder;
    }

    public Integer getIdProduct() {
        return idProduct;
    }

    public void setIdProduct(Integer idProduct) {
        this.idProduct = idProduct;
    }

    public Integer getIdVariant() {
        return idVariant;
    }

    public void setIdVariant(Integer idVariant) {
        this.idVariant = idVariant;
    }

    public String getNamaProdukSnapshot() {
        return namaProdukSnapshot;
    }

    public void setNamaProdukSnapshot(String namaProdukSnapshot) {
        this.namaProdukSnapshot = namaProdukSnapshot;
    }

    public String getUkuranSnapshot() {
        return ukuranSnapshot;
    }

    public void setUkuranSnapshot(String ukuranSnapshot) {
        this.ukuranSnapshot = ukuranSnapshot;
    }

    public int getHargaSatuan() {
        return hargaSatuan;
    }

    public void setHargaSatuan(int hargaSatuan) {
        this.hargaSatuan = hargaSatuan;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public String getCatatanKustom() {
        return catatanKustom;
    }

    public void setCatatanKustom(String catatanKustom) {
        this.catatanKustom = catatanKustom;
    }

    public int getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(int subtotal) {
        this.subtotal = subtotal;
    }
}
