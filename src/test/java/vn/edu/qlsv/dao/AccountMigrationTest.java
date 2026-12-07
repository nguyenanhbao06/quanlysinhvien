package vn.edu.qlsv.dao;

import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccountMigrationTest {
    @Test void migratesLegacyAccountsOnceWithoutLosingHashes() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE";
        try (var connection = DriverManager.getConnection(url); var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE sinh_vien(id BIGINT PRIMARY KEY)");
            statement.execute("CREATE TABLE tai_khoan(id BIGINT PRIMARY KEY, ten_dang_nhap VARCHAR(30),ho_ten VARCHAR(120),mat_khau_bam VARCHAR(255))");
            statement.execute("INSERT INTO tai_khoan VALUES(1,'first','Đầu tiên','keep-hash'),(2,'second','Thứ hai','second-hash')");
            AccountMigration.upgrade(connection);
            AccountMigration.upgrade(connection);
            try (var rows = statement.executeQuery("SELECT * FROM tai_khoan ORDER BY id")) {
                assertTrue(rows.next()); assertEquals("ADMIN", rows.getString("vai_tro"));
                assertEquals("keep-hash", rows.getString("mat_khau_bam"));
                assertTrue(rows.next()); assertEquals("USER", rows.getString("vai_tro"));
                assertNull(rows.getObject("sinh_vien_id"));
            }
            assertThrows(SQLException.class, () -> statement.execute("UPDATE tai_khoan SET sinh_vien_id=999 WHERE id=2"));
        }
    }
}
