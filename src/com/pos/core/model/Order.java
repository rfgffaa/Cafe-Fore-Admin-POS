package com.pos.core.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Model entitas tabel `orders` (db_pos_app).
 * Mendukung 6 tahap status resmi: UNPAID -> PAID -> PREPARING -> READY -> COMPLETED / CANCELLED.
 */
public class Order implements Serializable {
    private static final long serialVersionUID = 2L;

    private int idOrder;
    private String kodeOrder;
    private String namaPelanggan;
    private String sumberOrder;  // KIOSK | KASIR
    private Integer idKasir;     // NULL saat UNPAID dari Kiosk
    private String namaKasir;
    private int totalHarga;
    private String metodeBayar;  // NULL | TUNAI | QRIS | DEBIT
    private int uangBayar;
    private int uangKembalian;
    private String status;       // UNPAID | PAID | PREPARING | READY | COMPLETED | CANCELLED
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private LocalDateTime updatedAt;
    private List<OrderItem> items = new ArrayList<>();

    public Order() {
        this.namaPelanggan = "Pelanggan";
        this.sumberOrder = "KIOSK";
        this.status = "UNPAID";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Sesuai aturan view v_laporan_penjualan: UNPAID dan CANCELLED tidak dihitung ke omzet.
     */
    public boolean isRevenueCounted() {
        return status != null
                && !"UNPAID".equalsIgnoreCase(status)
                && !"CANCELLED".equalsIgnoreCase(status);
    }

    public LocalDateTime getEffectiveReportTime() {
        return paidAt != null ? paidAt : createdAt;
    }

    public int getIdOrder() {
        return idOrder;
    }

    public void setIdOrder(int idOrder) {
        this.idOrder = idOrder;
    }

    public String getKodeOrder() {
        return kodeOrder;
    }

    public void setKodeOrder(String kodeOrder) {
        this.kodeOrder = kodeOrder;
    }

    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = namaPelanggan;
    }

    public String getSumberOrder() {
        return sumberOrder;
    }

    public void setSumberOrder(String sumberOrder) {
        this.sumberOrder = sumberOrder;
    }

    public Integer getIdKasir() {
        return idKasir;
    }

    public void setIdKasir(Integer idKasir) {
        this.idKasir = idKasir;
    }

    public String getNamaKasir() {
        return namaKasir;
    }

    public void setNamaKasir(String namaKasir) {
        this.namaKasir = namaKasir;
    }

    public int getTotalHarga() {
        return totalHarga;
    }

    public void setTotalHarga(int totalHarga) {
        this.totalHarga = totalHarga;
    }

    public String getMetodeBayar() {
        return metodeBayar;
    }

    public void setMetodeBayar(String metodeBayar) {
        this.metodeBayar = metodeBayar;
    }

    public int getUangBayar() {
        return uangBayar;
    }

    public void setUangBayar(int uangBayar) {
        this.uangBayar = uangBayar;
    }

    public int getUangKembalian() {
        return uangKembalian;
    }

    public void setUangKembalian(int uangKembalian) {
        this.uangKembalian = uangKembalian;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }
}
