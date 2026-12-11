package it;

import data.*;
import data.GUI.*;
import support.SetupDatabase;
import support.TestDb;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import org.junit.jupiter.api.Assumptions;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Bộ thực thi tự động 100% cho 33 ca Kiểm thử tích hợp (JUnit 5 + Swing EDT + SQL Server thật).
 * Tự động mở giao diện Swing thật, thao tác form/nút bấm trên EDT, xử lý hộp thoại modal,
 * kiểm chứng phản hồi giao diện và đối chiếu toàn bộ ràng buộc CSDL trước/sau.
 */
public final class AutoIntegration {

    private static final String BILL = "HD90001";
    private static final String PASS = "Test@2026";
    private static final long GUI_TIMEOUT_MS = 30_000L;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static volatile boolean browserStubInstalled = false;

    private AutoIntegration() {}

    // =========================================================================
    // 1. TIỆN ÍCH ĐIỀU KHIỂN SWING EDT & REFLECTION
    // =========================================================================

    static synchronized void installNoOpBrowser() {
        if (browserStubInstalled) return;
        browserStubInstalled = true;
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

    static <T> T edt(Callable<T> call) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return call.call();
        FutureTask<T> f = new FutureTask<>(call);
        SwingUtilities.invokeLater(f);
        try {
            return f.get(GUI_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (ExecutionException ex) {
            Throwable c = ex.getCause();
            if (c instanceof Exception e) throw e;
            if (c instanceof Error err) throw err;
            throw ex;
        }
    }

    static void flushEdt() throws Exception {
        edt(() -> null);
        edt(() -> null);
    }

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

    static AbstractButton findButton(Container c, String text) {
        return components(c).stream()
                .filter(x -> x instanceof AbstractButton)
                .map(x -> (AbstractButton) x)
                .filter(x -> x.getText() != null && x.getText().contains(text) && x.isShowing())
                .findFirst()
                .orElse(null);
    }

    static AbstractButton button(Container c, String text) {
        AbstractButton b = findButton(c, text);
        assertNotNull(b, "Không tìm thấy nút giao diện: " + text);
        return b;
    }

    static <T extends Window> T window(Class<T> t) {
        for (Window w : Window.getWindows()) {
            if (t.isInstance(w) && w.isShowing()) return t.cast(w);
        }
        return null;
    }

    static void waitFor(Callable<Boolean> cond, String timeoutMsg) throws Exception {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(GUI_TIMEOUT_MS);
        while (!edt(cond)) {
            if (System.nanoTime() > end) {
                fail("Quá thời gian chờ phản hồi giao diện: " + timeoutMsg);
            }
            Thread.sleep(10);
        }
    }

    static void cleanWindows() throws Exception {
        edt(() -> {
            for (Window w : Window.getWindows()) {
                if (w.isDisplayable()) {
                    stopTimersQuietly(w);
                    w.dispose();
                }
            }
            return null;
        });
    }

    static void disposeWindow(Window w) throws Exception {
        if (w == null) return;
        edt(() -> {
            stopTimersQuietly(w);
            w.dispose();
            return null;
        });
    }

    private static void stopTimersQuietly(Window w) {
        for (String timerField : new String[]{"marqueeTimer", "shakeTimer"}) {
            try {
                Object t = field(w, timerField);
                if (t instanceof javax.swing.Timer tm) tm.stop();
            } catch (Exception ignored) {
            }
        }
    }

    // =========================================================================
    // 2. BỘ XỬ LÝ HỘP THOẠI MODAL TỰ ĐỘNG TRÊN EDT
    // =========================================================================

    static final class AutoDialogs implements AutoCloseable {
        final javax.swing.Timer timer;
        final boolean confirmCheckout;
        final List<String> seen = new CopyOnWriteArrayList<>();
        final List<String> errors = new CopyOnWriteArrayList<>();
        final Set<Window> handled = Collections.newSetFromMap(new IdentityHashMap<>());

        AutoDialogs() throws Exception {
            this(true);
        }

        AutoDialogs(boolean confirmCheckout) throws Exception {
            this.confirmCheckout = confirmCheckout;
            this.timer = edt(() -> {
                javax.swing.Timer t = new javax.swing.Timer(20, e -> scan());
                t.start();
                return t;
            });
        }

        static String extractText(Container d) {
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

        static boolean clickBtn(Container d, String... labels) {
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
                if ("Chọn hàng hóa sử dụng".equals(d.getTitle())) continue;

                handled.add(d);
                String text = extractText(d);

                if (d instanceof BookingSuccessDialog) {
                    seen.add("BookingSuccessDialog: " + text);
                    if (!clickBtn(d, "OK")) d.dispose();
                    continue;
                }

                if (d instanceof CheckoutConfirmDialog) {
                    seen.add("CheckoutConfirmDialog[" + (confirmCheckout ? "Yes" : "No") + "]: " + text);
                    String target = confirmCheckout ? "Yes" : "No";
                    if (!clickBtn(d, target)) d.dispose();
                    continue;
                }

                if (d instanceof CustomDialog) {
                    seen.add("CustomDialog: " + text);
                    if (text.startsWith("Lỗi |") || text.contains("Lỗi SQL") || text.contains("Không lưu được")
                            || text.contains("Không tìm thấy") || text.contains("không còn trống")
                            || text.contains("đã được đặt/thuê") || text.contains("Không đủ tồn kho")
                            || text.contains("không ở trạng thái CHUA_THANH_TOAN") || text.contains("vượt tồn kho")) {
                        errors.add("CustomDialog: " + text);
                    }
                    if (!clickBtn(d, "OK", "Yes", "No")) d.dispose();
                    continue;
                }

                boolean foundOptionPane = false;
                for (Component c : components(d)) {
                    if (c instanceof JOptionPane p) {
                        foundOptionPane = true;
                        String title = Objects.toString(d.getTitle(), "");
                        String msg = Objects.toString(p.getMessage(), "");
                        seen.add("JOptionPane[" + title + "]: " + msg);
                        if (p.getMessageType() == JOptionPane.ERROR_MESSAGE || title.contains("Lỗi")) {
                            errors.add("JOptionPane[" + title + "]: " + msg);
                        }
                        if (p.getOptionType() == JOptionPane.YES_NO_OPTION || p.getOptionType() == JOptionPane.OK_CANCEL_OPTION) {
                            p.setValue(JOptionPane.YES_OPTION);
                        } else {
                            p.setValue(JOptionPane.OK_OPTION);
                        }
                        d.dispose();
                        break;
                    }
                }
                if (!foundOptionPane) {
                    seen.add("Dialog[" + d.getClass().getSimpleName() + "]: " + text);
                    d.dispose();
                }
            }
        }

        boolean saw(String fragment) {
            String low = fragment.toLowerCase(Locale.ROOT);
            return seen.stream().anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(low));
        }

        void assertNoErrors() {
            assertTrue(errors.isEmpty(), "Xuất hiện hộp thoại lỗi ngoài dự kiến: " + errors);
        }

        @Override
        public void close() throws Exception {
            edt(() -> {
                timer.stop();
                return null;
            });
        }
    }

    // =========================================================================
    // 3. CÁC HÀM THAO TÁC NGHIỆP VỤ TRÊN SWING GUI
    // =========================================================================

    static MenuGUI loginExpectSuccess(String username, String password) throws Exception {
        LoginForm f = edt(LoginForm::new);
        edt(() -> {
            JTextField u = get(f, "txtUsername", JTextField.class);
            u.setForeground(Color.BLACK);
            u.setText(username);
            get(f, "txtPassword", JPasswordField.class).setText(password);
            JTextField c = get(f, "txtCaptcha", JTextField.class);
            c.setForeground(Color.BLACK);
            c.setText((String) field(f, "captchaCode"));
            get(f, "btnLogin", JButton.class).doClick(0);
            return null;
        });
        waitFor(() -> window(MenuGUI.class) != null && !f.isShowing(),
                "MenuGUI hiển thị sau khi đăng nhập tài khoản " + username);
        return edt(() -> window(MenuGUI.class));
    }

    static void clickMenuCard(MenuGUI m, String cardFieldName) throws Exception {
        edt(() -> {
            JPanel card = get(m, cardFieldName, JPanel.class);
            assertTrue(card.isVisible() && card.isEnabled(), "Card menu không khả dụng: " + cardFieldName);
            MouseEvent ev = new MouseEvent(card, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 10, 10, 1, false);
            for (MouseListener ml : card.getMouseListeners()) {
                ml.mouseClicked(ev);
            }
            return null;
        });
        flushEdt();
    }

    @SuppressWarnings("unchecked")
    static BaseTableGUI openTableInQuanLy(QuanLyGUI q, String navText, String tableKey) throws Exception {
        edt(() -> {
            button(q, navText).doClick(0);
            return null;
        });
        flushEdt();
        return edt(() -> {
            Map<String, BaseTableGUI> cache = (Map<String, BaseTableGUI>) field(q, "tableGuiCache");
            BaseTableGUI panel = cache.get(tableKey);
            assertNotNull(panel, "Chưa mở được bảng " + tableKey + " trong QuanLyGUI");
            return panel;
        });
    }

    @SuppressWarnings("unchecked")
    static void setDetailField(BaseTableGUI panel, String colName, String value) throws Exception {
        edt(() -> {
            Map<String, JComponent> fields = (Map<String, JComponent>) field(panel, "detailFields");
            JComponent comp = fields.get(colName);
            assertNotNull(comp, "Không tìm thấy ô nhập '" + colName + "' trên " + panel.getClass().getSimpleName());
            if (comp instanceof JPasswordField pf) {
                pf.setText(value);
            } else if (comp instanceof JTextField tf) {
                tf.setText(value);
            } else if (comp instanceof JComboBox<?> cb) {
                ((JComboBox<Object>) cb).setSelectedItem(value);
            } else {
                fail("Loại ô nhập chưa hỗ trợ: " + comp.getClass().getName());
            }
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    static String getDetailFieldText(BaseTableGUI panel, String colName) throws Exception {
        return edt(() -> {
            Map<String, JComponent> fields = (Map<String, JComponent>) field(panel, "detailFields");
            JComponent comp = fields.get(colName);
            assertNotNull(comp, "Không tìm thấy ô '" + colName + "'");
            if (comp instanceof JTextField tf) return tf.getText().trim();
            if (comp instanceof JComboBox<?> cb) return Objects.toString(cb.getSelectedItem(), "").trim();
            return "";
        });
    }

    static void selectRowByPk(BaseTableGUI panel, String pkValue) throws Exception {
        edt(() -> {
            JTable t = get(panel, "table", JTable.class);
            int foundViewRow = -1;
            for (int r = 0; r < t.getRowCount(); r++) {
                String val = Objects.toString(t.getValueAt(r, 0), "").trim();
                if (pkValue.equalsIgnoreCase(val)) {
                    foundViewRow = r;
                    break;
                }
            }
            assertTrue(foundViewRow >= 0, "Không tìm thấy dòng có khóa chính '" + pkValue + "' trên bảng");
            t.setRowSelectionInterval(foundViewRow, foundViewRow);
            return null;
        });
        flushEdt();
    }

    static ThuePhongGUI openThuePhong(LocalDate ngayDen, LocalDate ngayDi) throws Exception {
        ThuePhongGUI f = edt(() -> {
            ThuePhongGUI x = new ThuePhongGUI("ADMIN");
            x.setVisible(true);
            return x;
        });
        edt(() -> {
            get(f, "txtNgayDen", JTextField.class).setText(ngayDen.format(DATE_FMT));
            get(f, "txtNgayDi", JTextField.class).setText(ngayDi.format(DATE_FMT));
            return null;
        });
        // Chờ các invokeLater(() -> loadPhong()) do DocumentListener ngày kích hoạt hoàn tất
        flushEdt();
        flushEdt();
        return f;
    }

    @SuppressWarnings("unchecked")
    static void fillThuePhongForm(ThuePhongGUI f, String maKH, String maNV, int soNguoi, long tienCoc, String... rooms) throws Exception {
        edt(() -> {
            JTextField txtKh = get(f, "txtMaKH", JTextField.class);
            txtKh.setForeground(Color.BLACK);
            txtKh.setText(maKH);
            get(f, "cbMaNhanVien", JComboBox.class).setSelectedItem(maNV);
            get(f, "txtSoNguoi", JTextField.class).setText(String.valueOf(soNguoi));
            get(f, "txtTienCoc", JTextField.class).setText(String.valueOf(tienCoc));
            Map<String, JToggleButton> map = (Map<String, JToggleButton>) field(f, "nutPhongMap");
            for (String r : rooms) {
                JToggleButton b = map.get(r);
                assertNotNull(b, "Phòng " + r + " không hiển thị trong danh sách phòng trống");
                if (!b.isSelected()) b.doClick(0);
            }
            return null;
        });
        flushEdt();
    }

    static TraPhongGUI openTraPhongAndSelectBill(String bill) throws Exception {
        TraPhongGUI f = edt(() -> {
            TraPhongGUI x = new TraPhongGUI("ADMIN");
            x.setVisible(true);
            return x;
        });
        edt(() -> {
            @SuppressWarnings("unchecked")
            JComboBox<String> cbHD = get(f, "cbHoaDon", JComboBox.class);
            cbHD.setSelectedItem(bill);
            Component ed = cbHD.getEditor().getEditorComponent();
            if (ed instanceof JTextField tf) {
                tf.setText(bill);
            }
            @SuppressWarnings("unchecked")
            JComboBox<String> cbNV = get(f, "cbMaNhanVien", JComboBox.class);
            cbNV.setSelectedItem("NV_IT01");
            return null;
        });
        flushEdt();
        flushEdt();
        return f;
    }

    static void chooseGoodsInDialog(TraPhongGUI f, String maHH, int qty) throws Exception {
        FutureTask<Void> openClick = new FutureTask<>(() -> {
            button(f, "Thêm hàng").doClick(0);
            return null;
        });
        SwingUtilities.invokeLater(openClick);

        waitFor(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog d && d.isShowing() && "Chọn hàng hóa sử dụng".equals(d.getTitle())) {
                    return true;
                }
            }
            return false;
        }, "Mở hộp thoại Chọn hàng hóa sử dụng");

        edt(() -> {
            JDialog d = null;
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog x && x.isShowing() && "Chọn hàng hóa sử dụng".equals(x.getTitle())) {
                    d = x;
                    break;
                }
            }
            assertNotNull(d, "Không tìm thấy hộp thoại Chọn hàng hóa sử dụng");
            JTable table = null;
            JSpinner spinner = null;
            for (Component c : components(d)) {
                if (c instanceof JTable t) table = t;
                if (c instanceof JSpinner p) spinner = p;
            }
            assertNotNull(table, "Thiếu bảng hàng hóa");
            assertNotNull(spinner, "Thiếu ô số lượng");
            int row = -1;
            for (int i = 0; i < table.getRowCount(); i++) {
                if (maHH.equalsIgnoreCase(String.valueOf(table.getValueAt(i, 0)).trim())) {
                    row = i;
                    break;
                }
            }
            assertTrue(row >= 0, "Không thấy mặt hàng " + maHH + " trên hộp thoại");
            table.setRowSelectionInterval(row, row);
            spinner.setValue(qty);
            button(d, "Thêm vào hóa đơn").doClick(0);
            if (d.isShowing()) {
                d.dispose();
            }
            return null;
        });
        openClick.get(GUI_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        flushEdt();
    }

