package vn.edu.qlsv.dao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;
import vn.edu.qlsv.config.DatabaseConfig;
import vn.edu.qlsv.model.*;

/** DAO dùng chung cho các danh mục đã định nghĩa; mọi giá trị đều được bind bằng JDBC. */
public class SchoolRepository {
    @FunctionalInterface
    public interface ConnectionFactory { Connection open() throws SQLException; }
    private final ConnectionFactory connections;
    public SchoolRepository(DatabaseConfig config) { this(config::open); }
    public SchoolRepository(ConnectionFactory connections) { this.connections = connections; }

    public void initialize() throws SQLException, IOException {
        try (var input = SchoolRepository.class.getResourceAsStream("/database/schema.sql")) {
            if (input == null) throw new IOException("Thiếu tệp database/schema.sql.");
            String script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (var connection = connections.open(); var statement = connection.createStatement()) {
                for (String sql : script.split(";")) if (!sql.isBlank()) statement.execute(sql);
                AccountMigration.upgrade(connection);
            }
        }
    }

    public List<DataRow> findAll(EntityType type) throws SQLException {
        // JOIN cung cấp nhãn tham chiếu để tìm kiếm/lọc theo tên thay vì mã ID nội bộ.
        String sql = switch (type) {
            case STUDENT -> "SELECT t.*, CONCAT(l.ma_lop, ' · ', l.ten_lop) AS lop_id_label FROM sinh_vien t JOIN lop l ON l.id=t.lop_id ORDER BY t.id DESC";
            case PLAN -> """
                SELECT t.*, CONCAT(s.ma_sinh_vien, ' · ', s.ho_ten) AS sinh_vien_id_label,
                  CONCAT(m.ma_mon, ' · ', m.ten_mon) AS mon_hoc_id_label,
                  CONCAT(h.ten_hoc_ky, ' · ', h.nam_bat_dau, '–', h.nam_ket_thuc) AS hoc_ky_id_label,
                  m.so_tin_chi
                FROM ke_hoach_hoc_tap t
                JOIN sinh_vien s ON s.id=t.sinh_vien_id
                JOIN mon_hoc m ON m.id=t.mon_hoc_id
                JOIN hoc_ky h ON h.id=t.hoc_ky_id ORDER BY t.id DESC
                """;
            default -> "SELECT * FROM " + type.table + " ORDER BY id DESC";
        };
        List<DataRow> rows = new ArrayList<>();
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql);
             var results = statement.executeQuery()) {
            var meta = results.getMetaData();
            while (results.next()) {
                Map<String, Object> values = new LinkedHashMap<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    Object value = results.getObject(i);
                    if (value instanceof java.sql.Date date) value = date.toLocalDate();
                    values.put(meta.getColumnLabel(i), value);
                }
                rows.add(new DataRow(results.getLong("id"), values));
            }
        }
        return rows;
    }

    /** Chỉ lấy môn của sinh viên gắn với tài khoản; không tải dữ liệu người khác lên giao diện. */
    public List<DataRow> findMyCourses(long accountId) throws SQLException {
        String sql = """
            SELECT k.id, k.sinh_vien_id, k.mon_hoc_id, k.hoc_ky_id, k.ghi_chu,
                m.ma_mon, m.ten_mon, m.so_tin_chi,
                CONCAT(m.ma_mon, ' · ', m.ten_mon) AS mon_hoc_id_label,
                CONCAT(h.ten_hoc_ky, ' · ', h.nam_bat_dau, '–', h.nam_ket_thuc) AS hoc_ky_id_label,
                h.ngay_bat_dau, h.ngay_ket_thuc
            FROM ke_hoach_hoc_tap k
            JOIN mon_hoc m ON m.id=k.mon_hoc_id
            JOIN hoc_ky h ON h.id=k.hoc_ky_id
            JOIN tai_khoan a ON a.sinh_vien_id=k.sinh_vien_id
            WHERE a.id=? AND a.vai_tro='USER'
            ORDER BY h.nam_bat_dau DESC, h.ngay_bat_dau DESC, m.ma_mon
            """;
        List<DataRow> rows = new ArrayList<>();
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            try (var results = statement.executeQuery()) {
                while (results.next()) {
                    Map<String, Object> values = new LinkedHashMap<>();
                    for (int i = 1; i <= results.getMetaData().getColumnCount(); i++) {
                        Object value = results.getObject(i);
                        if (value instanceof java.sql.Date date) value = date.toLocalDate();
                        values.put(results.getMetaData().getColumnLabel(i), value);
                    }
                    rows.add(new DataRow(results.getLong("id"), values));
                }
            }
        }
        return rows;
    }

    /** Hồ sơ của tài khoản hiện hành; không nhận mã sinh viên từ giao diện. */
    public DataRow findMyProfile(long accountId) throws SQLException {
        String sql = """
            SELECT a.id, a.ten_dang_nhap, a.ho_ten AS ten_hien_thi,
                s.ma_sinh_vien, s.ho_ten, s.ngay_sinh, s.gioi_tinh,
                s.email, s.so_dien_thoai, s.dia_chi,
                CONCAT(l.ma_lop, ' · ', l.ten_lop) AS lop_label
            FROM tai_khoan a
            LEFT JOIN sinh_vien s ON s.id=a.sinh_vien_id
            LEFT JOIN lop l ON l.id=s.lop_id
            WHERE a.id=?
            """;
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            try (var results = statement.executeQuery()) {
                if (!results.next()) throw new SQLException("Tài khoản không còn tồn tại.");
                Map<String, Object> values = new LinkedHashMap<>();
                for (int i = 1; i <= results.getMetaData().getColumnCount(); i++) {
                    Object value = results.getObject(i);
                    if (value instanceof java.sql.Date date) value = date.toLocalDate();
                    values.put(results.getMetaData().getColumnLabel(i), value);
                }
                return new DataRow(results.getLong("id"), values);
            }
        }
    }

    public long save(EntityType type, Long id, Map<String, Object> values) throws SQLException {
        String columns = type.fields.stream().map(Field::name).collect(Collectors.joining(","));
        String placeholders = type.fields.stream().map(f -> "?").collect(Collectors.joining(","));
        String updates = type.fields.stream().map(f -> f.name() + "=?").collect(Collectors.joining(","));
        String sql = id == null ? "INSERT INTO " + type.table + " (" + columns + ") VALUES (" + placeholders + ")"
                : "UPDATE " + type.table + " SET " + updates + " WHERE id=?";
        try (var connection = connections.open(); var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int index = 1;
            for (Field field : type.fields) {
                Object value = values.get(field.name());
                if (value instanceof java.time.LocalDate date) value = java.sql.Date.valueOf(date);
                statement.setObject(index++, value);
            }
            if (id != null) statement.setLong(index, id);
            int affected = statement.executeUpdate();
            if (id != null) {
                // MySQL có thể trả 0 khi cập nhật cùng giá trị; kiểm tra bản ghi có còn tồn tại.
                if (affected == 0 && !exists(connection, type, id)) throw new SQLException("Bản ghi đã bị xóa. Hãy làm mới danh sách.");
                return id;
            }
            try (var keys = statement.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
                throw new SQLException("Không nhận được mã bản ghi mới.");
            }
        }
    }

    private boolean exists(Connection connection, EntityType type, long id) throws SQLException {
        try (var statement = connection.prepareStatement("SELECT id FROM " + type.table + " WHERE id=?")) {
            statement.setLong(1, id);
            try (var result = statement.executeQuery()) { return result.next(); }
        }
    }

    public void delete(EntityType type, long id) throws SQLException {
        try (var connection = connections.open();
             var statement = connection.prepareStatement("DELETE FROM " + type.table + " WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0) throw new SQLException("Bản ghi đã bị xóa. Hãy làm mới danh sách.");
        }
    }

    /** Đọc toàn bộ danh mục cho bộ lọc và biểu mẫu, gọi ở luồng nền. */
    public Map<EntityType, List<DataRow>> snapshot() throws SQLException {
        Map<EntityType, List<DataRow>> data = new EnumMap<>(EntityType.class);
        for (EntityType type : EntityType.values()) data.put(type, findAll(type));
        return data;
    }
}
