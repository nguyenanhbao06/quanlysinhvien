package vn.edu.qlsv.dao;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.edu.qlsv.model.EntityType;
import vn.edu.qlsv.service.SchoolService;
import static org.junit.jupiter.api.Assertions.*;

/** Kiểm thử DAO với H2 chế độ MySQL, không sử dụng dữ liệu MySQL cá nhân. */
class SchoolRepositoryTest {
    private SchoolRepository repository;
    private String databaseUrl;
    private long classId, studentId, courseId, semesterId;

    @BeforeEach void setup() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        databaseUrl = url;
        repository = new SchoolRepository(() -> DriverManager.getConnection(url));
        try (var input = getClass().getResourceAsStream("/database/schema.sql")) {
            // Chỉ bỏ tùy chọn engine/charset riêng của MySQL; giữ nguyên cột và ràng buộc.
            String schema = new String(Objects.requireNonNull(input).readAllBytes(), StandardCharsets.UTF_8)
                .replace("ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci", "");
            try (var connection = DriverManager.getConnection(url); var statement = connection.createStatement()) {
                for (String sql : schema.split(";")) if (!sql.isBlank()) statement.execute(sql);
            }
        }
        classId = save(EntityType.CLASS, Map.of("ma_lop", "CNTT01", "ten_lop", "Công nghệ thông tin 01"));
        studentId = save(EntityType.STUDENT, Map.of("ma_sinh_vien", "SV001", "ho_ten", "Nguyễn An",
            "ngay_sinh", LocalDate.of(2005, 9, 25), "gioi_tinh", "Nam", "lop_id", classId));
        courseId = save(EntityType.COURSE, Map.of("ma_mon", "JAVA", "ten_mon", "Lập trình Java", "so_tin_chi", 3));
        semesterId = save(EntityType.SEMESTER, Map.of("ten_hoc_ky", "Học kỳ 1", "nam_bat_dau", 2026,
            "nam_ket_thuc", 2027, "ngay_bat_dau", LocalDate.of(2026, 9, 1), "ngay_ket_thuc", LocalDate.of(2027, 1, 15)));
    }
    private long save(EntityType type, Map<String, Object> values) throws SQLException {
        return repository.save(type, null, SchoolService.validate(type, values));
    }
    private Map<String, Object> plan() {
        return Map.of("sinh_vien_id", studentId, "mon_hoc_id", courseId, "hoc_ky_id", semesterId);
    }
    @Test void crudAndVietnameseRoundTrip() throws Exception {
        assertEquals("Nguyễn An", repository.findAll(EntityType.STUDENT).getFirst().text("ho_ten"));
        repository.save(EntityType.CLASS, classId, Map.of("ma_lop", "CNTT01", "ten_lop", "Lớp cập nhật"));
        assertTrue(repository.findAll(EntityType.STUDENT).getFirst().text("lop_id_label").contains("Lớp cập nhật"));
        long temporary = save(EntityType.CLASS, Map.of("ma_lop", "TEMP", "ten_lop", "Lớp tạm"));
        repository.delete(EntityType.CLASS, temporary);
        assertEquals(1, repository.findAll(EntityType.CLASS).size());
    }
    @Test void joinsPlanAndReadsCredits() throws Exception {
        save(EntityType.PLAN, plan());
        var row = repository.findAll(EntityType.PLAN).getFirst();
        assertTrue(row.text("sinh_vien_id_label").contains("SV001"));
        assertTrue(row.text("mon_hoc_id_label").contains("Lập trình Java"));
        assertTrue(row.text("hoc_ky_id_label").contains("2026"));
        assertEquals(3, ((Number) row.value("so_tin_chi")).intValue());
    }
    @Test void rejectsDuplicateCode() {
        assertThrows(SQLException.class, () -> save(EntityType.CLASS, Map.of("ma_lop", "CNTT01", "ten_lop", "Trùng")));
    }
    @Test void rejectsDuplicatePlan() throws Exception {
        save(EntityType.PLAN, plan());
        assertThrows(SQLException.class, () -> save(EntityType.PLAN, plan()));
    }
    @Test void protectsReferencedRowsAndAllowsOrderedDeletion() throws Exception {
        long planId = save(EntityType.PLAN, plan());
        assertThrows(SQLException.class, () -> repository.delete(EntityType.CLASS, classId));
        assertThrows(SQLException.class, () -> repository.delete(EntityType.STUDENT, studentId));
        assertThrows(SQLException.class, () -> repository.delete(EntityType.COURSE, courseId));
        assertThrows(SQLException.class, () -> repository.delete(EntityType.SEMESTER, semesterId));
        repository.delete(EntityType.PLAN, planId);
        repository.delete(EntityType.STUDENT, studentId);
        repository.delete(EntityType.CLASS, classId);
        assertTrue(repository.findAll(EntityType.STUDENT).isEmpty());
    }
    @Test void parametersPreserveSqlLikeText() throws Exception {
        save(EntityType.CLASS, Map.of("ma_lop", "SAFE", "ten_lop", "O'Brien; DROP TABLE lop; --"));
        assertEquals(2, repository.findAll(EntityType.CLASS).size());
    }
    @Test void sameCourseAllowedInDifferentSemester() throws Exception {
        save(EntityType.PLAN, plan());
        long second = save(EntityType.SEMESTER, Map.of("ten_hoc_ky", "Học kỳ 2", "nam_bat_dau", 2026,
            "nam_ket_thuc", 2027, "ngay_bat_dau", LocalDate.of(2027, 2, 1), "ngay_ket_thuc", LocalDate.of(2027, 6, 1)));
        save(EntityType.PLAN, Map.of("sinh_vien_id", studentId, "mon_hoc_id", courseId, "hoc_ky_id", second));
        assertEquals(2, repository.findAll(EntityType.PLAN).size());
    }

    @Test void sampleDataIsRepeatableAndPreservesExistingEdits() throws Exception {
        runSeed();
        assertEquals(3, repository.findAll(EntityType.CLASS).size());
        assertEquals(6, repository.findAll(EntityType.STUDENT).size());
        assertEquals(5, repository.findAll(EntityType.COURSE).size());
        assertEquals(2, repository.findAll(EntityType.SEMESTER).size());
        assertEquals(20, repository.findAll(EntityType.PLAN).size());
        var student = repository.findAll(EntityType.STUDENT).stream()
            .filter(row -> row.text("ma_sinh_vien").equals("DEMO-SV001")).findFirst().orElseThrow();
        var values = new HashMap<>(student.values());
        values.put("ho_ten", "Tên đã chỉnh sửa");
        repository.save(EntityType.STUDENT, student.id(), values);
        runSeed();
        assertEquals(6, repository.findAll(EntityType.STUDENT).size());
        assertEquals(20, repository.findAll(EntityType.PLAN).size());
        assertEquals("Tên đã chỉnh sửa", repository.findAll(EntityType.STUDENT).stream()
            .filter(row -> row.id() == student.id()).findFirst().orElseThrow().text("ho_ten"));
        var plans = repository.findAll(EntityType.PLAN).stream()
            .filter(row -> ((Number) row.value("sinh_vien_id")).longValue() == student.id()).toList();
        assertEquals(4, plans.size());
        assertEquals(13, plans.stream().mapToInt(row -> ((Number) row.value("so_tin_chi")).intValue()).sum());
    }

    private void runSeed() throws Exception {
        // H2 không có USE/SET NAMES của MySQL; giữ nguyên các lệnh thêm dữ liệu.
        String script = java.nio.file.Files.readString(java.nio.file.Path.of("database/seed.sql"), StandardCharsets.UTF_8)
            .replaceAll("(?m)^--.*$", "")
            .replace("USE quan_ly_sinh_vien;", "").replace("SET NAMES utf8mb4;", "")
            .replace("START TRANSACTION;", "").replace("COMMIT;", "");
        try (var connection = DriverManager.getConnection(databaseUrl); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            for (String sql : script.split(";")) if (!sql.isBlank()) statement.execute(sql);
            connection.commit();
        }
    }
}
