package com.pos.core.config;

import java.io.File;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Konfigurasi konstanta global & formatter nominal Rupiah (INT/LONG) dan tanggal.
 */
public final class AppConfig {

    public static final String BRAND_NAME = "Cafe Fore";
    public static final String APP_SUBTITLE = "Back-Office Admin — db_pos_app";
    public static final String APP_VERSION = "v2.0.0 — Standar ERD db_pos_app";

    public static final String IMAGE_STORAGE_DIR = "assets/images/menu";
    public static final String DATA_STORAGE_DIR = "data";
    public static final String LOCAL_STORE_FILE = "data/local_pos_app_v2.ser";
    public static final String DB_PROPERTIES_FILE = "data/db_config.properties";

    public static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    public static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM", LOCALE_ID);
    public static final DateTimeFormatter ISO_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", LOCALE_ID);

    private AppConfig() {
    }

    public static void ensureDirectories() {
        new File(IMAGE_STORAGE_DIR).mkdirs();
        new File(DATA_STORAGE_DIR).mkdirs();
    }

    public static String formatRupiah(long amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_ID);
        nf.setMaximumFractionDigits(0);
        nf.setMinimumFractionDigits(0);
        return "Rp " + nf.format(amount);
    }

    public static String formatRupiah(int amount) {
        return formatRupiah((long) amount);
    }
}
