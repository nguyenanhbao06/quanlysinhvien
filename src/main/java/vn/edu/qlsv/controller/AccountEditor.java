package vn.edu.qlsv.controller;

import java.util.*;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import vn.edu.qlsv.model.*;
import vn.edu.qlsv.service.*;

/** Biểu mẫu cấp tài khoản chỉ mở trong không gian quản trị. */
final class AccountEditor {
    private record StudentChoice(long id, String label) { @Override public String toString() { return label; } }
    static void show(Window owner, User actor, AuthService auth, User account, List<DataRow> students, Runnable refreshed) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(account == null ? "Cấp tài khoản" : "Sửa tài khoản");
        dialog.setHeaderText(dialog.getTitle());
        dialog.getDialogPane().getStylesheets().add(AccountEditor.class.getResource("/vn/edu/qlsv/css/app.css").toExternalForm());
        dialog.getDialogPane().setPrefWidth(600);
        TextField username = new TextField(account == null ? "" : account.username());
        username.setDisable(account != null);
        username.setPromptText("Chữ không dấu, số, dấu chấm hoặc gạch dưới");
        TextField name = new TextField(account == null ? "" : account.displayName());
        // Tài khoản mới luôn là người dùng; sửa tài khoản giữ nguyên vai trò đã có.
        Role selectedRole = account == null ? Role.USER : account.role();
        ComboBox<StudentChoice> student = new ComboBox<>();
        student.setPromptText("Chọn sinh viên liên kết"); student.setMaxWidth(Double.MAX_VALUE);
        for (DataRow row : students) {
            StudentChoice choice = new StudentChoice(row.id(), EntityType.STUDENT.label(row));
            student.getItems().add(choice);
            if (account != null && account.studentId() != null && account.studentId() == row.id()) student.setValue(choice);
        }
        student.setDisable(selectedRole == Role.ADMIN);
        PasswordField password = new PasswordField();
        password.setPromptText(account == null ? "Từ 8 đến 128 ký tự" : "Để trống nếu giữ mật khẩu cũ");
        PasswordField confirmation = new PasswordField(); confirmation.setPromptText("Nhập lại mật khẩu mới");
        GridPane grid = new GridPane(); grid.setHgap(14); grid.setVgap(14); grid.setPadding(new Insets(12));
        ColumnConstraints labels = new ColumnConstraints(140);
        ColumnConstraints fields = new ColumnConstraints(); fields.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, fields);
        grid.addRow(0, new Label("Tên đăng nhập"), username);
        grid.addRow(1, new Label("Họ và tên"), name);
        grid.addRow(2, new Label("Sinh viên"), student);
        grid.addRow(3, new Label("Mật khẩu"), password);
        grid.addRow(4, new Label("Nhập lại mật khẩu"), confirmation);
        Label status = new Label(selectedRole == Role.ADMIN
            ? "Để trống hai ô mật khẩu nếu muốn giữ mật khẩu hiện tại."
            : "Tài khoản được cấp chỉ xem môn học của sinh viên đã liên kết.");
        status.setWrapText(true); status.setMaxWidth(520); status.getStyleClass().add("form-hint");
        dialog.getDialogPane().setContent(new VBox(12, grid, status));
        ButtonType save = new ButtonType("Lưu tài khoản", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        Button button = (Button) dialog.getDialogPane().lookupButton(save); button.getStyleClass().add("primary");
        boolean[] busy = {false};
        dialog.setOnCloseRequest(event -> { if (busy[0]) event.consume(); });
        button.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume(); if (busy[0]) return;
            String login = username.getText(), displayName = name.getText();
            Long studentId = student.getValue() == null ? null : student.getValue().id();
            char[] secret = password.getText().toCharArray(), repeat = confirmation.getText().toCharArray();
            busy[0] = true; dialog.getDialogPane().setDisable(true); status.setText("Đang lưu tài khoản...");
            Task<Void> task = new Task<>() {
                @Override protected Void call() throws Exception {
                    try { auth.saveAccount(actor, account == null ? null : account.id(), login, displayName, selectedRole, studentId, secret, repeat); return null; }
                    finally { Arrays.fill(secret, '\0'); Arrays.fill(repeat, '\0'); }
                }
            };
            task.setOnSucceeded(done -> { busy[0] = false; password.clear(); confirmation.clear(); dialog.close(); refreshed.run(); });
            task.setOnFailed(failed -> {
                busy[0] = false; dialog.getDialogPane().setDisable(false); password.clear(); confirmation.clear();
                status.setText(SchoolService.errorMessage(task.getException()));
                if (!status.getStyleClass().contains("validation-error")) status.getStyleClass().add("validation-error");
            });
            Thread thread = new Thread(task, "account-worker"); thread.setDaemon(true); thread.start();
        });
        dialog.showAndWait();
    }
}