    // =========================================================================
    // 4. ASSERTION CSDL CHUNG (ĐỒNG BỘ 100% VỚI ĐẶC TẢ ASSISTED.JAVA)
    // =========================================================================

    static void eq(double x, double y) {
        assertEquals(x, y, 0.001);
    }

    static double count(String table) throws Exception {
        return TestDb.num("SELECT COUNT(*) FROM dbo." + table);
    }

    static void stock(String code, int value) throws Exception {
        eq(value, TestDb.num("SELECT SoLuong FROM dbo.HangHoa WHERE MaHangHoa=?", code));
    }

    static Map<String, String> bill() throws Exception {
        var rs = TestDb.rows("SELECT * FROM dbo.HoaDon WHERE MaHoaDon=?", BILL);
        assertEquals(1, rs.size());
        return rs.get(0);
    }

    static void paid() throws Exception {
        var b = bill();
        assertEquals("DA_THANH_TOAN", b.get("TrangThaiThanhToan"));
        assertEquals(LocalDate.now().toString(), b.get("NgayTraPhong"));
        assertEquals("DA_TRA", TestDb.scalar("SELECT TrangThai FROM dbo.PhieuThue WHERE MaPhieuThue='PT90001'"));
        var rooms = TestDb.rows("SELECT p.TinhTrang FROM dbo.Phong p JOIN dbo.ChiTietPhieuThue ct ON p.MaPhong=ct.MaPhong WHERE ct.MaPhieuThue='PT90001'");
        assertFalse(rooms.isEmpty());
        for (var r : rooms) {
            assertTrue(Phong.isTrong(r.get("TinhTrang")), r.toString());
        }
        eq(1, TestDb.num("SELECT COUNT(*) FROM dbo.HoaDon WHERE MaPhieuThue='PT90001'"));
    }

