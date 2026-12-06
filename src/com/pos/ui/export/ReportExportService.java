package com.pos.ui.export;

import com.pos.core.config.AppConfig;
import com.pos.core.model.Order;
import com.pos.core.model.ReportModels.DashboardSummary;
import com.pos.core.model.ReportModels.ReportFilter;
import java.awt.Component;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JEditorPane;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Layanan ekspor laporan penjualan Admin ke CSV (Excel-ready) & Cetak Laporan / PDF
 * sesuai standar tabel `orders` dan view `v_laporan_penjualan` (`db_pos_app`).
 */
public final class ReportExportService {

    private ReportExportService() {
    }

    public static void exportOrdersToCsv(Component parent, List<Order> orders,
                                         ReportFilter filter, DashboardSummary summary) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Omzet CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        String defaultName = "Laporan_Omzet_"
                + LocalDateTime.now().format(AppConfig.ISO_DATE_FMT) + ".csv";
        chooser.setSelectedFile(new File(defaultName));

        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }

        try (FileOutputStream fos = new FileOutputStream(file);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             PrintWriter pw = new PrintWriter(osw)) {

            fos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

            pw.println("LAPORAN OMZET & TRANSAKSI - " + AppConfig.BRAND_NAME.toUpperCase());
            pw.println("Periode Filter,"
                    + (filter.getStartDate() != null ? filter.getStartDate() : "Awal")
                    + " s/d "
                    + (filter.getEndDate() != null ? filter.getEndDate() : "Sekarang"));
            pw.println("Total Omzet Bersih,\"" + AppConfig.formatRupiah(summary.getTotalOmzet()) + "\"");
            pw.println("Jumlah Transaksi Lunas," + summary.getPaidTransactions());
            pw.println();

            pw.println("No,Kode Order,Waktu Transaksi,Sumber,Pelanggan,Kasir,Metode Bayar,Status,Total Harga (Rp),Uang Bayar (Rp),Kembalian (Rp)");
            int no = 1;
            for (Order o : orders) {
                pw.printf("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%d,%d,%d%n",
                        no++,
                        safe(o.getKodeOrder()),
                        o.getEffectiveReportTime().format(AppConfig.DATETIME_FMT),
                        safe(o.getSumberOrder()),
                        safe(o.getNamaPelanggan()),
                        safe(o.getNamaKasir()),
                        o.getMetodeBayar() == null ? "-" : safe(o.getMetodeBayar()),
                        safe(o.getStatus()),
                        o.getTotalHarga(),
                        o.getUangBayar(),
                        o.getUangKembalian()
                );
            }

            JOptionPane.showMessageDialog(parent,
                    "Laporan CSV berhasil disimpan ke:\n" + file.getAbsolutePath(),
                    "Ekspor CSV Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent,
                    "Gagal menyimpan berkas CSV: " + ex.getMessage(),
                    "Kesalahan Ekspor", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void printReportToPdfOrPrinter(Component parent, List<Order> orders,
                                                 ReportFilter filter, DashboardSummary summary,
                                                 String printedByAdmin) {
        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family:sans-serif; font-size:9pt; color:#291F1E;'>");
        html.append("<h2 style='margin-bottom:2px; color:#135621;'>").append(AppConfig.BRAND_NAME).append(" — Laporan Omzet</h2>");
        html.append("<p style='margin-top:0; color:#5c635e;'>Periode: <b>")
                .append(filter.getStartDate() != null ? filter.getStartDate().format(AppConfig.DATE_FMT) : "Awal")
                .append(" s/d ")
                .append(filter.getEndDate() != null ? filter.getEndDate().format(AppConfig.DATE_FMT) : "Sekarang")
                .append("</b> | Dicetak oleh: ").append(safe(printedByAdmin)).append("</p>");

        html.append("<table width='100%' cellspacing='0' cellpadding='6' style='border:1px solid #30561D; margin-bottom:12px;'>");
        html.append("<tr style='background:#e9f3e7;'>")
                .append("<td><b>Total Omzet Lunas:</b> ").append(AppConfig.formatRupiah(summary.getTotalOmzet())).append("</td>")
                .append("<td><b>Transaksi Lunas:</b> ").append(summary.getPaidTransactions()).append(" order</td>")
                .append("<td><b>Rata-Rata Order:</b> ").append(AppConfig.formatRupiah(summary.getAverageOrderValue())).append("</td>")
                .append("</tr></table>");

        html.append("<table width='100%' cellspacing='0' cellpadding='4' border='1' style='border-collapse:collapse; border-color:#cbd5e1;'>");
        html.append("<tr style='background:#0D455C; color:#ffffff; font-weight:bold;'>")
                .append("<td>Kode Order</td><td>Waktu</td><td>Sumber</td><td>Pelanggan</td>")
                .append("<td>Kasir</td><td>Metode</td><td>Status</td><td align='right'>Total</td></tr>");

        for (Order o : orders) {
            html.append("<tr>")
                    .append("<td>").append(safe(o.getKodeOrder())).append("</td>")
                    .append("<td>").append(o.getEffectiveReportTime().format(AppConfig.DATETIME_FMT)).append("</td>")
                    .append("<td>").append(safe(o.getSumberOrder())).append("</td>")
                    .append("<td>").append(safe(o.getNamaPelanggan())).append("</td>")
                    .append("<td>").append(safe(o.getNamaKasir())).append("</td>")
                    .append("<td>").append(o.getMetodeBayar() == null ? "-" : safe(o.getMetodeBayar())).append("</td>")
                    .append("<td>").append(safe(o.getStatus())).append("</td>")
                    .append("<td align='right'>").append(AppConfig.formatRupiah(o.getTotalHarga())).append("</td>")
                    .append("</tr>");
        }
        html.append("</table></body></html>");

        try {
            JEditorPane pane = new JEditorPane("text/html", html.toString());
            pane.setEditable(false);
            boolean done = pane.print(
                    new MessageFormat(AppConfig.BRAND_NAME + " - Laporan Omzet"),
                    new MessageFormat("Halaman {0}"),
                    true, null, null, true);
            if (done) {
                JOptionPane.showMessageDialog(parent,
                        "Dokumen laporan berhasil dikirim ke pencetak / Print to PDF.",
                        "Cetak Laporan Selesai", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent,
                    "Gagal mencetak laporan: " + ex.getMessage(),
                    "Kesalahan Cetak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String safe(String v) {
        return v == null ? "-" : v.replace("\"", "'");
    }
}
