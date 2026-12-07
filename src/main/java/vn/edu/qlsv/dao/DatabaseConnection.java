package vn.edu.qlsv.dao;

import java.sql.SQLException;
import vn.edu.qlsv.config.DatabaseConfig;

/** Kiểm tra kết nối bằng một truy vấn chỉ đọc, tự đóng tài nguyên JDBC. */
public final class DatabaseConnection {
    private DatabaseConnection() { }

    public static String check(String host, int port, String database,
                               String username, String password) throws SQLException {
        var config = new DatabaseConfig(host, port, database, username, password);
        try (var connection = config.open();
             var statement = connection.prepareStatement("SELECT DATABASE(), VERSION()");
             var result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("Truy vấn không trả về kết quả.");
            }
            return "Kết nối thành công!\nCơ sở dữ liệu: " + result.getString(1)
                    + "\nMySQL Server: " + result.getString(2);
        }
    }
}
