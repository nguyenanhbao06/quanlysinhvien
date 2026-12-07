package vn.edu.qlsv.controller;

import java.util.Arrays;
import java.util.function.BiConsumer;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import vn.edu.qlsv.config.*;
import vn.edu.qlsv.dao.*;
import vn.edu.qlsv.model.User;
import vn.edu.qlsv.service.*;

/** Chỉ đăng nhập; tài khoản do quản trị viên cấp trong ứng dụng. */
public class AuthController {
    @FXML private VBox formPane;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label statusLabel;
    private boolean busy;
    private BiConsumer<DatabaseConfig, User> onAuthenticated;
    private record Result(DatabaseConfig config, User user) { }
    public void setOnAuthenticated(BiConsumer<DatabaseConfig, User> callback) { onAuthenticated = callback; }

    @FXML private void submit() {
        if (busy) return;
        String username = usernameField.getText();
        char[] password = passwordField.getText().toCharArray();
        if (username.isBlank() || password.length == 0) {
            statusLabel.setText("Vui lòng nhập tên đăng nhập và mật khẩu.");
            Arrays.fill(password, '\0'); return;
        }
        busy = true; formPane.setDisable(true);
        statusLabel.getStyleClass().remove("validation-error");
        statusLabel.setText("Đang đăng nhập...");
        Task<Result> task = new Task<>() {
            @Override protected Result call() throws Exception {
                try {
                    DatabaseConfig config = EnvironmentConfig.load();
                    new SchoolRepository(config).initialize();
                    AuthRepository repository = new AuthRepository(config);
                    AuthService auth = new AuthService(repository);
                    if (!repository.hasAccounts()) {
                        char[] initialPassword = EnvironmentConfig.setting("APP_ADMIN_PASSWORD", "").toCharArray();
                        try {
                            if (initialPassword.length == 0) throw new IllegalArgumentException(
                                "Chưa có quản trị viên. Hãy điền APP_ADMIN_USERNAME và APP_ADMIN_PASSWORD trong tệp .env để khởi tạo lần đầu.");
                            auth.bootstrap(EnvironmentConfig.setting("APP_ADMIN_USERNAME", "quantri"),
                                EnvironmentConfig.setting("APP_ADMIN_NAME", "Quản trị viên"), initialPassword);
                        } finally { Arrays.fill(initialPassword, '\0'); }
                    }
                    return new Result(config, auth.login(username, password));
                } finally { Arrays.fill(password, '\0'); }
            }
        };
        task.setOnSucceeded(event -> {
            finish();
            if (onAuthenticated != null) onAuthenticated.accept(task.getValue().config(), task.getValue().user());
        });
        task.setOnFailed(event -> {
            finish(); statusLabel.getStyleClass().add("validation-error");
            statusLabel.setText(SchoolService.errorMessage(task.getException()));
        });
        Thread worker = new Thread(task, "authentication-worker");
        worker.setDaemon(true); worker.start();
    }
    private void finish() { busy = false; formPane.setDisable(false); passwordField.clear(); }
}
