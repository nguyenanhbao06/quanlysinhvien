package vn.edu.qlsv.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Thông tin phiên làm việc; mật khẩu chỉ được giữ trong bộ nhớ. */
public record DatabaseConfig(String host, int port, String database, String username, String password) {
    @Override public String toString() {
        return "DatabaseConfig[host=" + host + ", port=" + port + ", database=" + database + ", username=" + username + ", password=***]";
    }
    public Connection open() throws SQLException {
        Properties properties = new Properties();
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        properties.setProperty("connectTimeout", "5000");
        properties.setProperty("socketTimeout", "15000");
        properties.setProperty("allowPublicKeyRetrieval", "true");
        return DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + database, properties);
    }
}
