package vn.edu.qlsv.model;

/** Mô tả trường dùng chung giữa biểu mẫu, kiểm tra nghiệp vụ và DAO. */
public record Field(String name, String label, Kind kind, boolean required, int maxLength,
                    EntityType reference) {
    public enum Kind { TEXT, INTEGER, DATE, CHOICE, REFERENCE }
    public static Field text(String name, String label, boolean required, int length) {
        return new Field(name, label, Kind.TEXT, required, length, null);
    }
    public static Field number(String name, String label) {
        return new Field(name, label, Kind.INTEGER, true, 0, null);
    }
    public static Field date(String name, String label, boolean required) {
        return new Field(name, label, Kind.DATE, required, 0, null);
    }
    public static Field ref(String name, String label, EntityType target) {
        return new Field(name, label, Kind.REFERENCE, true, 0, target);
    }
}