    static void same(Map<String, List<Map<String, String>>> before, Map<String, List<Map<String, String>>> after) {
        assertEquals(before, after, "Dữ liệu nghiệp vụ thay đổi ngoài mong đợi");
    }

    static double revenue() throws Exception {
        return TestDb.num("SELECT COALESCE(SUM(TongTien),0) FROM dbo.HoaDon WHERE TrangThaiThanhToan='DA_THANH_TOAN' AND NgayTraPhong=CAST(GETDATE() AS date)");
    }

    static void injectTrigger(String id) throws Exception {
        String table, condition;
        if (id.equals("IT-TP-10")) {
            table = "ChiTietPhieuThue";
            condition = "1=1";
        } else if (id.equals("IT-TT-06")) {
            table = "HoaDon";
            condition = "TrangThaiThanhToan='DA_THANH_TOAN'";
        } else if (id.equals("IT-TT-07")) {
            table = "PhieuThue";
            condition = "TrangThai='DA_TRA'";
        } else {
            return;
        }
        TestDb.sql("CREATE TRIGGER dbo.JUNIT_InjectFailure ON dbo." + table
                + " AFTER INSERT, UPDATE AS BEGIN SET NOCOUNT ON; IF EXISTS(SELECT 1 FROM inserted WHERE "
                + condition + ") THROW 51001, 'JUNIT controlled failure', 1; END");
    }

    static void assertRental(String state, int rooms, int invoices, double roomMoney,
                             Map<String, List<Map<String, String>>> before) throws Exception {
        var old = new HashSet<String>();
        for (var r : before.get("PhieuThue")) old.add(r.get("MaPhieuThue"));
        var fresh = TestDb.rows("SELECT * FROM dbo.PhieuThue").stream()
                .filter(r -> !old.contains(r.get("MaPhieuThue")))
                .toList();
        assertEquals(1, fresh.size(), "Phải tạo đúng một phiếu mới");
        var r = fresh.get(0);
        String key = r.get("MaPhieuThue");
        String customer = TestDb.scalar("SELECT TOP 1 MaKhachHang FROM dbo.KhachHang ORDER BY MaKhachHang DESC");
        assertEquals(customer, r.get("MaKhachHang"));
        assertEquals("NV_IT01", r.get("MaNhanVien"));
        assertEquals(state, r.get("TrangThai"));
        eq(2, Double.parseDouble(r.get("SoNguoi")));
        eq(0, Double.parseDouble(r.get("TienCoc")));

        var ds = TestDb.rows("SELECT * FROM dbo.ChiTietPhieuThue WHERE MaPhieuThue=?", key);
        assertEquals(rooms, ds.size());
        var ids = new HashSet<String>();
        for (var row : ds) {
            ids.add(row.get("MaPhong"));
            eq(row.get("MaPhong").equals("P_IT01") ? 300000 : 400000,
                    Double.parseDouble(row.get("DonGiaPhongTaiThoiDiem")));
        }
        assertEquals(rooms == 1 ? Set.of("P_IT01") : Set.of("P_IT01", "P_IT02"), ids);

        var hs = TestDb.rows("SELECT * FROM dbo.HoaDon WHERE MaPhieuThue=?", key);
        assertEquals(invoices, hs.size());
        if (invoices == 1) {
            var h = hs.get(0);
            assertEquals("CHUA_THANH_TOAN", h.get("TrangThaiThanhToan"));
            assertEquals(customer, h.get("MaKhachHang"));
            eq(roomMoney, Double.parseDouble(h.get("TienPhong")));
        }
        for (String p : ids) {
            String tt = TestDb.scalar("SELECT TinhTrang FROM dbo.Phong WHERE MaPhong=?", p);
            assertTrue(state.equals("DA_DAT") ? Phong.isTrong(tt) : Phong.isDangThue(tt));
        }
    }

    // =========================================================================
    // 5. ĐIỀU PHỐI THỰC THI TỰ ĐỘNG CHO CẢ 33 CA TÍCH HỢP
    // =========================================================================

