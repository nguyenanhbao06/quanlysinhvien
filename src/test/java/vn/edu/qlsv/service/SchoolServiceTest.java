package vn.edu.qlsv.service;

import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import vn.edu.qlsv.model.EntityType;
import static org.junit.jupiter.api.Assertions.*;

class SchoolServiceTest {
    private Map<String, Object> student() {
        return new HashMap<>(Map.of("ma_sinh_vien", " SV001 ", "ho_ten", " Nguyễn An ",
            "ngay_sinh", LocalDate.of(2005, 9, 25), "gioi_tinh", "Nam", "lop_id", 1L));
    }
    private Map<String, Object> semester() {
        return new HashMap<>(Map.of("ten_hoc_ky", "Học kỳ 1", "nam_bat_dau", "2026", "nam_ket_thuc", "2027",
            "ngay_bat_dau", LocalDate.of(2026, 9, 1), "ngay_ket_thuc", LocalDate.of(2027, 1, 15)));
    }
    @Test void trimsAndPreservesVietnamese() {
        var result = SchoolService.validate(EntityType.STUDENT, student());
        assertEquals("SV001", result.get("ma_sinh_vien"));
        assertEquals("Nguyễn An", result.get("ho_ten"));
        assertNull(result.get("email"));
    }
    @Test void rejectsRequiredBlank() {
        var values = student(); values.put("ho_ten", "  ");
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.STUDENT, values));
    }
    @Test void rejectsFutureBirthday() {
        var values = student(); values.put("ngay_sinh", LocalDate.now().plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.STUDENT, values));
    }
    @Test void rejectsMalformedEmail() {
        var values = student(); values.put("email", "an@@mail.com");
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.STUDENT, values));
    }
    @Test void rejectsMissingClass() {
        var values = student(); values.remove("lop_id");
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.STUDENT, values));
    }
    @Test void rejectsOverlongCode() {
        var values = student(); values.put("ma_sinh_vien", "X".repeat(31));
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.STUDENT, values));
    }
    @Test void creditsMustBePositiveInteger() {
        for (String credits : List.of("0", "-2", "1.5", "abc")) {
            assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.COURSE,
                Map.of("ma_mon", "JAVA", "ten_mon", "Lập trình Java", "so_tin_chi", credits)));
        }
    }
    @Test void semesterRequiresConsecutiveYears() {
        var values = semester(); values.put("nam_ket_thuc", "2029");
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.SEMESTER, values));
    }
    @Test void semesterRejectsReversedDates() {
        var values = semester(); values.put("ngay_ket_thuc", LocalDate.of(2026, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.SEMESTER, values));
    }
    @Test void validSemesterConvertsNumericInput() {
        assertEquals(2026, SchoolService.validate(EntityType.SEMESTER, semester()).get("nam_bat_dau"));
    }
    @Test void planRequiresAllThreeReferences() {
        assertThrows(IllegalArgumentException.class, () -> SchoolService.validate(EntityType.PLAN,
            Map.of("sinh_vien_id", 1L, "mon_hoc_id", 2L)));
    }
    @Test void friendlyErrorsForDuplicateAndForeignKey() {
        assertTrue(SchoolService.errorMessage(new java.sql.SQLException("duplicate", "23000", 1062)).contains("trùng"));
        assertTrue(SchoolService.errorMessage(new java.sql.SQLException("foreign key", "23000", 1451)).contains("đang được sử dụng"));
    }
}
