package vn.edu.qlsv.dao;

import java.sql.*;
import java.util.*;
import vn.edu.qlsv.config.DatabaseConfig;
import vn.edu.qlsv.model.User;
import vn.edu.qlsv.model.Role;

/** Lưu và tra cứu tài khoản ứng dụng, tách khỏi tài khoản MySQL. */
public final class AuthRepository {
    public record Account(User user, String passwordHash) { }
    public record ManagedAccount(User user, String studentLabel) { }
    private final SchoolRepository.ConnectionFactory connections;
    public AuthRepository(DatabaseConfig config) { this(config::open); }
    public AuthRepository(SchoolRepository.ConnectionFactory connections) { this.connections = connections; }

    public Optional<Account> find(String username) throws SQLException {
        try (var connection = connections.open();
             var statement = connection.prepareStatement("SELECT * FROM tai_khoan WHERE ten_dang_nhap=?")) {
            statement.setString(1, username);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) return Optional.empty();
                return Optional.of(new Account(readUser(rows), rows.getString("mat_khau_bam")));
            }
        }
    }

    public void create(String username, String displayName, String hash, Role role, Long studentId) throws SQLException {
        try (var connection = connections.open();
             var statement = connection.prepareStatement("INSERT INTO tai_khoan(ten_dang_nhap, ho_ten, mat_khau_bam, vai_tro, sinh_vien_id) VALUES (?,?,?,?,?)")) {
            statement.setString(1, username);
            statement.setString(2, displayName);
            statement.setString(3, hash);
            statement.setString(4, role.name());
            statement.setObject(5, studentId);
            statement.executeUpdate();
        }
    }

    public Optional<User> findById(long id) throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement("SELECT * FROM tai_khoan WHERE id=?")) {
            statement.setLong(1, id);
            try (var rows = statement.executeQuery()) { return rows.next() ? Optional.of(readUser(rows)) : Optional.empty(); }
        }
    }

    public boolean hasAccounts() throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement("SELECT id FROM tai_khoan LIMIT 1"); var rows = statement.executeQuery()) {
            return rows.next();
        }
    }

    public List<ManagedAccount> list() throws SQLException {
        List<ManagedAccount> result = new ArrayList<>();
        try (var connection = connections.open(); var statement = connection.prepareStatement("""
            SELECT a.*, CONCAT(s.ma_sinh_vien,' · ',s.ho_ten) AS sinh_vien_label
            FROM tai_khoan a LEFT JOIN sinh_vien s ON s.id=a.sinh_vien_id ORDER BY a.id
            """); var rows = statement.executeQuery()) {
            while (rows.next()) result.add(new ManagedAccount(readUser(rows), Objects.toString(rows.getString("sinh_vien_label"), "Chưa liên kết")));
        }
        return result;
    }

    public void update(long id, String name, Role role, Long studentId, String newHash) throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement("""
            UPDATE tai_khoan SET ho_ten=?,vai_tro=?,sinh_vien_id=?,mat_khau_bam=COALESCE(?,mat_khau_bam) WHERE id=?
            """)) {
            statement.setString(1, name); statement.setString(2, role.name()); statement.setObject(3, studentId);
            statement.setString(4, newHash); statement.setLong(5, id); statement.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (var connection = connections.open(); var statement = connection.prepareStatement("DELETE FROM tai_khoan WHERE id=?")) {
            statement.setLong(1, id); statement.executeUpdate();
        }
    }

    private static User readUser(ResultSet rows) throws SQLException {
        long student = rows.getLong("sinh_vien_id");
        Long studentId = rows.wasNull() ? null : student;
        return new User(rows.getLong("id"), rows.getString("ten_dang_nhap"), rows.getString("ho_ten"), Role.valueOf(rows.getString("vai_tro")), studentId);
    }
}
