package data;

import data.GUI.*;
import java.awt.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.swing.*;

/**
 * BỘ KIỂM THỬ HIỆU NĂNG NÂNG CẤP (GUI E2E TRÊN EDT + JAVA MULTI-THREADED JDBC HARNESS).
 *
 * - Tương thích 100% với mã nguồn hiện tại của dự án (package data.GUI, BCrypt, KhachHangGUI/BaseTableGUI,
 *   CustomDialog, BookingSuccessDialog, CheckoutConfirmDialog).
 * - Không chỉnh sửa bất kỳ phương thức nghiệp vụ nào trong src/.
 * - Xuất đầy đủ log thô từng mẫu đo (raw_samples_log.csv, phase_runs.csv, case_runs.csv, fixture.txt)
 *   để kiểm chứng độc lập bằng summarize.py.
 */
public class HotelPerf {

    // =========================================================================
    // 1. VÙNG CẤU HÌNH DỄ CHỈNH SỬA (THEO THIẾT KẾ MỤC 2.6 TRONG BÁO CÁO WORD)
    // =========================================================================

    /** Chế độ chạy nhanh (chỉ rút gọn thời gian giữ tải JDBC khi chạy thử nghiệm với -Dhotel.quick=true). */
    public static final boolean QUICK_MODE = Boolean.getBoolean("hotel.quick");

    /** Số lượt đo cho nhóm Thời gian phản hồi PERF-01 .. PERF-07 (Mục 2.6.5: 30 lần/ca). */
    public static final int SAMPLES_RESPONSE = Integer.getInteger("hotel.samples.response", 30);

    /** Số thao tác tìm kiếm liên tiếp cho PERF-17 (Mục 2.6.9: 100 thao tác). */
    public static final int SAMPLES_SEARCH_STABILITY = Integer.getInteger("hotel.samples.perf17", 100);

    /** Số cặp Đăng nhập + Đăng xuất xen kẽ cho PERF-18 (50 cặp = 100 thao tác). */
    public static final int PAIRS_LOGIN_LOGOUT = Integer.getInteger("hotel.pairs.perf18", 50);

    /** Số cặp Thuê phòng + Trả phòng/Thanh toán liên tiếp cho PERF-20 (50 cặp = 100 giao dịch). */
    public static final int PAIRS_RENT_CHECKOUT = Integer.getInteger("hotel.pairs.perf20", 50);

    /** Tổng số bản ghi khách hàng tối thiểu trong CSDL (Mục 2.6.4: 1.000 bản ghi). */
    public static final int MIN_CUSTOMERS = Integer.getInteger("hotel.min.customers", 1000);

    /** Các mức luồng JDBC đồng thời (Mục 2.6.6 -> 2.6.9). */
    public static final int THREADS_NORMAL = 5;
    public static final int THREADS_HIGH   = 10;
    public static final int THREADS_MAX    = 50;
    public static final int[] STRESS_STEPS = {5, 10, 20, 50};

    /** Thời gian chờ tối đa cho một điểm kết thúc GUI (ms). */
    public static final long GUI_TIMEOUT_MS = 120_000L;

    // =========================================================================
    // 2. TRẠNG THÁI PHIÊN CHẠY & NHẬT KÝ MẪU ĐO
    // =========================================================================

    static String appUser = env("HOTEL_APP_USER");
    static String appPass = env("HOTEL_APP_PASSWORD");

    // RUN dài 4 ký tự để mọi mã sinh ra (VD: KA1B20001 = 9 ký tự, PA1B2001 = 8 ký tự) luôn <= VARCHAR(10)
    static final String RUN = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
    static final AtomicLong SEQ = new AtomicLong();
    static final DateTimeFormatter TS = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    static final String ABSENT = "Z_NO_" + RUN + "_";

    static PrintWriter raw, runs, phaseRuns;
    static Path out;
    static int roomNo;
    static String kh, nv, goods;
    static final List<String> searchKeys = new CopyOnWriteArrayList<>();
    static int searchIndex;
    static final Set<String> shots = new HashSet<>();

