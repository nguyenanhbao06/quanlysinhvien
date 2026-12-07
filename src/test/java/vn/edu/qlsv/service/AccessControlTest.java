package vn.edu.qlsv.service;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import vn.edu.qlsv.dao.*;
import vn.edu.qlsv.model.*;
import static org.junit.jupiter.api.Assertions.*;

class AccessControlTest {
    private SchoolRepository school;
    private AuthRepository accounts;
    private AuthService auth;
    private User admin, first, second;
    private long studentOne, studentTwo, semester, course, otherCourse;
    @TempDir Path folder;

    @BeforeEach void setup() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        SchoolRepository.ConnectionFactory connections = () -> DriverManager.getConnection(url);
        school = new SchoolRepository(connections);
        accounts = new AuthRepository(connections);
        auth = new AuthService(accounts);
        try (var input = getClass().getResourceAsStream("/database/schema.sql");
             var connection = connections.open(); var statement = connection.createStatement()) {
            String schema = new String(input.readAllBytes(), StandardCharsets.UTF_8)
                .replace("ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci", "");
            for (String sql : schema.split(";")) if (!sql.isBlank()) statement.execute(sql);
        }
        long group = school.save(EntityType.CLASS, null, Map.of("ma_lop", "CNTT01", "ten_lop", "Lớp thử nghiệm"));
        studentOne = student("SV001", "Nguyễn An", group);
        studentTwo = student("SV002", "Trần Bình", group);
        course = school.save(EntityType.COURSE, null, Map.of("ma_mon", "JAVA", "ten_mon", "Lập trình Java", "so_tin_chi", 3));
        otherCourse = school.save(EntityType.COURSE, null, Map.of("ma_mon", "CSDL", "ten_mon", "Cơ sở dữ liệu", "so_tin_chi", 4));
        semester = school.save(EntityType.SEMESTER, null, Map.of("ten_hoc_ky", "Học kỳ 1", "nam_bat_dau", 2026,
            "nam_ket_thuc", 2027, "ngay_bat_dau", LocalDate.of(2026, 9, 1), "ngay_ket_thuc", LocalDate.of(2027, 1, 15)));
        school.save(EntityType.PLAN, null, Map.of("sinh_vien_id", studentOne, "mon_hoc_id", course, "hoc_ky_id", semester));
        school.save(EntityType.PLAN, null, Map.of("sinh_vien_id", studentTwo, "mon_hoc_id", otherCourse, "hoc_ky_id", semester));
        accounts.create("quantri", "Quản trị viên", "test-hash", Role.ADMIN, null);
        accounts.create("sinhvien1", "Nguyễn An", "test-hash", Role.USER, studentOne);
        accounts.create("sinhvien2", "Trần Bình", "test-hash", Role.USER, studentTwo);
        admin = accounts.find("quantri").orElseThrow().user();
        first = accounts.find("sinhvien1").orElseThrow().user();
        second = accounts.find("sinhvien2").orElseThrow().user();
    }
    private long student(String code, String name, long group) throws SQLException {
        return school.save(EntityType.STUDENT, null, Map.of("ma_sinh_vien", code, "ho_ten", name,
            "ngay_sinh", LocalDate.of(2005, 1, 1), "gioi_tinh", "Nam", "lop_id", group));
    }
    private SchoolAccessService access(User user) { return new SchoolAccessService(user, auth, school); }

    @Test void usersOnlyLoadTheirOwnCourses() throws Exception {
        var own = access(first).snapshot();
        assertEquals(Set.of(EntityType.PLAN), own.keySet());
        assertEquals(1, own.get(EntityType.PLAN).size());
        assertEquals("JAVA", own.get(EntityType.PLAN).getFirst().text("ma_mon"));
        assertFalse(own.get(EntityType.PLAN).getFirst().values().containsKey("sinh_vien_id_label"));
        assertEquals("CSDL", access(second).snapshot().get(EntityType.PLAN).getFirst().text("ma_mon"));
    }
    @Test void profileOnlyReturnsCurrentAccountsLinkedStudentAndNoSecrets() throws Exception {
        var own = access(first).profile();
        assertEquals("sinhvien1", own.text("ten_dang_nhap"));
        assertEquals("SV001", own.text("ma_sinh_vien"));
        assertFalse(own.values().containsKey("mat_khau_bam"));
        assertFalse(own.values().containsKey("vai_tro"));
        User forged = new User(first.id(), "fake", "Fake", Role.ADMIN, studentTwo);
        assertEquals("SV001", access(forged).profile().text("ma_sinh_vien"));
        assertEquals("SV002", access(second).profile().text("ma_sinh_vien"));
        assertTrue(access(admin).profile().text("ma_sinh_vien").isBlank());
    }

    @Test void unlinkedUserGetsNoStudentOrCourseData() throws Exception {
        accounts.create("unlinked", "Chưa liên kết", "test-hash", Role.USER, null);
        User unlinked = accounts.find("unlinked").orElseThrow().user();
        assertEquals(Map.of(EntityType.PLAN, List.of()), access(unlinked).snapshot());
        assertTrue(access(unlinked).profile().text("ma_sinh_vien").isBlank());
    }
    @Test void spoofedRoleAndStudentIdAreIgnored() throws Exception {
        User spoofed = new User(first.id(), "fake", "Fake", Role.ADMIN, studentTwo);
        assertEquals("JAVA", access(spoofed).snapshot().get(EntityType.PLAN).getFirst().text("ma_mon"));
        assertThrows(SecurityException.class, () -> access(spoofed).delete(EntityType.STUDENT, studentTwo));
    }
    @Test void usersCannotMutateExportOrManageAccounts() {
        assertThrows(SecurityException.class, () -> access(first).save(EntityType.CLASS, null, Map.of("ma_lop", "BAD", "ten_lop", "Bad")));
        assertThrows(SecurityException.class, () -> access(first).delete(EntityType.STUDENT, studentTwo));
        Path destination = folder.resolve("forbidden.csv");
        assertThrows(SecurityException.class, () -> access(first).exportCsv(EntityType.PLAN, List.of(), destination));
        assertFalse(Files.exists(destination));
        assertThrows(SecurityException.class, () -> auth.accounts(first));
        assertThrows(SecurityException.class, () -> auth.saveAccount(first, null, "newuser", "Khác", Role.ADMIN, null,
            "MatKhau123".toCharArray(), "MatKhau123".toCharArray()));
    }
    @Test void adminSeesEverythingAndExportsCsv() throws Exception {
        assertEquals(2, access(admin).snapshot().get(EntityType.PLAN).size());
        long id = school.save(EntityType.CLASS, null, Map.of("ma_lop", "TEMP", "ten_lop", "Lớp tạm"));
        access(admin).delete(EntityType.CLASS, id);
        Path file = folder.resolve("ke-hoach.csv");
        access(admin).exportCsv(EntityType.PLAN, school.findAll(EntityType.PLAN), file);
        String content = Files.readString(file);
        assertTrue(content.startsWith("\uFEFF")); assertTrue(content.contains("Nguyễn An"));
        assertTrue(content.contains("Trần Bình")); assertTrue(content.contains("Số tín chỉ"));
    }
    @Test void changingLinkAndRoleTakesEffectOnNextRequest() throws Exception {
        accounts.update(first.id(), first.displayName(), Role.USER, studentTwo, null);
        assertEquals("CSDL", access(first).snapshot().get(EntityType.PLAN).getFirst().text("ma_mon"));
        accounts.update(admin.id(), admin.displayName(), Role.USER, studentOne, null);
        assertThrows(SecurityException.class, () -> access(admin).delete(EntityType.COURSE, otherCourse));
        assertEquals(Set.of(EntityType.PLAN), access(admin).snapshot().keySet());
    }
    @Test void deletedAccountCannotKeepUsingSession() throws Exception {
        accounts.delete(first.id());
        assertThrows(SecurityException.class, () -> access(first).snapshot());
        assertThrows(SecurityException.class, () -> access(first).profile());
    }
    @Test void accountManagementCannotCreateAdminsOrPromoteUsers() throws Exception {
        char[] password = "MatKhau123".toCharArray();
        assertThrows(IllegalArgumentException.class, () -> auth.saveAccount(admin, null,
            "extraadmin", "Tài khoản mới", Role.ADMIN, null, password, password));
        assertTrue(accounts.find("extraadmin").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> auth.saveAccount(admin, first.id(),
            first.username(), first.displayName(), Role.ADMIN, null, new char[0], new char[0]));
        assertEquals(Role.USER, accounts.findById(first.id()).orElseThrow().role());
        auth.saveAccount(admin, admin.id(), admin.username(), "Tên đã sửa", Role.ADMIN, null, new char[0], new char[0]);
        assertTrue(accounts.findById(admin.id()).orElseThrow().isAdmin());
    }

    @Test void adminCanCreateLinkedAccountAndResetItsPassword() throws Exception {
        char[] password = "MatKhau123".toCharArray();
        auth.saveAccount(admin, null, "newuser", "Tài khoản mới", Role.USER, studentOne, password, password);
        User linked = auth.login("newuser", password);
        assertEquals(studentOne, linked.studentId());
        char[] changed = "MatKhauMoi123".toCharArray();
        auth.saveAccount(admin, linked.id(), linked.username(), "Tên mới", Role.USER, studentTwo, changed, changed);
        assertThrows(IllegalArgumentException.class, () -> auth.login("newuser", password));
        assertEquals(studentTwo, auth.login("newuser", changed).studentId());
    }
}
