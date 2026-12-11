package data;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Adapter kết nối CSDL chỉ dùng riêng khi biên dịch bản kiểm thử hiệu năng (không ghi đè src/data/).
 * Bắt buộc tên CSDL phải kết thúc bằng "_test" (ví dụ: Quanlykhachsan_test) để bảo vệ tuyệt đối CSDL gốc.
 *
 * Tích hợp Connection Pool nhẹ (lock-free LIFO) để tái sử dụng kết nối vật lý TCP/TLS giữa các lệnh
 * getConnection()/close() liên tiếp của tầng GUI mà vẫn cho phép mở đồng thời >= 50 kết nối thật ở tầng JDBC.
 */
public class quanlynhanghi_khachsan {

    private static final int MAX_IDLE = 64;
    private static final long VALIDATE_AFTER_IDLE_NS = 15_000_000_000L; // 15 giây

    private record PooledEntry(Connection raw, String poolKey, long returnedAtNs) {}

    private static final ConcurrentLinkedDeque<PooledEntry> POOL = new ConcurrentLinkedDeque<>();
    private static final AtomicInteger IDLE_COUNT = new AtomicInteger();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            PooledEntry entry;
            while ((entry = POOL.pollFirst()) != null) {
                IDLE_COUNT.decrementAndGet();
                closeQuietly(entry.raw());
            }
        }, "hotel-test-db-pool-shutdown"));
    }

    public static Connection getConnection() {
        try {
            String db = System.getenv("HOTEL_TEST_DB");
            if (db == null || !db.matches("(?i)[a-z0-9_]+_test")) {
                throw new IllegalStateException(
                        "Bắt buộc đặt HOTEL_TEST_DB là CSDL kiểm thử có hậu tố _test (ví dụ: Quanlykhachsan_test)");
            }
            String rawHost = System.getenv().getOrDefault("HOTEL_DB_HOST", "localhost").trim();
            String host = "localhost".equalsIgnoreCase(rawHost) ? "127.0.0.1" : rawHost;
            String port = System.getenv().getOrDefault("HOTEL_DB_PORT", "1433").trim();
            String user = System.getenv("HOTEL_DB_USER");
            String pass = System.getenv("HOTEL_DB_PASSWORD");
            String poolKey = host + ":" + port + "/" + db + "#" + (user == null ? "" : user);

            Connection physical = acquirePhysical(poolKey, host, rawHost, port, db, user, pass);
            return wrapPooled(physical, poolKey);
        } catch (SQLException e) {
            throw new IllegalStateException("Kết nối CSDL kiểm thử thất bại: " + e.getMessage(), e);
        }
    }

    private static Connection acquirePhysical(
            String poolKey, String host, String fallbackHost, String port, String db, String user, String pass)
            throws SQLException {
        long now = System.nanoTime();
        PooledEntry entry;
        while ((entry = POOL.pollFirst()) != null) {
            IDLE_COUNT.decrementAndGet();
            Connection raw = entry.raw();
            if (!poolKey.equals(entry.poolKey())) {
                closeQuietly(raw);
                continue;
            }
            try {
                if (raw.isClosed()) {
                    continue;
                }
                if (now - entry.returnedAtNs() > VALIDATE_AFTER_IDLE_NS && !raw.isValid(2)) {
                    closeQuietly(raw);
                    continue;
                }
                if (!raw.getAutoCommit()) {
                    raw.setAutoCommit(true);
                }
                return raw;
            } catch (SQLException bad) {
                closeQuietly(raw);
            }
        }

        try {
            return openNewPhysical(host, port, db, user, pass);
        } catch (SQLException firstErr) {
            if (!host.equalsIgnoreCase(fallbackHost)) {
                return openNewPhysical(fallbackHost, port, db, user, pass);
            }
            throw firstErr;
        }
    }

    private static Connection openNewPhysical(String host, String port, String db, String user, String pass)
            throws SQLException {
        String url = "jdbc:sqlserver://" + host + ":" + port
                + ";databaseName=" + db
                + ";encrypt=true;trustServerCertificate=true;loginTimeout=10"
                + ";disableStatementPooling=false;statementPoolingCacheSize=64;";
        return DriverManager.getConnection(url, user, pass);
    }

    private static void releasePhysical(Connection raw, String poolKey) {
        if (raw == null) return;
        try {
            if (raw.isClosed()) return;
            if (!raw.getAutoCommit()) {
                try {
                    raw.rollback();
                } catch (SQLException ignored) {
                }
                raw.setAutoCommit(true);
            }
            try {
                raw.clearWarnings();
            } catch (SQLException ignored) {
            }

            if (IDLE_COUNT.incrementAndGet() <= MAX_IDLE) {
                POOL.offerFirst(new PooledEntry(raw, poolKey, System.nanoTime()));
            } else {
                IDLE_COUNT.decrementAndGet();
                closeQuietly(raw);
            }
        } catch (Throwable t) {
            closeQuietly(raw);
        }
    }

    private static Connection wrapPooled(Connection raw, String poolKey) {
        AtomicBoolean closed = new AtomicBoolean(false);
        InvocationHandler handler = (Object proxy, Method method, Object[] args) -> {
            String name = method.getName();
            switch (name) {
                case "close" -> {
                    if (closed.compareAndSet(false, true)) {
                        releasePhysical(raw, poolKey);
                    }
                    return null;
                }
                case "isClosed" -> {
                    return closed.get() || raw.isClosed();
                }
                case "equals" -> {
                    return proxy == (args != null && args.length > 0 ? args[0] : null);
                }
                case "hashCode" -> {
                    return System.identityHashCode(proxy);
                }
                case "toString" -> {
                    return "PooledTestConnection[" + poolKey + ", closed=" + closed.get() + "]";
                }
            }

            if (closed.get()) {
                throw new SQLException("Connection đã đóng.");
            }
            try {
                return method.invoke(raw, args);
            } catch (InvocationTargetException e) {
                throw e.getTargetException();
            }
        };

        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                handler
        );
    }

    private static void closeQuietly(Connection c) {
        if (c != null) {
            try {
                c.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
