package com.pos.core.dao;

import com.pos.core.config.DatabaseConfig;
import com.pos.core.model.Order;
import com.pos.core.model.OrderItem;
import com.pos.core.model.Product;
import com.pos.core.model.ReportModels.DailyRevenuePoint;
import com.pos.core.model.ReportModels.DashboardSummary;
import com.pos.core.model.ReportModels.ReportFilter;
import com.pos.core.model.ReportModels.TopProductStat;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO Analitik Omzet & Laporan Transaksi Admin sesuai View `v_laporan_penjualan` (db_pos_app).
 * Menggunakan acuan `paid_at` (fallback `created_at` untuk UNPAID/CANCELLED) & nominal INT/LONG.
 */
public class ReportDAO {

    public List<Order> findOrders(ReportFilter filter) {
        if (DatabaseConfig.isUsingMySql()) {
            List<Order> dbOrders = queryMySqlOrders(filter);
            if (dbOrders != null) {
                return dbOrders;
            }
        }

        LocalDataStore store = LocalDataStore.getInstance();
        List<Order> filtered = new ArrayList<>();
        for (Order o : store.getOrders()) {
            if (!matchesFilter(o, filter)) {
                continue;
            }
            filtered.add(o);
        }
        filtered.sort(Comparator.comparing(Order::getEffectiveReportTime).reversed());
        return filtered;
    }

    public DashboardSummary calculateSummary(ReportFilter filter) {
        List<Order> matchingOrders = findOrders(filter);

        long totalOmzet = 0L;
        int paidCount = 0;

        for (Order o : matchingOrders) {
            if (o.isRevenueCounted()) {
                totalOmzet += o.getTotalHarga();
                paidCount++;
            }
        }

        long avgOrder = paidCount > 0 ? Math.round(totalOmzet / (double) paidCount) : 0L;

        int unpaidCount = countGlobalUnpaidOrders();
        List<Product> allProducts = new ProductDAO().findAll();
        int outOfStock = 0;
        for (Product p : allProducts) {
            if (!p.isBisaDipesan()) {
                outOfStock++;
            }
        }

        return new DashboardSummary(totalOmzet, paidCount, avgOrder,
                unpaidCount, outOfStock, allProducts.size());
    }

    public List<DailyRevenuePoint> getDailyRevenueTrend(ReportFilter filter) {
        List<Order> matching = findOrders(filter);

        LocalDate start = filter.getStartDate();
        LocalDate end = filter.getEndDate();
        if (start == null || end == null) {
            end = LocalDate.now();
            start = end.minusDays(6);
        }
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        if (start.plusDays(13).isBefore(end)) {
            start = end.minusDays(13);
        }

        Map<LocalDate, Long> revMap = new LinkedHashMap<>();
        Map<LocalDate, Integer> countMap = new LinkedHashMap<>();

        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            revMap.put(cursor, 0L);
            countMap.put(cursor, 0);
            cursor = cursor.plusDays(1);
        }

        for (Order o : matching) {
            if (!o.isRevenueCounted()) {
                continue;
            }
            LocalDate d = o.getEffectiveReportTime().toLocalDate();
            if (revMap.containsKey(d)) {
                revMap.put(d, revMap.get(d) + o.getTotalHarga());
                countMap.put(d, countMap.get(d) + 1);
            }
        }

