package vn.edu.qlsv.model;

import java.time.LocalDate;
import java.util.Map;

/** Bản ghi dữ liệu; ngày dùng LocalDate, khóa ngoại dùng Number. */
public record DataRow(long id, Map<String, Object> values) {
    public Object value(String key) { return values.get(key); }
    public String text(String key) {
        Object value = value(key);
        if (value == null) return "";
        if (value instanceof LocalDate date) return date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return value.toString();
    }
}
