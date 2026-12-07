package vn.edu.qlsv.model;

/** Người dùng đã xác thực; không mang theo mật khẩu hoặc giá trị băm. */
public record User(long id, String username, String displayName, Role role, Long studentId) {
    public boolean isAdmin() { return role == Role.ADMIN; }
}