        List<DailyRevenuePoint> points = new ArrayList<>();
        for (Map.Entry<LocalDate, Long> entry : revMap.entrySet()) {
            points.add(new DailyRevenuePoint(
                    entry.getKey(),
                    entry.getValue(),
                    countMap.getOrDefault(entry.getKey(), 0)
            ));
        }
        return points;
    }

    public List<TopProductStat> getTopSellingProducts(ReportFilter filter, int limit) {
        List<Order> matching = findOrders(filter);
        Map<String, TopAccumulator> accMap = new LinkedHashMap<>();

        for (Order o : matching) {
            if (!o.isRevenueCounted()) {
                continue;
            }
            for (OrderItem item : o.getItems()) {
                String label = item.getNamaProdukSnapshot() + " (" + item.getUkuranSnapshot() + ")";
                TopAccumulator acc = accMap.computeIfAbsent(label,
                        k -> new TopAccumulator(item.getNamaProdukSnapshot(), item.getUkuranSnapshot()));
                acc.qty += item.getQty();
                acc.rev += item.getSubtotal();
            }
        }

        List<TopProductStat> stats = new ArrayList<>();
        for (TopAccumulator acc : accMap.values()) {
            stats.add(new TopProductStat(acc.name, acc.size, acc.qty, acc.rev));
        }
        stats.sort(Comparator.comparingInt(TopProductStat::getQuantitySold).reversed()
                .thenComparingLong(TopProductStat::getRevenue).reversed());

        if (stats.size() > limit) {
            return new ArrayList<>(stats.subList(0, limit));
        }
        return stats;
    }

    private int countGlobalUnpaidOrders() {
        if (DatabaseConfig.isUsingMySql()) {
            String sql = "SELECT COUNT(*) FROM orders WHERE status = 'UNPAID'";
            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            } catch (SQLException e) {
                DatabaseConfig.refreshConnectionState();
            }
        }
        int cnt = 0;
        for (Order o : LocalDataStore.getInstance().getOrders()) {
            if ("UNPAID".equalsIgnoreCase(o.getStatus())) {
                cnt++;
            }
        }
        return cnt;
    }

    private boolean matchesFilter(Order o, ReportFilter f) {
        if (f == null) {
            return true;
        }
        LocalDate orderDate = o.getEffectiveReportTime().toLocalDate();
        if (f.getStartDate() != null && orderDate.isBefore(f.getStartDate())) {
            return false;
        }
        if (f.getEndDate() != null && orderDate.isAfter(f.getEndDate())) {
            return false;
        }
        if (f.getIdKasir() != null) {
            if (f.getIdKasir() == -1) {
                if (o.getIdKasir() != null) {
                    return false;
                }
            } else if (o.getIdKasir() == null || !o.getIdKasir().equals(f.getIdKasir())) {
                return false;
            }
        }
        String st = f.getStatusFilter();
        if (st != null && !"SEMUA".equalsIgnoreCase(st)) {
            if ("LUNAS".equalsIgnoreCase(st)) {
                if (!o.isRevenueCounted()) {
                    return false;
                }
            } else if (!st.equalsIgnoreCase(o.getStatus())) {
                return false;
            }
        }
        String kw = f.getSearchKeyword();
        if (kw != null && !kw.isBlank()) {
            String q = kw.toLowerCase();
            boolean codeMatch = o.getKodeOrder() != null && o.getKodeOrder().toLowerCase().contains(q);
            boolean custMatch = o.getNamaPelanggan() != null && o.getNamaPelanggan().toLowerCase().contains(q);
            boolean payMatch = o.getMetodeBayar() != null && o.getMetodeBayar().toLowerCase().contains(q);
            if (!codeMatch && !custMatch && !payMatch) {
                return false;
            }
        }
        return true;
    }

    private List<Order> queryMySqlOrders(ReportFilter filter) {
        boolean onlyPaidView = filter != null && "LUNAS".equalsIgnoreCase(filter.getStatusFilter());
        StringBuilder sb = new StringBuilder();
        if (onlyPaidView) {
            // Gunakan View resmi `v_laporan_penjualan` sesuai kontrak Elfandy
            sb.append("SELECT id_order, kode_order, nama_pelanggan, sumber_order, id_kasir, nama_kasir, "
                    + "total_harga, metode_bayar, uang_bayar, uang_kembalian, status, created_at, paid_at "
                    + "FROM v_laporan_penjualan WHERE 1=1 ");
        } else {
            sb.append("SELECT o.id_order, o.kode_order, o.nama_pelanggan, o.sumber_order, o.id_kasir, "
                    + "COALESCE(u.nama_lengkap, '-') AS nama_kasir, o.total_harga, o.metode_bayar, "
                    + "o.uang_bayar, o.uang_kembalian, o.status, o.created_at, o.paid_at "
                    + "FROM orders o LEFT JOIN users u ON u.id_user = o.id_kasir WHERE 1=1 ");
        }

        List<Object> params = new ArrayList<>();
        if (filter != null) {
            if (filter.getStartDate() != null) {
                sb.append("AND COALESCE(paid_at, created_at) >= ? ");
                params.add(Timestamp.valueOf(LocalDateTime.of(filter.getStartDate(), LocalTime.MIN)));
            }
            if (filter.getEndDate() != null) {
                sb.append("AND COALESCE(paid_at, created_at) <= ? ");
                params.add(Timestamp.valueOf(LocalDateTime.of(filter.getEndDate(), LocalTime.MAX)));
            }
            if (filter.getIdKasir() != null) {
                if (filter.getIdKasir() == -1) {
                    sb.append("AND id_kasir IS NULL ");
                } else {
                    sb.append("AND id_kasir = ? ");
                    params.add(filter.getIdKasir());
                }
            }
            String st = filter.getStatusFilter();
            if (!onlyPaidView && st != null && !"SEMUA".equalsIgnoreCase(st)) {
                sb.append("AND status = ? ");
                params.add(st.toUpperCase());
            }
            if (filter.getSearchKeyword() != null && !filter.getSearchKeyword().isBlank()) {
                sb.append("AND (LOWER(kode_order) LIKE ? OR LOWER(nama_pelanggan) LIKE ?) ");
                String pat = "%" + filter.getSearchKeyword().toLowerCase() + "%";
                params.add(pat);
                params.add(pat);
            }
        }
        sb.append("ORDER BY COALESCE(paid_at, created_at) DESC");

        Map<Integer, Order> orderMap = new LinkedHashMap<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order o = new Order();
                    o.setIdOrder(rs.getInt("id_order"));
                    o.setKodeOrder(rs.getString("kode_order"));
                    o.setNamaPelanggan(rs.getString("nama_pelanggan"));
                    o.setSumberOrder(rs.getString("sumber_order"));
                    int kId = rs.getInt("id_kasir");
                    o.setIdKasir(rs.wasNull() ? null : kId);
                    o.setNamaKasir(rs.getString("nama_kasir"));
                    o.setTotalHarga(rs.getInt("total_harga"));
                    o.setMetodeBayar(rs.getString("metode_bayar"));
                    o.setUangBayar(rs.getInt("uang_bayar"));
                    o.setUangKembalian(rs.getInt("uang_kembalian"));
                    o.setStatus(rs.getString("status"));
                    Timestamp cTs = rs.getTimestamp("created_at");
                    if (cTs != null) {
                        o.setCreatedAt(cTs.toLocalDateTime());
                    }
                    Timestamp pTs = rs.getTimestamp("paid_at");
                    if (pTs != null) {
                        o.setPaidAt(pTs.toLocalDateTime());
                    }
                    orderMap.put(o.getIdOrder(), o);
                }
            }
            if (!orderMap.isEmpty()) {
                loadOrderItemsMySql(conn, orderMap);
            }
            return new ArrayList<>(orderMap.values());
        } catch (SQLException e) {
            DatabaseConfig.refreshConnectionState();
            return null;
        }
    }

    private void loadOrderItemsMySql(Connection conn, Map<Integer, Order> orderMap) throws SQLException {
        StringBuilder inClause = new StringBuilder();
        for (int i = 0; i < orderMap.size(); i++) {
            if (i > 0) {
                inClause.append(',');
            }
            inClause.append('?');
        }
        String sql = "SELECT id_item, id_order, id_product, id_variant, nama_produk_snapshot, "
                + "ukuran_snapshot, harga_satuan, qty, catatan_kustom, subtotal "
                + "FROM order_items WHERE id_order IN (" + inClause + ") ORDER BY id_item ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer id : orderMap.keySet()) {
                ps.setInt(idx++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order parent = orderMap.get(rs.getInt("id_order"));
                    if (parent != null) {
                        int pId = rs.getInt("id_product");
                        Integer prodId = rs.wasNull() ? null : pId;
                        int vId = rs.getInt("id_variant");
                        Integer varId = rs.wasNull() ? null : vId;

                        OrderItem item = new OrderItem(
                                rs.getInt("id_item"),
                                rs.getInt("id_order"),
                                prodId,
                                varId,
                                rs.getString("nama_produk_snapshot"),
                                rs.getString("ukuran_snapshot"),
                                rs.getInt("harga_satuan"),
                                rs.getInt("qty"),
                                rs.getString("catatan_kustom")
                        );
                        item.setSubtotal(rs.getInt("subtotal"));
                        parent.getItems().add(item);
                    }
                }
            }
        }
    }

    private static class TopAccumulator {
        final String name;
        final String size;
        int qty = 0;
        long rev = 0L;

        TopAccumulator(String name, String size) {
            this.name = name;
            this.size = size;
        }
    }
}
