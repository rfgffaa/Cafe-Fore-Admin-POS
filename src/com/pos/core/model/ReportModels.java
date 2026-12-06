package com.pos.core.model;

import java.time.LocalDate;

/**
 * Kumpulan DTO Dashboard Omzet & Filter Laporan Admin berbasis nominal Rupiah bulat (INT/LONG).
 */
public final class ReportModels {

    private ReportModels() {
    }

    public static class ReportFilter {
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final Integer idKasir; // null = Semua Kasir, -1 = Kiosk tanpa kasir
        private final String statusFilter; // "SEMUA", "LUNAS", "UNPAID", "READY", "COMPLETED", "CANCELLED"
        private final String searchKeyword;

        public ReportFilter(LocalDate startDate, LocalDate endDate,
                            Integer idKasir, String statusFilter, String searchKeyword) {
            this.startDate = startDate;
            this.endDate = endDate;
            this.idKasir = idKasir;
            this.statusFilter = statusFilter == null ? "SEMUA" : statusFilter;
            this.searchKeyword = searchKeyword == null ? "" : searchKeyword.trim();
        }

        public LocalDate getStartDate() {
            return startDate;
        }

        public LocalDate getEndDate() {
            return endDate;
        }

        public Integer getIdKasir() {
            return idKasir;
        }

        public String getStatusFilter() {
            return statusFilter;
        }

        public String getSearchKeyword() {
            return searchKeyword;
        }
    }

    public static class DashboardSummary {
        private final long totalOmzet;
        private final int paidTransactions;
        private final long averageOrderValue;
        private final int unpaidKioskOrders;
        private final int outOfStockMenus;
        private final int totalMenus;

        public DashboardSummary(long totalOmzet, int paidTransactions, long averageOrderValue,
                                int unpaidKioskOrders, int outOfStockMenus, int totalMenus) {
            this.totalOmzet = totalOmzet;
            this.paidTransactions = paidTransactions;
            this.averageOrderValue = averageOrderValue;
            this.unpaidKioskOrders = unpaidKioskOrders;
            this.outOfStockMenus = outOfStockMenus;
            this.totalMenus = totalMenus;
        }

        public long getTotalOmzet() {
            return totalOmzet;
        }

        public int getPaidTransactions() {
            return paidTransactions;
        }

        public long getAverageOrderValue() {
            return averageOrderValue;
        }

        public int getUnpaidKioskOrders() {
            return unpaidKioskOrders;
        }

        public int getOutOfStockMenus() {
            return outOfStockMenus;
        }

        public int getTotalMenus() {
            return totalMenus;
        }
    }

    public static class DailyRevenuePoint {
        private final LocalDate date;
        private final long omzet;
        private final int transactionCount;

        public DailyRevenuePoint(LocalDate date, long omzet, int transactionCount) {
            this.date = date;
            this.omzet = omzet;
            this.transactionCount = transactionCount;
        }

        public LocalDate getDate() {
            return date;
        }

        public long getOmzet() {
            return omzet;
        }

        public int getTransactionCount() {
            return transactionCount;
        }
    }

    public static class TopProductStat {
        private final String productName;
        private final String sizeInfo;
        private final int quantitySold;
        private final long revenue;

        public TopProductStat(String productName, String sizeInfo, int quantitySold, long revenue) {
            this.productName = productName;
            this.sizeInfo = sizeInfo;
            this.quantitySold = quantitySold;
            this.revenue = revenue;
        }

        public String getProductName() {
            return productName;
        }

        public String getSizeInfo() {
            return sizeInfo;
        }

        public int getQuantitySold() {
            return quantitySold;
        }

        public long getRevenue() {
            return revenue;
        }
    }
}
