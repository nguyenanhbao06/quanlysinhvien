package vn.edu.qlsv.model;

public enum Role {
    ADMIN("Quản trị viên"), USER("Người dùng");
    private final String title;
    Role(String title) { this.title = title; }
    @Override public String toString() { return title; }
}
