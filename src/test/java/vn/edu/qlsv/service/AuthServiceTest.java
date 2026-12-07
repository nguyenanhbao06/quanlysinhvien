package vn.edu.qlsv.service;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.edu.qlsv.dao.AuthRepository;
import vn.edu.qlsv.model.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    private AuthService service;
    private AuthRepository repository;
    @BeforeEach void setup() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        repository = new AuthRepository(() -> DriverManager.getConnection(url));
        service = new AuthService(repository);
        try (var input = getClass().getResourceAsStream("/database/schema.sql");
             var connection = DriverManager.getConnection(url); var statement = connection.createStatement()) {
            String script = new String(input.readAllBytes(), StandardCharsets.UTF_8)
                .replace("ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci", "");
            for (String sql : script.split(";")) if (!sql.isBlank()) statement.execute(sql);
            statement.execute("INSERT INTO lop(id,ma_lop,ten_lop) VALUES (1,'CNTT01','Lớp thử nghiệm')");
            statement.execute("INSERT INTO sinh_vien(id,ma_sinh_vien,ho_ten,ngay_sinh,gioi_tinh,lop_id) VALUES (1,'SV001','Nguyễn An','2005-01-01','Nam',1)");
        }
    }
    private char[] password() { return "MatKhau-123".toCharArray(); }
    private void register() throws Exception { service.bootstrap(" QuanLy ", " Nguyễn An ", password()); }

    @Test void registersAndLogsInWithNormalizedUsername() throws Exception {
        register();
        var user = service.login("QUANLY", password());
        assertEquals("quanly", user.username());
        assertEquals("Nguyễn An", user.displayName());
        assertNotEquals("MatKhau-123", repository.find("quanly").orElseThrow().passwordHash());
    }
    @Test void wrongPasswordAndMissingUserHaveSameError() throws Exception {
        register();
        var first = assertThrows(IllegalArgumentException.class, () -> service.login("quanly", "wrong-password".toCharArray()));
        var second = assertThrows(IllegalArgumentException.class, () -> service.login("missing", password()));
        assertEquals(first.getMessage(), second.getMessage());
    }
    @Test void rejectsDuplicateWithoutChangingExistingPassword() throws Exception {
        register();
        User admin = service.login("quanly", password());
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "quanly", "Khác", Role.USER, 1L,
            "Different-123".toCharArray(), "Different-123".toCharArray()));
        assertEquals("Nguyễn An", service.login("quanly", password()).displayName());
    }
    @Test void rejectsInvalidAccountFields() throws Exception {
        register();
        User admin = service.login("quanly", password());
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "a", "An", Role.USER, 1L, password(), password()));
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "valid", "  ", Role.USER, 1L, password(), password()));
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "valid", "An", Role.USER, 1L, "short".toCharArray(), "short".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "valid", "An", Role.USER, 1L, password(), "mismatch".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "valid", "An", Role.USER, 1L, "        ".toCharArray(), "        ".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, null, "valid", "An", Role.USER, null, password(), password()));
        assertThrows(IllegalArgumentException.class, () -> service.saveAccount(admin, admin.id(), "quanly", "An", Role.USER, 1L, password(), password()));
        assertThrows(IllegalArgumentException.class, () -> service.deleteAccount(admin, admin.id()));
    }
    @Test void bootstrapNeverOverridesExistingAccount() throws Exception {
        register();
        service.bootstrap("replacement", "Khác", "Different-123".toCharArray());
        assertTrue(repository.find("replacement").isEmpty());
        assertTrue(service.login("quanly", password()).isAdmin());
    }
    @Test void separateSaltsAndTamperDetection() {
        String first = PasswordHasher.hash(password());
        String second = PasswordHasher.hash(password());
        assertNotEquals(first, second);
        assertTrue(PasswordHasher.verify(password(), first));
        assertFalse(PasswordHasher.verify("different".toCharArray(), first));
        assertFalse(PasswordHasher.verify(password(), "broken-hash"));
    }
}
