package vn.edu.qlsv.dao;

import java.sql.*;

/** Nâng cấp tài khoản cũ, không xóa hồ sơ hoặc mật khẩu đã có. */
public final class AccountMigration {
    private AccountMigration() { }
    public static void upgrade(Connection connection) throws SQLException {
        boolean legacy = !hasColumn(connection, "vai_tro");
        try (var statement = connection.createStatement()) {
            if (legacy) statement.execute("ALTER TABLE tai_khoan ADD COLUMN vai_tro VARCHAR(10) NOT NULL DEFAULT 'USER'");
            if (!hasColumn(connection, "sinh_vien_id"))
                statement.execute("ALTER TABLE tai_khoan ADD COLUMN sinh_vien_id BIGINT NULL");
            if (legacy) {
                // Trước đây mọi tài khoản đều quản lý. Giữ tài khoản đầu tiên làm quản trị viên.
                Long first = null;
                try (var rows = statement.executeQuery("SELECT id FROM tai_khoan ORDER BY id LIMIT 1")) {
                    if (rows.next()) first = rows.getLong(1);
                }
                if (first != null) try (var update = connection.prepareStatement("UPDATE tai_khoan SET vai_tro='ADMIN' WHERE id=?")) {
                    update.setLong(1, first); update.executeUpdate();
                }
            }
            boolean linked = false;
            try (var keys = connection.getMetaData().getImportedKeys(connection.getCatalog(), null, "tai_khoan")) {
                while (keys.next()) if ("sinh_vien_id".equalsIgnoreCase(keys.getString("FKCOLUMN_NAME"))) linked = true;
            }
            if (!linked) statement.execute("ALTER TABLE tai_khoan ADD CONSTRAINT fk_tai_khoan_sv FOREIGN KEY (sinh_vien_id) REFERENCES sinh_vien(id) ON DELETE RESTRICT");
        }
    }
    private static boolean hasColumn(Connection connection, String name) throws SQLException {
        try (var columns = connection.getMetaData().getColumns(connection.getCatalog(), null, "tai_khoan", name)) {
            return columns.next();
        }
    }
}
