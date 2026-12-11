package data;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public class quanlynhanghi_khachsan {
    private static final String SERVER_IP = "localhost";
    private static final String PORT = "1433";
    private static final String DATABASE_NAME = "Quanlykhachsan";
    private static final String USER = "sa";
    private static final String PASSWORD = "11111111";
    private static final String URL =
            "jdbc:sqlserver://" + SERVER_IP + ":" + PORT + ";"
            + "databaseName=" + DATABASE_NAME + ";"
            + "encrypt=true;"
            + "trustServerCertificate=true;";

    public static Connection getConnection() {
        try {
            // Kiểm tra Driver SQL Server
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            if (conn != null) {
                System.out.println("Kết nối SQL Server thành công!");
            }
            return conn;
        } catch (ClassNotFoundException e) {
            System.err.println("LỖI: Thiếu thư viện JDBC Driver SQL Server!");
            System.err.println("Hãy kiểm tra file mssql-jdbc đã được thêm vào project chưa.");
            e.printStackTrace();
        } catch (SQLException e) {
            System.err.println("LỖI KẾT NỐI SQL SERVER!");
            System.err.println("Thông tin kết nối hiện tại:");
            System.err.println("- Server IP: " + SERVER_IP);
            System.err.println("- Port: " + PORT);
            System.err.println("- Database: " + DATABASE_NAME);
            System.err.println("- User: " + USER);
            System.err.println();
            System.err.println("Cần kiểm tra:");
            System.err.println("1. SQL Server trên máy chủ đã Start chưa.");
            System.err.println("2. SQL Server đã bật TCP/IP chưa.");
            System.err.println("3. Firewall đã mở cổng " + PORT + " chưa.");
            System.err.println("4. Máy khác có ping được IP " + SERVER_IP + " không.");
            System.err.println("5. Tên database, tài khoản, mật khẩu có đúng không.");
            e.printStackTrace();
        }
        return null;
    }
}