    static String env(String key) {
        return System.getenv().getOrDefault(key, "").trim();
    }

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    /** Điều phối tác vụ lên Swing Event Dispatch Thread (EDT) từ luồng điều phối bên ngoài. */
    static <T> T edt(Callable<T> call) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return call.call();
        FutureTask<T> f = new FutureTask<>(call);
        SwingUtilities.invokeLater(f);
        return f.get(GUI_TIMEOUT_MS, TimeUnit.MILLISECONDS);
    }

    /** Truy xuất thuộc tính qua reflection hỗ trợ cả lớp con kế thừa (ví dụ KhachHangGUI -> BaseTableGUI). */
    static Field findField(Class<?> cls, String name) throws NoSuchFieldException {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(cls.getName() + "." + name);
    }

    static Object field(Object o, String n) throws Exception {
        return findField(o.getClass(), n).get(o);
    }

    static <T> T get(Object o, String n, Class<T> type) throws Exception {
        return type.cast(field(o, n));
    }

    static List<Component> components(Component c) {
        List<Component> a = new ArrayList<>();
        if (c == null) return a;
        a.add(c);
        if (c instanceof Container k) {
            for (Component ch : k.getComponents()) {
                a.addAll(components(ch));
            }
        }
        return a;
    }

    static AbstractButton button(Container c, String text) {
        return components(c).stream()
                .filter(x -> x instanceof AbstractButton)
                .map(x -> (AbstractButton) x)
                .filter(x -> x.getText() != null && x.getText().contains(text) && x.isShowing())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy nút giao diện: " + text));
    }

    static <T extends Window> T window(Class<T> t) {
        for (Window w : Window.getWindows()) {
            if (t.isInstance(w) && w.isShowing()) return t.cast(w);
        }
        return null;
    }

    static void waitFor(Callable<Boolean> f) throws Exception {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(GUI_TIMEOUT_MS);
        while (!edt(f)) {
            if (System.nanoTime() > end) throw new TimeoutException("Quá thời gian chờ phản hồi giao diện (GUI endpoint timeout)");
            Thread.sleep(5);
        }
    }

    static void paint(JComponent c) {
        if (c != null && c.isShowing()) {
            c.paintImmediately(c.getVisibleRect());
        }
        Toolkit.getDefaultToolkit().sync();
    }

    static void dispose(Window w) throws Exception {
        if (w != null) {
            edt(() -> {
                if (w instanceof MenuGUI) {
                    javax.swing.Timer t = (javax.swing.Timer) field(w, "marqueeTimer");
                    if (t != null) t.stop();
                }
                w.dispose();
                return null;
            });
        }
    }

    static void clean() throws Exception {
        edt(() -> {
            for (Window w : Window.getWindows()) {
                if (w.isDisplayable()) {
                    if (w instanceof MenuGUI) {
                        try {
                            javax.swing.Timer t = (javax.swing.Timer) field(w, "marqueeTimer");
                            if (t != null) t.stop();
                        } catch (Exception ignored) {
                        }
                    }
                    w.dispose();
                }
            }
            return null;
        });
    }

    /**
     * Tùy chọn chặn mở 110 tab trình duyệt ngoài khi TraPhongGUI gọi Desktop.getDesktop().browse(...)
     * (vẫn giữ nguyên 100% bước dựng HTML và lưu file hóa đơn ra đĩa). Có thể tắt bằng -Dhotel.nobrowser=false.
     */
    static void installNoOpBrowserIfRequested() {
        if (!Boolean.parseBoolean(System.getProperty("hotel.nobrowser", "true"))) return;
        try {
            if (!Desktop.isDesktopSupported()) return;
            Desktop desktop = Desktop.getDesktop();
            Field peerField = Desktop.class.getDeclaredField("peer");
            peerField.setAccessible(true);
            Object realPeer = peerField.get(desktop);
            Class<?> peerIface = Class.forName("java.awt.peer.DesktopPeer");
            Object proxyPeer = Proxy.newProxyInstance(
                    peerIface.getClassLoader(),
                    new Class<?>[]{peerIface},
                    (proxy, method, mArgs) -> {
                        if ("browse".equals(method.getName())) return null;
                        if ("isSupported".equals(method.getName())) return Boolean.TRUE;
                        return realPeer != null ? method.invoke(realPeer, mArgs) : null;
                    }
            );
            peerField.set(desktop, proxyPeer);
        } catch (Throwable ignored) {
        }
    }

    static Connection con() {
        return quanlynhanghi_khachsan.getConnection();
    }

    static void update(String sql, Object... v) throws Exception {
        try (Connection c = con(); PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, v);
            p.executeUpdate();
        }
    }

    static Object scalar(String sql, Object... v) throws Exception {
        try (Connection c = con(); PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, v);
            try (ResultSet r = p.executeQuery()) {
                check(r.next(), "Truy vấn không trả về dòng dữ liệu nào: " + sql);
                return r.getObject(1);
            }
        }
    }

    static void bind(PreparedStatement p, Object... v) throws SQLException {
        for (int i = 0; i < v.length; i++) {
            p.setObject(i + 1, v[i]);
        }
    }

    static long num(String s, Object... v) throws Exception {
        return ((Number) scalar(s, v)).longValue();
    }

    static String str(String s, Object... v) throws Exception {
        return String.valueOf(scalar(s, v));
    }

    static String csv(Object s) {
        return "\"" + String.valueOf(s).replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\"";
    }

    static String redactSecrets(String text) {
        if (text == null) return "";
        String res = text;
        if (!appPass.isEmpty()) res = res.replace(appPass, "[redacted]");
        String dbPass = env("HOTEL_DB_PASSWORD");
        if (!dbPass.isEmpty()) res = res.replace(dbPass, "[redacted]");
        return res;
    }

    // =========================================================================
    // 3. CẤU TRÚC MẪU ĐO THÔ (RAW SAMPLE) & GHI LOG CSV
    // =========================================================================

    static class Sample {
        final String tc, phase, layer, startPoint, endPoint;
        final long seq;
        long start, stop;
        Instant a, b;
        String error = "";
        boolean ok;

        Sample(String tc, String phase, String layer, String startPoint, String endPoint) {
            this.tc = tc;
            this.phase = phase;
            this.layer = layer;
            this.startPoint = startPoint;
            this.endPoint = endPoint;
            this.seq = SEQ.incrementAndGet();
        }

        void begin() {
            a = Instant.now();
            start = System.nanoTime();
        }

        void end() {
            stop = System.nanoTime();
            b = Instant.now();
        }

        void fail(Throwable e) {
            Throwable root = (e instanceof InvocationTargetException && e.getCause() != null) ? e.getCause() : e;
            error = redactSecrets(root.getClass().getSimpleName() + ": " + Objects.toString(root.getMessage(), ""));
        }

        synchronized void write() {
            if (a == null) begin();
            if (b == null) end();
            synchronized (raw) {
                raw.println(String.join(",",
                        csv(tc),
                        csv(phase),
                        csv(layer),
                        "" + seq,
                        csv(Thread.currentThread().getName()),
                        csv(TS.format(a)),
                        csv(TS.format(b)),
                        String.format(Locale.ROOT, "%.6f", (stop - start) / 1e6),
                        "" + ok,
                        csv(startPoint),
                        csv(endPoint),
                        csv(error)
                ));
                if (seq % 500 == 0 || "GUI".equals(layer)) {
                    raw.flush();
                }
            }
        }
    }

    static void screenshot(String tc, String phase) {
        if (!Boolean.getBoolean("hotel.screenshots")) return;
        if (!shots.add(tc + "_" + phase)) return;
        try {
            Path d = out.resolve("screenshots");
            Files.createDirectories(d);
            java.awt.image.BufferedImage image = new Robot().createScreenCapture(
                    new Rectangle(Toolkit.getDefaultToolkit().getScreenSize()));
            javax.imageio.ImageIO.write(image, "png", d.resolve(tc + "_" + phase + ".png").toFile());
        } catch (Exception ignored) {
        }
    }

    interface CheckedWork {
        void run(Sample s) throws Exception;
    }

    static void measure(String tc, String phase, String layer, String start, String end, CheckedWork work) throws Exception {
        Sample s = new Sample(tc, phase, layer, start, end);
        try {
            work.run(s);
            s.ok = true;
        } catch (Throwable e) {
            s.fail(e);
            throw (e instanceof Exception ex) ? ex : new Exception(e);
        } finally {
            s.write();
            if ("GUI".equals(layer) && !"invalid_login".equals(phase) && !"logout".equals(phase)) {
                screenshot(tc, phase);
            }
        }
    }

    // =========================================================================
    // 4. BỘ TỰ ĐỘNG XỬ LÝ HỘP THOẠI MODAL TRÊN EDT (20ms)
    //    Hỗ trợ đầy đủ: BookingSuccessDialog, CheckoutConfirmDialog, CustomDialog & JOptionPane
    // =========================================================================

    static class Dialogs implements AutoCloseable {
        final javax.swing.Timer timer;
        final List<String> seen = new CopyOnWriteArrayList<>();
        final List<String> errors = new CopyOnWriteArrayList<>();
        final Set<Window> handled = Collections.newSetFromMap(new IdentityHashMap<>());

        Dialogs() throws Exception {
            timer = edt(() -> {
                javax.swing.Timer t = new javax.swing.Timer(20, e -> scan());
                t.start();
                return t;
            });
        }

        static String extractDialogText(Container d) {
            StringBuilder sb = new StringBuilder();
            for (Component c : components(d)) {
                if (c instanceof JLabel lbl && lbl.getText() != null && !lbl.getText().isBlank()) {
                    String plain = lbl.getText().replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
                    if (!plain.isEmpty()) {
                        if (sb.length() > 0) sb.append(" | ");
                        sb.append(plain);
                    }
                }
            }
            return sb.toString();
        }

        static boolean clickDialogButton(Container d, String... labels) {
            for (String target : labels) {
                for (Component c : components(d)) {
                    if (c instanceof AbstractButton b && b.getText() != null) {
                        String bt = b.getText().trim();
                        if (bt.equalsIgnoreCase(target) || bt.contains(target)) {
                            b.doClick(0);
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        void scan() {
            for (Window w : Window.getWindows()) {
                if (!(w instanceof JDialog d) || !d.isShowing() || handled.contains(d)) continue;

                // Bỏ qua hộp thoại chọn hàng hóa vì được thao tác riêng trong chooseGoods()
                if ("Chọn hàng hóa sử dụng".equals(d.getTitle())) continue;

                handled.add(d);
                String text = extractDialogText(d);

                if (d instanceof BookingSuccessDialog) {
                    seen.add("BookingSuccessDialog: " + text);
                    if (!clickDialogButton(d, "OK")) d.dispose();
                    continue;
                }

                if (d instanceof CheckoutConfirmDialog) {
                    seen.add("CheckoutConfirmDialog: " + text);
                    if (!clickDialogButton(d, "Yes")) d.dispose();
                    continue;
                }

                if (d instanceof CustomDialog) {
                    if (text.contains("Xác nhận đăng xuất")) {
                        seen.add("CustomDialog[Logout]: " + text);
                        if (!clickDialogButton(d, "Yes")) d.dispose();
                    } else if (text.contains("Thành Công")
                            || text.contains("Thanh toán và trả phòng thành công")
                            || text.contains("Xuất Hóa Đơn")
                            || text.contains("Đã mở giao diện hóa đơn")
                            || text.contains("Cập nhật CSDL")) {
                        seen.add("CustomDialog[Success]: " + text);
                        if (!clickDialogButton(d, "OK")) d.dispose();
                    } else {
                        errors.add("CustomDialog[Error]: " + text);
                        if (!clickDialogButton(d, "OK", "No")) d.dispose();
                    }
                    continue;
                }

                // Fallback cho JOptionPane tiêu chuẩn (nếu có)
                boolean foundOptionPane = false;
                for (Component c : components(d)) {
                    if (c instanceof JOptionPane p) {
                        foundOptionPane = true;
                        String title = Objects.toString(d.getTitle(), "");
                        String msg = Objects.toString(p.getMessage(), "");
                        seen.add(title + ": " + msg);
                        if (title.contains("Xác Nhận") || title.contains("Xác nhận")) {
                            p.setValue(JOptionPane.YES_OPTION);
                        } else if (title.contains("Thành Công") || title.contains("Xuất Hóa Đơn") || title.contains("Thông báo")) {
                            p.setValue(JOptionPane.OK_OPTION);
                        } else {
                            errors.add(title + ": " + msg);
                            p.setValue(JOptionPane.CLOSED_OPTION);
                        }
                        d.dispose();
                        break;
                    }
                }
                if (!foundOptionPane) {
                    errors.add("UnrecognizedDialog[" + d.getClass().getSimpleName() + "]: " + text);
                    d.dispose();
                }
            }
        }

        @Override
        public void close() throws Exception {
            edt(() -> {
                timer.stop();
                return null;
            });
        }

        void valid() {
            check(errors.isEmpty(), "Xuất hiện hộp thoại lỗi ngoài dự kiến: " + errors);
        }

        boolean contains(String fragment) {
            return seen.stream().anyMatch(x -> x.contains(fragment));
        }
    }

    // =========================================================================
    // 5. CHUẨN BỊ DỮ LIỆU THỬ NGHIỆM (FIXTURE) TRONG CSDL *_test
    // =========================================================================

    static boolean verifyPasswordCompat(String rawPassword, String storedPassword) {
        if (storedPassword == null) return false;
        String s = storedPassword.trim();
        if (s.matches("^\\$2[aby]\\$(0[4-9]|[12][0-9]|30)\\$.{53}$")) {
            return BCrypt.checkpw(rawPassword, s);
        }
        return rawPassword.equals(s);
    }

    static void fixture() throws Exception {
        nv = str("SELECT TOP 1 MaNhanVien FROM dbo.NhanVien ORDER BY MaNhanVien");

        // Nếu người dùng không truyền HOTEL_APP_USER, tự khởi tạo tài khoản ADMIN chuẩn BCrypt cost-12 trong DB _test
        if (appUser.isBlank() || appPass.isBlank()) {
            appUser = "perf_admin";
            appPass = "Perf@2026";
            String hash = BCrypt.hashpw(appPass, BCrypt.gensalt(12));
            if (num("SELECT COUNT(*) FROM dbo.TaiKhoan WHERE username=?", appUser) == 0) {
                update("INSERT INTO dbo.TaiKhoan(username, password, role, MaNhanVien) VALUES (?, ?, N'ADMIN', ?)",
                        appUser, hash, nv);
            } else {
                update("UPDATE dbo.TaiKhoan SET password=?, role=N'ADMIN', MaNhanVien=? WHERE username=?",
                        hash, nv, appUser);
            }
        } else {
            // Xác minh tài khoản người dùng truyền vào (hỗ trợ cả BCrypt lẫn mật khẩu thuần)
            check(num("SELECT COUNT(*) FROM dbo.TaiKhoan WHERE username=?", appUser) == 1,
                    "Không tìm thấy tài khoản ứng dụng: " + appUser);
            String storedPass = str("SELECT password FROM dbo.TaiKhoan WHERE username=?", appUser);
            String role = str("SELECT role FROM dbo.TaiKhoan WHERE username=?", appUser);
            check("ADMIN".equalsIgnoreCase(role.trim()) && verifyPasswordCompat(appPass, storedPass),
                    "Tài khoản HOTEL_APP_USER phải có quyền ADMIN và mật khẩu hợp lệ (BCrypt/Plain).");
        }

        goods = "H" + RUN + "01"; // 7 ký tự <= VARCHAR(10)
        int existingCount = (int) num("SELECT COUNT(*) FROM dbo.KhachHang");
        int toAdd = Math.max(30, MIN_CUSTOMERS - existingCount);

        boolean hasTenKh = num(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA='dbo' AND TABLE_NAME='KhachHang' AND COLUMN_NAME='TenKhachHang'") > 0;

        String insertKhSql = hasTenKh
                ? "INSERT INTO dbo.KhachHang(MaKhachHang, TenKhachHang, HoTen, Email, SoDienThoai, CanCuocCongDan) VALUES (?, ?, ?, ?, ?, ?)"
                : "INSERT INTO dbo.KhachHang(MaKhachHang, HoTen, Email, SoDienThoai, CanCuocCongDan) VALUES (?, ?, ?, ?, ?)";

        try (Connection c = con(); PreparedStatement p = c.prepareStatement(insertKhSql)) {
            for (int i = 1; i <= toAdd; i++) {
                String id = "K" + RUN + String.format("%04d", i); // 9 ký tự <= VARCHAR(10)
                searchKeys.add(id);
                String sdt = String.format("0977%06d", i);
                String cccd = String.format("099800%06d", i);
                if (hasTenKh) {
                    bind(p, id, "test_" + id, "Khách kiểm thử hiệu năng " + id, id.toLowerCase(Locale.ROOT) + "@perf.test", sdt, cccd);
                } else {
                    bind(p, id, "Khách kiểm thử hiệu năng " + id, id.toLowerCase(Locale.ROOT) + "@perf.test", sdt, cccd);
                }
                p.addBatch();
                if (i % 250 == 0) p.executeBatch();
            }
            p.executeBatch();
        }

        // Bổ sung thêm các mã khách hàng hiện có vào danh sách khóa tìm kiếm để xoay vòng đủ >= 1.000 mã
        try (Connection c = con();
             PreparedStatement p = c.prepareStatement("SELECT MaKhachHang FROM dbo.KhachHang ORDER BY MaKhachHang");
             ResultSet rs = p.executeQuery()) {
            Set<String> seenIds = new HashSet<>(searchKeys);
            while (rs.next() && searchKeys.size() < MIN_CUSTOMERS) {
                String id = rs.getString(1);
                if (id != null && !id.isBlank() && seenIds.add(id.trim())) {
                    searchKeys.add(id.trim());
                }
            }
        }

        kh = searchKeys.get(0);
        int enoughStock = Math.max(2000, (SAMPLES_RESPONSE + PAIRS_RENT_CHECKOUT) * 5);
        update("INSERT INTO dbo.HangHoa(MaHangHoa, TenHangHoa, SoLuong, DonGiaNhap, DonGiaBan, DonViTinh) VALUES (?, ?, ?, 7000, 15000, N'Chai')",
                goods, "Nước khoáng Perf " + RUN, enoughStock);

        // Khởi tạo trước schema phụ để không phát sinh DDL lần đầu giữa phép đo
        try (Connection c = con()) {
            PhieuThue.ensureChiTietSchema(c);
            HoaDon.ensureHoaDonSchema(c);
        }

        long totalCustomersNow = num("SELECT COUNT(*) FROM dbo.KhachHang");
        Files.writeString(out.resolve("fixture.txt"),
                "run=" + RUN + "\n"
                        + "database=" + env("HOTEL_TEST_DB") + "\n"
                        + "quick_mode=" + QUICK_MODE + "\n"
                        + "app_user=" + appUser + "\n"
                        + "customers=" + totalCustomersNow + "\n"
                        + "search_pool_size=" + searchKeys.size() + "\n"
                        + "customer_key=" + kh + "\n"
                        + "employee_key=" + nv + "\n"
                        + "room_prefix=P" + RUN + "\n"
                        + "goods=" + goods + "\n",
                StandardCharsets.UTF_8);
    }

    // =========================================================================
    // 6. KỊCH BẢN ĐO HIỆU NĂNG GIAO DIỆN SWING THẬT TRÊN EDT (GUI E2E)
    // =========================================================================

    static MenuGUI login(String tc, boolean correct, boolean log) throws Exception {
        LoginForm f = edt(LoginForm::new);
        edt(() -> {
            get(f, "txtUsername", JTextField.class).setText(appUser);
            get(f, "txtPassword", JPasswordField.class).setText(correct ? appPass : "SAI_MK_" + RUN);
            get(f, "txtCaptcha", JTextField.class).setText((String) field(f, "captchaCode"));
            return null;
        });

        CheckedWork task = s -> {
            s.begin();
            edt(() -> {
                get(f, "btnLogin", JButton.class).doClick(0);
                return null;
            });
            if (correct) {
                waitFor(() -> window(MenuGUI.class) != null && window(MenuGUI.class).isShowing() && !f.isShowing());
                edt(() -> {
                    paint(window(MenuGUI.class).getRootPane());
                    return null;
                });
            } else {
                waitFor(() -> "Sai tên đăng nhập hoặc mật khẩu!".equals(get(f, "statusLabel", JLabel.class).getText()));
                edt(() -> {
                    paint(get(f, "statusLabel", JLabel.class));
                    return null;
                });
            }
            s.end();
        };

        if (log) {
            measure(tc,
                    correct ? "login" : "invalid_login",
                    "GUI",
                    "before EDT click btnLogin on LoginForm",
                    correct ? "MenuGUI showing (after SwingWorker + 600ms Timer), LoginForm closed, Swing paint flush"
                            : "statusLabel error message rendered on LoginForm, Swing paint flush",
                    task);
        } else {
            task.run(new Sample(tc, "setup", "GUI", "", ""));
        }

        if (!correct) {
            dispose(f);
            return null;
        }
        return edt(() -> window(MenuGUI.class));
    }

    static void logout(MenuGUI m, String tc) throws Exception {
        try (Dialogs d = new Dialogs()) {
            measure(tc, "logout", "GUI",
                    "before EDT click ĐĂNG XUẤT on MenuGUI",
                    "CustomDialog confirmed, new LoginForm showing, old MenuGUI closed, Swing paint flush",
                    s -> {
                        s.begin();
                        edt(() -> {
                            button(m, "ĐĂNG XUẤT").doClick(0);
                            return null;
                        });
                        waitFor(() -> window(LoginForm.class) != null && window(LoginForm.class).isShowing() && !m.isShowing());
                        edt(() -> {
                            paint(window(LoginForm.class).getRootPane());
                            return null;
                        });
                        s.end();
                        d.valid();
                    });
        } finally {
            dispose(m);
            dispose(edt(() -> window(LoginForm.class)));
        }
    }

    static QuanLyGUI openCustomerManagementWindow() throws Exception {
        QuanLyGUI q = edt(() -> new QuanLyGUI("ADMIN"));
        edt(() -> {
            button(q, "Khách Hàng").doClick(0);
            return null;
        });
        edt(() -> null);
        int modelRows = edt(() -> {
            BaseTableGUI khPanel = getCustomerTablePanel(q);
            return get(khPanel, "table", JTable.class).getModel().getRowCount();
        });
        check(modelRows >= MIN_CUSTOMERS, "Bảng KhachHang trên GUI cần tối thiểu " + MIN_CUSTOMERS + " dòng, thực tế: " + modelRows);
        return q;
    }

    static BaseTableGUI getCustomerTablePanel(QuanLyGUI q) throws Exception {
        Map<?, ?> cache = (Map<?, ?>) field(q, "tableGuiCache");
        Object panel = cache.get("KhachHang");
        check(panel instanceof BaseTableGUI, "Chưa nạp được KhachHangGUI trong QuanLyGUI");
        return (BaseTableGUI) panel;
    }

    static void search(QuanLyGUI q, String tc, boolean exists) throws Exception {
        String term = exists
                ? searchKeys.get((searchIndex++) % searchKeys.size())
                : ABSENT + (++searchIndex);

        BaseTableGUI khPanel = edt(() -> getCustomerTablePanel(q));
        edt(() -> {
            get(khPanel, "searchField", JTextField.class).setText("");
            return null;
        });

        measure(tc,
                exists ? "found" : "not_found",
                "GUI",
                "before searchField.setText on KhachHangGUI (EDT)",
                "TableRowSorter filtered >=1000 rows, JTable row count verified, paintImmediately + Toolkit.sync",
                s -> {
                    s.begin();
                    edt(() -> {
                        get(khPanel, "searchField", JTextField.class).setText(term);
                        JTable t = get(khPanel, "table", JTable.class);
                        int expectedRows = exists ? 1 : 0;
                        check(t.getRowCount() == expectedRows,
                                "Số dòng lọc JTable không khớp cho '" + term + "': nhận " + t.getRowCount() + ", kỳ vọng " + expectedRows);
                        if (exists) {
                            int pkViewCol = t.convertColumnIndexToView(0);
                            String cellVal = Objects.toString(t.getValueAt(0, pkViewCol), "").trim();
                            check(cellVal.equalsIgnoreCase(term), "Sai mã khách hàng dòng đầu: " + cellVal + " != " + term);
                        }
                        paint(t);
                        return null;
                    });
                    s.end();
                });
    }

    static String newRoom() throws Exception {
        String room = "P" + RUN + String.format("%03d", ++roomNo); // 8 ký tự <= VARCHAR(10)
        update("INSERT INTO dbo.Phong(MaPhong, LoaiPhong, TinhTrang, GiaPhong, TenPhong, SoNguoiToiDa) VALUES (?, N'Single', N'Trống', 500000, ?, 2)",
                room, "Phòng Perf " + room);
        return room;
    }

    static String rent(String tc, boolean log, long depositVnd) throws Exception {
        String room = newRoom();
        ThuePhongGUI f = edt(() -> {
            ThuePhongGUI x = new ThuePhongGUI("ADMIN");
            x.setVisible(true);
            return x;
        });
        try {
            edt(() -> {
                JTextField txtKh = get(f, "txtMaKH", JTextField.class);
                txtKh.setForeground(Color.BLACK);
                txtKh.setText(kh);
                get(f, "cbMaNhanVien", JComboBox.class).setSelectedItem(nv);
                get(f, "txtSoNguoi", JTextField.class).setText("1");
                get(f, "txtTienCoc", JTextField.class).setText(String.valueOf(depositVnd));
                Map<?, ?> map = (Map<?, ?>) field(f, "nutPhongMap");
                JToggleButton b = (JToggleButton) map.get(room);
                check(b != null && b.isEnabled(), "Không tìm thấy nút chọn phòng trống trên ThuePhongGUI: " + room);
                b.doClick(0);
                return null;
            });

            try (Dialogs d = new Dialogs()) {
                CheckedWork work = s -> {
                    s.begin();
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    edt(() -> null);
                    edt(() -> {
                        paint(f.getRootPane());
                        return null;
                    });
                    s.end();

                    d.valid();
                    check(d.contains("Nhận/thuê phòng thành công"), "Không ghi nhận được BookingSuccessDialog thành công");
                    check(num("SELECT COUNT(*) FROM dbo.PhieuThue WHERE MaPhong=? AND TrangThai=N'DANG_THUE'", room) == 1,
                            "Phiếu thuê không ở trạng thái DANG_THUE cho phòng " + room);
                    check(num("SELECT COUNT(*) FROM dbo.HoaDon WHERE MaPhong=? AND TrangThaiThanhToan=N'CHUA_THANH_TOAN'", room) == 1,
                            "Chưa tạo hóa đơn tạm CHUA_THANH_TOAN cho phòng " + room);
                    check(Phong.isDangThue(str("SELECT TinhTrang FROM dbo.Phong WHERE MaPhong=?", room)),
                            "Trạng thái phòng sau thuê không phải Đang thuê: " + room);
                };

                if (log) {
                    measure(tc, "rent", "GUI",
                            "before EDT click Xác Nhận Thuê Phòng on ThuePhongGUI",
                            "BookingSuccessDialog closed, form reset & loadPhong completed, Swing paint flush (DB verified after clock stop)",
                            work);
                } else {
                    work.run(new Sample(tc, "setup", "GUI", "", ""));
                }
            }
            return str("SELECT MaHoaDon FROM dbo.HoaDon WHERE MaPhong=? AND TrangThaiThanhToan=N'CHUA_THANH_TOAN'", room);
        } finally {
            dispose(f);
        }
    }

    static void chooseGoods(TraPhongGUI f) throws Exception {
        FutureTask<Void> click = new FutureTask<>(() -> {
            button(f, "Thêm hàng").doClick(0);
            return null;
        });
        SwingUtilities.invokeLater(click);

        waitFor(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog d && d.isShowing() && "Chọn hàng hóa sử dụng".equals(d.getTitle())) {
                    return true;
                }
            }
            return false;
        });

        edt(() -> {
            JDialog d = null;
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog x && x.isShowing() && "Chọn hàng hóa sử dụng".equals(x.getTitle())) {
                    d = x;
                    break;
                }
            }
            check(d != null, "Không tìm thấy hộp thoại Chọn hàng hóa sử dụng");
            JTable table = null;
            JSpinner spinner = null;
            for (Component c : components(d)) {
                if (c instanceof JTable t) table = t;
                if (c instanceof JSpinner p) spinner = p;
            }
            check(table != null && spinner != null, "Thiếu bảng hoặc ô số lượng trên hộp thoại hàng hóa");
            int row = -1;
            for (int i = 0; i < table.getRowCount(); i++) {
                if (goods.equals(String.valueOf(table.getValueAt(i, 0)).trim())) {
                    row = i;
                    break;
                }
            }
            check(row >= 0, "Không thấy mã hàng thử nghiệm trên hộp thoại: " + goods);
            table.setRowSelectionInterval(row, row);
            spinner.setValue(2);
            button(d, "Thêm vào hóa đơn").doClick(0);
            return null;
        });
        click.get(GUI_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        edt(() -> null);
    }

    static void checkout(String tc, String bill, boolean withGoods) throws Exception {
        long stockBefore = num("SELECT SoLuong FROM dbo.HangHoa WHERE MaHangHoa=?", goods);
        TraPhongGUI f = edt(() -> {
            TraPhongGUI x = new TraPhongGUI("ADMIN");
            x.setVisible(true);
            return x;
        });
        try {
            edt(() -> {
                JComboBox<?> cbHD = get(f, "cbHoaDon", JComboBox.class);
                cbHD.setSelectedItem(bill);
                Component ed = cbHD.getEditor().getEditorComponent();
                if (ed instanceof JTextField tf) {
                    tf.setText(bill);
                }
                get(f, "cbMaNhanVien", JComboBox.class).setSelectedItem(nv);
                return null;
            });
            // Chờ invokeLater của goiYHoaDonTheoText / loadChiTietHoaDon hoàn tất trước khi chọn hàng hóa
            edt(() -> null);
            edt(() -> null);

            if (withGoods) {
                chooseGoods(f);
            }

            try (Dialogs d = new Dialogs()) {
                measure(tc,
                        withGoods ? "checkout_goods" : "checkout_no_goods",
                        "GUI",
                        "before EDT click Thanh Toán & Xuất Hóa Đơn on TraPhongGUI",
                        "CheckoutConfirmDialog + CustomDialog (Thành Công & Xuất Hóa Đơn) handled, HTML written, loadHoaDonTuCSDL & paint flush",
                        s -> {
                            s.begin();
                            edt(() -> {
                                button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                                return null;
                            });
                            edt(() -> null);
                            edt(() -> {
                                paint(f.getRootPane());
                                return null;
                            });
                            s.end();

                            d.valid();
                            check(d.contains("CheckoutConfirmDialog"), "Chưa qua bước xác nhận CheckoutConfirmDialog");
                            check(d.contains("Thanh toán và trả phòng thành công"), "Không ghi nhận được thông báo thanh toán thành công");

                            long okJoin = num(
                                    "SELECT COUNT(*) FROM dbo.HoaDon h "
                                            + "JOIN dbo.PhieuThue p ON h.MaPhieuThue = p.MaPhieuThue "
                                            + "JOIN dbo.Phong r ON h.MaPhong = r.MaPhong "
                                            + "WHERE h.MaHoaDon=? AND h.TrangThaiThanhToan=N'DA_THANH_TOAN' "
                                            + "AND p.TrangThai=N'DA_TRA' AND r.TinhTrang=N'Trống'",
                                    bill);
                            check(okJoin == 1, "Trạng thái CSDL sau trả phòng/thanh toán không đồng bộ cho HĐ " + bill);

                            long expectedTotal = withGoods ? 430_000L : 500_000L;
                            long actualTotal = Math.round(((Number) scalar("SELECT TongTien FROM dbo.HoaDon WHERE MaHoaDon=?", bill)).doubleValue());
                            check(actualTotal == expectedTotal,
                                    "Sai tổng tiền thanh toán HĐ " + bill + ": thực tế " + actualTotal + " != kỳ vọng " + expectedTotal);

                            long stockAfter = num("SELECT SoLuong FROM dbo.HangHoa WHERE MaHangHoa=?", goods);
                            check(stockAfter == stockBefore - (withGoods ? 2 : 0),
                                    "Sai tồn kho sau thanh toán: trước=" + stockBefore + ", sau=" + stockAfter);
                        });
            }
        } finally {
            dispose(f);
        }
    }

    static void gui(String tc) throws Exception {
        switch (tc) {
            case "PERF-01", "PERF-02" -> {
                for (int i = 0; i < SAMPLES_RESPONSE; i++) {
                    MenuGUI m = login(tc, "PERF-01".equals(tc), true);
                    dispose(m);
                }
            }
            case "PERF-03", "PERF-04", "PERF-17" -> {
                QuanLyGUI q = openCustomerManagementWindow();
                try {
                    int loops = "PERF-17".equals(tc) ? SAMPLES_SEARCH_STABILITY : SAMPLES_RESPONSE;
                    for (int i = 0; i < loops; i++) {
                        search(q, tc, !"PERF-04".equals(tc));
                    }
                } finally {
                    dispose(q);
                }
            }
            case "PERF-05" -> {
                for (int i = 0; i < SAMPLES_RESPONSE; i++) {
                    rent(tc, true, 0L);
                }
            }
            case "PERF-06" -> {
                for (int i = 0; i < SAMPLES_RESPONSE; i++) {
                    String bill = rent(tc, false, 0L);
                    checkout(tc, bill, false);
                }
            }
            case "PERF-07" -> {
                for (int i = 0; i < SAMPLES_RESPONSE; i++) {
                    // Tiền phòng 500.000 + 2 chai nước (30.000) - cọc 100.000 = 430.000 VND
                    String bill = rent(tc, false, 100_000L);
                    checkout(tc, bill, true);
                }
            }
            case "PERF-18" -> {
                for (int i = 0; i < PAIRS_LOGIN_LOGOUT; i++) {
                    MenuGUI m = login(tc, true, true);
                    logout(m, tc);
                }
            }
            case "PERF-20" -> {
                for (int i = 0; i < PAIRS_RENT_CHECKOUT; i++) {
                    String bill = rent(tc, true, 0L);
                    checkout(tc, bill, false);
                }
            }
            default -> throw new IllegalArgumentException("Mã ca GUI không hợp lệ: " + tc);
        }
    }

    // =========================================================================
    // 7. KỊCH BẢN ĐO CHỊU TẢI CSDL ĐỒNG THỜI (JAVA MULTI-THREADED JDBC HARNESS)
    // =========================================================================

    static void query(Connection c, String kind, int workerIdx, long iter) throws Exception {
        String sql;
        Object[] args;
        if ("auth".equals(kind)) {
            // Truy vấn xác thực tài khoản ở tầng CSDL (tương thích mật khẩu băm BCrypt trong TaiKhoan)
            sql = "SELECT password, role, MaNhanVien FROM dbo.TaiKhoan WHERE username=?";
            args = new Object[]{appUser};
        } else if ("mixed".equals(kind) && iter % 3 == 1) {
            sql = "SELECT MaPhong, LoaiPhong, TinhTrang, GiaPhong FROM dbo.Phong";
            args = new Object[0];
        } else if ("mixed".equals(kind) && iter % 3 == 2) {
            sql = "SELECT MaHoaDon, TrangThaiThanhToan, TongTien FROM dbo.HoaDon";
            args = new Object[0];
        } else {
            int keyIdx = (int) (Math.abs(workerIdx * 131L + iter * 17L) % searchKeys.size());
            sql = "SELECT MaKhachHang, HoTen, SoDienThoai FROM dbo.KhachHang WHERE MaKhachHang=?";
            args = new Object[]{searchKeys.get(keyIdx)};
        }

        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setQueryTimeout(30);
            bind(p, args);
            try (ResultSet r = p.executeQuery()) {
                int n = 0;
                while (r.next()) {
                    r.getObject(1);
                    n++;
                }
                if (args.length > 0) {
                    check(n == 1, "Truy vấn khóa chính kỳ vọng đúng 1 dòng nhưng nhận " + n);
                }
            }
        }
    }

    record Phase(String name, int threads, int ramp, int hold) {}

    static int rampSec(int designSec) {
        if (!QUICK_MODE) return designSec;
        if (designSec <= 1) return designSec;
        return Math.max(1, Math.min(2, designSec / 10));
    }

    static int holdSec(int designSec) {
        if (!QUICK_MODE) return designSec;
        if (designSec >= 1800) return 10;
        if (designSec >= 120)  return 5;
        if (designSec >= 60)   return 4;
        if (designSec >= 30)   return 3;
        return Math.max(2, designSec / 3);
    }

    static String mapped(String tc, String phase) {
        if ("PERF-13".equals(tc) && "5_recovery".equals(phase)) return "PERF-14";
        if ("PERF-15".equals(tc) && "5_recovery".equals(phase)) return "PERF-16";
        return tc;
    }

    static boolean measured(String tc, String phase) {
        return !("PERF-15".equals(tc) && "5_baseline".equals(phase));
    }

    static void load(String tc, String kind, Phase... phases) throws Exception {
        long customersBefore = num("SELECT COUNT(*) FROM dbo.KhachHang");
        int max = Arrays.stream(phases).mapToInt(Phase::threads).max().orElse(1);
        AtomicInteger serial = new AtomicInteger();
        ExecutorService ex = Executors.newFixedThreadPool(max, r -> new Thread(r, "pool-thread-" + serial.incrementAndGet()));

        CountDownLatch ready = new CountDownLatch(max);
        CountDownLatch start = new CountDownLatch(1);
        AtomicLong epoch = new AtomicLong();
        List<Future<?>> fs = new ArrayList<>();
        long totalSec = Arrays.stream(phases).mapToLong(p -> p.ramp + p.hold).sum();

        for (int k = 0; k < max; k++) {
            final int index = k;
            fs.add(ex.submit(() -> {
                try (Connection c = con()) {
                    ready.countDown();
                    start.await();
                    long i = 0;
                    while (true) {
                        long elapsed = System.nanoTime() - epoch.get();
                        if (elapsed >= totalSec * 1_000_000_000L) break;

                        long t = elapsed;
                        Phase p = null;
                        int previous = 0;
                        for (Phase x : phases) {
                            long span = (x.ramp + x.hold) * 1_000_000_000L;
                            if (t < span) {
                                p = x;
                                break;
                            }
                            t -= span;
                            previous = x.threads;
                        }
                        if (p == null) break;

                        int active = p.threads;
                        if (p.ramp > 0 && t < p.ramp * 1_000_000_000L) {
                            active = previous + (int) Math.floor((p.threads - previous) * (t / (p.ramp * 1e9)));
                        }
                        if (index >= active) {
                            Thread.sleep(5);
                            continue;
                        }

                        Sample s = new Sample(
                                mapped(tc, p.name),
                                p.name,
                                "JDBC",
                                "before PreparedStatement prepare/executeQuery on pre-opened worker Connection",
                                "after full ResultSet consumption and PreparedStatement close"
                        );
                        s.begin();
                        try {
                            query(c, kind, index, i++);
                            s.ok = true;
                        } catch (Throwable e) {
                            s.fail(e);
                        } finally {
                            s.end();
                            if (measured(tc, p.name)) {
                                s.write();
                            }
                        }
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                return null;
            }));
        }

        try {
            check(ready.await(60, TimeUnit.SECONDS), "Không mở đủ kết nối JDBC cho các worker trước cửa sổ tải");
            Instant anchor = Instant.now();
            epoch.set(System.nanoTime());
            start.countDown();
            for (Future<?> f : fs) {
                f.get(totalSec + 90, TimeUnit.SECONDS);
            }
            long offset = 0;
            for (Phase p : phases) {
                long duration = p.ramp + p.hold;
                if (measured(tc, p.name)) {
                    phaseRuns.println(String.join(",",
                            csv(mapped(tc, p.name)),
                            csv(p.name),
                            csv(TS.format(anchor.plusSeconds(offset))),
                            csv(TS.format(anchor.plusSeconds(offset + duration))),
                            "" + duration,
                            "" + p.threads,
                            "" + p.ramp,
                            "" + p.hold
                    ));
                    phaseRuns.flush();
                }
                offset += duration;
            }
        } finally {
            start.countDown();
            ex.shutdownNow();
        }
        check(num("SELECT COUNT(*) FROM dbo.KhachHang") == customersBefore,
                "Số lượng bản ghi KhachHang bị thay đổi bất thường sau pha tải đọc!");
    }

    static void jdbc(String tc) throws Exception {
        switch (tc) {
            case "PERF-08" -> load(tc, "auth", new Phase("5", THREADS_NORMAL, rampSec(10), holdSec(60)));
            case "PERF-09" -> load(tc, "search", new Phase("5", THREADS_NORMAL, rampSec(10), holdSec(60)));
            case "PERF-10" -> load(tc, "search", new Phase("10", THREADS_HIGH, rampSec(20), holdSec(120)));
            case "PERF-11" -> load(tc, "mixed", new Phase("10", THREADS_HIGH, rampSec(20), holdSec(120)));
            case "PERF-12" -> load(tc, "search",
                    new Phase("5", STRESS_STEPS[0], 1, holdSec(60)),
                    new Phase("10", STRESS_STEPS[1], 1, holdSec(60)),
                    new Phase("20", STRESS_STEPS[2], 1, holdSec(60)),
                    new Phase("50", STRESS_STEPS[3], 1, holdSec(60)));
            case "PERF-13" -> load(tc, "search",
                    new Phase("50", THREADS_MAX, rampSec(30), holdSec(120)),
                    new Phase("5_recovery", THREADS_NORMAL, 1, holdSec(60)));
            case "PERF-15" -> load(tc, "search",
                    new Phase("5_baseline", THREADS_NORMAL, 1, holdSec(10)),
                    new Phase("50_spike", THREADS_MAX, 1, holdSec(30)),
                    new Phase("5_recovery", THREADS_NORMAL, 1, holdSec(60)));
            case "PERF-19" -> load(tc, "mixed", new Phase("5", THREADS_NORMAL, 0, holdSec(1800)));
            default -> throw new IllegalArgumentException("Mã ca JDBC không hợp lệ: " + tc);
        }
    }

    // =========================================================================
    // 8. ENTRY POINT (MAIN)
    // =========================================================================

    public static void main(String[] args) throws Exception {
        installNoOpBrowserIfRequested();
        out = Paths.get(System.getProperty("hotel.out", "perf-results-" + RUN));
        Files.createDirectories(out);

        String[] defaultPlan = {
                "PERF-01", "PERF-02", "PERF-03", "PERF-04", "PERF-05", "PERF-06", "PERF-07",
                "PERF-08", "PERF-09", "PERF-10", "PERF-11", "PERF-12", "PERF-13", "PERF-15",
                "PERF-17", "PERF-18", "PERF-19", "PERF-20"
        };
        String[] plan = args.length == 0 ? defaultPlan : args;

        try (PrintWriter r = new PrintWriter(Files.newBufferedWriter(out.resolve("raw_samples_log.csv"), StandardCharsets.UTF_8));
             PrintWriter a = new PrintWriter(Files.newBufferedWriter(out.resolve("case_runs.csv"), StandardCharsets.UTF_8));
             PrintWriter p = new PrintWriter(Files.newBufferedWriter(out.resolve("phase_runs.csv"), StandardCharsets.UTF_8))) {

            raw = r;
            runs = a;
            phaseRuns = p;

            phaseRuns.println("test_id,phase,start_utc,end_utc,scheduled_seconds,target_threads,ramp_seconds,hold_seconds");
            raw.println("test_id,phase,layer,sample_id,thread,start_utc,end_utc,elapsed_ms,success,start_point,end_point,error");
            runs.println("test_id,start_utc,end_utc,wall_seconds,execution_status,detail");

            System.out.println("========================================================================");
            System.out.println(" KHỞI TẠO FIXTURE TRÊN CSDL KIỂM THỬ: " + env("HOTEL_TEST_DB")
                    + (QUICK_MODE ? " [CHẾ ĐỘ CHẠY NHANH]" : " [CHẾ ĐỘ ĐẦY ĐỦ CHUẨN WORD]"));
            System.out.println("========================================================================");
            fixture();

            for (String tc : plan) {
                Instant started = Instant.now();
                long ns = System.nanoTime();
                String status = "COMPLETED";
                String detail = "";
                try {
                    System.out.println(" -> Đang thực thi " + tc + " ...");
                    int n = Integer.parseInt(tc.substring(5));
                    if (n <= 7 || n == 17 || n == 18 || n == 20) {
                        gui(tc);
                    } else {
                        jdbc(tc);
                    }
                    System.out.printf(Locale.ROOT, "    [HOÀN TẤT %s] Thời gian chạy thực tế: %.2f giây%n",
                            tc, (System.nanoTime() - ns) / 1e9);
                } catch (Throwable e) {
                    status = "INCOMPLETE";
                    Throwable root = (e instanceof InvocationTargetException && e.getCause() != null) ? e.getCause() : e;
                    detail = redactSecrets(root.getClass().getSimpleName() + ": " + Objects.toString(root.getMessage(), ""));
                    System.err.println("    [LỖI " + tc + "] " + detail);
                } finally {
                    clean();
                    String record = String.join(",",
                            csv(TS.format(started)),
                            csv(TS.format(Instant.now())),
                            String.format(Locale.ROOT, "%.6f", (System.nanoTime() - ns) / 1e9),
                            csv(status),
                            csv(detail)
                    );
                    runs.println(csv(tc) + "," + record);
                    if ("PERF-13".equals(tc)) runs.println(csv("PERF-14") + "," + record);
                    if ("PERF-15".equals(tc)) runs.println(csv("PERF-16") + "," + record);
                    runs.flush();
                    raw.flush();
                }
            }
        } catch (Throwable e) {
            System.err.println(" Phiên chạy dừng do lỗi khởi tạo: " + e.getClass().getSimpleName() + " - " + redactSecrets(e.getMessage()));
            System.exit(1);
        }
        System.exit(0);
    }
}
