package support;

import java.lang.reflect.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class TestDb {
    public static volatile boolean simulateDown = false;
    private static final int MAX_IDLE = 16;
    private static final long VALIDATE_AFTER_IDLE_NS = 15_000_000_000L;
    private static volatile String poolDb = "";
    private static final ConcurrentLinkedDeque<PooledEntry> POOL = new ConcurrentLinkedDeque<>();
    private static final AtomicInteger IDLE_COUNT = new AtomicInteger(0);

    private static final class PooledEntry {
        final Connection raw;
        final long returnedAtNanos;

        PooledEntry(Connection raw, long returnedAtNanos) {
            this.raw = raw;
            this.returnedAtNanos = returnedAtNanos;
        }
    }

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(TestDb::drainPool, "junit-testdb-pool-shutdown"));
    }

    public static void drainPool() {
        PooledEntry entry;
        while ((entry = POOL.pollFirst()) != null) {
            IDLE_COUNT.decrementAndGet();
            closeQuietly(entry.raw);
        }
        IDLE_COUNT.set(0);
    }

    public static void setSimulateDown(boolean down) {
        simulateDown = down;
        drainPool();
    }

    public static Path supportFile(String fileName) {
        Path p1 = Path.of("support", fileName);
        if (Files.exists(p1)) return p1;
        Path p2 = Path.of("test", "integration", "support", fileName);
        if (Files.exists(p2)) return p2;
        return p1;
    }

    public static String env(String name) {
        String prop = System.getProperty(name);
        if (prop != null && !prop.isBlank()) return prop.trim();
        String s = System.getenv(name);
        if (s == null || s.isBlank()) throw new IllegalStateException("Thiếu biến " + name);
        return s.trim();
    }

    public static String name() {
        String n = env("JUNIT_DB");
        if (!n.matches("Quanlykhachsan_JUnit_[A-Za-z0-9_]+_TEST")) {
            throw new IllegalStateException("Chỉ chấp nhận CSDL kiểm thử do bộ test tạo: " + n);
        }
        return n;
    }

    public static Connection connect(String db) throws SQLException {
        if (simulateDown) {
            throw new SQLException("Simulated SQL Server connection failure (IT-DN-07)");
        }
        String server = env("JUNIT_SERVER").replace(',', ':');
        if (!server.matches("[A-Za-z0-9_.\\\\,:-]+")) {
            throw new IllegalStateException("JUNIT_SERVER không hợp lệ");
        }
        String effectiveServer = server.replaceFirst("(?i)^localhost(?=[:;]|$)", "127.0.0.1");
        String url = "jdbc:sqlserver://" + effectiveServer
                + ";databaseName=" + db
                + ";encrypt=true;trustServerCertificate=true;loginTimeout=5"
                + ";disableStatementPooling=false;statementPoolingCacheSize=64;";
        try {
            return DriverManager.getConnection(url, env("JUNIT_USER"), env("JUNIT_PASSWORD"));
        } catch (SQLException first) {
            if (!effectiveServer.equals(server)) {
                String fallbackUrl = "jdbc:sqlserver://" + server
                        + ";databaseName=" + db
                        + ";encrypt=true;trustServerCertificate=true;loginTimeout=5"
                        + ";disableStatementPooling=false;statementPoolingCacheSize=64;";
                return DriverManager.getConnection(fallbackUrl, env("JUNIT_USER"), env("JUNIT_PASSWORD"));
            }
            throw first;
        }
    }

    public static Connection open() throws SQLException {
        if (simulateDown) {
            throw new SQLException("Simulated SQL Server connection failure (IT-DN-07)");
        }
        String targetDb = name();
        if (!targetDb.equals(poolDb)) {
            synchronized (TestDb.class) {
                if (!targetDb.equals(poolDb)) {
                    drainPool();
                    poolDb = targetDb;
                }
            }
        }
        long now = System.nanoTime();
        PooledEntry entry;
        while ((entry = POOL.pollFirst()) != null) {
            IDLE_COUNT.decrementAndGet();
            Connection raw = entry.raw;
            try {
                if (!raw.isClosed()) {
                    boolean stale = (now - entry.returnedAtNanos) > VALIDATE_AFTER_IDLE_NS;
                    if (!stale || raw.isValid(2)) {
                        if (!raw.getAutoCommit()) raw.setAutoCommit(true);
                        return wrapPooled(raw, targetDb);
                    }
                }
            } catch (SQLException ignored) {
            }
            closeQuietly(raw);
        }

        Connection c = connect(targetDb);
        try (var s = c.createStatement(); var r = s.executeQuery("SELECT DB_NAME()")) {
            r.next();
            if (!targetDb.equals(r.getString(1))) {
                c.close();
                throw new SQLException("Sai DB");
            }
        }
        return wrapPooled(c, targetDb);
    }

    private static Connection wrapPooled(Connection raw, String dbName) {
        AtomicBoolean closed = new AtomicBoolean(false);
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    String mName = method.getName();
                    if ("close".equals(mName)) {
                        if (closed.compareAndSet(false, true)) {
                            releaseToPool(raw, dbName);
                        }
                        return null;
                    }
                    if ("isClosed".equals(mName)) return closed.get() || raw.isClosed();
                    if ("equals".equals(mName)) return proxy == (args != null && args.length > 0 ? args[0] : null);
                    if ("hashCode".equals(mName)) return System.identityHashCode(proxy);
                    if ("toString".equals(mName)) return "TestDbPooledConnection[" + raw + "]";
                    if (closed.get()) throw new SQLException("Connection is closed");
                    try {
                        return method.invoke(raw, args);
                    } catch (InvocationTargetException ex) {
                        throw ex.getTargetException();
                    }
                }
        );
    }

    private static void releaseToPool(Connection raw, String dbName) {
        try {
            if (!simulateDown && dbName.equals(poolDb) && !raw.isClosed()) {
                if (!raw.getAutoCommit()) {
                    try { raw.rollback(); } catch (SQLException ignored) {}
                    raw.setAutoCommit(true);
                }
                raw.clearWarnings();
                while (true) {
                    int cur = IDLE_COUNT.get();
                    if (cur >= MAX_IDLE) {
                        closeQuietly(raw);
                        return;
                    }
                    if (IDLE_COUNT.compareAndSet(cur, cur + 1)) {
                        POOL.offerFirst(new PooledEntry(raw, System.nanoTime()));
                        return;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        closeQuietly(raw);
    }

    private static void closeQuietly(Connection c) {
        if (c != null) {
            try { c.close(); } catch (Throwable ignored) {}
        }
    }

    public static void sql(String q, Object... args) throws SQLException {
        try (var c = open(); var p = c.prepareStatement(q)) {
            for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
            p.executeUpdate();
        }
    }

    public static List<Map<String, String>> rows(String q, Object... args) throws SQLException {
        try (var c = open(); var p = c.prepareStatement(q)) {
            for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
            try (var r = p.executeQuery()) {
                var list = new ArrayList<Map<String, String>>();
                int n = r.getMetaData().getColumnCount();
                while (r.next()) {
                    var row = new TreeMap<String, String>();
                    for (int i = 1; i <= n; i++) {
                        row.put(r.getMetaData().getColumnLabel(i), r.getString(i));
                    }
                    list.add(row);
                }
                return list;
            }
        }
    }

    public static String scalar(String q, Object... a) throws SQLException {
        var rows = rows(q, a);
        if (rows.size() != 1) throw new SQLException("Expected one row, got " + rows.size() + " for: " + q);
        return rows.get(0).values().iterator().next();
    }

    public static double num(String q, Object... a) throws SQLException {
        return Double.parseDouble(scalar(q, a));
    }

    public static Map<String, List<Map<String, String>>> snapshot() throws SQLException {
        var m = new TreeMap<String, List<Map<String, String>>>();
        for (String t : List.of(
                "KhachHang", "Phong", "HangHoa", "PhieuThue",
                "ChiTietPhieuThue", "HoaDon", "SuDungHangHoa", "ChiTietDichVuPhieuThue")) {
            var rows = rows("SELECT * FROM dbo." + t);
            rows.sort(Comparator.comparing(Object::toString));
            m.put(t, rows);
        }
        var accounts = rows("SELECT username,role,MaNhanVien FROM dbo.TaiKhoan ORDER BY username");
        m.put("TaiKhoan", accounts);
        return m;
    }
}
