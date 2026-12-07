package vn.edu.qlsv.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import vn.edu.qlsv.dao.SchoolRepository;
import vn.edu.qlsv.model.*;

/** Nghiệp vụ dùng chung, độc lập JavaFX để có thể kiểm thử. */
public final class SchoolService {
    private final SchoolRepository repository;
    public SchoolService(SchoolRepository repository) { this.repository = repository; }

    public void save(EntityType type, Long id, Map<String, Object> input) throws SQLException {
        repository.save(type, id, validate(type, input));
    }

    public static Map<String, Object> validate(EntityType type, Map<String, Object> input) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Field field : type.fields) {
            Object value = input.get(field.name());
            if (value instanceof String text) value = text.trim();
            if (value instanceof String text && text.isEmpty()) value = null;
            if (field.required() && value == null) fail("Vui lòng nhập " + field.label().toLowerCase() + ".");
            if (value != null) {
                switch (field.kind()) {
                    case TEXT, CHOICE -> {
                        if (!(value instanceof String)) fail(field.label() + " không hợp lệ.");
                        if (value.toString().length() > field.maxLength()) fail(field.label() + " tối đa " + field.maxLength() + " ký tự.");
                    }
                    case DATE -> { if (!(value instanceof LocalDate)) fail(field.label() + " phải là ngày hợp lệ."); }
                    case INTEGER -> {
                        try { value = Integer.valueOf(value.toString()); }
                        catch (NumberFormatException exception) { fail(field.label() + " phải là số nguyên."); }
                    }
                    case REFERENCE -> {
                        try { value = Long.valueOf(value.toString()); }
                        catch (NumberFormatException exception) { fail("Vui lòng chọn " + field.label().toLowerCase() + "."); }
                        if (((Number) value).longValue() <= 0) fail(field.label() + " không hợp lệ.");
                    }
                }
            }
            values.put(field.name(), value);
        }
        if (type == EntityType.STUDENT) {
            LocalDate birthday = (LocalDate) values.get("ngay_sinh");
            if (birthday.isAfter(LocalDate.now())) fail("Ngày sinh không được nằm trong tương lai.");
            if (!List.of("Nam", "Nữ", "Khác").contains(values.get("gioi_tinh"))) fail("Giới tính không hợp lệ.");
            String email = (String) values.get("email");
            if (email != null && !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) fail("Địa chỉ thư điện tử không hợp lệ.");
            String phone = (String) values.get("so_dien_thoai");
            if (phone != null && !phone.matches("\\+?[0-9][0-9 .()-]{5,19}")) fail("Số điện thoại không hợp lệ.");
        }
        if (type == EntityType.COURSE && (Integer) values.get("so_tin_chi") <= 0) fail("Số tín chỉ phải lớn hơn 0.");
        if (type == EntityType.SEMESTER) {
            int start = (Integer) values.get("nam_bat_dau");
            int end = (Integer) values.get("nam_ket_thuc");
            if (start < 1900 || start > 9998 || end != start + 1) fail("Năm học phải gồm hai năm liên tiếp, ví dụ 2026–2027.");
            LocalDate first = (LocalDate) values.get("ngay_bat_dau");
            LocalDate last = (LocalDate) values.get("ngay_ket_thuc");
            if (last.isBefore(first)) fail("Ngày kết thúc không được trước ngày bắt đầu.");
        }
        return values;
    }

    private static void fail(String message) { throw new IllegalArgumentException(message); }

    public static String errorMessage(Throwable error) {
        if (error instanceof SQLException sql) {
            return switch (sql.getErrorCode()) {
                case 1062 -> "Dữ liệu bị trùng. Kiểm tra mã, học kỳ hoặc môn đã có trong kế hoạch.";
                case 1451 -> "Bản ghi đang được sử dụng. Hãy xử lý kế hoạch học tập, lớp hoặc tài khoản liên kết trước.";
                case 1452 -> "Dữ liệu tham chiếu không còn tồn tại. Hãy làm mới danh sách và chọn lại.";
                case 1045 -> "Tài khoản hoặc mật khẩu cơ sở dữ liệu chưa đúng. Hãy kiểm tra cấu hình kết nối.";
                case 1049 -> "Cơ sở dữ liệu chưa tồn tại. Hãy kiểm tra tên cơ sở dữ liệu.";
                case 1142, 1044 -> "Tài khoản kết nối chưa đủ quyền tạo bảng hoặc truy cập dữ liệu.";
                default -> sql.getSQLState() != null && sql.getSQLState().startsWith("08")
                    ? "Không kết nối được cơ sở dữ liệu. Hãy kiểm tra máy chủ và kết nối mạng."
                    : "Không thực hiện được thao tác dữ liệu. Mã lỗi: " + sql.getErrorCode() + ".";
            };
        }
        return error.getMessage() == null ? "Có lỗi khi xử lý dữ liệu." : error.getMessage();
    }
}