    static void captureWindowScreenshot(Path outDir, String id) {
        if (!Boolean.getBoolean("it.screenshots")) return;
        try {
            Window target = null;
            for (Window w : Window.getWindows()) {
                if (w.isShowing() && w.getWidth() > 100 && w.getHeight() > 100) {
                    target = w;
                }
            }
            if (target == null) return;
            final Window win = target;
            java.awt.image.BufferedImage img = edt(() -> {
                java.awt.image.BufferedImage bi = new java.awt.image.BufferedImage(
                        win.getWidth(), win.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = bi.createGraphics();
                win.paint(g2);
                g2.dispose();
                return bi;
            });
            Path shotDir = outDir.getParent().resolve("screenshots");
            Files.createDirectories(shotDir);
            javax.imageio.ImageIO.write(img, "png", shotDir.resolve(id + ".png").toFile());
        } catch (Exception ignored) {
        }
    }

    public static void run(String id) throws Exception {
        Assumptions.assumeTrue("true".equals(System.getProperty("it.enabled")),
                "BLOCKED: chạy qua test/run_it.ps1 để nạp cấu hình CSDL kiểm thử");
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
                "BLOCKED: cần môi trường giao diện desktop Swing");

        installNoOpBrowser();
        cleanWindows();
        SetupDatabase.prepareCase(id);

        Path outRoot = Path.of(System.getProperty("it.evidence", "reports/auto"));
        Path out = outRoot.resolve(id);
        Files.createDirectories(out);
        List<String> uiNotes = new ArrayList<>();

        LocalDate d = LocalDate.now();
        Map<String, List<Map<String, String>>> before;
        double rev0;

        java.io.PrintStream origErr = System.err;
        java.io.ByteArrayOutputStream errBuf = new java.io.ByteArrayOutputStream();
        System.setErr(new java.io.PrintStream(errBuf, true, StandardCharsets.UTF_8));
        try {
            // ── Nhóm các ca có bước thiết lập trạng thái trung gian TRƯỚC baseline ──
            if (id.equals("IT-TP-09")) {
                ThuePhongGUI f = openThuePhong(d, d.plusDays(2));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01");
                TestDb.sql("UPDATE dbo.Phong SET TinhTrang='BAO_TRI' WHERE MaPhong='P_IT01'");
                before = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-before.txt"), before.toString(), StandardCharsets.UTF_8);

                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("không còn trống"), "Phải cảnh báo phòng P_IT01 không còn trống: " + dlg.seen);
                    uiNotes.add("Đã từ chối lưu trên GUI khi phòng đổi sang BAO_TRI: " + dlg.seen);
                }
                var after = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-after.txt"), after.toString(), StandardCharsets.UTF_8);
                same(before, after);
            } else if (id.equals("IT-HH-06")) {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 5);
                }
                TestDb.sql("UPDATE dbo.HangHoa SET SoLuong=3 WHERE MaHangHoa='HH_IT01'");
                before = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-before.txt"), before.toString(), StandardCharsets.UTF_8);

                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("Không đủ tồn kho"), "Phải báo lỗi không đủ tồn kho: " + dlg.seen);
                    uiNotes.add("Đã chặn và hoàn tác khi tồn kho giảm còn 3 trước thanh toán: " + dlg.seen);
                }
                var after = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-after.txt"), after.toString(), StandardCharsets.UTF_8);
                same(before, after);
                stock("HH_IT01", 3);
            } else if (id.equals("IT-HH-07")) {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    chooseGoodsInDialog(f, "HH_IT02", 2);
                }
                TestDb.sql("UPDATE dbo.HangHoa SET SoLuong=1 WHERE MaHangHoa='HH_IT02'");
                before = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-before.txt"), before.toString(), StandardCharsets.UTF_8);

                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("Không đủ tồn kho"), "Phải báo lỗi không đủ tồn kho cho HH_IT02: " + dlg.seen);
                    uiNotes.add("Đã rollback cả 2 mặt hàng khi HH_IT02 thiếu tồn: " + dlg.seen);
                }
                var after = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-after.txt"), after.toString(), StandardCharsets.UTF_8);
                same(before, after);
                stock("HH_IT01", 10);
                stock("HH_IT02", 1);
            } else if (id.equals("IT-TT-05")) {
                // Mở sẵn 1 cửa sổ cũ giữ lựa chọn HD90001 trước khi thanh toán ở cửa sổ chính
                TraPhongGUI staleWindow = openTraPhongAndSelectBill(BILL);
                TraPhongGUI mainWindow = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(mainWindow, "HH_IT01", 2);
                    edt(() -> {
                        button(mainWindow, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                paid();
                stock("HH_IT01", 8);

                before = TestDb.snapshot();
                rev0 = revenue();
                Files.writeString(out.resolve(id + "-before.txt"), before.toString(), StandardCharsets.UTF_8);

                // Kiểm tra danh sách làm mới trên mainWindow không còn HD90001
                @SuppressWarnings("unchecked")
                List<String> currentBills = edt(() -> new ArrayList<>((List<String>) field(mainWindow, "danhSachMaHoaDon")));
                assertFalse(currentBills.contains(BILL), "Danh sách hóa đơn chưa thanh toán không được còn HD90001");

                // Thử bấm thanh toán lại trên cửa sổ cũ đang giữ HD90001
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(staleWindow, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("không ở trạng thái CHUA_THANH_TOAN"),
                            "Cửa sổ cũ phải chặn thanh toán lặp: " + dlg.seen);
                    uiNotes.add("Cửa sổ mới ẩn HD90001; cửa sổ cũ từ chối thanh toán lần 2: " + dlg.seen);
                }
                var after = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-after.txt"), after.toString(), StandardCharsets.UTF_8);
                same(before, after);
                paid();
                stock("HH_IT01", 8);
                eq(rev0, revenue());
            } else if (id.equals("IT-TT-09")) {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                paid();
                stock("HH_IT01", 8);

                before = TestDb.snapshot();
                rev0 = revenue();
                Files.writeString(out.resolve(id + "-before.txt"), before.toString(), StandardCharsets.UTF_8);

                // Mở QuanLyGUI -> HoaDonGUI đọc lại hóa đơn HD90001 và đối chiếu file HTML xuất ra
                QuanLyGUI q = edt(() -> new QuanLyGUI("ADMIN"));
                BaseTableGUI hdPanel = openTableInQuanLy(q, "Hóa Đơn", "HoaDon");
                selectRowByPk(hdPanel, BILL);
                assertEquals("KH_IT01", getDetailFieldText(hdPanel, "MaKhachHang"));
                assertEquals("P_IT01", getDetailFieldText(hdPanel, "MaPhong"));
                eq(640000, Double.parseDouble(getDetailFieldText(hdPanel, "TongTien")));
                assertEquals("DA_THANH_TOAN", getDetailFieldText(hdPanel, "TrangThaiThanhToan"));

                Path htmlInvoice = Path.of(System.getProperty("user.home"), "HoaDon", "HoaDon_" + BILL + ".html");
                assertTrue(Files.exists(htmlInvoice), "Phải tồn tại file hóa đơn HTML đã xuất: " + htmlInvoice);
                String html = Files.readString(htmlInvoice, StandardCharsets.UTF_8);
                assertTrue(html.contains(BILL) && html.contains("KH_IT01") && html.contains("P_IT01") && html.contains("640,000 VND"),
                        "Nội dung bản in HTML phải khớp mã HĐ, khách, phòng và tổng tiền 640,000 VND");
                uiNotes.add("Đối chiếu khớp HoaDonGUI và bản in HTML " + htmlInvoice);

                var after = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-after.txt"), after.toString(), StandardCharsets.UTF_8);
                same(before, after);
                paid();
                stock("HH_IT01", 8);
                eq(rev0, revenue());
            } else {
                // ── Các ca tiêu chuẩn: lấy baseline -> tiêm trigger (nếu có) -> thực thi GUI -> đối chiếu ──
                before = TestDb.snapshot();
                rev0 = revenue();
                Files.writeString(out.resolve(id + "-before.txt"), before.toString(), StandardCharsets.UTF_8);
                injectTrigger(id);

                executeStandardCase(id, d, rev0, uiNotes);

                var after = TestDb.snapshot();
                Files.writeString(out.resolve(id + "-after.txt"), after.toString(), StandardCharsets.UTF_8);
                verifyStandardDbAssertions(id, before, after, rev0);
            }

            captureWindowScreenshot(out, id);
            Files.writeString(out.resolve(id + "-ui-observation.txt"),
                    "AUTO_GUI_VERIFIED: PASS\n" + String.join("\n", uiNotes),
                    StandardCharsets.UTF_8);
        } finally {
            System.setErr(origErr);
            String capturedErr = errBuf.toString(StandardCharsets.UTF_8);
            if (!capturedErr.isBlank()) {
                try {
                    Files.writeString(out.resolve(id + "-stderr.log"), capturedErr, StandardCharsets.UTF_8);
                } catch (Exception ignored) {
                }
            }
            TestDb.setSimulateDown(false);
            cleanWindows();
            try {
                TestDb.sql("DROP TRIGGER IF EXISTS dbo.JUNIT_InjectFailure");
                Files.writeString(out.resolve(id + "-final.txt"), TestDb.snapshot().toString(), StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void executeStandardCase(String id, LocalDate d, double rev0, List<String> uiNotes) throws Exception {
        switch (id) {
            case "IT-DN-01" -> {
                MenuGUI m = loginExpectSuccess("it_user", PASS);
                assertTrue(edt(() -> get(m, "cardHoaDon", JPanel.class).isVisible()), "ADMIN phải thấy mục Thống kê");
                clickMenuCard(m, "cardQuanLy");
                QuanLyGUI q = edt(() -> window(QuanLyGUI.class));
                assertNotNull(q, "Phải mở được QuanLyGUI");
                assertTrue(q.canAccessTable("TaiKhoan"), "ADMIN phải có quyền truy cập TaiKhoan");
                BaseTableGUI tkPanel = openTableInQuanLy(q, "Tài Khoản", "TaiKhoan");
                int rows = edt(() -> get(tkPanel, "table", JTable.class).getRowCount());
                assertTrue(rows >= 2, "Bảng Tài Khoản phải hiển thị dữ liệu từ CSDL");
                uiNotes.add("Đăng nhập ADMIN thành công, mở được Quản lý Tài Khoản (" + rows + " dòng).");
            }
            case "IT-DN-02" -> {
                LoginForm f = edt(LoginForm::new);
                edt(() -> {
                    JTextField u = get(f, "txtUsername", JTextField.class);
                    u.setForeground(Color.BLACK);
                    u.setText("it_user");
                    get(f, "txtPassword", JPasswordField.class).setText("SaiMatKhau@999");
                    JTextField c = get(f, "txtCaptcha", JTextField.class);
                    c.setForeground(Color.BLACK);
                    c.setText((String) field(f, "captchaCode"));
                    get(f, "btnLogin", JButton.class).doClick(0);
                    return null;
                });
                waitFor(() -> "Sai tên đăng nhập hoặc mật khẩu!".equals(get(f, "statusLabel", JLabel.class).getText()),
                        "Hiển thị thông báo sai mật khẩu trên LoginForm");
                assertNull(edt(() -> window(MenuGUI.class)), "Không được mở MenuGUI khi sai mật khẩu");
                assertTrue(edt(f::isShowing), "LoginForm vẫn phải mở để nhập lại");
                uiNotes.add("Từ chối mật khẩu sai và hiển thị đúng thông báo lỗi trên LoginForm.");
            }
            case "IT-DN-03" -> {
                LoginForm f = edt(LoginForm::new);
                edt(() -> {
                    JTextField u = get(f, "txtUsername", JTextField.class);
                    u.setForeground(Color.BLACK);
                    u.setText("IT_KHONG_TON_TAI");
                    get(f, "txtPassword", JPasswordField.class).setText("BatKy@123");
                    JTextField c = get(f, "txtCaptcha", JTextField.class);
                    c.setForeground(Color.BLACK);
                    c.setText((String) field(f, "captchaCode"));
                    get(f, "btnLogin", JButton.class).doClick(0);
                    return null;
                });
                waitFor(() -> "Sai tên đăng nhập hoặc mật khẩu!".equals(get(f, "statusLabel", JLabel.class).getText()),
                        "Hiển thị thông báo không tìm thấy tài khoản trên LoginForm");
                assertNull(edt(() -> window(MenuGUI.class)), "Không được mở MenuGUI khi tài khoản không tồn tại");
                assertTrue(edt(f::isShowing), "Ứng dụng không đóng đột ngột khi truy vấn rỗng");
                uiNotes.add("Xử lý an toàn tài khoản không tồn tại IT_KHONG_TON_TAI.");
            }
            case "IT-DN-04" -> {
                MenuGUI m = loginExpectSuccess("it_user", PASS);
                assertFalse(edt(() -> get(m, "cardHoaDon", JPanel.class).isVisible()), "LE_TAN không được thấy Thống kê");
                clickMenuCard(m, "cardQuanLy");
                QuanLyGUI q = edt(() -> window(QuanLyGUI.class));
                assertNotNull(q);

                // 1. Không có nút Tài Khoản trên Sidebar và không có quyền truy cập TaiKhoan
                assertFalse(q.canAccessTable("TaiKhoan"));
                assertNull(edt(() -> findButton(q, "Tài Khoản")), "Sidebar của LE_TAN không được hiện mục Tài Khoản");

                // 2. Mở Khách Hàng và thêm mới 1 bản ghi hợp lệ
                BaseTableGUI khPanel = openTableInQuanLy(q, "Khách Hàng", "KhachHang");
                assertTrue(edt(() -> get(khPanel, "detailBtnAddNew", JButton.class).isVisible()));
                setDetailField(khPanel, "HoTen", "Khách Lễ Tân Thêm");
                setDetailField(khPanel, "SoDienThoai", "0911222333");
                setDetailField(khPanel, "CanCuocCongDan", "001200009999");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        get(khPanel, "detailBtnAddNew", JButton.class).doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }

                // 3. Mở Phòng: xem được danh sách nhưng các nút Thêm/Cập Nhật/Xóa bị ẩn/khóa
                BaseTableGUI phongPanel = openTableInQuanLy(q, "Phòng", "Phong");
                assertEquals(2, (int) edt(() -> get(phongPanel, "table", JTable.class).getRowCount()));
                assertFalse(q.canModifyTable("Phong"));
                assertFalse(edt(() -> get(phongPanel, "detailBtnAddNew", JButton.class).isVisible()));
                assertFalse(edt(() -> get(phongPanel, "detailBtnUpdate", JButton.class).isVisible()));
                assertFalse(edt(() -> get(phongPanel, "detailBtnDelete", JButton.class).isVisible()));
                uiNotes.add("LE_TAN thêm được Khách Hàng, chỉ xem được Phòng, không truy cập được Tài Khoản.");
            }
            case "IT-DN-05" -> {
                MenuGUI adminMenu = loginExpectSuccess("it_admin", PASS);
                clickMenuCard(adminMenu, "cardQuanLy");
                QuanLyGUI q = edt(() -> window(QuanLyGUI.class));
                BaseTableGUI tkPanel = openTableInQuanLy(q, "Tài Khoản", "TaiKhoan");

                edt(() -> {
                    get(tkPanel, "detailBtnClear", JButton.class).doClick(0);
                    return null;
                });
                setDetailField(tkPanel, "username", "it_new");
                setDetailField(tkPanel, "password", PASS);
                setDetailField(tkPanel, "role", "LE_TAN");
                setDetailField(tkPanel, "MaNhanVien", "NV_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        get(tkPanel, "detailBtnAddNew", JButton.class).doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                disposeWindow(q);

                // Mở phiên mới và đăng nhập bằng tài khoản it_new vừa tạo
                MenuGUI newMenu = loginExpectSuccess("it_new", PASS);
                assertEquals("LE_TAN", edt(() -> String.valueOf(field(newMenu, "vaiTro")).trim()));
                assertFalse(edt(() -> get(newMenu, "cardHoaDon", JPanel.class).isVisible()));
                uiNotes.add("Tạo tài khoản it_new (LE_TAN) và đăng nhập phiên mới thành công.");
            }
            case "IT-DN-06" -> {
                // Phiên cũ của it_user đang là QUAN_LY (được sửa Phòng)
                MenuGUI oldMenu = loginExpectSuccess("it_user", PASS);
                clickMenuCard(oldMenu, "cardQuanLy");
                QuanLyGUI oldQ = edt(() -> window(QuanLyGUI.class));
                assertTrue(oldQ.canModifyTable("Phong"), "QUAN_LY ban đầu có quyền sửa Phòng");
                disposeWindow(oldQ);

                // ADMIN đổi vai trò it_user từ QUAN_LY -> LE_TAN
                MenuGUI adminMenu = loginExpectSuccess("it_admin", PASS);
                clickMenuCard(adminMenu, "cardQuanLy");
                QuanLyGUI adminQ = edt(() -> window(QuanLyGUI.class));
                BaseTableGUI tkPanel = openTableInQuanLy(adminQ, "Tài Khoản", "TaiKhoan");
                selectRowByPk(tkPanel, "it_user");
                setDetailField(tkPanel, "role", "LE_TAN");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        get(tkPanel, "detailBtnUpdate", JButton.class).doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                disposeWindow(adminQ);

                // Đăng nhập lại it_user -> nhận quyền LE_TAN mới (không còn sửa được Phòng, vẫn sửa được Khách Hàng)
                MenuGUI reloginMenu = loginExpectSuccess("it_user", PASS);
                clickMenuCard(reloginMenu, "cardQuanLy");
                QuanLyGUI newQ = edt(() -> window(QuanLyGUI.class));
                assertEquals("LE_TAN", newQ.getRole());
                assertFalse(newQ.canModifyTable("Phong"), "Sau khi hạ xuống LE_TAN không còn quyền sửa Phòng");
                assertTrue(newQ.canModifyTable("KhachHang"), "LE_TAN vẫn có quyền thao tác Khách Hàng");
                uiNotes.add("Đổi vai trò QUAN_LY -> LE_TAN có hiệu lực ngay ở phiên đăng nhập kế tiếp.");
            }
            case "IT-DN-07" -> {
                LoginForm f = edt(LoginForm::new);
                TestDb.setSimulateDown(true);
                edt(() -> {
                    JTextField u = get(f, "txtUsername", JTextField.class);
                    u.setForeground(Color.BLACK);
                    u.setText("it_admin");
                    get(f, "txtPassword", JPasswordField.class).setText(PASS);
                    JTextField c = get(f, "txtCaptcha", JTextField.class);
                    c.setForeground(Color.BLACK);
                    c.setText((String) field(f, "captchaCode"));
                    get(f, "btnLogin", JButton.class).doClick(0);
                    return null;
                });
                waitFor(() -> get(f, "statusLabel", JLabel.class).getText().startsWith("Lỗi kết nối:"),
                        "Hiển thị thông báo lỗi kết nối CSDL trên LoginForm");
                assertNull(edt(() -> window(MenuGUI.class)), "Không được đăng nhập giả khi mất kết nối DB");

                // Khôi phục kết nối và thử lại ngay trên cùng LoginForm
                TestDb.setSimulateDown(false);
                edt(() -> {
                    get(f, "txtPassword", JPasswordField.class).setText(PASS);
                    JTextField c = get(f, "txtCaptcha", JTextField.class);
                    c.setForeground(Color.BLACK);
                    c.setText((String) field(f, "captchaCode"));
                    get(f, "btnLogin", JButton.class).doClick(0);
                    return null;
                });
                waitFor(() -> window(MenuGUI.class) != null && !f.isShowing(),
                        "Đăng nhập thành công sau khi khôi phục kết nối CSDL");
                uiNotes.add("Báo lỗi kết nối an toàn khi DB gián đoạn và đăng nhập lại thành công sau khi khôi phục.");
            }
            case "IT-TP-01" -> {
                QuanLyGUI q = edt(() -> new QuanLyGUI("ADMIN"));
                BaseTableGUI khPanel = openTableInQuanLy(q, "Khách Hàng", "KhachHang");
                String autoMaKh = getDetailFieldText(khPanel, "MaKhachHang");
                assertFalse(autoMaKh.isEmpty(), "KhachHangGUI phải tự sinh mã khách hàng mới");
                setDetailField(khPanel, "HoTen", "Khách Mới Thuê Phòng");
                setDetailField(khPanel, "SoDienThoai", "0988777666");
                setDetailField(khPanel, "CanCuocCongDan", "001200008888");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        get(khPanel, "detailBtnAddNew", JButton.class).doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                disposeWindow(q);

                ThuePhongGUI f = openThuePhong(d, d.plusDays(2));
                fillThuePhongForm(f, autoMaKh, "NV_IT01", 2, 0L, "P_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                    assertTrue(dlg.saw("BookingSuccessDialog"), "Phải hiện thông báo thuê phòng thành công");
                }
                uiNotes.add("Thêm khách " + autoMaKh + " và dùng thuê ngay P_IT01 thành công.");
            }
            case "IT-TP-02" -> {
                ThuePhongGUI f = openThuePhong(d, d.plusDays(2));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                    assertTrue(dlg.saw("BookingSuccessDialog"));
                }
                uiNotes.add("Thuê ngay P_IT01 (D..D+2) tạo đủ phiếu DANG_THUE, chi tiết và hóa đơn tạm.");
            }
            case "IT-TP-03" -> {
                ThuePhongGUI f = openThuePhong(d.plusDays(3), d.plusDays(5));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                    assertTrue(dlg.saw("BookingSuccessDialog"));
                }
                uiNotes.add("Đặt trước P_IT01 (D+3..D+5) lưu trạng thái DA_DAT, chưa tạo hóa đơn tạm.");
            }
            case "IT-TP-04" -> {
                QuanLyGUI q = edt(() -> new QuanLyGUI("ADMIN"));
                BaseTableGUI ptPanel = openTableInQuanLy(q, "Phiếu Thuê", "PhieuThue");
                selectRowByPk(ptPanel, "PT90001");
                JTable ptTable = edt(() -> get(ptPanel, "table", JTable.class));
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        PhieuThue.nhanPhongGUI(q, ptTable);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                    assertTrue(dlg.saw("thành công"), "Phải thông báo nhận phòng thành công: " + dlg.seen);
                }
                uiNotes.add("Nhận phòng từ phiếu đặt PT90001 chuyển sang DANG_THUE, phòng Đang thuê và sinh hóa đơn tạm.");
            }
            case "IT-TP-05" -> {
                ThuePhongGUI f = openThuePhong(d, d.plusDays(2));
                fillThuePhongForm(f, "KH_KHONG_CO", "NV_IT01", 2, 0L, "P_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("Không tìm thấy khách hàng"), "Phải báo lỗi mã khách hàng không tồn tại: " + dlg.seen);
                }
                uiNotes.add("Từ chối lưu phiếu thuê khi mã khách hàng không tồn tại.");
            }
            case "IT-TP-06" -> {
                // Chọn P_IT01 trước rồi đổi sang khoảng ngày giao nhau D+4..D+6 (PT90001 đã đặt D+3..D+5)
                ThuePhongGUI f = openThuePhong(d, d.plusDays(1));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01");
                edt(() -> {
                    get(f, "txtNgayDen", JTextField.class).setText(d.plusDays(4).format(DATE_FMT));
                    get(f, "txtNgayDi", JTextField.class).setText(d.plusDays(6).format(DATE_FMT));
                    return null;
                });
                flushEdt();
                flushEdt();
                Map<String, JToggleButton> map = edt(() -> (Map<String, JToggleButton>) field(f, "nutPhongMap"));
                assertFalse(map.containsKey("P_IT01"), "ThuePhongGUI phải ẩn P_IT01 do trùng lịch D+4..D+6 với PT90001 (D+3..D+5)");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertFalse(dlg.saw("BookingSuccessDialog"), "Không được phép đặt trùng lịch");
                }
                uiNotes.add("Phát hiện trùng lịch D+4..D+6, loại P_IT01 khỏi danh sách chọn và từ chối tạo phiếu mới.");
            }
            case "IT-TP-07" -> {
                // Đặt nối biên D+5..D+7 ngay sau lịch D+3..D+5 của PT90001
                ThuePhongGUI f = openThuePhong(d.plusDays(5), d.plusDays(7));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                    assertTrue(dlg.saw("BookingSuccessDialog"));
                }
                uiNotes.add("Cho phép đặt lịch sát biên D+5..D+7 cho P_IT01 và giữ nguyên lịch cũ D+3..D+5.");
            }
            case "IT-TP-08" -> {
                ThuePhongGUI f = openThuePhong(d, d.plusDays(2));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01", "P_IT02");
                String previewTotal = edt(() -> get(f, "txtTongTien", JTextField.class).getText());
                assertTrue(previewTotal.contains("1,400,000"), "Tổng tiền dự tính 2 phòng x 2 đêm phải là 1,400,000: " + previewTotal);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                    assertTrue(dlg.saw("BookingSuccessDialog"));
                }
                uiNotes.add("Thuê 1 phiếu 2 phòng (P_IT01 + P_IT02) thành công, tổng tiền phòng 1,400,000 VND.");
            }
            case "IT-TP-10" -> {
                ThuePhongGUI f = openThuePhong(d, d.plusDays(2));
                fillThuePhongForm(f, "KH_IT01", "NV_IT01", 2, 0L, "P_IT01");
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Xác Nhận Thuê Phòng").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertFalse(dlg.saw("BookingSuccessDialog"), "Không được báo thành công khi trigger ChiTietPhieuThue lỗi");
                    assertTrue(dlg.saw("Không lưu được phiếu thuê"), "Phải hiển thị thông báo lỗi lưu phiếu thuê: " + dlg.seen);
                }
                uiNotes.add("Trigger lỗi ở ChiTietPhieuThue đã rollback toàn bộ giao dịch thuê.");
            }
            case "IT-HH-01" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    dlg.assertNoErrors();
                }
                JTable tbl = edt(() -> get(f, "tblHangHoaChon", JTable.class));
                assertEquals(1, (int) edt(tbl::getRowCount));
                assertEquals(2, Integer.parseInt(edt(() -> String.valueOf(tbl.getValueAt(0, 2)))));
                String lblHH = edt(() -> get(f, "lblTongHangHoa", JLabel.class).getText());
                assertTrue(lblHH.contains("40,000"), "Tổng tiền hàng tạm phải là 40,000 VND: " + lblHH);
                uiNotes.add("Chọn tạm 2 HH_IT01 hiển thị đúng 40,000 VND và chưa trừ tồn kho CSDL.");
            }
            case "IT-HH-02" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 11);
                    assertTrue(dlg.saw("vượt tồn kho"), "Phải cảnh báo vượt tồn kho khi chọn 11 > 10: " + dlg.seen);
                }
                int countRows = edt(() -> get(f, "tblHangHoaChon", JTable.class).getRowCount());
                assertEquals(0, countRows, "Không được đưa mặt hàng vượt tồn vào bảng hàng hóa tạm");
                uiNotes.add("Từ chối số lượng 11 vượt tồn kho 10.");
            }
            case "IT-HH-03" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    chooseGoodsInDialog(f, "HH_IT01", 3);
                    dlg.assertNoErrors();
                }
                JTable tbl = edt(() -> get(f, "tblHangHoaChon", JTable.class));
                assertEquals(1, (int) edt(tbl::getRowCount));
                assertEquals(5, Integer.parseInt(edt(() -> String.valueOf(tbl.getValueAt(0, 2)))));
                assertTrue(edt(() -> get(f, "lblTongHangHoa", JLabel.class).getText()).contains("100,000"));

                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 6);
                    assertTrue(dlg.saw("vượt tồn kho"), "Lần cộng thêm 6 (5+6=11 > 10) phải bị từ chối: " + dlg.seen);
                }
                assertEquals(5, Integer.parseInt(edt(() -> String.valueOf(tbl.getValueAt(0, 2)))));
                uiNotes.add("Gộp số lượng 2+3=5 (100,000 VND) và chặn lần thêm 6 vượt tồn 10.");
            }
            case "IT-HH-04" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                uiNotes.add("Thanh toán với 2 HH_IT01 trừ kho đúng 1 lần (10 -> 8) và cộng 40,000 tiền hàng.");
            }
            case "IT-HH-05" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs(false)) { // bấm No trên CheckoutConfirmDialog
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("CheckoutConfirmDialog[No]"), "Phải đi qua bước bấm No hủy xác nhận thanh toán");
                }
                uiNotes.add("Hủy xác nhận ở CheckoutConfirmDialog giữ nguyên toàn bộ tồn kho và trạng thái CSDL.");
            }
            case "IT-TT-01" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                uiNotes.add("Thanh toán trả phòng không hàng hóa đồng bộ cả 3 bảng HoaDon, PhieuThue, Phong.");
            }
            case "IT-TT-02" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    String uiTotal = edt(() -> get(f, "txtTongTien", JTextField.class).getText());
                    assertTrue(uiTotal.contains("530,000"), "Tổng tiền trên giao diện phải là 530,000 VND: " + uiTotal);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                uiNotes.add("Tổng hợp chính xác 600k + 100k + 40k + 20k - 30k - 200k = 530,000 VND.");
            }
            case "IT-TT-03" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                String roomsDisplayed = edt(() -> get(f, "txtMaPhong", JTextField.class).getText());
                assertTrue(roomsDisplayed.contains("P_IT01") && roomsDisplayed.contains("P_IT02"),
                        "Giao diện phải hiển thị đủ 2 phòng của phiếu: " + roomsDisplayed);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                uiNotes.add("Trả phiếu nhiều phòng giải phóng cả P_IT01 và P_IT02 về Trống.");
            }
            case "IT-TT-04" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    String uiTotal = edt(() -> get(f, "txtTongTien", JTextField.class).getText());
                    assertTrue(uiTotal.contains("700,000"), "Tổng tiền (600k phòng + 60k hàng cũ + 40k hàng mới) phải là 700,000: " + uiTotal);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                uiNotes.add("Cộng đúng tiền hàng lịch sử (60k) + hàng mới (40k) = 100k và chỉ trừ kho hàng mới.");
            }
            case "IT-TT-06", "IT-TT-07" -> {
                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    assertTrue(dlg.saw("Lỗi SQL"), "Phải hiển thị lỗi SQL khi trigger chặn cập nhật: " + dlg.seen);
                }
                uiNotes.add("Trigger lỗi ở " + id + " đã rollback toàn bộ giao dịch trả phòng/thanh toán.");
            }
            case "IT-TT-08" -> {
                // Kiểm tra ThongKeGUI trước thanh toán: bỏ qua HD90002 (CHUA_THANH_TOAN) và HD90003 (DA_HUY)
                ThongKeGUI tkBefore = edt(() -> {
                    ThongKeGUI x = new ThongKeGUI("ADMIN");
                    x.setVisible(true);
                    return x;
                });
                int paidRowsBefore = edt(() -> get(tkBefore, "modelHD", DefaultTableModel.class).getRowCount());
                assertEquals(0, paidRowsBefore, "Trước thanh toán không được cộng hóa đơn CHUA_THANH_TOAN hoặc DA_HUY");
                disposeWindow(tkBefore);

                TraPhongGUI f = openTraPhongAndSelectBill(BILL);
                try (AutoDialogs dlg = new AutoDialogs()) {
                    chooseGoodsInDialog(f, "HH_IT01", 2);
                    edt(() -> {
                        button(f, "Thanh Toán & Xuất Hóa Đơn").doClick(0);
                        return null;
                    });
                    flushEdt();
                    dlg.assertNoErrors();
                }
                disposeWindow(f);

                ThongKeGUI tkAfter = edt(() -> {
                    ThongKeGUI x = new ThongKeGUI("ADMIN");
                    x.setVisible(true);
                    return x;
                });
                int paidRowsAfter = edt(() -> get(tkAfter, "modelHD", DefaultTableModel.class).getRowCount());
                String revHtml = edt(() -> get(tkAfter, "lblTongDoanhThu", JLabel.class).getText());
                String digits = revHtml.replaceAll("<[^>]+>", " ").replaceAll("[^0-9]", "");
                assertEquals(1, paidRowsAfter, "Chỉ thống kê đúng 1 hóa đơn DA_THANH_TOAN");
                assertTrue(digits.contains("530000"), "Tổng doanh thu trên ThongKeGUI phải đạt 530,000 VND (nhận: " + revHtml + ")");
                uiNotes.add("ThongKeGUI tăng đúng +530,000 VND (R0=" + rev0 + ") và loại trừ hóa đơn chưa thanh toán / đã hủy.");
            }
            default -> fail("Chưa cài đặt kịch bản tự động cho mã ca: " + id);
        }
    }

    private static void verifyStandardDbAssertions(
            String id,
            Map<String, List<Map<String, String>>> before,
            Map<String, List<Map<String, String>>> after,
            double rev0) throws Exception {
        switch (id) {
            case "IT-DN-01" -> assertEquals("ADMIN", TestDb.scalar("SELECT role FROM dbo.TaiKhoan WHERE username='it_user'"));
            case "IT-DN-02", "IT-DN-03", "IT-DN-07" -> same(before, after);
            case "IT-DN-04" -> {
                eq(before.get("KhachHang").size() + 1, count("KhachHang"));
                assertEquals(before.get("Phong"), after.get("Phong"));
                assertEquals(before.get("TaiKhoan"), after.get("TaiKhoan"));
            }
            case "IT-DN-05" -> {
                eq(1, TestDb.num("SELECT COUNT(*) FROM dbo.TaiKhoan WHERE username='it_new'"));
                assertEquals("LE_TAN", TestDb.scalar("SELECT role FROM dbo.TaiKhoan WHERE username='it_new'"));
            }
            case "IT-DN-06" -> assertEquals("LE_TAN", TestDb.scalar("SELECT role FROM dbo.TaiKhoan WHERE username='it_user'"));
            case "IT-TP-01" -> {
                eq(1, count("KhachHang"));
                assertRental("DANG_THUE", 1, 1, 600000, before);
            }
            case "IT-TP-02" -> assertRental("DANG_THUE", 1, 1, 600000, before);
            case "IT-TP-03" -> {
                assertRental("DA_DAT", 1, 0, 0, before);
                assertEquals(LocalDate.now().plusDays(3).toString(), TestDb.scalar("SELECT NgayNhanPhong FROM dbo.PhieuThue"));
                assertEquals(LocalDate.now().plusDays(5).toString(), TestDb.scalar("SELECT NgayTraDuKien FROM dbo.PhieuThue"));
            }
            case "IT-TP-04" -> {
                assertEquals("DANG_THUE", TestDb.scalar("SELECT TrangThai FROM dbo.PhieuThue WHERE MaPhieuThue='PT90001'"));
                assertTrue(Phong.isDangThue(TestDb.scalar("SELECT TinhTrang FROM dbo.Phong WHERE MaPhong='P_IT01'")));
                eq(1, count("HoaDon"));
                assertEquals("PT90001", TestDb.scalar("SELECT MaPhieuThue FROM dbo.HoaDon"));
                assertEquals("CHUA_THANH_TOAN", TestDb.scalar("SELECT TrangThaiThanhToan FROM dbo.HoaDon"));
            }
            case "IT-TP-05", "IT-TP-06", "IT-TP-10" -> same(before, after);
            case "IT-TP-07" -> {
                assertRental("DA_DAT", 1, 0, 0, before);
                var old = before.get("PhieuThue").get(0);
                assertEquals(old, TestDb.rows("SELECT * FROM dbo.PhieuThue WHERE MaPhieuThue='PT90001'").get(0));
                var n = TestDb.rows("SELECT * FROM dbo.PhieuThue WHERE MaPhieuThue<>'PT90001'").get(0);
                assertEquals(LocalDate.now().plusDays(5).toString(), n.get("NgayNhanPhong"));
                assertEquals(LocalDate.now().plusDays(7).toString(), n.get("NgayTraDuKien"));
            }
            case "IT-TP-08" -> assertRental("DANG_THUE", 2, 1, 1400000, before);
            case "IT-HH-01", "IT-HH-02", "IT-HH-03", "IT-HH-05" -> {
                same(before, after);
                stock("HH_IT01", 10);
            }
            case "IT-HH-04" -> {
                paid();
                stock("HH_IT01", 8);
                eq(40000, Double.parseDouble(bill().get("TienHangHoa")));
            }
            case "IT-TT-01" -> {
                paid();
                stock("HH_IT01", 10);
                eq(600000, Double.parseDouble(bill().get("TongTien")));
            }
            case "IT-TT-02", "IT-TT-08" -> {
                paid();
                var h = bill();
                String[] cols = {"TienPhong", "TienDichVu", "TienHangHoa", "PhuThu", "GiamGia", "TienCoc", "TongTien"};
                double[] expected = {600000, 100000, 40000, 20000, 30000, 200000, 530000};
                for (int i = 0; i < cols.length; i++) {
                    eq(expected[i], Double.parseDouble(h.get(cols[i])));
                }
                stock("HH_IT01", 8);
                eq(rev0 + 530000, revenue());
            }
            case "IT-TT-03" -> {
                paid();
                eq(2, count("ChiTietPhieuThue"));
                eq(1400000, Double.parseDouble(bill().get("TienPhong")));
            }
            case "IT-TT-04" -> {
                paid();
                eq(100000, Double.parseDouble(bill().get("TienHangHoa")));
                stock("HH_IT01", 8);
                stock("HH_IT02", 1);
            }
            case "IT-TT-06", "IT-TT-07" -> same(before, after);
            default -> fail("Mã chưa có assertion DB: " + id);
        }
    }
}
