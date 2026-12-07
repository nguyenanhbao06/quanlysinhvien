package vn.edu.qlsv.service;

import java.sql.SQLException;
import java.util.*;
import vn.edu.qlsv.dao.AuthRepository;
import vn.edu.qlsv.model.*;

public final class AuthService {
    private final AuthRepository repository;
    // Vẫn chạy PBKDF2 khi tài khoản không tồn tại để không trả lỗi tức thì.
    private static final String DUMMY_HASH = "600000:AAAAAAAAAAAAAAAAAAAAAA==:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    public AuthService(AuthRepository repository) { this.repository = repository; }

    public User login(String username, char[] password) throws SQLException {
        String normalized = username(username);
        if (password == null || password.length == 0 || password.length > 128)
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu tối đa 128 ký tự.");
        var account = repository.find(normalized);
        boolean valid = PasswordHasher.verify(password, account.map(AuthRepository.Account::passwordHash).orElse(DUMMY_HASH));
        if (!valid || account.isEmpty()) throw new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu chưa đúng.");
        return account.get().user();
    }

    /** Chỉ quản trị viên hiện hành được tạo hoặc sửa tài khoản. Không có đăng ký công khai. */
    public void saveAccount(User actor, Long id, String username, String displayName, Role role, Long studentId,
                            char[] password, char[] confirmation) throws SQLException {
        requireAdmin(actor);
        String normalized = username(username);
        String name = displayName == null ? "" : displayName.trim();
        if (name.isBlank() || name.length() > 120) throw new IllegalArgumentException("Họ tên phải có từ 1 đến 120 ký tự.");
        if (role == null) throw new IllegalArgumentException("Vui lòng chọn vai trò.");
        if (id == null && role != Role.USER)
            throw new IllegalArgumentException("Chức năng cấp tài khoản chỉ được tạo tài khoản người dùng.");
        if (id != null) {
            User existing = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Tài khoản không còn tồn tại."));
            if (role != existing.role()) throw new IllegalArgumentException("Không thể thay đổi vai trò từ chức năng sửa tài khoản.");
        }
        if (id != null && id == actor.id() && role != Role.ADMIN)
            throw new IllegalArgumentException("Bạn không thể hạ quyền tài khoản đang đăng nhập.");
        if (role == Role.USER && (studentId == null || studentId <= 0))
            throw new IllegalArgumentException("Tài khoản người dùng phải liên kết với một sinh viên.");
        if (role == Role.ADMIN) studentId = null;
        boolean resetPassword = id == null || (password != null && password.length > 0);
        if (resetPassword) validatePassword(password);
        if (!Arrays.equals(password, confirmation)) throw new IllegalArgumentException("Mật khẩu nhập lại chưa khớp.");
        try {
            String hash = resetPassword ? PasswordHasher.hash(password) : null;
            if (id == null) repository.create(normalized, name, hash, role, studentId);
            else {
                if (repository.findById(id).isEmpty()) throw new IllegalArgumentException("Tài khoản không còn tồn tại.");
                repository.update(id, name, role, studentId, hash);
            }
        }
        catch (SQLException exception) {
            if (exception.getErrorCode() == 1062 || "23505".equals(exception.getSQLState()))
                throw new IllegalArgumentException("Tên đăng nhập đã tồn tại. Hãy chọn tên khác.");
            throw exception;
        }
    }

    public User current(User actor) throws SQLException {
        if (actor == null) throw new SecurityException("Vui lòng đăng nhập lại.");
        return repository.findById(actor.id()).orElseThrow(() -> new SecurityException("Tài khoản không còn tồn tại. Vui lòng đăng nhập lại."));
    }

    public void requireAdmin(User actor) throws SQLException {
        if (!current(actor).isAdmin()) throw new SecurityException("Chỉ quản trị viên được thực hiện chức năng này.");
    }

    public java.util.List<AuthRepository.ManagedAccount> accounts(User actor) throws SQLException {
        requireAdmin(actor); return repository.list();
    }

    public void deleteAccount(User actor, long id) throws SQLException {
        requireAdmin(actor);
        if (id == actor.id()) throw new IllegalArgumentException("Không thể xóa tài khoản đang đăng nhập.");
        repository.delete(id);
    }

    /** Chỉ khởi tạo khi bảng tài khoản trống, thông tin do chủ ứng dụng cấu hình trong .env. */
    public void bootstrap(String username, String name, char[] password) throws SQLException {
        if (repository.hasAccounts()) return;
        String normalized = username(username);
        validatePassword(password);
        if (name == null || name.isBlank() || name.length() > 120) throw new IllegalArgumentException("Họ tên quản trị viên không hợp lệ.");
        repository.create(normalized, name.trim(), PasswordHasher.hash(password), Role.ADMIN, null);
    }

    private static void validatePassword(char[] password) {
        if (password == null || password.length < 8 || password.length > 128 || java.nio.CharBuffer.wrap(password).chars().allMatch(Character::isWhitespace))
            throw new IllegalArgumentException("Mật khẩu cần từ 8 đến 128 ký tự và không chỉ gồm khoảng trắng.");
    }

    private static String username(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9_.]{3,30}"))
            throw new IllegalArgumentException("Tên đăng nhập gồm 3–30 ký tự: chữ không dấu, số, dấu chấm hoặc gạch dưới.");
        return normalized;
    }
}
