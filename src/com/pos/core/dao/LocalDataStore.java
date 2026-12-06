package com.pos.core.dao;

import com.pos.core.config.AppConfig;
import com.pos.core.config.PasswordUtil;
import com.pos.core.model.Category;
import com.pos.core.model.Order;
import com.pos.core.model.OrderItem;
import com.pos.core.model.Product;
import com.pos.core.model.ProductVariant;
import com.pos.core.model.User;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Penyimpanan lokal persisten berbasis berkas (fallback otomatis saat MySQL `db_pos_app` belum aktif)
 * sesuai struktur 6 tabel inti ERD (users, categories, products, product_variants, orders, order_items).
 */
public final class LocalDataStore implements Serializable {
    private static final long serialVersionUID = 2L;

    private static LocalDataStore instance;

    private final List<User> users = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Product> products = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();

    private int userSeq = 10;
    private int categorySeq = 10;
    private int productSeq = 20;
    private int variantSeq = 100;
    private int orderSeq = 100;
    private int orderItemSeq = 500;

    private LocalDataStore() {
    }

    public static synchronized LocalDataStore getInstance() {
        ensureSampleMenuImages();
        if (instance != null) {
            return instance;
        }
        AppConfig.ensureDirectories();
        File storeFile = new File(AppConfig.LOCAL_STORE_FILE);
        if (storeFile.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(storeFile))) {
                Object loaded = ois.readObject();
                if (loaded instanceof LocalDataStore ds) {
                    instance = ds;
                    return instance;
                }
            } catch (IOException | ClassNotFoundException ignored) {
            }
        }
        instance = new LocalDataStore();
        instance.seedInitialData();
        instance.save();
        return instance;
    }

    public synchronized void save() {
        AppConfig.ensureDirectories();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(AppConfig.LOCAL_STORE_FILE))) {
            oos.writeObject(this);
        } catch (IOException ignored) {
        }
    }

    public List<User> getUsers() {
        return users;
    }

    public List<Category> getCategories() {
        return categories;
    }

    public List<Product> getProducts() {
        return products;
    }

    public List<Order> getOrders() {
        return orders;
    }

    public synchronized int nextUserId() {
        return ++userSeq;
    }

    public synchronized int nextCategoryId() {
        return ++categorySeq;
    }

    public synchronized int nextProductId() {
        return ++productSeq;
    }

    public synchronized int nextVariantId() {
        return ++variantSeq;
    }

    public synchronized int nextOrderId() {
        return ++orderSeq;
    }

    public synchronized int nextOrderItemId() {
        return ++orderItemSeq;
    }

    private void seedInitialData() {
        users.add(new User(1, "admin", PasswordUtil.sha256("admin123"), "Giffa (Administrator)", "ADMIN", true));
        users.add(new User(2, "haikal", PasswordUtil.sha256("kasir123"), "Haikal Pratama", "KASIR", true));
        users.add(new User(3, "nadia", PasswordUtil.sha256("kasir123"), "Nadia Putri", "KASIR", true));
        users.add(new User(4, "reza", PasswordUtil.sha256("kasir123"), "Reza Mahendra", "KASIR", false));

        categories.add(new Category(1, "Signature Coffee", 1, true));
        categories.add(new Category(2, "Non-Coffee & Tea", 2, true));
        categories.add(new Category(3, "Main Course", 3, true));
        categories.add(new Category(4, "Pastry & Snack", 4, true));

        addSeedProduct(1, 1, "Signature Coffee", "Fore Aren Latte",
                "Espresso house blend Cafe Fore dengan susu creamy dan gula aren organik", 45, true,
                "assets/images/menu/sample_kopi_senja.png",
                new Object[][]{{"SMALL", 18000, true}, {"REGULAR", 22000, true}, {"LARGE", 26000, true}});

        addSeedProduct(2, 1, "Signature Coffee", "Caramel Macchiato",
                "Espresso, steamed milk lembut, foam tipis, dan saus karamel", 30, true,
                "assets/images/menu/sample_caramel.png",
                new Object[][]{{"SMALL", 24000, true}, {"REGULAR", 28000, true}, {"LARGE", 32000, true}});

        addSeedProduct(3, 1, "Signature Coffee", "Ice Americano Arabica",
                "Single origin Arabica Gayo segar tanpa gula", 50, true,
                "assets/images/menu/sample_americano.png",
                new Object[][]{{"SMALL", 15000, true}, {"REGULAR", 18000, true}, {"LARGE", 21000, true}});

        addSeedProduct(4, 2, "Non-Coffee & Tea", "Uji Matcha Latte",
                "Pure ceremonial grade matcha Jepang dengan fresh milk", 28, true,
                "assets/images/menu/sample_matcha.png",
                new Object[][]{{"SMALL", 22000, true}, {"REGULAR", 26000, true}, {"LARGE", 30000, true}});

        addSeedProduct(5, 2, "Non-Coffee & Tea", "Belgian Dark Chocolate",
                "Cokelat Belgia pekat disajikan dingin atau hangat", 0, false,
                "assets/images/menu/sample_choco.png",
                new Object[][]{{"SMALL", 21000, true}, {"REGULAR", 25000, true}, {"LARGE", 29000, false}});

        addSeedProduct(6, 2, "Non-Coffee & Tea", "Lychee Yakult Breeze",
                "Perpaduan teh melati, buah leci asli, dan Yakult dingin", 24, true,
                "assets/images/menu/sample_lychee.png",
                new Object[][]{{"REGULAR", 23000, true}, {"LARGE", 27000, true}});

        addSeedProduct(7, 3, "Main Course", "Nasi Goreng Kampung Spesial",
                "Nasi goreng rempah dengan ayam suwir, telur mata sapi, dan kerupuk", 18, true,
                "assets/images/menu/sample_nasgor.png",
                new Object[][]{{"REGULAR", 32000, true}});

        addSeedProduct(8, 3, "Main Course", "Chicken Katsu Curry Rice",
                "Nasi hangat dengan ayam katsu renyah dan saus kari Jepang", 16, true,
                "assets/images/menu/sample_katsu.png",
                new Object[][]{{"REGULAR", 35000, true}});

        addSeedProduct(9, 4, "Pastry & Snack", "Butter Croissant Artisan",
                "Croissant berlapis renyah dipanggang segar setiap pagi", 20, true,
                "assets/images/menu/sample_croissant.png",
                new Object[][]{{"REGULAR", 19000, true}});

        addSeedProduct(10, 4, "Pastry & Snack", "Truffle French Fries",
                "Kentang goreng crispy dengan taburan keju parmesan & minyak truffle", 8, false,
                "assets/images/menu/sample_fries.png",
                new Object[][]{{"REGULAR", 24000, true}});

        seedHistoricalOrders();
    }

    private void addSeedProduct(int id, int catId, String catName, String nama, String desc,
                                int stok, boolean avail, String img, Object[][] varSpecs) {
        Product p = new Product(id, catId, catName, nama, desc, stok, avail, img);
        List<ProductVariant> list = new ArrayList<>();
        for (Object[] spec : varSpecs) {
            list.add(new ProductVariant(nextVariantId(), id, (String) spec[0], (Integer) spec[1], (Boolean) spec[2]));
        }
        p.setVariants(list);
        products.add(p);
    }

    private void seedHistoricalOrders() {
        LocalDate today = LocalDate.now();
        String[] customers = {
            "Budi Santoso", "Siti Rahma", "Andi Wijaya", "Dewi Lestari", "Rizky Ramadhan",
            "Aulia Zahra", "Fajar Nugroho", "Intan Permata", "Bagas Saputra", "Maya Sari",
            "Dimas Aditya", "Putri Maharani", "Kevin Pratama", "Nabila Aisyah"
        };
        String[] payMethods = {"QRIS", "TUNAI", "DEBIT", "QRIS", "TUNAI"};

        int codeCounter = 1;
        for (int daysAgo = 9; daysAgo >= 0; daysAgo--) {
            LocalDate d = today.minusDays(daysAgo);
            int txPerDay = (daysAgo % 3 == 0) ? 4 : (daysAgo % 2 == 0 ? 3 : 2);

            for (int t = 0; t < txPerDay; t++) {
                int orderId = nextOrderId();
                boolean fromKiosk = (t % 2 == 0);
                String code = String.format("ORD-%s-%03d", d.toString().replace("-", ""), codeCounter++);

                User cashier = ((daysAgo + t) % 2 == 0) ? users.get(1) : users.get(2);
                String pay = payMethods[(daysAgo + t) % payMethods.length];
                LocalDateTime createdTime = LocalDateTime.of(d, LocalTime.of(9 + (t * 3), 12 + (t * 7)));

                Order o = new Order();
                o.setIdOrder(orderId);
                o.setKodeOrder(code);
                o.setNamaPelanggan(customers[(codeCounter + daysAgo) % customers.length]);
                o.setSumberOrder(fromKiosk ? "KIOSK" : "KASIR");
                o.setStatus((daysAgo == 0 && t == txPerDay - 1) ? "READY" : "COMPLETED");
                o.setMetodeBayar(pay);
                o.setIdKasir(cashier.getIdUser());
                o.setNamaKasir(cashier.getNamaLengkap());
                o.setCreatedAt(createdTime);
                o.setPaidAt(createdTime.plusMinutes(2));
                o.setUpdatedAt(createdTime.plusMinutes(5));

                List<OrderItem> itemList = new ArrayList<>();
                Product p1 = products.get((daysAgo + t) % 4);
                ProductVariant v1 = p1.getVariants().get((daysAgo + t) % p1.getVariants().size());

                Product p2 = products.get(6 + ((daysAgo + t) % 4));
                ProductVariant v2 = p2.getVariants().get(0);

                int qty1 = 1 + (t % 2);
                int qty2 = 1;

                itemList.add(new OrderItem(nextOrderItemId(), orderId, p1.getIdProduct(), v1.getIdVariant(),
                        p1.getNamaProduk(), v1.getUkuran(), v1.getHarga(), qty1,
                        fromKiosk ? "Less sugar, normal ice" : "Normal"));
                itemList.add(new OrderItem(nextOrderItemId(), orderId, p2.getIdProduct(), v2.getIdVariant(),
                        p2.getNamaProduk(), v2.getUkuran(), v2.getHarga(), qty2, "Hangat"));

                int total = 0;
                for (OrderItem item : itemList) {
                    total += item.getSubtotal();
                }
                o.setItems(itemList);
                o.setTotalHarga(total);

                if ("TUNAI".equals(pay)) {
                    int paid = ((total / 50000) + 1) * 50000;
                    o.setUangBayar(paid);
                    o.setUangKembalian(paid - total);
                } else {
                    o.setUangBayar(total);
                    o.setUangKembalian(0);
                }
                orders.add(o);
            }
        }

        // 2 Antrean UNPAID dari Kiosk (id_kasir = NULL, metode_bayar = NULL, paid_at = NULL)
        for (int k = 1; k <= 2; k++) {
            int orderId = nextOrderId();
            Order unpaid = new Order();
            unpaid.setIdOrder(orderId);
            unpaid.setKodeOrder(String.format("ORD-%s-%03d", today.toString().replace("-", ""), codeCounter++));
            unpaid.setNamaPelanggan(k == 1 ? "Habi (Meja 04)" : "Pelanggan Kiosk #2");
            unpaid.setSumberOrder("KIOSK");
            unpaid.setStatus("UNPAID");
            unpaid.setMetodeBayar(null);
            unpaid.setIdKasir(null);
            unpaid.setNamaKasir("-");
            unpaid.setCreatedAt(LocalDateTime.now().minusMinutes(18 - (k * 6L)));
            unpaid.setPaidAt(null);

            Product mainDrink = products.get(k - 1);
            ProductVariant vDrink = mainDrink.getVariants().get(mainDrink.getVariants().size() - 1); // LARGE
            Product snack = products.get(8);
            ProductVariant vSnack = snack.getVariants().get(0);

            List<OrderItem> items = new ArrayList<>();
            items.add(new OrderItem(nextOrderItemId(), orderId, mainDrink.getIdProduct(), vDrink.getIdVariant(),
                    mainDrink.getNamaProduk(), vDrink.getUkuran(), vDrink.getHarga(), 2, "Less ice, extra shot"));
            items.add(new OrderItem(nextOrderItemId(), orderId, snack.getIdProduct(), vSnack.getIdVariant(),
                    snack.getNamaProduk(), vSnack.getUkuran(), vSnack.getHarga(), 1, ""));

            int sum = 0;
            for (OrderItem it : items) {
                sum += it.getSubtotal();
            }
            unpaid.setItems(items);
            unpaid.setTotalHarga(sum);
            orders.add(unpaid);
        }

        // 1 Order CANCELLED
        int cancelId = nextOrderId();
        Order cancelled = new Order();
        cancelled.setIdOrder(cancelId);
        cancelled.setKodeOrder(String.format("ORD-%s-%03d", today.minusDays(1).toString().replace("-", ""), codeCounter));
        cancelled.setNamaPelanggan("Tamu Batal");
        cancelled.setSumberOrder("KIOSK");
        cancelled.setStatus("CANCELLED");
        cancelled.setMetodeBayar(null);
        cancelled.setIdKasir(null);
        cancelled.setNamaKasir("-");
        cancelled.setCreatedAt(LocalDateTime.of(today.minusDays(1), LocalTime.of(19, 30)));
        cancelled.setPaidAt(null);

        Product cp = products.get(2);
        ProductVariant cv = cp.getVariants().get(1);
        List<OrderItem> cancelItems = new ArrayList<>();
        cancelItems.add(new OrderItem(nextOrderItemId(), cancelId, cp.getIdProduct(), cv.getIdVariant(),
                cp.getNamaProduk(), cv.getUkuran(), cv.getHarga(), 1, ""));
        cancelled.setItems(cancelItems);
        cancelled.setTotalHarga(cv.getHarga());
        orders.add(cancelled);
    }

    public static void ensureSampleMenuImages() {
        AppConfig.ensureDirectories();
        createSampleCard("sample_kopi_senja.png", "FORE AREN", "Coffee", new Color(41, 31, 30), new Color(96, 70, 56));
        createSampleCard("sample_caramel.png", "MACCHIATO", "Caramel", new Color(48, 86, 29), new Color(116, 146, 68));
        createSampleCard("sample_americano.png", "AMERICANO", "Arabica", new Color(13, 69, 92), new Color(36, 114, 142));
        createSampleCard("sample_matcha.png", "UJI MATCHA", "Latte", new Color(19, 86, 33), new Color(47, 112, 32));
        createSampleCard("sample_choco.png", "DARK CHOCO", "Belgian", new Color(41, 31, 30), new Color(89, 58, 52));
        createSampleCard("sample_lychee.png", "LYCHEE TEA", "Breeze", new Color(13, 69, 92), new Color(47, 112, 32));
        createSampleCard("sample_nasgor.png", "NASI GORENG", "Spesial", new Color(48, 86, 29), new Color(41, 31, 30));
        createSampleCard("sample_katsu.png", "KATSU CURRY", "Main", new Color(19, 86, 33), new Color(13, 69, 92));
        createSampleCard("sample_croissant.png", "CROISSANT", "Artisan", new Color(41, 31, 30), new Color(48, 86, 29));
        createSampleCard("sample_fries.png", "TRUFFLE FRIES", "Snack", new Color(47, 112, 32), new Color(13, 69, 92));
    }

    private static void createSampleCard(String fileName, String title, String tag, Color c1, Color c2) {
        File out = new File(AppConfig.IMAGE_STORAGE_DIR, fileName);
        if (out.exists()) {
            return;
        }
        int w = 240;
        int h = 180;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));

        g2.setColor(new Color(255, 255, 255, 32));
        g2.fillOval(w - 95, -25, 120, 120);
        g2.fillOval(-30, h - 85, 110, 110);

        g2.setColor(new Color(255, 255, 255, 52));
        g2.fillRoundRect(18, 18, 86, 24, 12, 12);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.drawString(tag.toUpperCase(), 28, 34);

        g2.setColor(new Color(255, 255, 255, 220));
        g2.fillRoundRect(w / 2 - 26, 56, 52, 46, 14, 14);
        g2.drawRoundRect(w / 2 + 20, 65, 14, 24, 10, 10);
        g2.fillRoundRect(w / 2 - 36, 106, 72, 6, 6, 6);

        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(title)) / 2;
        g2.drawString(title, Math.max(12, tx), 146);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(255, 255, 255, 200));
        String brand = AppConfig.BRAND_NAME;
        int bx = (w - g2.getFontMetrics().stringWidth(brand)) / 2;
        g2.drawString(brand, bx, 164);

        g2.dispose();
        try {
            ImageIO.write(img, "png", out);
        } catch (IOException ignored) {
        }
    }
}
